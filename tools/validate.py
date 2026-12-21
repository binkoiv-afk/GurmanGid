# Проверка рецептов: ключи продуктов, кухни, типы, калорийность порции.
import json, sys, glob, os
root = sys.argv[1]
ing = json.load(open(f"{root}/ingredients.json"))
cui = {c["id"] for c in json.load(open(f"{root}/cuisines.json"))}
courses = {"soup","main","side","salad","appetizer","breakfast","baking","dessert","sauce","drink"}
methods = {"stove","pan","pot","kazan","oven","airfryer","microwave","multicooker","grill","steamer","nocook"}
ids = {}; bad = 0; n = 0
for f in sorted(glob.glob(f"{root}/recipes/*.json")):
    for r in json.load(open(f)):
        n += 1
        e = []
        if r["id"] in ids: e.append(f"дубль id (уже в {ids[r['id']]})")
        ids[r["id"]] = os.path.basename(f)
        if r["cuisine"] not in cui: e.append("кухня " + r["cuisine"])
        if r["course"] not in courses: e.append("тип " + r["course"])
        for m in r.get("methods", []):
            if m not in methods: e.append("способ " + m)
        kcal = 0
        for line in r["ing"]:
            k = line[0]
            if k not in ing and k not in r.get("custom", {}): e.append("продукт " + k)
            else:
                kcal += (r.get("custom", {}).get(k) or ing[k])["k"] * line[1] / 100
        ps = kcal / r.get("servings", 4)
        if not (20 < ps < 1500): e.append(f"ккал/порц {ps:.0f}")
        if not r.get("steps"): e.append("нет шагов")
        if e:
            bad += 1; print(f"{os.path.basename(f)} {r['id']}: " + "; ".join(e))
fam = {}
for f in sorted(glob.glob(f"{root}/recipes/*.json")):
    for r in json.load(open(f)):
        if r.get("family"): fam.setdefault(r["family"], []).append(r["id"])
single = [k for k, v in fam.items() if len(v) < 2]
print(f"рецептов: {n}, с ошибками: {bad}, семейств: {len(fam)}, семейств из одного: {single}")
