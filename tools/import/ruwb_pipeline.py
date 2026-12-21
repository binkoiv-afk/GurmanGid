# Рецепты русского Викиучебника и русских книг → формат ГурманГида.
# Запуск: python3 ruwb_pipeline.py raw.json ingredients.json cuisines.json out.json [books.json]
# С books.json записи с полем "book" получают id ru_<код книги>_…, кухню/способ/эпоху книги и ссылку на источник.
import json, re, sys, os, unicodedata
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ru_map import match, grams

raw, ip, cp, out = sys.argv[1:5]
BOOKS = {b["code"]: b for b in json.load(open(sys.argv[5]))} if len(sys.argv) > 5 else {}
ING = json.load(open(ip)); CUI = json.load(open(cp)); data = json.load(open(raw))
COURSE = [(r"перв|суп|борщ|щи\b|солянк|уха|окрошк|бульон", "soup"), (r"соус|заправк|подлив", "sauce"), (r"салат", "salad"), (r"напит|коктейл|морс|компот|квас|чай|кофе|ласси|сок\b|смузи", "drink"),
          (r"десерт|торт|пирожн|печень|конфет|варень|джем|мороже|крем|сладк|пудинг|желе|мусс", "dessert"), (r"выпечк|пирог|пирож|хлеб|булоч|тесто|пицц|лепёш|лепеш", "baking"),
          (r"завтрак|каш|блин|оладь|сырник|омлет|яичниц", "breakfast"), (r"закуск|бутерброд|канапе|паштет", "appetizer"), (r"гарнир|овощ", "side"), (r"втор|горяч|мясн|рыбн", "main")]
METH = [(r"аэрогрил", "airfryer"), (r"мультиварк", "multicooker"), (r"микроволн", "microwave"), (r"гриль|мангал|шампур|углях", "grill"), (r"на пару|пароварк", "steamer"),
        (r"духовк|запек|запеч|выпек", "oven"), (r"сковород|обжар|жар", "pan"), (r"кастрюл|варит|вари|отвар|кипят|туш", "pot")]
CMAP = {c["name"].split()[0].lower()[:7]: c["id"] for c in CUI}
ADJ = [(c["name"].split()[0].lower()[:-2], c["id"]) for c in CUI
       if c["id"] not in ("world", "home") and not c["id"].startswith("us_") and re.search(r"(ая|ий)$", c["name"].split()[0])]
COUNTRY = [(r"итали", "italian"), (r"франц", "french"), (r"испан", "spanish"), (r"греци|греческ", "greek"), (r"германи|немец", "german"), (r"венгр", "hungarian"),
           (r"англи|британ|шотланд|ирланд", "british"), (r"польш|польск", "polish"), (r"турци|турец", "turkish"), (r"ливан", "lebanese"), (r"марокк", "moroccan"),
           (r"инди[яйи]|индийск", "indian"), (r"кита[йя]|китайск", "chinese"), (r"япони|японск", "japanese"), (r"коре[яйи]|корейск", "korean"), (r"таиланд|тайск", "thai"),
           (r"вьетнам", "vietnamese"), (r"мексик", "mexican"), (r"америк|сша", "american"), (r"бразил", "brazilian"), (r"грузи", "georgian"), (r"армени|армянск", "armenian"),
           (r"азербайдж", "azerbaijani"), (r"узбек", "uzbek"), (r"казах", "kazakh"), (r"украин", "ukrainian"), (r"белорус", "belarusian"), (r"еврей", "jewish"), (r"молдав|молдов", "moldovan"), (r"чешск|чехи|богемск|словацк", "czech"),
           (r"серб|болгар|черногор|боснийск|македон|хорват|балкан", "balkan"), (r"швед|норвеж|датск|финск|скандинав|исланд", "scandinavian"),
           (r"араб|египет|египт|саудов|иордан|сирийск", "arab"), (r"перуан|аргентин|колумбий|венесуэл|кубинск|латиноамерик|бразил", "latin"), (r"росси|русск", "russian")]

def cuisine_of(*texts):
    for t in texts:
        t = t.lower()
        for a, cid in ADJ:
            if re.search(r"\b" + a + r"\w*\s+(кухн|блюд)", t): return cid
        for p, cid in COUNTRY:
            if re.search(r"\b" + p, t): return cid
    return None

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
    bk = BOOKS.get(r.get("book"))
    lines, custom, good, qty = [], {}, 0, 0
    # «Говядина 300, лук 80» — голые числа в раскладках это граммы
    bare = [l for l in r["ingr"] if re.search(r"[а-яё]\s+\d+(?:[.,]\d+)?\s*$", l.lower())]
    if len(bare) >= 2 and len(bare) >= len([l for l in r["ingr"] if re.search(r"\d", l)]) * .6:
        r["ingr"] = [l + " г" if l in bare else l for l in r["ingr"]]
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
    if bk:
        cuisine = cuisine_of(r["title"], *reversed(r["cats"])) or bk.get("cuisine") or "home"
        r["title"] = re.sub(r"\s+(Италия|Франция|Испания|Греция|Германия|Венгрия|Англия|Польша|Турция|Китай|Япония|Корея|Индия|Мексика|США|Бразилия)$", "", r["title"])
        if r["title"].isupper(): r["title"] = r["title"].capitalize()
        r["title"] = r["title"].replace('"', "").strip()
    steps_txt = " ".join(r["steps"]).lower()
    methods = [v for p, v in METH if re.search(p, steps_txt)][:3] or ["nocook"]
    if bk and bk.get("methods"): methods = list(dict.fromkeys(bk["methods"] + methods))[:3]
    tm = re.findall(r"(\d+)\s*(час|мин)", (r["time"] or "").lower())
    time = sum(int(a) * (60 if b == "час" else 1) for a, b in tm) or 45
    if bk:
        src = "«" + bk["title"] + "»" + (", " + bk["author"] if bk.get("author") else "") + (", " + bk["year"] if bk.get("year") else "")
        rid, era, about = "ru_" + bk["code"] + "_" + slug(r["title"]), bk.get("era", "classic"), r["intro"][:400] or "Рецепт из книги " + src + "."
        hist = (f"Источник: {bk['title']}, {r['url']}" if r.get("url") else f"Источник: книга {src}" + (f", раздел «{r['cats'][-1]}»" if r["cats"] else "")) + ". Граммовки и КБЖУ рассчитаны по справочнику ГурманГида."
    else:
        rid, era, about = "ru_" + slug(r["title"]), "classic", r["intro"][:400] or "Рецепт из русского Викиучебника."
        hist = f"Рецепт из открытой кулинарной книги русского Викиучебника («Рецепт:{r['title']}», ru.wikibooks.org, лицензия CC BY-SA 4.0). Граммовки и КБЖУ рассчитаны по справочнику ГурманГида."
    res.append({"id": rid, "title": r["title"], "cuisine": cuisine, "course": course, "methods": methods, "era": era,
                "servings": servings, "time": time, "difficulty": 2, "about": about,
                "history": hist,
                "facts": r["notes"], "ing": lines, "steps": [re.sub(r"^\d+[.)]\s*", "", s) for s in r["steps"]], **({"custom": custom} if custom else {})})
    stats["ok"] += 1
seen = set()
for x in res:
    while x["id"] in seen: x["id"] += "_"
    seen.add(x["id"])
json.dump(res, open(out, "w"), ensure_ascii=False, separators=(",", ":"))
from collections import Counter
print(stats, Counter(x["course"] for x in res), Counter(x["cuisine"] for x in res).most_common(12))
