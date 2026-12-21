# Пересчёт порций у импортированных рецептов с неправдоподобной калорийностью порции.
import json, math, sys
ING = json.load(open(sys.argv[1]))
for path in sys.argv[2:]:
    data = json.load(open(path)); n = 0
    for r in data:
        kcal = sum(ING[k]["k"] * g / 100 for k, g, *_ in r["ing"] if k in ING)
        lim = {"soup": 700, "salad": 700, "sauce": 400, "drink": 500, "side": 700, "dessert": 900, "appetizer": 700}.get(r["course"], 1300)
        if kcal / r["servings"] > lim:
            r["servings"] = min(24, math.ceil(kcal / (lim * 0.6))); n += 1
    json.dump(data, open(path, "w"), ensure_ascii=False, separators=(",", ":"))
    print(path, "исправлено", n)
