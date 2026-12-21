# Старинные книги (books.py) → рецепты ГурманГида: граммы и КБЖУ по справочнику, перевод NLLB-200 на русский.
# Запуск: /tmp/mt/bin/python books_pipeline.py raw.json ingredients.json out.json   (NOTR=1 — без перевода)
import json, os, re, sys, unicodedata
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from parse import parse_line, grams, words_to_numbers
from en_map import match

src, ing_path, out_path = sys.argv[1:4]
ING = json.load(open(ing_path))
data = json.load(open(src))

COURSE = [
    (r"zupp|minestr|brodo|passato", "soup"), (r"^salsa|salsina", "sauce"), (r"insalat", "salad"),
    (r"torta|budino|biscott|crema|gelat|dolce|pasticcin|frittell|cenci|ciambell|zabaione|sorbett|bocca di dama|panforte|amarett|savoiard|crostat|meringh|cialde|offelle|sfogliat|pane di spagna|krapfen|pesche|composta|conserva", "dessert"),
    (r"^pane|focaccia|pizza|schiacciata|grissini", "baking"),
    (r"pisell|fagiol|spinac|patat|carciof|fungh|zucchin|cavol|sedan|asparag|tortino|cardon|finocch|melanzan|peperon|cipoll|lentic|ceci|polenta", "side"),
    (r"soup|broth|bouillon|chowder|potage|consomm|bisque|gumbo|borsch|stschi", "soup"),
    (r"sauce|dressing|gravy|ketchup|catsup|relish|mayonnaise|salsa", "sauce"),
    (r"salad|slaw", "salad"),
    (r"punch|lemonade|cordial|wine\b|beer|cocktail|coffee|cocoa|tea\b|negus|syrup for|drink|eggnog|shrub", "drink"),
    (r"cake|pudding|pie\b|tart|cookie|biscuits? \(sweet|jelly|blanc-?mange|custard|cream\b|ice\b|ices\b|sherbet|souffl|fritters, sweet|candy|candies|fudge|caramel|meringue|kuchen|torte|strudel|compote|preserve|marmalade|jam\b|charlotte|trifle|dumplings, apple|doughnut|crullers|macaroon|gingerbread|sponge", "dessert"),
    (r"bread|biscuit|muffin|roll|bun|loaf|rusk|scone|waffle|griddle|crumpet|tortilla|dough|paste\b|crust", "baking"),
    (r"pancake|omelet|omelette|eggs?\b|porridge|mush|hash", "breakfast"),
    (r"pickle|canap|sandwich|toast|appetizer|hors|croquette|patties|forcemeat", "appetizer"),
    (r"potato|rice|beans?|peas\b|cabbage|carrot|turnip|spinach|asparagus|celery|cauliflower|tomato|onion|squash|corn|macaroni|noodle|vegetable|mushroom|parsnip|beet|lentil|kale|sprouts|artichoke|egg-?plant|okra|polenta|risotto", "side"),
]
CUISINE_HINT = [(r"\(french\)|french|à la|a la ", "french"), (r"\(italian\)|italian|milanese|napolitaine|risotto|macaroni|polenta", "italian"),
                (r"\(russian\)|russian|pirog|borsch|stschi|blini", "russian"), (r"\(belgian\)|belgian|flemish", "french"), (r"\(british\)|english", "british")]
METHODS = [("microwave", "microwave"), ("grill|broil|gridiron", "grill"), ("steam", "steamer"), ("oven|bake|roast", "oven"),
           ("fry|frying-pan|spider|saut|skillet|griddle", "pan"), ("saucepan|stewpan|kettle|boil|simmer|stew\\b|pot\\b", "pot")]
TARGET = {"soup": 250, "sauce": 90, "drink": 150, "dessert": 320, "baking": 280, "breakfast": 350, "appetizer": 220, "side": 220, "main": 520, "salad": 220}
HIST = {
    "beeton": "«Книга о ведении домашнего хозяйства» Изабеллы Битон (1861) — самая знаменитая поваренная книга викторианской Англии. Битон впервые стала писать рецепты в едином порядке: список ингредиентов, способ, время, стоимость и число порций. Книга разошлась тиражом около двух миллионов экземпляров за десять лет.",
    "jewish": "«Международная еврейская поваренная книга» (1919) собрала рецепты еврейских общин Германии, Австрии, Венгрии, Польши и России, переселившихся в Америку: кугели, кнейдлах, фаршированную рыбу, штрудели и блюда для праздников с соблюдением кашрута.",
    "italian": "«Итальянская поваренная книга» Марии Джентиле (1919) была написана для американских хозяек в годы Первой мировой войны, чтобы научить их экономной и вкусной итальянской кухне с пастой, рисом, овощами и оливковым маслом.",
    "creole": "«Креольская кухня» (1885) — первая книга рецептов Нового Орлеана, составленная писателем Лафкадио Хирном. В ней соединились французская, испанская, африканская и индейская традиции Луизианы: гамбо, джамбалайя, пралине.",
    "mexican1": "«Калифорнийская мексикано-испанская поваренная книга» (1914) Берты Хаффнер-Гинджер — одна из первых американских книг о мексиканской кухне: тамалес, энчиладас, чили, испанский рис и блюда старой Калифорнии.",
    "mexican2": "«Сто одно мексиканское блюдо» (1906) Мэй Саутворт — сборник рецептов мексиканских и калифорнийских хозяек начала XX века с чили, кукурузой и фасолью.",
    "allied": "«Кухня союзников» (1916) издана в Лондоне в годы Первой мировой войны в пользу беженцев: в ней собраны блюда Британии, Франции, Италии, Бельгии и России.",
    "chinese1": "«Китайская поваренная книга» (1911) — одна из первых книг китайских рецептов на английском языке, изданная для американцев, открывавших для себя кантонскую кухню чайнатаунов.",
    "chinese2": "Сборник китайских рецептов начала XX века на английском языке: кантонские блюда, какими их готовили в первых китайских ресторанах Америки.",
    "artusi": "«Наука о кулинарии и искусство хорошо питаться» Пеллегрино Артузи (1891) — главная поваренная книга Италии. Банкир на пенсии из Романьи сам испытывал каждый рецепт, а книгу, отвергнутую издателями, выпустил за свой счёт. Она объединила кухни разных областей только что объединённой страны и переиздаётся до сих пор.",
    "decameron": "«Кулинарный декамерон» (1901) У. Г. Уотерса — книга-беседа о вкусе с сотней итальянских и французских рецептов, которые обсуждают за столом герои в духе Боккаччо.",
}

def find(table, text, default):
    for pat, v in table:
        if re.search(pat, text): return v
    return default

def slug(s):
    s = unicodedata.normalize('NFKD', s).encode('ascii', 'ignore').decode().lower()
    return re.sub(r'[^a-z0-9]+', '_', s).strip('_')[:50]

def fix(line):
    l = re.sub(r"^(?:the )?yolks? of (\d+) eggs?", r"\1 egg yolks", line, flags=re.I)
    l = re.sub(r"^(?:the )?whites? of (\d+) eggs?", r"\1 egg whites", l, flags=re.I)
    l = re.sub(r"^(?:the )?juice of (\d+(?:/\d+)?) lemons?", lambda m: f"{float(eval(m[1])) * 3:g} tbsp lemon juice", l, flags=re.I)
    return l

stats = {"total": 0, "few": 0, "low_map": 0, "kcal": 0, "ok": 0}
recipes = []
for r in data:
    stats["total"] += 1
    out_lines, custom, okc, qty = [], {}, 0, 0
    seen = set()
    for ln in r["ingr"]:
        ln = fix(ln)
        q, u, rest = parse_line(ln)
        key = match(rest)
        if key and key in ING:
            g = grams(q, u, ING[key])
            if g is None and (ING[key].get("st") or (q is None and u is None)): g = 0.0
            if g is not None and g < 6000:
                if key in seen and g == 0: continue
                seen.add(key)
                if g > 0: qty += 1
                note = rest.split(",", 1)[1].strip() if "," in rest else ""
                out_lines.append([key, round(g, 1), note]); okc += 1; continue
        if q is None and u is None: continue  # «salt, pepper» без количества и без продукта — пропускаем
        ck = "x%d" % len(custom)
        custom[ck] = {"n": ln, "k": 0, "p": 0, "f": 0, "c": 0}
        out_lines.append([ck, 0, ln])
    if qty < 3:
        stats["few"] += 1; continue
    if okc / max(1, len(out_lines)) < 0.75:
        stats["low_map"] += 1; continue
    text = " ".join(r["paras"])
    low = (r["title"] + " " + text[:300]).lower()
    course = find(COURSE, r["title"].lower(), "main")
    kcal = sum(ING[k]["k"] * g / 100 for k, g, _ in out_lines if k in ING)
    servings = r.get("servings") or max(1, min(12, round(kcal / TARGET[course])))
    if not (40 <= kcal / servings <= 1600):
        stats["kcal"] += 1; continue
    cuisine = r["cuisine"]
    if r["source"] in ("allied", "decameron", "beeton"):
        cuisine = find(CUISINE_HINT, low, cuisine if r["source"] != "allied" else "british")
    methods = []
    for pat, v in METHODS:
        if re.search(pat, text.lower()) and v not in methods: methods.append(v)
    methods = methods[:3] or ["nocook"]
    from books import group_steps
    steps = group_steps(r["paras"])
    if not steps: continue
    recipes.append({
        "id": "bk_%s_%s" % (r["source"], slug(r["title"])), "title": r["title"].strip(" ."), "cuisine": cuisine, "course": course,
        "methods": methods, "era": "old", "servings": servings, "time": r.get("time") or 60, "difficulty": 2,
        "about": "", "history": "", "facts": [], "ing": out_lines, "steps": steps, "custom": custom,
        "src": r["source"], "notes": r.get("notes", []), "lang": r.get("lang", "eng_Latn"),
    })
    stats["ok"] += 1
print(stats, file=sys.stderr)
from collections import Counter
print(Counter(x["src"] for x in recipes), Counter(x["course"] for x in recipes), file=sys.stderr)
if os.environ.get("NOTR"):
    json.dump(recipes, open(out_path, "w"), ensure_ascii=False); sys.exit()

# ---- перевод ----
import ctranslate2, transformers
from huggingface_hub import snapshot_download
TOK = {l: transformers.AutoTokenizer.from_pretrained("facebook/nllb-200-distilled-1.3B", src_lang=l) for l in ("eng_Latn", "ita_Latn")}
tr = ctranslate2.Translator(snapshot_download("OpenNMT/nllb-200-distilled-1.3B-ct2-int8"), device="cpu", intra_threads=os.cpu_count())
texts = []
LANG = "eng_Latn"
def add(s):
    texts.append(LANG + "|" + re.sub(r'\s+', ' ', s).strip()); return len(texts) - 1
def split(s): return [x for x in re.split(r'(?<=[.!?])\s+', s) if x]
jobs = []
for rec in recipes:
    LANG = rec.get("lang", "eng_Latn")
    t = rec["title"]
    if t.isupper(): t = t.title()
    jobs.append({"title": add(t), "steps": [[add(x) for x in split(s)] for s in rec["steps"]],
                 "notes": [[add(x) for x in split(s)] for s in rec["notes"] if not s.startswith("Оригинальное")],
                 "ing": [add(l[2]) if l[2] else None for l in rec["ing"]]})
cache = out_path + ".cache"
res = json.load(open(cache)) if os.path.exists(cache) else {}
uniq = sorted(set(texts) - set(res), key=lambda x: (x.split("|")[0], len(x)))
print("sentences", len(texts), "new", len(uniq), file=sys.stderr)
B = 64
for i in range(0, len(uniq), B):
    batch = uniq[i:i + B]
    toks = [TOK[s.split("|", 1)[0]].convert_ids_to_tokens(TOK[s.split("|", 1)[0]].encode(s.split("|", 1)[1][:600])) for s in batch]
    tok = TOK["eng_Latn"]
    out = tr.translate_batch(toks, max_batch_size=B, beam_size=1, max_decoding_length=256, target_prefix=[["rus_Cyrl"]] * len(batch))
    for s, o in zip(batch, out):
        res[s] = tok.decode(tok.convert_tokens_to_ids(o.hypotheses[0][1:]), skip_special_tokens=True)
    if i % (B * 10) == 0:
        json.dump(res, open(cache, "w"), ensure_ascii=False); print("translated", i, "/", len(uniq), file=sys.stderr)
json.dump(res, open(cache, "w"), ensure_ascii=False)
T = lambda idx: res[texts[idx]]
final, seen = [], set()
for rec, j in zip(recipes, jobs):
    title = T(j["title"]).strip(" .")
    rec["title"] = title[:1].upper() + title[1:]
    rec["steps"] = [" ".join(T(i) for i in s) for s in j["steps"]]
    facts = [" ".join(T(i) for i in s) for s in j["notes"]]
    facts += [n for n in rec["notes"] if n.startswith("Оригинальное")]
    rec["facts"] = facts
    for l, idx in zip(rec["ing"], j["ing"]):
        if idx is None: continue
        ru = T(idx).strip(" .")
        if l[0] in rec["custom"]:
            rec["custom"][l[0]]["n"] = ru[:1].upper() + ru[1:]; l[2] = ""
        else: l[2] = ru
    rec["about"] = "Старинный рецепт из книги «%s»." % next(b["book"] for b in data if b["source"] == rec["src"])
    rec["history"] = HIST[rec["src"]] + " Книга находится в общественном достоянии (Project Gutenberg). Рецепт переведён машинным способом и адаптирован: старинные меры переведены в граммы, КБЖУ рассчитаны по справочнику ГурманГида."
    del rec["src"], rec["notes"], rec["lang"]
    if not rec["custom"]: del rec["custom"]
    while rec["id"] in seen: rec["id"] += "_"
    seen.add(rec["id"])
    final.append(rec)
json.dump(final, open(out_path, "w"), ensure_ascii=False, separators=(",", ":"))
print("written", len(final), file=sys.stderr)
