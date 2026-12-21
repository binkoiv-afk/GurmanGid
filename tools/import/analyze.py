import json, sys, collections
sys.path.insert(0, sys.argv[2])
from parse import parse_line
from en_map import match
d = json.load(open(sys.argv[1]))
miss = collections.Counter(); tot = 0; mapped = 0; good = 0
for r in d:
    lines = [l["text"] for l in r["recipe_data"]["text_lines"] if l["section"] and "ingredient" in l["section"].lower() and l["line_type"] in ("ul", "ol")]
    steps = [l for l in r["recipe_data"]["text_lines"] if l["section"] and ("procedure" in l["section"].lower() or "method" in l["section"].lower() or "direction" in l["section"].lower())]
    if not lines or not steps: continue
    ok = 0
    for ln in lines:
        q, u, rest = parse_line(ln); tot += 1
        if match(rest): mapped += 1; ok += 1
        else: miss[rest[:40]] += 1
    if ok / len(lines) >= 0.85: good += 1
print("lines", tot, "mapped", mapped, "recipes >=85%:", good)
for k, v in miss.most_common(80): print(v, k)
