# Связывает вариации одного блюда из разных источников по русскому названию (вкладка «Вариации»).
import json, re, sys
F = [(r"\bквас", "kvass"), (r"пельмен|вареник|манты|хинкал|равиол|клецк|дамплинг|кнейдл|вонтон|гёдз|гедз", "dumplings"), (r"борщ", "borsch"), (r"котлет|биточ|фрикадел|тефтел", "cutlets"),
     (r"долм|толма|голубц", "dolma"), (r"плов|пилав|пилаф", "plov"), (r"шашлык|кебаб|шиш|сувлаки|люля", "kebab"), (r"\bщи\b", "shchi"), (r"окрошк", "okroshka"),
     (r"блин|блинч|креп|панкейк|оладь|оладьи", "blini"), (r"сырник", "syrniki"), (r"оливье", "olivier"), (r"строганов", "stroganoff"), (r"омлет|фриттат|тортилья де пат|испанская тортиль", "omelet"),
     (r"хачапури", "khachapuri"), (r"чиабатт", "ciabatta"), (r"шницел|отбивн", "schnitzel"), (r"карбонар", "carbonara"), (r"паэль", "paella"), (r"гуляш|паприкаш", "goulash"),
     (r"фокачч", "focaccia"), (r"банановый хлеб|бананов\w* хлеб", "bananabread"), (r"шарлотк", "charlotte"), (r"гренк|крутон", "croutons"), (r"пицц", "pizza"), (r"хумус", "hummus"),
     (r"ризотто", "risotto"), (r"лазань", "lasagna"), (r"тирамису", "tiramisu"), (r"брауни", "brownie"), (r"чизкейк", "cheesecake"), (r"гаспачо", "gazpacho"), (r"рататуй", "ratatouille"),
     (r"шакшук", "shakshuka"), (r"солянк", "solyanka"), (r"уха\b", "ukha"), (r"гамбо", "gumbo"), (r"джамбала", "jambalaya"), (r"карри", "curry"), (r"чили кон", "chili"), (r"тамал", "tamales"),
     (r"энчилад", "enchiladas"), (r"тако\b|такос", "tacos"), (r"бургер|гамбургер", "burger"), (r"штрудел", "strudel"),
     (r"кугел", "kugel"), (r"халл", "challah"), (r"рагу", "stew"), (r"минестрон", "minestrone"), (r"ньокк|гноки|ньоки", "gnocchi"), (r"фалафел", "falafel"), (r"гуакамол", "guacamole"),
     (r"песто", "pesto"), (r"бешамел", "bechamel"), (r"майонез", "mayonnaise"), (r"лимонад", "lemonade"), (r"глинтвейн", "mulled"), (r"бисквит", "sponge"), (r"меренг|безе", "meringue"),
     (r"имбирн\w* пряник|пряник", "gingerbread"), (r"пончик|пышк", "donut"), (r"вафл", "waffles"), (r"булочк", "buns"), (r"суп из чечевиц|чечевичн\w* суп", "lentilsoup"),
     (r"луков\w* суп", "onionsoup"), (r"куриный суп|суп из курицы", "chickensoup"), (r"жарен\w* рис", "friedrice"), (r"рисов\w* пудинг", "ricepudding")]
for path in sys.argv[1:]:
    data = json.load(open(path)); n = 0
    for r in data:
        if r.get("family"): continue
        t = r["title"].lower().replace("ё", "е")
        for p, fam in F:
            if re.search(p, t): r["family"] = fam; n += 1; break
    json.dump(data, open(path, "w"), ensure_ascii=False, separators=(",", ":"))
    print(path, n)
