# Русский Викиучебник (ru.wikibooks, «Рецепт:*», CC BY-SA) → записи рецептов. Запуск: python3 ruwb_extract.py ru.xml out.json
import html, json, re, sys
x = open(sys.argv[1], encoding="utf-8").read()
pages = re.findall(r"<title>Рецепт:([^<]*)</title>.*?<text[^>]*>(.*?)</text>", x, re.S)
def clean(s):
    s = html.unescape(s)
    s = re.sub(r"<ref[^>]*/>|<ref[^>]*>.*?</ref>", "", s, flags=re.S)
    s = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]*)\]\]", r"\1", s)
    s = re.sub(r"\[https?://\S+ ([^\]]*)\]", r"\1", s)
    s = re.sub(r"'''?|<[^>]+>", "", s)
    return s.strip()
out = []
for title, body in pages:
    if "#REDIRECT" in body.upper() or "#перенаправление" in body.lower(): continue
    b = html.unescape(body)
    info = dict(re.findall(r"\|\s*([А-Яа-яё ]+?)\s*=\s*([^|\n}]*)", b.split("}}")[0])) if "{{Рецепт" in b else {}
    sec = re.split(r"\n=+\s*([^=\n]+?)\s*=+\s*\n", "\n" + b)
    parts = {}
    for i in range(1, len(sec) - 1, 2): parts.setdefault(sec[i].strip().lower(), sec[i + 1])
    ing = next((v for k, v in parts.items() if re.search(r"ингредиент|состав|продукт|понадобится", k)), "")
    st = next((v for k, v in parts.items() if re.search(r"приготовлен|рецепт|способ|порядок", k)), "")
    intro = clean(sec[0].split("}}", 1)[-1]) if sec else ""
    notes = next((v for k, v in parts.items() if re.search(r"совет|вариац|интерес|истори|подача", k)), "")
    cats = re.findall(r"\[\[Категория:([^\]|]+)", b)
    il = [clean(re.sub(r"^[*#:;]+\s*", "", l)) for l in ing.split("\n") if re.match(r"^\s*[*#]", l)]
    sl = [clean(re.sub(r"^[*#:;]+\s*", "", l)) for l in st.split("\n") if l.strip() and not l.startswith(("{{", "[[Категория", "=="))]
    il = [l for l in il if l and len(l) < 150]
    sl = [l for l in sl if len(l) > 8]
    if len(il) < 2 or not sl: continue
    out.append({"title": title.strip(), "ingr": il, "steps": sl[:20], "intro": intro[:500] if len(intro) > 20 else "",
                "notes": [clean(n) for n in notes.split("\n") if len(clean(n)) > 20][:3], "cats": cats,
                "category": clean(info.get("Категория", "")), "servings": info.get("Порций", "").strip(), "time": info.get("Время", "").strip()})
json.dump(out, open(sys.argv[2], "w"), ensure_ascii=False)
print(len(pages), "pages,", len(out), "with ingredients and steps")
