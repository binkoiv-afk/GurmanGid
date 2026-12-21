# Импорт Wikibooks Cookbook (CC BY-SA 4.0): разбор, перевод (NLLB-200, офлайн), граммы и КБЖУ по справочнику.
# Запуск: /tmp/mt/bin/python wikibooks.py recipes.json ingredients.json out.json [limit]
import json, re, sys, os, unicodedata
sys.path.insert(0, os.path.dirname(__file__))
from parse import parse_line, grams
from en_map import match

src, ing_path, out_path = sys.argv[1:4]
limit = int(sys.argv[4]) if len(sys.argv) > 4 else None
ING = json.load(open(ing_path))
data = json.load(open(src))

COURSE = [
 ("dessert|cake|cookie|confection|pudding|custard|frosting|meringue|cheesecake|pie_and_tart|candy|ice_cream", "dessert"),
 ("soup|broth_and_stock", "soup"), ("beverage|smoothie|cocktail|drink|tea|coffee", "drink"),
 ("sauce|dressing|dip|condiment|chutney|marinade|salsa|spice_mix|rub|gravy", "sauce"),
 ("salad", "salad"), ("bread|pastry|dough|muffin|biscuit|scone|flatbread|pizza|baking|pie", "baking"),
 ("breakfast|pancake|porridge|egg_recipes|oat", "breakfast"), ("appetizer|snack|fritter|sandwich|finger", "appetizer"),
 ("side_dish|potato|vegetable|rice_recipes|swallow|corn|bean|plantain|yam", "side"),
]
CUISINE = [
 ("nigerian|yoruba|igbo|jollof|egusi|suya", "nigerian"), ("ethiopian|eritrean|injera|berbere", "ethiopian"),
 ("ugandan|rwandan|kenyan|african|ghanaian|egyptian|tanzanian|cameroon", "african"),
 ("indian|south_asian|masala|tikka|paneer|biryani|dal\\b|chapati|naan|pakora|samosa", "indian"),
 ("thai", "thai"), ("japanese|sushi|teriyaki|miso|tempura", "japanese"), ("chinese|szechuan|cantonese|wonton|chow mein", "chinese"),
 ("korean|kimchi|bulgogi", "korean"), ("vietnamese|pho\\b", "vietnamese"), ("filipino|adobo|pancit|lumpia", "filipino"), ("indonesian|malaysian|satay|rendang", "indonesian"),
 ("italian|pasta|risotto|lasagn|pizza|gnocchi|bruschetta|focaccia|pesto|tiramisu", "italian"), ("french|quiche|crêpe|crepe|soufflé|ratatouille", "french"),
 ("spanish|paella|tapas|gazpacho|churro", "spanish"), ("greek|tzatziki|moussaka|souvlaki|spanakopita", "greek"), ("turkish|kebab|baklava", "turkish"),
 ("lebanese|hummus|tabbouleh|falafel|middle_eastern", "lebanese"), ("moroccan|tagine|couscous", "moroccan"), ("israeli|jewish|passover|challah|shakshuka", "israeli"),
 ("mexican|tex-mex|taco|burrito|enchilada|quesadilla|salsa|guacamole|tortilla", "mexican"), ("caribbean|jamaican|jerk|trinidad", "caribbean"),
 ("colombian|venezuelan|brazilian|peruvian|argentin|arepa|empanada", "brazilian"),
 ("german|austrian|schnitzel|strudel|sauerkraut|spätzle|bratwurst", "german"), ("hungarian|goulash|paprikash", "hungarian"),
 ("polish|pierog|bigos", "polish"), ("russian|borscht|blini|pelmeni|ukrainian|bulgarian", "russian"),
 ("british|english|scottish|irish|welsh|scone|shepherd|yorkshire|crumpet|trifle", "british"),
 ("american|cajun|creole|southern|hamburger|barbecue|bbq|brownie|cornbread|meatloaf|biscuits and gravy", "american"),
]
METHODS = [
 ("air fryer|air-fryer", "airfryer"), ("microwave", "microwave"), ("slow cooker|crock|pressure cooker|instant pot|rice cooker", "multicooker"),
 ("grill|barbecue|broil", "grill"), ("steam", "steamer"), ("oven|bake|roast", "oven"),
 ("skillet|frying pan|\\bfry|sauté|saute|wok|pan-fry|stir-fry", "pan"), ("saucepan|\\bpot\\b|boil|simmer|stockpot", "pot"),
]

def find(table, text, default):
    for pat, v in table:
        if re.search(pat, text): return v
    return default

def minutes(t):
    if not t: return None
    t = t.lower(); m = 0
    h = re.search(r'(\d+(?:\.\d+)?)\s*h', t); mm = re.search(r'(\d+)\s*min', t); d = re.search(r'(\d+)\s*d', t)
    if h: m += float(h[1]) * 60
    if mm: m += int(mm[1])
    if d and not h and not mm: m += int(d[1]) * 1440
    return int(m) or None

def slug(s):
    s = unicodedata.normalize('NFKD', s).encode('ascii', 'ignore').decode().lower()
    return re.sub(r'[^a-z0-9]+', '_', s).strip('_')[:60]

recipes = []; pending = []  # (recipe, field, index, english)
stats = {"total": 0, "no_parts": 0, "low_map": 0, "kcal": 0, "ok": 0}
for r in data[:limit]:
    rd = r["recipe_data"]; stats["total"] += 1
    lines = rd["text_lines"]
    ingr = [l["text"] for l in lines if l["section"] and "ingredient" in l["section"].lower() and l["line_type"] in ("ul", "ol")]
    steps = [l["text"] for l in lines if l["section"] and re.search(r'procedure|method|direction|preparation|instruction', l["section"].lower()) and l["line_type"] in ("ul", "ol", "p")]
    intro = [l["text"] for l in lines if not l["section"] and l["line_type"] == "p"]
    notes = [l["text"] for l in lines if l["section"] and re.search(r'note|tip|variation', l["section"].lower()) and l["line_type"] in ("ul", "p")]
    if len(ingr) < 2 or not steps or len(steps) > 25:
        stats["no_parts"] += 1; continue
    out_lines = []; custom = {}; okc = 0; qty = 0
    for ln in ingr:
        if re.match(r'^(for the|for |optional)', ln.lower()) and len(ln) < 30: continue
        q, u, rest = parse_line(ln)
        key = match(rest)
        if key and key in ING:
            g = grams(q, u, ING[key])
            if g is None and (ING[key].get("st") or (q is None and u is None)): g = 0.0  # «по вкусу»
            if g is not None:
                if g > 0: qty += 1
                note = rest.split(",", 1)[1].strip() if "," in rest else ""
                out_lines.append([key, round(g, 1), note]); okc += 1; continue
        ck = "x%d" % len(custom)
        custom[ck] = {"n": ln, "k": 0, "p": 0, "f": 0, "c": 0}
        out_lines.append([ck, 0, ln])
        if q is None and u is None: okc += 1  # без количества: по вкусу / для подачи
    if okc / max(1, len(out_lines)) < 0.85 or qty < max(2, 0.5 * len(out_lines)):
        stats["low_map"] += 1; continue
    infobox = rd.get("infobox") or {}
    try: servings = max(1, min(24, int(re.findall(r'\d+', str(infobox.get("servings") or ""))[0])))
    except Exception: servings = 4
    kcal = sum(ING[k]["k"] * g / 100 for k, g, _ in out_lines if k in ING)
    if not (40 <= kcal / servings <= 2200):
        stats["kcal"] += 1
        if os.environ.get("DBG"): print(round(kcal/servings), servings, rd["title"], [(l[2], l[1]) for l in out_lines][:12], file=sys.stderr)
        continue
    cat = (infobox.get("category") or "").lower()
    text = (rd["title"] + " " + cat).lower()
    alltext = " ".join(steps).lower()
    course = find(COURSE, cat, None) or find([(p, v) for p, v in COURSE], rd["title"].lower(), "main")
    cuisine = find(CUISINE, text, "world")
    methods = []
    for pat, v in METHODS:
        if re.search(pat, alltext) and v not in methods: methods.append(v)
    methods = methods[:3] or ["nocook"]
    rid = "wb_" + slug(rd["title"])
    rec = {
        "id": rid, "title": rd["title"], "cuisine": cuisine, "course": course, "methods": methods,
        "servings": servings, "time": minutes(infobox.get("time")) or 45, "difficulty": 2,
        "about": " ".join(intro)[:400], "history": "", "facts": [], "ing": out_lines, "steps": steps[:25], "custom": custom,
        "src": {"title": rd["title"], "url": rd["url"], "notes": notes[:3]},
    }
    recipes.append(rec); stats["ok"] += 1
print(stats, file=sys.stderr)
if os.environ.get("NOTR"): sys.exit()

# ---- перевод ----
import ctranslate2, transformers
from huggingface_hub import snapshot_download
tok = transformers.AutoTokenizer.from_pretrained("facebook/nllb-200-distilled-1.3B", src_lang="eng_Latn")
tr = ctranslate2.Translator(snapshot_download("OpenNMT/nllb-200-distilled-1.3B-ct2-int8"), device="cpu", intra_threads=os.cpu_count())
texts = []
def add(s):
    s = re.sub(r'\s+', ' ', s).strip()
    texts.append(s); return len(texts) - 1
jobs = []
for rec in recipes:
    j = {"title": add(rec["title"]), "about": [add(x) for x in re.split(r'(?<=[.!?])\s+', rec["about"]) if x] if rec["about"] else [],
         "steps": [[add(x) for x in re.split(r'(?<=[.!?])\s+', s) if x] for s in rec["steps"]],
         "notes": [[add(x) for x in re.split(r'(?<=[.!?])\s+', s) if x] for s in rec["src"]["notes"]],
         "ing": [add(l[2]) if l[2] else None for l in rec["ing"]]}
    jobs.append(j)
print("sentences", len(texts), file=sys.stderr)
# уникальные, по длине — быстрее
res = json.load(open(out_path + ".cache")) if os.path.exists(out_path + ".cache") else {}
uniq = sorted(set(texts) - set(res), key=len)
B = 64
for i in range(0, len(uniq), B):
    batch = uniq[i:i + B]
    toks = [tok.convert_ids_to_tokens(tok.encode(s[:600])) for s in batch]
    out = tr.translate_batch(toks, max_batch_size=B, beam_size=2, max_decoding_length=256, target_prefix=[["rus_Cyrl"]] * len(batch))
    for s, o in zip(batch, out):
        res[s] = tok.decode(tok.convert_tokens_to_ids(o.hypotheses[0][1:]), skip_special_tokens=True)
    if i % (B * 10) == 0: json.dump(res, open(out_path + ".cache", "w"), ensure_ascii=False)
    if i % (B * 50) == 0: print("translated", i, "/", len(uniq), file=sys.stderr)
T = lambda idx: res[texts[idx]]
final = []
for rec, j in zip(recipes, jobs):
    title = T(j["title"]).strip(" .")
    rec["title"] = title[:1].upper() + title[1:]
    rec["about"] = " ".join(T(i) for i in j["about"])
    rec["steps"] = [" ".join(T(i) for i in s) for s in j["steps"]]
    notes = [" ".join(T(i) for i in s) for s in j["notes"]]
    rec["facts"] = notes
    for l, idx in zip(rec["ing"], j["ing"]):
        if idx is None: continue
        ru = T(idx).strip(" .")
        if l[0] in rec["custom"]:
            rec["custom"][l[0]]["n"] = ru[:1].upper() + ru[1:]; l[2] = ""
        else: l[2] = ru
    rec["history"] = f"Рецепт из открытой кулинарной книги Wikibooks Cookbook («{rec['src']['title']}», лицензия CC BY-SA 4.0), переведён и адаптирован автоматически: граммовки и КБЖУ рассчитаны по справочнику ГурманГида."
    if not rec["about"]:
        rec["about"] = "Рецепт из открытой кулинарной книги Wikibooks."
    del rec["src"]
    if not rec["custom"]: del rec["custom"]
    final.append(rec)
# уникальные id
seen = set()
for r in final:
    while r["id"] in seen: r["id"] += "_"
    seen.add(r["id"])
json.dump(final, open(out_path, "w"), ensure_ascii=False, separators=(",", ":"))
print("written", len(final), file=sys.stderr)
