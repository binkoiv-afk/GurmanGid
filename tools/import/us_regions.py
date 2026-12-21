# Распределяет американские рецепты по регионам США по ключевым словам названия.
# Запуск: python3 -I us_regions.py recipes/*.json
import json, re, sys
R = [("us_texas", r"техас|техмекс|tex|чили кон карне|чили с мясом|фахитас|фахита|кесадиль|начос|брискет|буррито|энчилад|тако\b|такос"),
     ("us_newyork", r"нью-йорк|нью йорк|манхэттен|бруклин|вальдорф|бейгл|пастрами|бенедикт|чизкейк нью|буффало|баффало|ньюйорк"),
     ("us_newengland", r"бостон|новоанглий|новая англия|чаудер|чаудэр|клэм|лобстер-ролл|ролл с лобстером|кленов|черничн\w* пирог|массачусет|мэн\b|вермонт"),
     ("us_south", r"южн|юг\b|соул|кукурузн\w* хлеб|бисквит\w* с подлив|пеканов|жарен\w* курица по-|кентукк|теннесси|грин[ -]тома|колларды|хашпаппи|мак-?н-?чиз|макароны с сыром по|джорджи|каролин|бамия|бататов\w* пирог|ореховый пирог"),
     ("us_midwest", r"чикаг|канзас|миннесот|висконсин|хотдиш|мичиган|огайо|айов|сент-луис"),
     ("us_west", r"калифорн|сан-франциск|кобб|гавай|поке\b|сиэтл|лос-андж|орегон|аляск")]
TARGET = {"american", "world", "home", "mexican"}
n = 0
for p in sys.argv[1:]:
    data = json.load(open(p)); ch = 0
    for r in data:
        if r["cuisine"] not in TARGET: continue
        t = r["title"].lower().replace("ё", "е")
        for cid, rx in R:
            if re.search(rx, t) and (r["cuisine"] == "american" or cid != "us_texas" or r["cuisine"] != "mexican"):
                if r["cuisine"] in ("world", "home") and cid == "us_south" and not re.search(r"соул|кентукк|теннесси|пеканов|каролин|джорджи|южн\w* (сша|америк|штат)", t): break
                if r["cuisine"] in ("world", "home") and cid == "us_newyork" and re.search(r"^чизкейк$|чизкейк (с|из|без|на)", t): break
                if r["cuisine"] == "mexican": break
                r["cuisine"] = cid; ch += 1; break
    json.dump(data, open(p, "w"), ensure_ascii=False, separators=(",", ":"))
    n += ch; print(p, ch)
print("итого", n)
