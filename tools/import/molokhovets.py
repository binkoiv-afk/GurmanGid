# Е. Молоховец, «Подарок молодым хозяйкам» (1861, общественное достояние): текст pdf → записи рецептов.
# Запуск: pdftotext -layout molohovec-1861.pdf mol.txt; python3 -I molokhovets.py mol.txt raw.json
# Формат книги: «   41) Щи из кислой капусты» по центру, затем описание, затем «Выдать:» и список продуктов через точку.
# Старые меры переводятся в граммы: фунт 409.5 г, лот 12.8 г, золотник 4.27 г, бутылка 750 мл, штоф 1230 мл.
import json, re, sys

FR = {"½": .5, "¼": .25, "¾": .75, "⅓": 1 / 3, "⅔": 2 / 3, "⅛": .125}
Q = r"(\d+(?:[.,]\d+)?(?:\s*[½¼¾⅓⅔⅛])?|[½¼¾⅓⅔⅛])"
UNITS = [(r"(?:фунт\w*|фун\.?|ф\.)", 409.5, "г"), (r"лот\w*", 12.8, "г"), (r"золотник\w*", 4.27, "г"), (r"бутыл\w*", 750, "мл"), (r"штоф\w*", 1230, "мл"),
         (r"кружк\w*", 800, "мл"), (r"гарнц\w*", 3280, "мл")]


def qv(s):
    s = s.replace(",", ".").strip()
    tot = 0.0
    for ch, v in FR.items():
        if ch in s: tot += v; s = s.replace(ch, "")
    s = s.strip()
    return tot + (float(s) if s else 0)


def convert(item):
    t = item
    t = re.sub(r"\bполфунта\b", "½ фунта", t)
    t = re.sub(r"\bфунт\b(?! \d)", "1 фунт", t) if re.match(r"^\s*фунт", t) else t
    for p, k, u in UNITS:
        t = re.sub(Q + r"\s*(?:[–—-]\s*" + Q + r"\s*)?" + p,
                   lambda m: "%g %s" % (round(((qv(m.group(1)) + qv(m.group(2))) / 2 if m.group(2) else qv(m.group(1))) * k), u), t)
    t = re.sub(r"(\d)\s*(?=[½¼¾⅓⅔⅛])", r"\1 ", t)
    for ch, v in FR.items():
        t = re.sub(r"(\d+) " + ch, lambda m: "%g" % (int(m.group(1)) + v), t)
    t = re.sub(r"англ\.\s*перц\w*", "душистого перца", t)
    return t


def main(src, out):
    lines = open(src, encoding="utf-8").read().split("\n")
    # тело книги начинается после оглавления — с первого заголовка без отточия
    body_start = next(i for i, l in enumerate(lines) if re.match(r"^\s{10,}1\)\s+\S", l) and "...." not in l)
    recs, cur, cat = [], None, ""
    for l in lines[body_start:]:
        if re.match(r"^\s*-\s*\d+\s*-\s*$", l) or not l.strip():
            if cur is not None: cur["buf"].append("")
            continue
        m = re.match(r"^\s{10,}(\d+)\)\s+(.+?)\s*$", l)
        if m and len(m.group(2)) < 120 and not m.group(2).endswith((",", "-")):
            if cur: recs.append(cur)
            cur = {"no": int(m.group(1)), "title": m.group(2), "cat": cat, "buf": []}
            continue
        if re.match(r"^\s*[А-ЯЁ]\)\s+[А-ЯЁ ,]{6,}$", l.strip()) or (l.strip().isupper() and len(l.strip()) > 8 and not re.search(r"\d", l)):
            cat = re.sub(r"^[А-ЯЁ]\)\s*", "", l.strip()).capitalize(); continue
        if cur is not None: cur["buf"].append(l)
    if cur: recs.append(cur)

    res = []
    for r in recs:
        # абзацы: строка с отступом 3+ пробела начинает новый абзац; переносы «хо-\nлодной» склеиваются
        paras, p = [], ""
        for l in r["buf"]:
            if not l.strip():
                if p: paras.append(p); p = ""
                continue
            if re.match(r"^\s{3,}\S", l) and p:
                paras.append(p); p = ""
            s = l.strip()
            p = (p[:-1] + s) if p.endswith("-") and not p.endswith(" -") else (p + " " + s if p else s)
        if p: paras.append(p)
        idx = next((i for i, x in enumerate(paras) if x.startswith("Выдать")), None)
        if idx is None: continue
        ing_text = paras[idx].split(":", 1)[1] if ":" in paras[idx] else ""
        if not ing_text.strip() and idx + 1 < len(paras): ing_text = paras[idx + 1]; idx += 1
        items = [convert(x.strip(" ()")) for x in re.split(r"\.\s+(?=[\dА-ЯЁ½¼¾⅓⅔⅛(])|;\s*|,(?!\d)\s*", ing_text) if x.strip(" .()")]
        items = [x.rstrip(".") for x in items if 2 < len(x) < 100]
        steps = [x for x in paras[:idx] if len(x) > 15 and not x.startswith("Выдать")]
        notes = [x for x in paras[idx + 1:] if len(x) > 30][:3]
        if len(items) < 2 or not steps: continue
        title = re.sub(r"\s*\(.*?\)\s*$", "", r["title"]).strip()
        sv = re.search(r"на (\d+)\s*(человек|персон)", r["title"] + " " + " ".join(steps))
        res.append({"title": title, "ingr": items, "steps": steps[:12], "intro": "", "notes": notes, "cats": [r["cat"]] if r["cat"] else [],
                    "category": r["cat"], "servings": sv.group(1) if sv else "6", "time": "", "book": "mol", "no": r["no"]})
    json.dump(res, open(out, "w"), ensure_ascii=False)
    print(len(recs), "headers,", len(res), "recipes with Выдать")


if __name__ == "__main__":
    main(*sys.argv[1:3])
