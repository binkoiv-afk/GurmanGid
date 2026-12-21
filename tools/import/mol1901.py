# Е. Молоховец, «Подарок молодым хозяйкам», издание 1901 г. (общественное достояние): распознанный скан → записи рецептов.
# Запуск: python3 -I mol1901.py <папка со страницами 0001.txt…> vocab.json out.json
# Текст в дореформенной орфографии, распознанный tesseract: ять превращается в «ф», «Ё», «Ъ», «8», дроби искажены.
# Каждое слово, которого нет в словаре современных рецептов, пробуем исправить заменами и берём первый вариант из словаря.
import glob, json, os, re, sys

SUBS = [("ѣ", "е"), ("ф", "е"), ("Ё", "е"), ("ё", "е"), ("8", "е"), ("Ъ", "е"), ("Ь", "е"), ("Б", "е"), ("і", "и"), ("i", "и"), ("!", "и"),
        ("ъ", "ь"), ("п", "и"), ("и", "п"), ("в", "н"), ("н", "п"), ("о", "е"), ("ц", "и"), ("ш", "м"), ("л", "д")]
ENDS = [("аго", "ого"), ("яго", "его"), ("ыя", "ые"), ("ія", "ие"), ("ия", "ие"), ("ую", "ую")]


def make_fixer(vocab):
    cache = {}

    def fix(w):
        lw = w.lower()
        if lw in cache: r = cache[lw]
        else:
            base = re.sub(r"ъ$", "", lw)
            r = None
            cands = [base] + [base[:-len(a)] + b for a, b in ENDS if base.endswith(a)]
            cands += [base[:-1] for _ in [0] if len(base) >= 3 and base[-1] in "ьвз8"]
            for c in cands:
                if c in vocab: r = c; break
            if r is None:
                for c in cands:
                    for i, ch in enumerate(c):
                        for a, b in SUBS:
                            if ch == a.lower() or ch == a:
                                t = c[:i] + b + c[i + 1:]
                                if t in vocab: r = t; break
                        if r: break
                    if r: break
            if r is None:  # две замены ятя
                for c in cands:
                    t = re.sub(r"[фЁё8ЪЬБ]", "е", c)
                    if t in vocab: r = t; break
            r = r or base
            cache[lw] = r
        return r[:1].upper() + r[1:] if w[:1].isupper() else r

    return lambda s: re.sub(r"[А-Яа-яЁёѣіi!ф8ЪЬБ]{2,}", lambda m: fix(m.group(0)) if re.search(r"[а-яё]", m.group(0).lower()) else m.group(0), s)


def frac(t):
    t = re.sub(r"(\d)\s*['’!И|l1]/[,2г]", r"\1½", t)
    t = re.sub(r"(?<![\d/])['’!И|l]/[зЗ3]", "⅓", t)
    t = re.sub(r"(?<![\d/])['’!И|l]/[,2г]", "½", t)
    t = re.sub(r"(?<![\d/])['’!И|l]/[4ч]", "¼", t)
    t = re.sub(r"(?<![\d/])['’!И|l]/[8в]", "⅛", t)
    t = re.sub(r"\bПолосьмушки\b|\bполосьмушки\b", "⅛ фунта", t)
    t = re.sub(r"\b(\d+)\s*[ФФф]\.", r"\1 фунта", t)
    t = re.sub(r"\bф\.\s", "фунта ", t)
    return t


def main(folder, vocab_path, out):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from molokhovets import convert
    vocab = set(json.load(open(vocab_path)))
    fix = make_fixer(vocab)
    text = []
    for f in sorted(glob.glob(os.path.join(folder, "*.txt"))):
        lines = open(f, encoding="utf-8", errors="replace").read().split("\n")
        if lines and re.match(r"^\s*\d+\s+\S|^\s*\S+\.\s+\d+\s*$", lines[0]): lines = lines[1:]  # колонтитул
        text += lines + [""]
    raw = "\n".join(text)
    raw = re.sub(r"-\n(?=[а-яёѣ])", "", raw)  # переносы
    parts = re.split(r"(?m)^\s*(\d{1,4})\)\s+", raw)
    res = []
    for i in range(1, len(parts) - 1, 2):
        body = parts[i + 1]
        m = re.match(r"(.{3,90}?)(?:\.|—|:)\s+(.*)", body, re.S)
        if not m: continue
        title, rest = m.group(1).replace("\n", " "), m.group(2)
        if "Выдать" not in rest: continue
        steps_txt, ing_txt = rest.split("Выдать", 1)
        ing_txt = re.split(r"\n\s*\n|\n\s*[а-и]\)\s", ing_txt.lstrip(": "), maxsplit=1)[0]
        steps = [re.sub(r"\s+", " ", p).strip() for p in re.split(r"\n\s*\n", steps_txt) if len(p.strip()) > 20]
        items = [x.strip(" .,—-") for x in re.split(r"(?<!стак)(?<!фун)(?<!шт)(?<!лож)(?<!ст)(?<!ч)(?<!зол)(?<!ф)\.\s+(?=[\dА-ЯЁ½¼¾⅓⅔⅛(])|\||;|\n", frac(re.sub(r"-\s*\n\s*", "", ing_txt))) if len(x.strip(" .,—-")) > 2]
        items = [convert(fix(x)) for x in items if not re.fullmatch(r"[\W\d_]+", x)]
        steps = [fix(frac(s)) for s in steps][:10]
        title = fix(title).strip(" .")
        words = re.findall(r"[а-яё]{3,}", " ".join(steps).lower() + " " + title.lower())
        good = sum(w in vocab for w in words) / max(1, len(words))
        if len(items) >= 2 and steps and 2 < len(title) < 90 and good >= .93:
            res.append({"title": title[:1].upper() + title[1:], "ingr": items, "steps": steps, "intro": "", "notes": [], "cats": [], "category": "",
                        "servings": "6", "time": "", "book": "m01", "no": int(parts[i])})
    json.dump(res, open(out, "w"), ensure_ascii=False)
    print(len(parts) // 2, "headers,", len(res), "recipes")


if __name__ == "__main__":
    main(*sys.argv[1:4])
