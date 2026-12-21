# Русские строки ингредиентов: продукт → ключ справочника, количество и мера → граммы (русские ложки и стаканы).
import re

M = [
 (r"желт", "egg_yolk"), (r"белк|белок", "egg_white"), (r"перепел", "quail_egg"), (r"яйц|яиц|яйко", "egg"),
 (r"сладк\w* картоф|батат", "sweet_potato"), (r"картоф|картош", "potato"),
 (r"зел[её]н\w* лук|лук[- ]перо|лук зел", "green_onion"), (r"лук[- ]порей|порей", "leek"), (r"шалот", "shallot"), (r"красн\w* лук", "red_onion"), (r"\bлук|луковиц", "onion"),
 (r"чесн", "garlic"), (r"морков", "carrot"), (r"св[её]кл|бурак", "beet"), (r"квашен\w* капуст", "sauerkraut"), (r"красн\w* капуст|краснокочан", "red_cabbage"),
 (r"пекинск", "chinese_cabbage"), (r"цветн\w* капуст", "cauliflower"), (r"брокколи", "broccoli"), (r"брюссельск", "cabbage"), (r"капуст", "cabbage"),
 (r"томатн\w* паст|томат-паст|томат\b", "tomato_paste"), (r"кетчуп", "ketchup"), (r"томатн\w* соус|томаты в собств|консервирован\w* томат|консервирован\w* помид", "canned_tomato"),
 (r"черри", "cherry_tomato"), (r"помидор|томат", "tomato"), (r"корнишон|солён\w* огур|солен\w* огур|маринован\w* огур", "pickles"), (r"огур", "cucumber"),
 (r"болгарск|сладк\w* перц|сладк\w* перец|перец сладк|перц\w* сладк|паприк\w* свеж", "bell_pepper"), (r"халапен", "jalapeno"), (r"кайенск|красн\w* молот\w* перец|перец чили молот|хлопья чили", "chili_dry"),
 (r"чили|острый перец|перец остр|горьк\w* перец|стручков", "chili"), (r"душист\w* перец|перец душист", "allspice"), (r"копчен\w* паприк", "smoked_paprika"), (r"паприк", "paprika"),
 (r"перец|перца", "black_pepper"),
 (r"кабач|цукин", "zucchini"), (r"баклаж", "eggplant"), (r"тыкв", "pumpkin"), (r"шпинат", "spinach"), (r"щавел", "sorrel"), (r"руккол", "arugula"), (r"салат\w* лист|лист\w* салат|салат айсберг|латук", "lettuce"),
 (r"сельдере\w* корен|корен\w* сельдере", "celery_root"), (r"сельдере", "celery"), (r"редис", "radish"), (r"репа|репы|реп\b", "turnip"), (r"дайкон|редьк", "daikon"),
 (r"шампиньон", "mushroom"), (r"сушен\w* гриб|сушён\w* гриб", "dried_mushroom"), (r"белы\w* гриб|лесн\w* гриб|опят|лисич|подберез|маслят", "forest_mushroom"), (r"гриб", "mushroom"),
 (r"кукуруз\w* мук", "corn_flour"), (r"кукуруз", "corn"), (r"зелен\w* горош|зелён\w* горош|горош\w* зел|горошек|горошк", "green_peas"), (r"стручков\w* фасол", "green_beans"),
 (r"авокадо", "avocado"), (r"оливков\w* масл", "olive_oil"), (r"оливк|маслин", "olives"), (r"каперс", "capers"),
 (r"укроп", "dill"), (r"петрушк", "parsley"), (r"кинз|кориандр\w* зел", "cilantro"), (r"базилик", "basil"), (r"мят", "mint"), (r"имбир", "ginger"), (r"хрен", "horseradish"),
 (r"яблочн\w* сок", "apple_juice"), (r"яблок|яблоч", "apple"), (r"груш", "pear"), (r"лимонн\w* сок|сок лимон|сока лимон", "lemon_juice"), (r"лимон|цедр", "lemon"), (r"лайм", "lime"),
 (r"апельсинов\w* сок", "orange_juice"), (r"апельсин", "orange"), (r"банан", "banana"), (r"клубник|земляник", "strawberry"), (r"малин", "raspberry"), (r"черник|голубик", "blueberry"),
 (r"чернослив", "prunes"), (r"вишн|черешн", "cherry"), (r"клюкв", "cranberry"), (r"брусник", "lingonberry"), (r"смородин", "currant"), (r"слив[аыу]|слив\b", "plum"), (r"абрикос", "apricot"), (r"курага", "dried_apricots"), (r"персик", "peach"),
 (r"манго", "mango"), (r"ананас", "pineapple"), (r"гранат", "pomegranate"), (r"виноград", "grapes"), (r"изюм", "raisins"), (r"чернослив", "prunes"), (r"финик", "dates"),
 (r"кокосов\w* молок|кокосов\w* сливк", "coconut_milk"), (r"кокос", "coconut_flakes"),
 (r"говяж\w* фарш|фарш\w* говяж", "minced_beef"), (r"куриный фарш|фарш курин", "minced_chicken"), (r"фарш", "minced_meat"),
 (r"куриный бульон|куриного бульон", "chicken_broth"), (r"бульон", "bone_broth"),
 (r"куриц\w* грудк|грудк|филе кур|куриное филе|куриного филе", "chicken_breast"), (r"бедр", "chicken_thigh"), (r"крыл", "chicken_wings"), (r"голен", "chicken_drumstick"),
 (r"куриная печен|куриной печен|печень курин", "chicken_liver"), (r"печень[еяю]|печенья|печенин|галет|крекер", "cookies"), (r"печен[ьи](?![ея])", "liver_beef"), (r"кур[иоя]|цыпл|бройлер", "chicken"), (r"индейк|индюш", "turkey"), (r"утк|утин", "duck"), (r"гус[ья]|гусин", "goose"),
 (r"кролик|крольч", "rabbit"), (r"телят", "veal"), (r"барани|баран|ягн", "lamb"), (r"свиная грудин|грудинк", "pork_belly"), (r"бекон", "bacon"), (r"ветчин|окорок", "ham"),
 (r"сосиск|сардельк", "sausages"), (r"колбас|салями", "smoked_sausage"), (r"свин", "pork"), (r"говя|телятин", "beef"), (r"язык", "tongue"), (r"почк", "kidney"), (r"мясо", "beef"),
 (r"смалец|топлен\w* жир|топлён\w* жир|жир свин|свин\w* жир|жир\b", "lard"), (r"\bсал[оа]\b|шпик", "salo"),
 (r"сёмг|семг|лосос|форел|кет[аы]\b|горбуш|нерк", "salmon"), (r"треск|хек|минта|пикш|судак|окун|щук|карп|сазан|навага|камбал|рыб", "white_fish"), (r"скумбри", "mackerel"), (r"сельд|селёд|селед", "herring"),
 (r"тунец|тунца", "tuna"), (r"анчоус|кильк|шпрот", "anchovy"), (r"креветк", "shrimp"), (r"кальмар", "squid"), (r"миди", "mussels"), (r"краб\w* палоч", "crab_sticks"), (r"краб", "crab"), (r"устриц", "oysters"), (r"икр", "red_caviar"),
 (r"сливочн\w* масл|масло сливоч|масла сливоч|топлен\w* масл|топлён\w* масл", "butter"), (r"маргарин", "butter"), (r"кунжутн\w* масл", "sesame_oil"),
 (r"растительн\w* масл|подсолнечн\w* масл|масл", "oil"),
 (r"сгущ", "condensed_milk"), (r"сливк", "cream33"), (r"сметан", "sour_cream"), (r"кефир|простокваш|ряженк|айран|мацони", "kefir"), (r"йогурт", "yogurt"), (r"творог", "cottage_cheese"),
 (r"брынз|фет", "feta"), (r"моцарел", "mozzarella"), (r"пармезан", "parmesan"), (r"сулугун", "suluguni"), (r"плавлен", "cream_cheese"), (r"сыр", "cheese"), (r"молок|молоч", "milk"),
 (r"пшен\w* круп|пшено|пшён", "millet"), (r"гречк|гречнев", "buckwheat"), (r"перлов", "pearl_barley"), (r"булгур", "bulgur"), (r"кускус", "couscous"), (r"киноа", "quinoa"), (r"манк|манн", "semolina"),
 (r"овсян|геркулес", "oats"), (r"рис", "rice"), (r"фасол", "beans"), (r"нут", "chickpeas"), (r"чечевиц", "lentils"), (r"горох", "split_peas"),
 (r"ржан\w* мук", "rye_flour"), (r"гречнев\w* мук", "buckwheat_flour"), (r"мук", "flour"), (r"крахмал", "starch"), (r"разрыхлит", "baking_powder"), (r"сод", "soda"), (r"дрожж", "yeast"),
 (r"макарон|спагетт|паст[аы]\b|лапш|вермишел|феттучин|тальятел", "pasta"), (r"панировоч|сухар", "breadcrumbs"), (r"квас", "kvass"), (r"пшен[оа]|пшён", "millet"), (r"корейк|грудинк", "pork_belly"), (r"ржан\w* хлеб|чёрн\w* хлеб|черн\w* хлеб", "rye_bread"), (r"хлеб|батон|булк|багет", "bread"),
 (r"лаваш", "lavash"), (r"слоён\w* тест|слоен\w* тест", "puff_pastry"),
 (r"сахарн\w* пудр", "powdered_sugar"), (r"ванильн\w* сахар", "vanilla_sugar"), (r"коричнев\w* сахар|тростник", "brown_sugar"), (r"сахар", "sugar"), (r"м[её]д", "honey"), (r"варень|джем|повидл", "jam"),
 (r"какао", "cocoa"), (r"шоколад", "dark_chocolate"), (r"желатин", "gelatin"), (r"агар", "gelatin"),
 (r"грецк", "walnuts"), (r"фундук|лесн\w* орех", "hazelnuts"), (r"миндал", "almonds"), (r"арахис", "peanuts"), (r"кедров", "pine_nuts"), (r"кунжут", "sesame"), (r"мак\b|мака\b", "poppy_seeds"), (r"семечк|подсолнечник", "sunflower_seeds"), (r"орех", "walnuts"),
 (r"соев\w* соус", "soy_sauce"), (r"майонез", "mayonnaise"), (r"горчиц", "mustard"), (r"винн\w* уксус", "wine_vinegar"), (r"уксус", "vinegar"), (r"аджик", "adjika"), (r"ткемал", "tkemali"),
 (r"красн\w* вин|вин\w* красн", "wine_red"), (r"вин[оа]|херес|мадер", "wine_white"), (r"коньяк|бренди", "brandy"), (r"ром\b|рома\b", "rum"), (r"водк", "vodka"), (r"пив", "beer"),
 (r"лавров", "bay_leaf"), (r"гвоздик", "cloves"), (r"корица|корицы", "cinnamon"), (r"мускат", "nutmeg"), (r"кардамон", "cardamom"), (r"шафран", "saffron"), (r"зира|кумин", "cumin"), (r"тмин", "cumin"),
 (r"кориандр", "coriander_seeds"), (r"куркум", "turmeric"), (r"карри", "curry"), (r"орегано|душиц", "oregano"), (r"тимьян|чабрец", "thyme"), (r"розмарин", "rosemary"), (r"хмели", "herbes"),
 (r"прованск|итальянск\w* трав|сушен\w* трав|сушён\w* трав|травы|эстрагон|тархун|кервел|майоран|шалфе|букет гарни", "herbes"), (r"ванил", "vanilla"), (r"сол[ьи]", "salt"), (r"вод[аыу]|кипят", "water"),
 (r"зелень", "parsley"), (r"кофе", "coffee"), (r"чай|чая", "tea"),
]
_C = [(re.compile(p), k) for p, k in M]

def match(text, ing):
    t = text.lower().replace("ё", "е")
    head = re.split(r"[,(]", t)[0]
    for part in (head, t):
        for rx, key in _C:
            if rx.search(part.replace("ё", "е")) and key in ing: return key
    return None

NUM = r"(\d+(?:[.,]\d+)?(?:\s*[\\/]\s*\d+)?|[½¼¾⅓⅔])"
UNITS = [
    (r"кг|килограмм\w*", "kg"), (r"мл|миллилитр\w*", "ml"), (r"г|гр|грамм\w*", "g"), (r"л|литр\w*", "l"),
    (r"ст\.?\s*л\.?|столов\w* ложк\w*|ст\.\s*ложк\w*|ложк\w* столов\w*", "tbsp"), (r"ч\.?\s*л\.?|чайн\w* ложк\w*|ложечк\w*", "tsp"), (r"дес\.?\s*л\.?|десертн\w* ложк\w*", "dsp"),
    (r"ложк\w*", "tbsp"), (r"стак\w*|ст\.|ст\b|чашк\w*", "glass"), (r"щепот\w*", "pinch"), (r"зубч\w*|зубок", "clove"), (r"пуч\w*|веточ\w*", "bunch"),
    (r"банк\w*", "can"), (r"пачк\w*|упаков\w*", "pkg"), (r"шт\.?|штук\w*|головк\w*|кочан\w*|клубн\w*|луковиц\w*", "pc"), (r"ломтик\w*|кусоч\w*|кус\w*", "slice"), (r"лист\w*", "leaf"),
]
UNIT_RX = re.compile(NUM + r"\s*(?:-|–|—)?\s*(?:" + NUM + r")?\s*(" + "|".join(p for p, _ in UNITS) + r")?(?![а-яё])", re.I)

def num(s):
    s = s.replace(",", ".").replace(" ", "")
    fr = {"½": .5, "¼": .25, "¾": .75, "⅓": 1 / 3, "⅔": 2 / 3}
    if s in fr: return fr[s]
    m = re.fullmatch(r"(\d+(?:\.\d+)?)[\\/](\d+)", s)
    if m: return float(m[1]) / float(m[2]) if float(m[2]) else None
    return float(s)

def grams(line, ing):
    """Количество в граммах для русской строки, None если не удалось."""
    l = line.lower()
    mm = re.search(r"\((\d+(?:[.,]\d+)?)\s*(кг|г|л|мл)\b", l)
    if mm:
        v = float(mm[1].replace(",", "."))
        return v * (1000 if mm[2] in ("кг", "л") else 1)
    if not re.search(r"\d|[½¼¾⅓⅔]", l): return 0.0  # без количества — по вкусу
    if re.search(r"по вкусу|для подачи|для смазыв|для жарк|для обвалив|для посыпк|щепотк", l) and not re.search(r"\d", l):
        return 0.0
    for m in UNIT_RX.finditer(l):
        q = num(m.group(1))
        if q is None: continue
        if m.group(2): q = (q + num(m.group(2))) / 2
        u = m.group(3) or ""
        unit = next((v for p, v in UNITS if re.fullmatch(p, u, re.I)), None) if u else None
        tb = ing.get("tb"); cg = ing.get("cg")
        if unit == "g": return q
        if unit == "kg": return q * 1000
        if unit == "ml": return q * (tb / 15 if tb and tb < 20 else 1)
        if unit == "l": return q * 1000 * (tb / 15 if tb and tb < 20 else 1)
        if unit == "tbsp": return q * (tb or 15)
        if unit == "dsp": return q * (tb or 15) * 0.66
        if unit == "tsp": return q * (tb or 15) / 3
        if unit == "glass": return q * (cg or (tb or 15) * 200 / 15)
        if unit == "pinch": return 0.5 * q
        if unit == "clove": return 5 * q
        if unit == "bunch": return 30 * q
        if unit == "can": return 400 * q
        if unit == "pkg": return 200 * q
        if unit == "slice": return 30 * q
        if unit == "leaf": return 0.2 * q if ing.get("cat") == "spice" else 20 * q
        if unit in ("pc", None):
            if ing.get("pc"): return ing["pc"] * q
            if q >= 5 and unit is None: return q  # «соль 5» — скорее граммы
            return None
    if re.search(r"по вкусу|немного|щепот|для", l): return 0.0
    return None
