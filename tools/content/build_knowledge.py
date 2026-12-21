# Собирает лайфхаки и статьи по истории кухонь из .md в assets/tips.json и assets/history.json
import json, glob, os, sys
here = os.path.dirname(os.path.abspath(__file__)); out = sys.argv[1]
tips = []; cats = []
for f in sorted(glob.glob(f"{here}/tips/*.md")):
    for line in open(f, encoding="utf-8"):
        line = line.strip()
        if line.startswith("## "):
            name, emoji = line[3:].split("|"); cats.append({"id": len(cats), "name": name, "emoji": emoji})
        elif line.startswith("- "):
            tips.append({"c": cats[-1]["id"], "t": line[2:]})
json.dump({"categories": cats, "tips": tips}, open(f"{out}/tips.json", "w", encoding="utf-8"), ensure_ascii=False)
arts = []
for f in sorted(glob.glob(f"{here}/history/*.md")):
    for line in open(f, encoding="utf-8"):
        line = line.strip()
        if not line: continue
        if line.startswith("# "):
            t, e, g = line[2:].split("|"); arts.append({"id": "h%d" % len(arts), "title": t, "emoji": e, "group": g, "text": [], "facts": []})
        elif line.startswith("> "): arts[-1]["facts"].append(line[2:])
        else: arts[-1]["text"].append(line)
json.dump(arts, open(f"{out}/history.json", "w", encoding="utf-8"), ensure_ascii=False)
print(len(tips), "tips,", len(cats), "categories,", len(arts), "articles")
