# Пеллегрино Артузи «La scienza in cucina e l'arte di mangiar bene» (1891, общественное достояние) → формат books.py.
# Списки ингредиентов переводятся на английский (NLLB), чтобы использовать общий разборщик граммовок.
# Запуск: /tmp/mt/bin/python artusi.py pg59047.txt raw_artusi.json
import json, os, re, sys

src, out = sys.argv[1:3]
text = open(src, encoding="utf-8").read().replace("\r", "")
s, e = text.find("*** START"), text.find("*** END")
text = text[text.find("\n", s) + 1:e]

heads = list(re.finditer(r"\n\n(\d{1,3})\. ([A-ZÀ-Ü][^\n]{2,70})\n\n", text))
recs = []
for h, nxt in zip(heads, heads[1:] + [None]):
    body = text[h.end():nxt.start() if nxt else len(text)]
    num, title = int(h.group(1)), h.group(2).strip(" .")
    lines = body.split("\n")
    ingr, paras, cur = [], [], []
    for l in lines:
        if re.match(r"^  \S", l) and len(l) < 90:
            ingr.append(l.strip(" ."))
            continue
        if l.strip(): cur.append(l.strip())
        elif cur: paras.append(" ".join(cur)); cur = []
    if cur: paras.append(" ".join(cur))
    # «Uova, N. 4. Burro, grammi 40. Panna, un decilitro.» — список в строку
    if not ingr and paras and re.search(r"grammi \d+\.", paras[0]) and len(paras[0]) < 200:
        ingr = [x.strip() for x in re.split(r"(?<=\d)\.\s+", paras.pop(0)) if x.strip()]
    if not ingr or not paras or sum(map(len, paras)) > 4000: continue
    recs.append({"num": num, "title": title, "ingr_it": ingr, "paras": paras})
print("recipes with lists", len(recs), file=sys.stderr)

def prep(l):
    l = re.sub(r"^(.*?),\s*grammi\s+(\d+)\.?$", r"\2 grammi di \1", l)
    l = re.sub(r"^(.*?),\s*(decilitri|cucchiaiate|cucchiai|cucchiaini|bicchieri|litri|etti)\s*N\.\s*(\d+)\.?$", r"\3 \2 di \1", l)
    l = re.sub(r"^(.*?),\s*N\.\s*(\d+)\.?$", r"\2 \1", l)
    l = re.sub(r"^(.*?),\s*(un|una|mezzo|mezza|due|tre)\s+(decilitro|litro|cucchiaio|cucchiaiata|cucchiaino|bicchiere)\.?$", r"\2 \3 di \1", l)
    return l

import ctranslate2, transformers
from huggingface_hub import snapshot_download
tok = transformers.AutoTokenizer.from_pretrained("facebook/nllb-200-distilled-1.3B", src_lang="ita_Latn")
tr = ctranslate2.Translator(snapshot_download("OpenNMT/nllb-200-distilled-1.3B-ct2-int8"), device="cpu", intra_threads=os.cpu_count())
uniq = sorted({prep(l) for r in recs for l in r["ingr_it"]}, key=len)
res = {}
for i in range(0, len(uniq), 64):
    b = uniq[i:i + 64]
    o = tr.translate_batch([tok.convert_ids_to_tokens(tok.encode(x)) for x in b], beam_size=2, max_decoding_length=64,
                           target_prefix=[["eng_Latn"]] * len(b))
    for x, y in zip(b, o):
        res[x] = tok.decode(tok.convert_tokens_to_ids(y.hypotheses[0][1:]), skip_special_tokens=True)
print("translated", len(res), file=sys.stderr)
allrecs = []
for r in recs:
    ingr = [res[prep(l)] for l in r["ingr_it"]]
    m = re.search(r"per (\d+) persone", " ".join(r["paras"]))
    allrecs.append({"title": r["title"], "source": "artusi", "book": "La scienza in cucina e l'arte di mangiar bene",
                    "author": "Пеллегрино Артузи, 1891", "cuisine": "italian", "url": "https://www.gutenberg.org/ebooks/59047",
                    "ingr": ingr, "paras": r["paras"], "notes": [f"Оригинальное название: {r['title']}", f"Рецепт № {r['num']} в книге Артузи"],
                    "servings": int(m.group(1)) if m else None, "time": None, "lang": "ita_Latn"})
json.dump(allrecs, open(out, "w"), ensure_ascii=False)
print("written", len(allrecs), file=sys.stderr)
