# Разбор старинных кулинарных книг Project Gutenberg (общественное достояние) в общий формат рецептов.
# Запуск: python3 books.py /tmp/books out.json
# Формат записи: title, source, url, cuisine, ingr [строки «кол-во ед. продукт»], steps, intro, notes, servings, time
import json, os, re, sys

SOURCES = [
    # id, файл, название книги, автор и год, кухня по умолчанию, стиль разметки
    ("beeton", "pg10136.txt", "The Book of Household Management", "Изабелла Битон, 1861", "british", "beeton"),
    ("jewish", "pg12350.txt", "The International Jewish Cook Book", "Флоренс Кройцбергер Гринбаум, 1919", "jewish", "prose"),
    ("italian", "pg24407.txt", "The Italian Cook Book", "Мария Джентиле, 1919", "italian", "prose"),
    ("creole", "pg75027.txt", "La cuisine creole", "Лафкадио Хирн, 1885", "creole", "prose"),
    ("mexican1", "pg39586.txt", "California Mexican-Spanish Cook Book", "Берта Хаффнер-Гинджер, 1914", "mexican", "prose"),
    ("mexican2", "pg68235.txt", "One hundred & one Mexican dishes", "Мэй Саутворт, 1906", "mexican", "prose"),
    ("allied", "pg44947.txt", "Allied Cookery: British, French, Italian, Belgian, Russian", "Грейс Кларк и Л. Харрингтон, 1916", "world", "prose"),
    ("chinese1", "pg74369.txt", "Chinese cook book", "Шиу Ван Нг, 1911", "chinese", "prose"),
    ("chinese2", "pg76573.txt", "Chinese recipes", "1910-е", "chinese", "prose"),
    ("decameron", "pg930.txt", "The Cook's Decameron: A Study in Taste", "У. Г. Уотерс, 1901", "italian", "prose"),
]

UNIT = (r"(?:heaping |level |large |small |scant |good |full |rounded |even )?"
        r"(?:breakfast-?cup(?:ful)?s?|tea-?cup(?:ful)?s?|wine-?glass(?:ful)?(?:es|s)?|dessert-?spoon(?:ful)?s?|salt-?spoon(?:ful)?s?|"
        r"table-?spoon(?:ful)?s?|tea-?spoon(?:ful)?s?|cup(?:ful)?s?|gills?|pints?|quarts?|pounds?|lbs?\.?|ounces?|oz\.?|"
        r"pinch(?:es)?|dash(?:es)?|cloves?|slices?|sprigs?|bunch(?:es)?|heads?|stalks?|sticks?|cans?|large|small|medium|whole)")
NUM = r"(?:\d+\s+\d+/\d+|\d+/\d+|\d+(?:\.\d+)?)"
MENTION = re.compile(r"(?<![\w/])(" + NUM + r")\s*(?:-\s*)?(" + UNIT + r")?\s*(?:of\s+(?:the\s+)?)?((?:[a-zA-Zéè'’\-]+\s*){1,4})", re.I)
NOT_FOOD = re.compile(r"^(minutes?|hours?|inch|inches|degrees?|times|days?|weeks?|persons?|people|or\b|to\b|more|cents?|shillings?|pence|d\.|s\.)", re.I)


FRC = {'½': .5, '⅓': 1/3, '⅔': 2/3, '¼': .25, '¾': .75, '⅛': .125, '⅜': .375, '⅝': .625, '⅞': .875}
def norm(s):
    s = s.replace("\u2019", "'").replace("_", "")
    s = re.sub(r"(\d+)?\s*([½⅓⅔¼¾⅛⅜⅝⅞])", lambda m: " %g " % round((int(m[1]) if m[1] else 0) + FRC[m[2]], 3), s)
    s = re.sub(r"\b(?:the )?whites? of (\d+) eggs?", r"\1 egg whites", s, flags=re.I)
    s = re.sub(r"\b(?:the )?yolks? of (\d+) eggs?", r"\1 egg yolks", s, flags=re.I)
    s = re.sub(r"(\d) of an? (pound|lb|cup|pint|quart|ounce|teaspoon|tablespoon)", r"\1 \2", s, flags=re.I)
    s = re.sub(r"(\d+)-(\d+)/(\d+)", r"\1 \2/\3", s)  # 1-1/2 → 1 1/2
    return s


def mentions(text, words_to_numbers):
    """Все упоминания «количество + единица + продукт» в прозе."""
    t = words_to_numbers(norm(text))
    out = []
    for m in MENTION.finditer(t):
        q, unit, rest = m.group(1), m.group(2) or "", m.group(3).strip()
        if NOT_FOOD.match(rest): continue
        rest = re.split(r"\b(and|or|with|in|into|to|for|until|then|which|when|cut|chopped|minced|beaten|boiled|well)\b", rest)[0].strip()
        if not rest: continue
        out.append(f"{q} {unit} {rest}".replace("  ", " ").strip())
    return out


def sentences(text):
    text = re.sub(r"\s+", " ", text).strip()
    return [s.strip() for s in re.split(r"(?<=[.!?])\s+(?=[A-Z])", text) if len(s.strip()) > 2]


def group_steps(paras):
    steps = []
    for p in paras:
        ss = sentences(p)
        cur = ""
        for s in ss:
            if cur and len(cur) + len(s) > 260:
                steps.append(cur); cur = s
            else:
                cur = (cur + " " + s).strip()
        if cur: steps.append(cur)
    return steps[:20]


def body_of(lines):
    """Абзацы текста (пустая строка — граница)."""
    paras, cur = [], []
    for l in lines:
        if l.strip(): cur.append(l.strip())
        elif cur: paras.append(" ".join(cur)); cur = []
    if cur: paras.append(" ".join(cur))
    return paras


def is_title(line, prev_blank, next_blank):
    s = line.strip()
    if not s or len(s) > 70 or not prev_blank or not next_blank: return False
    if s.endswith((".", ",", ";", ":")) and not s.isupper(): return False
    if re.fullmatch(r"[\d\s.]+|\[.*\]|\*.*|CHAPTER.*|[IVXLC]+\.?", s): return False
    letters = [c for c in s if c.isalpha()]
    if len(letters) < 3: return False
    upper = sum(c.isupper() for c in letters) / len(letters)
    words = s.split()
    titled = sum(w[0].isupper() for w in words if w[0].isalpha()) / max(1, len(words))
    return upper > 0.8 or (titled > 0.6 and len(words) <= 8)


def parse_prose(text, src):
    lines = text.splitlines()
    recs = []
    i, n = 0, len(lines)
    titles = [k for k in range(1, n - 1) if is_title(lines[k], not lines[k - 1].strip(), not lines[k + 1].strip())]
    for a, b in zip(titles, titles[1:] + [n]):
        title = lines[a].strip()
        block = lines[a + 1:b]
        paras = body_of(block)
        alt = ""
        if paras and re.fullmatch(r"\(.{3,60}\)", paras[0]):  # «(Arrosto d'agnello)»
            alt = paras.pop(0).strip("()")
        if not paras or sum(len(p) for p in paras) < 80 or sum(len(p) for p in paras) > 4000: continue
        recs.append({"title": title, "alt": alt, "paras": paras})
    return recs


def parse_beeton(text):
    recs = []
    for m in re.finditer(r"\n\n([A-Z][A-Z ,.'\-&()À-Ü]{3,70})\.?\n\n(\d+)\. INGREDIENTS\.--(.*?)(?=\n\n[A-Z][A-Z ,.'\-&()]{3,70}\.?\n\n\d+\. INGREDIENTS|\Z)", text, re.S):
        title, body = m.group(1).strip(" ."), m.group(3)
        ingr_txt, _, rest = body.partition("_Mode_.--")
        if not rest: continue
        mode, time_, suff, notes = [], "", "", []
        parts = re.split(r"\n\n", rest)
        mode_txt = parts[0]
        for p in parts[1:]:
            ps = p.strip()
            if ps.startswith("_Time_"): time_ = ps
            elif ps.startswith("_Sufficient_"): suff = ps
            elif ps.startswith("_"): continue
            elif p.startswith("    "): notes.append(re.sub(r"\s+", " ", ps))
            elif not time_ and not suff: mode_txt += "\n\n" + p
        ingr = [x.strip(" .\n") for x in re.split(r",(?![^()]*\))|;| and (?=\d|a |\w+ (?:lb|oz|pint|quart|table|tea|dessert|gill))", re.sub(r"\s+", " ", ingr_txt)) if x.strip(" .\n")]
        recs.append({"title": title.title(), "ingr_lines": ingr, "paras": body_of(mode_txt.splitlines()), "time": time_, "suff": suff, "notes": notes[:2]})
    return recs


def main(book_dir, out):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from parse import words_to_numbers
    allrecs = []
    for sid, fn, book, author, cuisine, style in SOURCES:
        path = os.path.join(book_dir, fn)
        if not os.path.exists(path): continue
        text = open(path, encoding="utf-8").read()
        s, e = text.find("*** START"), text.find("*** END")
        text = text[text.find("\n", s) + 1:e] if s >= 0 else text
        text = text.replace("\r", "")
        recs = parse_beeton(text) if style == "beeton" else parse_prose(text, sid)
        for r in recs:
            if style == "beeton":
                ingr = [words_to_numbers(norm(x)) for x in r["ingr_lines"]]
                servings = None
                ms = re.search(r"for (\d+)(?: or (\d+))? persons", words_to_numbers(r["suff"]))
                if ms: servings = int(ms.group(1))
                tm = re.search(r"(\d+(?:\s+\d+/\d+)?)\s*(hours?|minutes?)", words_to_numbers(r["time"]))
                time = None
                if tm:
                    v = eval(tm.group(1).replace(" ", "+")) if "/" in tm.group(1) else float(tm.group(1))
                    time = int(v * 60 if tm.group(2).startswith("hour") else v)
                notes = r["notes"]
            else:
                ingr = []
                for p in r["paras"]:
                    for x in mentions(p, words_to_numbers):
                        if x not in ingr: ingr.append(x)
                servings, time, notes = None, None, ([f"Оригинальное название: {r['alt']}"] if r.get("alt") else [])
                ms = re.search(r"(?:serves|for|sufficient for) (\d+) (?:persons|people)", words_to_numbers(" ".join(r["paras"])), re.I)
                if ms: servings = int(ms.group(1))
            allrecs.append({
                "title": r["title"], "source": sid, "book": book, "author": author, "cuisine": cuisine,
                "url": f"https://www.gutenberg.org/ebooks/{re.sub(r'[^0-9]', '', fn)}",
                "ingr": ingr, "paras": r["paras"], "notes": notes, "servings": servings, "time": time,
            })
        print(sid, len(recs), file=sys.stderr)
    json.dump(allrecs, open(out, "w"), ensure_ascii=False)
    print("total", len(allrecs), file=sys.stderr)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
