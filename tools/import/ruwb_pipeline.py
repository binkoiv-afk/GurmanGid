# Рецепты русского Викиучебника → формат ГурманГида. Запуск: python3 ruwb_pipeline.py raw.json ingredients.json cuisines.json out.json
import json, re, sys, os, unicodedata
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ru_map import match, grams

raw, ip, cp, out = sys.argv[1:5]
ING = json.load(open(ip)); CUI = json.load(open(cp)); data = json.load(open(raw))
COURSE = [(r"перв|суп|борщ|щи\b|солянк|уха|окрошк|бульон", "soup"), (r"соус|заправк|подлив", "sauce"), (r"салат", "salad"), (r"напит|коктейл|морс|компот|квас|чай|кофе|ласси|сок\b|смузи", "drink"),
          (r"десерт|торт|пирожн|печень|конфет|варень|джем|мороже|крем|сладк|пудинг|желе|мусс", "dessert"), (r"выпечк|пирог|пирож|хлеб|булоч|тесто|пицц|лепёш|лепеш", "baking"),
          (r"завтрак|каш|блин|оладь|сырник|омлет|яичниц", "breakfast"), (r"закуск|бутерброд|канапе|паштет", "appetizer"), (r"гарнир|овощ", "side"), (r"втор|горяч|мясн|рыбн", "main")]
METH = [(r"аэрогрил", "airfryer"), (r"мультиварк", "multicooker"), (r"микроволн", "microwave"), (r"гриль|мангал|шампур|углях", "grill"), (r"на пару|пароварк", "steamer"),
        (r"духовк|запек|запеч|выпек", "oven"), (r"сковород|обжар|жар", "pan"), (r"кастрюл|варит|вари|отвар|кипят|туш", "pot")]
CMAP = {c["name"].split()[0].lower()[:7]: c["id"] for c in CUI}

def find(t, txt, d):
    for p, v in t:
        if re.search(p, txt): return v
    return d

def slug(s):
    tr = dict(zip("абвгдеёжзийклмнопрстуфхцчшщъыьэюя", ["a","b","v","g","d","e","e","zh","z","i","y","k","l","m","n","o","p","r","s","t","u","f","h","c","ch","sh","sch","","y","","e","yu","ya"]))
    return re.sub(r"[^a-z0-9]+", "_", "".join(tr.get(c, c) for c in s.lower())).strip("_")[:50]

res, stats = [], {"total": 0, "low": 0, "kcal": 0, "ok": 0}
for r in data:
    stats["total"] += 1
    lines, custom, good, qty = [], {}, 0, 0
    for l in r["ingr"]:
        if re.match(r"^(для|на)\s.{0,30}:?$", l.lower()): continue
        k = match(l, ING)
        g = grams(l, ING[k]) if k else None
        if k and g is not None:
            good += 1; qty += g > 0
            note = re.sub(r"^[^:—–-]*[:—–-]\s*", "", l) if re.search(r"[:—–-]", l) else ""
            note = "" if re.fullmatch(r"[\d\s.,/\\лгкмшт.()–-]*", note) else note[:60]
            lines.append([k, round(g, 1), note])
        else:
            ck = "x%d" % len(custom); custom[ck] = {"n": l[:80], "k": 0, "p": 0, "f": 0, "c": 0}; lines.append([ck, 0, ""])
    if not lines or good / len(lines) < 0.8 or qty < 2:
        stats["low"] += 1; continue
    txt = (r["title"] + " " + r["category"] + " " + " ".join(r["cats"])).lower()
    course = find(COURSE, (r["category"] + " " + " ".join(r["cats"])).lower(), None) or find(COURSE, r["title"].lower(), "main")
    try: servings = max(1, min(100, int(re.findall(r"\d+", r["servings"] or "")[0])))
    except Exception: servings = None
    kcal = sum(ING[k]["k"] * g / 100 for k, g, _ in lines if k in ING)
    if not servings:
        servings = max(1, min(12, round(kcal / {"soup": 250, "sauce": 90, "drink": 150, "dessert": 320, "baking": 280}.get(course, 450))))
    if servings > 12:  # армейские раскладки «на 100 человек» — переводим на 4 порции
        f = 4 / servings; lines = [[k, round(g * f, 1), n] for k, g, n in lines]; kcal *= f; servings = 4
    if not (30 <= kcal / servings <= 1300):
        stats["kcal"] += 1; continue
    cuisine = "world"
    for c in r["cats"]:
        m = re.match(r"([А-Яа-яё]+)\s+кухня", c)
        if m and m.group(1).lower()[:7] in CMAP: cuisine = CMAP[m.group(1).lower()[:7]]; break
    steps_txt = " ".join(r["steps"]).lower()
    methods = [v for p, v in METH if re.search(p, steps_txt)][:3] or ["nocook"]
    tm = re.findall(r"(\d+)\s*(час|мин)", (r["time"] or "").lower())
    time = sum(int(a) * (60 if b == "час" else 1) for a, b in tm) or 45
    res.append({"id": "ru_" + slug(r["title"]), "title": r["title"], "cuisine": cuisine, "course": course, "methods": methods, "era": "classic",
                "servings": servings, "time": time, "difficulty": 2, "about": r["intro"][:400] or "Рецепт из русского Викиучебника.",
                "history": f"Рецепт из открытой кулинарной книги русского Викиучебника («Рецепт:{r['title']}», ru.wikibooks.org, лицензия CC BY-SA 4.0). Граммовки и КБЖУ рассчитаны по справочнику ГурманГида.",
                "facts": r["notes"], "ing": lines, "steps": [re.sub(r"^\d+[.)]\s*", "", s) for s in r["steps"]], **({"custom": custom} if custom else {})})
    stats["ok"] += 1
seen = set()
for x in res:
    while x["id"] in seen: x["id"] += "_"
    seen.add(x["id"])
json.dump(res, open(out, "w"), ensure_ascii=False, separators=(",", ":"))
from collections import Counter
print(stats, Counter(x["course"] for x in res), Counter(x["cuisine"] for x in res).most_common(12))
