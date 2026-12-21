# Пересобирает рецепты из русских источников в assets/recipes с общей дедупликацией.
# Запуск: python3 -I build_ru_sources.py <папка с сырыми данными>
#   В папке: m01_raw.json + m01_book.json (Молоховец 1901, публичный), raw.json + books.json (fb2/epub),
#   ocr_raw.json + ocr_books.json (сканы), pov_raw.json + pov_book.json («Поварёнок»). Нет файла — источник пропускается.
import glob, json, os, re, subprocess, sys

here = os.path.dirname(os.path.abspath(__file__))
assets = os.path.join(here, "../../app/src/main/assets")
src = sys.argv[1]
JOBS = [("m01_raw.json", "m01_book.json", "76_molokhovets_1901.json"),  # общественное достояние — в репозиторий
        ("raw.json", "books.json", "90_private_books.json"),            # остальное — только в личную сборку (.gitignore)
        ("ocr_raw.json", "ocr_books.json", "92_private_scans.json"),
        ("pov_raw.json", "pov_book.json", "91_povarenok.json")]
key = lambda r: (re.sub(r"\W", "", r["title"].lower().replace("ё", "е")), tuple(sorted(k for k, *_ in r["ing"] if not k.startswith("x"))))
own = {os.path.basename(j[2]) for j in JOBS}
VOCAB = set(json.load(open(os.path.join(src, "vocab.json")))) if os.path.exists(os.path.join(src, "vocab.json")) else set()
seen = set()
for f in sorted(glob.glob(os.path.join(assets, "recipes/*.json"))):
    if os.path.basename(f) not in own:
        seen |= {key(r) for r in json.load(open(f))}
for raw, books, out in JOBS:
    rp, bp = os.path.join(src, raw), os.path.join(src, books)
    if not (os.path.exists(rp) and os.path.exists(bp)): print("нет", raw); continue
    tmp = os.path.join(src, "_out.json")
    subprocess.run([sys.executable, "-I", os.path.join(here, "ruwb_pipeline.py"), rp, os.path.join(assets, "ingredients.json"),
                    os.path.join(assets, "cuisines.json"), tmp, bp], check=True, stdout=subprocess.DEVNULL)
    res, ids = [], set()
    for r in json.load(open(tmp)):
        k = key(r)
        if k in seen or not r["steps"] or not all(s.strip() for s in r["steps"]): continue
        if any(g > 3000 and kk not in ("water", "milk", "kvass") for kk, g, _ in r["ing"]) and r["servings"] <= 8: continue
        if out.startswith("91"):
            a = re.sub(r"[^.!?]*(спасиб|автор|благодар|рекоменд)[^.!?]*[.!?]?", "", r["about"], flags=re.I).strip()
            r["about"] = a[:220].rsplit(" ", 1)[0] if len(a) > 220 else (a or "Рецепт пользователя «Поварёнка».")
            u = re.search(r"https?://\S+?(?=\.\s|$)", r["history"])
            r["history"] = "Рецепт пользователя сайта «Поварёнок.ру»" + (": " + u.group(0) if u else "") + ". Граммовки и КБЖУ пересчитаны по справочнику ГурманГида."
        if out.startswith("92"):  # распознанные сканы: строгий контроль качества
            t = re.sub(r"(\s+[^\s«»()]{1,2}|\s*[^\w«»()\s]+\S*)+$", "", r["title"]).strip(" *’'\"")
            if len(re.findall(r"[а-яё]", t.lower())) < 5 or re.search(r"\d|^(выпечка|начинайте|время|приготовлен|ингредиент|совет|состав|кстати)", t.lower()): continue
            words = re.findall(r"[а-яё]{3,}", (" ".join(r["steps"]) + " " + t).lower())
            if not words or sum(w in VOCAB for w in words) / len(words) < .92 or re.search(r"[„‚|@©®]", " ".join(r["steps"])): continue
            if any(g > 1500 and kk not in ("water", "milk", "kvass", "chicken_broth", "bone_broth") for kk, g, _ in r["ing"]): continue
            r["title"] = t
        seen.add(k)
        while r["id"] in ids: r["id"] += "_"
        ids.add(r["id"]); res.append(r)
    p = os.path.join(assets, "recipes", out)
    json.dump(res, open(p, "w"), ensure_ascii=False, separators=(",", ":"))
    for s in ("families.py", "us_regions.py"):
        subprocess.run([sys.executable, "-I", os.path.join(here, s), p], check=True, stdout=subprocess.DEVNULL)
    subprocess.run([sys.executable, "-I", os.path.join(here, "fix_servings.py"), os.path.join(assets, "ingredients.json"), p], check=True, stdout=subprocess.DEVNULL)
    print(out, len(res))
