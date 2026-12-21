# Русские кулинарные книги fb2/epub → записи рецептов (формат ruwb_extract).
# Запуск: python3 -I fb2_extract.py books.json out.json
#   books.json: [{"path": ".../x.fb2", "code": "k01", "title": "...", "author": "...", "year": "...",
#                 "cuisine": "russian"|null, "methods": ["airfryer"]|null, "era": "classic"}]
# Книга превращается в поток блоков (заголовок раздела, подзаголовок, абзац), затем поток режется на рецепты:
# название → строки ингредиентов (списком или одним абзацем через запятую) → абзацы приготовления.
import json, os, re, sys, zipfile
import xml.etree.ElementTree as ET
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ru_map import match

ING = None
VERB = re.compile(r"[а-яё]{2,}(?:ть|ться|тся|ите|ем|ют|ут|ает|яет|ует|ят|ит|ешь)\b|\bдо готовн|\bзатем\b|\bпосле\b")
DIG = re.compile(r"\d|[½¼¾⅓⅔]")
MARK_ING = re.compile(r"^(ингредиент|из чего|понадоби|потребует|состав\b|продукты|что нужно|нам нужно|вам нужно|возьмите|нужно:)", re.I)
MARK_STEP = re.compile(r"^(приготовлен|как готов|способ|готовим|пошаговый|технолог|рецепт\b|процесс)", re.I)
MARK_FACT = re.compile(r"^(это факт|знаете|интересн|совет|истори|кстати|на заметку|полезно|секрет|важно|подача|вариант)", re.I)
SKIP_TITLE = re.compile(r"^(содержание|оглавление|введение|предисловие|от автора|вступлен|заключен|приложен|примечан|список|глава\s*\d*$|часть\s*\d*$|меню|таблиц)", re.I)


def norm(s):
    s = s.replace("\xa0", " ").replace("\u2009", " ").replace("\u202f", " ")
    return re.sub(r"\s+", " ", s).strip()


# ---------- fb2 / epub → поток блоков ----------
def load_fb2(path):
    b = open(path, "rb").read()
    m = re.search(rb'encoding="([^"]+)"', b[:300])
    enc = m.group(1).decode() if m else "utf-8"
    b = re.sub(rb"<binary[^>]*>.*?</binary>", b"", b, flags=re.S)
    t = b.decode(enc, "replace")
    t = re.sub(r"<\?xml[^>]*\?>", "", t)
    t = re.sub(r'\sxmlns(:\w+)?="[^"]*"', "", t)
    t = re.sub(r"(</?)\w+:", r"\1", t)
    t = re.sub(r"\s\w+:(\w+)=", r" \1=", t)
    t = re.sub(r"<sup>(\d+)</sup>\s*/\s*<sub>(\d+)</sub>", r" \1/\2", t)
    t = re.sub(r"<(sup|sub)>(.*?)</\1>", r"\2", t)
    root = ET.fromstring(t)
    out = []
    bodies = [x for x in root.findall("body") if x.get("name") not in ("notes", "comments")]

    def txt(e):
        return norm("".join(e.itertext()))

    def walk(e, depth, cite=False):
        for c in e:
            tag = c.tag
            if tag == "section":
                out.append(("sec", "", depth + 1)); walk(c, depth + 1, cite); out.append(("end", "", depth + 1))
            elif tag == "title":
                out.append(("h", txt(c), depth))
            elif tag == "subtitle":
                out.append(("s", txt(c), depth))
            elif tag == "p":
                s = txt(c)
                if s: out.append(("p", s, depth, cite or bool(c.find(".//emphasis") is not None and len(txt(c.find(".//emphasis"))) > len(s) * .8)))
            elif tag in ("cite", "epigraph", "poem", "stanza"):
                if tag == "epigraph": continue
                walk(c, depth, True)
            elif tag in ("table",):
                for row in c.iter("tr"):
                    s = norm(" ".join(txt(x) for x in row))
                    if s: out.append(("p", s, depth, True))
            elif tag in ("empty-line", "image"):
                continue
            else:
                walk(c, depth, cite)

    for bd in bodies: walk(bd, 0)
    return out


def load_epub(path):
    z = zipfile.ZipFile(path)
    names = z.namelist()
    opf = next((n for n in names if n.endswith(".opf")), None)
    order = []
    if opf:
        o = z.read(opf).decode("utf-8", "replace")
        man = dict(re.findall(r'<item[^>]*id="([^"]+)"[^>]*href="([^"]+)"', o))
        man.update({k: v for v, k in re.findall(r'<item[^>]*href="([^"]+)"[^>]*id="([^"]+)"', o)})
        base = os.path.dirname(opf)
        for idref in re.findall(r'<itemref[^>]*idref="([^"]+)"', o):
            if idref in man: order.append(os.path.normpath(os.path.join(base, man[idref])).replace("\\", "/"))
    order = [n for n in order if n in names] or sorted(n for n in names if n.endswith((".html", ".xhtml", ".htm")))
    out = []
    import html as H
    for n in order:
        h = z.read(n).decode("utf-8", "replace")
        h = re.sub(r"<sup>(\d+)</sup>\s*/\s*<sub>(\d+)</sub>", r" \1/\2", h)
        for m in re.finditer(r"<(h[1-6]|p|li|div)\b[^>]*>(.*?)</\1>", h, re.S | re.I):
            tag, inner = m.group(1).lower(), m.group(2)
            if tag == "div" and re.search(r"<(p|div|h\d)\b", inner, re.I): continue
            s = norm(H.unescape(re.sub(r"<[^>]+>", " ", inner)))
            if not s: continue
            if tag.startswith("h"): out.append(("sec", "", int(tag[1])));  out.append(("h", s, int(tag[1])))
            else: out.append(("p", s, 9, tag == "li"))
    return out


def ocr_fix(t):
    """Частые ошибки распознавания цифр в списках продуктов."""
    t = re.sub(r"(?<![\wа-яё])[\[\]|Г](?=\s*(?:/\d|ст\.|ч\.|стакан|чашк|шт|кг|г\b|л\b|луковиц|морков|яйц|зубч))", "1", t)
    t = re.sub(r"(?<![\wа-яё])[\[\]|Г]/(\d)", r"1/\1", t)
    t = re.sub(r"(?<![\wа-яё])З(?=\s*(?:ст|ч|шт|г\b|кг|стак|зубч))", "3", t)
    t = re.sub(r"(\d+) 2 (?=[а-яё]{3})", r"\1 г ", t)
    t = re.sub(r"(?<![\wа-яё])[\[\]|](?=\s+[а-яё])", "1", t)
    t = re.sub(r"(?<![\wа-яё])Г(?=[-—–]\d)", "1", t)
    t = re.sub(r"(?<![\wа-яё])Г([ОO0]{1,2})(?=\s*(?:г|мл)\b)", lambda m: "1" + "0" * len(m.group(1)), t)
    t = re.sub(r"(\d)\s*ст\.л\.", r"\1 ст. л.", t)
    return t


def load_ocr(folder):
    """Страницы, распознанные tesseract (0001.txt…), → поток абзацев. Колонтитулы и узкие врезки на полях отбрасываются."""
    import glob, collections
    pages = [open(f, encoding="utf-8", errors="replace").read() for f in sorted(glob.glob(os.path.join(folder, "*.txt")))]
    lines_all = collections.Counter(l.strip() for pg in pages for l in pg.split("\n") if l.strip())
    running = {l for l, c in lines_all.items() if c > max(5, len(pages) // 10) and len(l) < 60}
    out = []
    for pg in pages:
        paras, cur = [], []
        for l in pg.split("\n"):
            l = l.rstrip()
            if not l.strip() or l.strip() in running or re.fullmatch(r"\s*[\d\W]{1,6}\s*", l):
                if cur: paras.append(cur); cur = []
                continue
            cur.append(l.strip())
        if cur: paras.append(cur)
        for p in paras:
            if len(p) >= 3 and sum(len(x) for x in p) / len(p) < 24: continue  # врезка на полях
            txt = ""
            for x in p:
                if txt.endswith("-") and not txt.endswith(" -") and x[:1].islower(): txt = txt[:-1] + x
                else: txt = (txt + " " + x) if txt else x
            txt = ocr_fix(norm(txt))
            if len(p) == 1 and len(txt) < 70 and not re.search(r"[.,:;]$", txt) and txt[:1].isupper():
                out.append(("p", txt[:1] + txt[1:].lower() if txt.isupper() else txt, 9, False))
            else:
                out.append(("p", txt, 9, False))
    return out


BUL = re.compile(r"\s*[®•*·●©»›]+\s*")


def load_magazine(folder):
    """Журнальные книги «… кухня»: одна страница — один рецепт: ЗАГОЛОВОК, «Состав:» со списком, «Приготовление»."""
    import glob
    res = []
    for f in sorted(glob.glob(os.path.join(folder, "*.txt"))):
        lines = [norm(l) for l in open(f, encoding="utf-8", errors="replace").read().split("\n")]
        lines = [l for l in lines if l]
        title = next((l for l in lines[:6] if len(l) > 4 and sum(c.isupper() for c in l) >= .6 * sum(c.isalpha() for c in l) and sum(c.isalpha() for c in l) > 4), None)
        if not title or not any("Состав" in l for l in lines): continue
        ingr, steps, mode = [], [], None
        for l in lines:
            if l == title: continue
            if re.match(r"^(Приготовление|КСТАТИ|Кстати)", l): mode = "step" if l.startswith("Приг") else "fact"; continue
            if "Состав" in l:
                before = l.split("Состав")[0].strip()
                if before and mode == "step": steps.append(before)
                mode = "ing"; continue
            parts = BUL.split(l)
            if len(parts) > 1:
                if parts[0].strip() and mode == "step": steps.append(parts[0].strip())
                ingr += [ocr_fix(x.strip(" ;:")) for x in parts[1:] if len(x.strip()) > 2]; continue
            if mode == "ing" and is_ing_line(ocr_fix(l)) and len(l) < 50: ingr.append(ocr_fix(l)); continue
            if mode in ("step", "ing") and re.search(r"[а-яё]{3}", l) and not re.fullmatch(r"[\d\W]+", l): steps.append(re.sub(r"^[\d/|›\\-]{1,2}\s+", "", l))
        txt = ""
        for x in steps:
            if txt.endswith("-") and x[:1].islower(): txt = txt[:-1] + x
            else: txt = (txt + " " + x) if txt else x
        sents = [x.strip() for x in re.split(r"(?<=[.!])\s+(?=[А-ЯЁ])", txt) if len(x.strip()) > 10]
        sents = [re.sub(r"\s{2,}", " ", re.sub(r"(?<!\w)[‚“”\"{}|/\\)(]+(?!\w)|[“”]", " ", x)).strip() for x in sents]
        ingr = [x for x in ingr if not re.search(r"[A-Za-z{}\[\]!]|^[а-яё]{1,3}\s|^[a-zа-яё]+$", x) or re.search(r"\d", x)]
        if len(ingr) >= 2 and sents:
            t = re.sub(r"^[^А-ЯЁа-яё«]+", "", title).capitalize()
            res.append({"title": re.sub(r"[^\w»«\s()-]+$", "", t).strip(), "ingr": ingr, "steps": sents[:15], "intro": "", "notes": [], "cats": [], "category": "", "servings": "", "time": ""})
    return res


# ---------- классификация строк ----------
def is_ing_line(s):
    t = re.sub(r"^[•·*–—\-\s]+", "", s)
    if len(t) > 95 or len(t) < 3: return False
    if t.endswith((".", "!", "?")) and VERB.search(t.lower()): return False
    if VERB.search(t.lower()) and not re.search(r"по вкусу|для |\d", t.lower()): return False
    if not match(t, ING): return False
    return bool(DIG.search(t) or re.search(r"по вкусу|для |немного|щепот|по желани|пучок|веточ", t.lower()) or len(t) < 40)


def split_list(s):
    """Абзац «500 г муки, 2 яйца, соль» → список строк, или None."""
    t = re.sub(r"^(для [^:]{1,40}|[а-яё ]{0,25}(ингредиент|продукт|понадоб|потребу|состав)[^:]{0,30}):\s*", "", s, flags=re.I)
    t = t.rstrip(".")
    if len(t) > 700: return None
    parts = [norm(x) for x in re.split(r",(?!\d)|;|\s—\s(?=\d)", t) if norm(x)]
    if len(parts) < 3: return None
    ok = [p for p in parts if match(p, ING) and len(p) < 80]
    dig = sum(1 for p in parts if DIG.search(p))
    verbs = sum(1 for p in parts if VERB.search(p.lower()) and not DIG.search(p))
    if len(ok) / len(parts) >= .6 and dig >= 2 and verbs <= 1:
        return parts
    return None


def headingish(s):
    if len(s) > 70 or len(s) < 3: return False
    if s.endswith((".", ":", ",", ";", "!")) and not s.endswith("…"): return False
    if DIG.search(s[:1]) and not re.match(r"^\d+[.)]\s+[А-ЯЁA-Z]", s): return False
    if not re.match(r"^(\d+[.)]\s*)?[«\"]?[А-ЯЁA-Z]", s): return False
    if MARK_ING.search(s) or MARK_STEP.search(s) or MARK_FACT.search(s): return False
    if re.search(r"\d+\s*(г|кг|мл|л|шт|ст|ч\.)\b", s): return False
    return True


def toc_like(s):
    return bool(re.search(r"(\.\s*){4,}|\s\d{1,3}$", s))


def clean_title(s):
    s = re.sub(r"^\d+[.)]\s*", "", s).strip(" «»\"*")
    s = re.sub(r"\s*\((на )?\d+ порц\w*\)", "", s)
    return s[:1].upper() + s[1:] if s else s


# ---------- нарезка потока на рецепты ----------
def recipes_from(stream):
    path = {}
    res = []
    cur = None

    def close():
        nonlocal cur
        if cur and len(cur["ingr"]) >= 2 and cur["steps"] and not toc_like(cur["title"]) and not any(toc_like(x) for x in cur["steps"][:2]):
            res.append(cur)
        cur = None

    def start(title, depth):
        nonlocal cur
        close()
        cats = [path[d] for d in sorted(path) if d < depth and path[d]]
        cur = {"title": clean_title(title), "ingr": [], "steps": [], "intro": [], "notes": [], "cats": cats[-3:], "mode": None, "servings": "", "time": ""}

    n = len(stream)
    for i, b in enumerate(stream):
        kind, s = b[0], b[1]
        if kind == "sec":
            close(); continue
        if kind == "end":
            for d in [d for d in path if d >= b[2]]: path.pop(d)
            close(); continue
        nxt = next((x for x in stream[i + 1:i + 4] if x[0] in ("p", "s", "h")), None)
        if kind == "h":
            for d in [d for d in path if d >= b[2]]: path.pop(d)
            if SKIP_TITLE.search(s): path[b[2]] = ""; close(); continue
            path[b[2]] = s[:80]
            # заголовок «Ингредиенты» внутри раздела-рецепта
            if cur and (MARK_ING.search(s) or MARK_STEP.search(s)):
                cur["mode"] = "ing" if MARK_ING.search(s) else "step"; continue
            start(s, b[2]); continue
        low = s.lower()
        sv = re.search(r"на (\d+)\s*(порц|персон|человек)|(\d+)\s*порц", low)
        if cur and sv and len(s) < 120: cur["servings"] = sv.group(1) or sv.group(3)
        tm = re.search(r"время[^:]{0,20}:\s*([^.]{1,30})", low)
        if cur and tm: cur["time"] = tm.group(1)
        if kind == "s":
            if MARK_ING.search(s):
                if cur: cur["mode"] = "ing"
                continue
            if MARK_STEP.search(s):
                if cur: cur["mode"] = "step"
                continue
            if MARK_FACT.search(s):
                if cur: cur["mode"] = "fact"
                continue
            if headingish(s) or re.match(r"^\d+[.)]\s", s):
                start(s, (b[2] if len(b) > 2 else 0) + 1); continue
            continue
        # абзац
        if headingish(s) and nxt and nxt[0] in ("p", "s") and (split_list(nxt[1]) or is_ing_line(nxt[1]) or MARK_ING.search(nxt[1])) and not is_ing_line(s):
            start(s, 99); continue
        if not cur: continue
        if MARK_ING.search(s) and len(s) < 60:
            cur["mode"] = "ing"
            rest = s.split(":", 1)[1] if ":" in s else ""
            if rest.strip():
                lst = split_list(rest)
                cur["ingr"] += lst or ([norm(rest)] if is_ing_line(rest) else [])
            continue
        if MARK_STEP.search(s) and len(s) < 40: cur["mode"] = "step"; continue
        if MARK_FACT.search(s) and len(s) < 40: cur["mode"] = "fact"; continue
        lst = split_list(s)
        if lst:
            cur["ingr"] += lst; continue
        if is_ing_line(s) and (cur["mode"] in ("ing", None) or len(b) > 3 and b[3]):
            cur["ingr"].append(re.sub(r"^[•·*–—\-\s]+", "", s)); continue
        if re.fullmatch(r"(для [^:]{1,40}|[^:]{1,25}):", s.lower()) : continue
        if cur["mode"] == "fact":
            cur["notes"].append(s); continue
        if not cur["ingr"] and not cur["steps"] and cur["mode"] != "step" and not VERB.search(low[:60]):
            cur["intro"].append(s); continue
        cur["steps"].append(re.sub(r"^\d+[.)]\s*", "", s))
    close()
    for r in res:
        r["intro"] = " ".join(r["intro"])[:500]
        r["notes"] = [x for x in r["notes"] if len(x) > 20][:3]
        r["steps"] = r["steps"][:20]
        r["category"] = " ".join(r["cats"])
        r.pop("mode")
    return res


if __name__ == "__main__":
    books, outp = sys.argv[1:3]
    ING = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../app/src/main/assets/ingredients.json")))
    ING = {x["id"]: x for x in ING} if isinstance(ING, list) else ING
    allr = []
    for bk in json.load(open(books)):
        try:
            st = load_epub(bk["path"]) if bk["path"].endswith(".epub") else load_ocr(bk["path"]) if os.path.isdir(bk["path"]) else load_fb2(bk["path"])
        except Exception as e:
            print("ERR", bk["code"], e); continue
        rs = load_magazine(bk["path"]) if bk.get("magazine") else recipes_from(st)
        for r in rs: r["book"] = bk["code"]
        print(bk["code"], bk["title"][:40], "blocks", len(st), "recipes", len(rs))
        allr += rs
    json.dump(allr, open(outp, "w"), ensure_ascii=False)
    print("total", len(allr))
