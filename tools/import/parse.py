# Разбор английских строк ингредиентов: количество, единица, продукт.
import re, unicodedata
FR = {'½':.5,'⅓':1/3,'⅔':2/3,'¼':.25,'¾':.75,'⅛':.125,'⅜':.375,'⅝':.625,'⅞':.875,'⅕':.2,'⅖':.4,'⅗':.6,'⅘':.8,'⅙':1/6,'⅚':5/6}
UNITS = [
 (r'breakfast-?cup(?:ful)?s?', 'bcup'), (r'tea-?cup(?:ful)?s?', 'tcup'), (r'wine-?glass(?:ful)?(?:es|s)?', 'wglass'), (r'dessert-?spoon(?:ful)?s?', 'dsp'), (r'salt-?spoon(?:ful)?s?', 'ssp'), (r'gills?', 'gill'), (r'cups?(?:fuls?)?|c\.', 'cup'), (r'table-?spoon(?:ful)?s?|spoonfuls?|tablespoons?|tbsps?\.?|tbs\.?|tbl\.?|T\b', 'tbsp'), (r'tea-?spoon(?:ful)?s?|teaspoons?|tsps?\.?|t\b', 'tsp'),
 (r'kilograms?|kgs?\.?', 'kg'), (r'grams?|gr?\.?\b|gms?', 'g'), (r'ounces?|oz\.?', 'oz'), (r'pounds?|lbs?\.?', 'lb'),
 (r'millilit(?:er|re)s?|ml\.?', 'ml'), (r'decilit(?:er|re)s?|dl', 'dl'), (r'lit(?:er|re)s?|l\b', 'l'), (r'pints?|pt\.?', 'pint'), (r'quarts?|qt\.?', 'quart'),
 (r'fl\.? ?oz\.?|fluid ounces?', 'floz'), (r'pinch(?:es)?|dash(?:es)?', 'pinch'), (r'cloves?', 'clove'), (r'cans?|tins?', 'can'),
 (r'sticks?', 'stick'), (r'slices?', 'slice'), (r'bunch(?:es)?', 'bunch'), (r'heads?', 'head'), (r'sprigs?', 'sprig'), (r'stalks?|ribs?', 'stalk'),
 (r'handfuls?', 'handful'), (r'packages?|packets?|pkgs?\.?', 'pkg'), (r'large|medium|small|whole|pieces?|pcs?|ea\.?|each', 'pc'),
]
ML = {'bcup':240,'tcup':180,'wglass':60,'dsp':10,'ssp':1.2,'gill':142,'cup':240,'tbsp':15,'tsp':5,'ml':1,'dl':100,'l':1000,'pint':473,'quart':946,'floz':29.6}
G = {'g':1,'kg':1000,'oz':28.35,'lb':453.6}

def num(s):
    s = s.strip()
    tot = 0.0; ok = False
    for part in s.split():
        if part in FR: tot += FR[part]; ok = True; continue
        m = re.fullmatch(r'(\d+)([½⅓⅔¼¾⅛⅜⅝⅞])', part)
        if m: tot += int(m[1]) + FR[m[2]]; ok = True; continue
        m = re.fullmatch(r'(\d+)/(\d+)', part)
        if m and int(m[2]): tot += int(m[1]) / int(m[2]); ok = True; continue
        try: tot += float(part.replace(',', '.')); ok = True
        except ValueError: return None
    return tot if ok else None

QTY = r'((?:\d+\s+)?\d+/\d+|\d+(?:[.,]\d+)?)?'
NUMW = {'one':1,'two':2,'three':3,'four':4,'five':5,'six':6,'seven':7,'eight':8,'nine':9,'ten':10,'eleven':11,'twelve':12,
        'fifteen':15,'twenty':20,'thirty':30,'forty':40,'fifty':50,'a dozen':12,'dozen':12,'half a dozen':6}
FRW = {'half':'1/2','one-half':'1/2','one half':'1/2','one-third':'1/3','one third':'1/3','two-thirds':'2/3','one-fourth':'1/4','one-quarter':'1/4','a quarter':'1/4','three-fourths':'3/4','three-quarters':'3/4','one-eighth':'1/8'}
def words_to_numbers(t):
    """«one and one-half cups» → «1 1/2 cups», «half a cup» → «1/2 cup», «a cup» → «1 cup»."""
    for w, v in sorted(FRW.items(), key=lambda x: -len(x[0])):
        t = re.sub(r'\b' + w + r'\b(?: an?\b)?', v, t, flags=re.I)
    for w, v in sorted(NUMW.items(), key=lambda x: -len(x[0])):
        t = re.sub(r'\b' + w + r'\b', str(v), t, flags=re.I)
    t = re.sub(r'(\d+) and (\d+/\d+)', r'\1 \2', t)
    t = re.sub(r'\b(an?)\s+(?=(?:heaping |level |large |small |scant |good |full )?(?:cup|tablespoon|teaspoon|pint|quart|gill|pound|ounce|dessert|salt|tea|breakfast|wine|pinch|dash|lb))', '1 ', t, flags=re.I)
    return t

def parse_line(line):
    t = re.sub(r'(\d+)?\s*([' + ''.join(FR) + r'])', lambda m: ' ' + str(round((int(m[1]) if m[1] else 0) + FR[m[2]], 3)) + ' ', line)
    t = unicodedata.normalize('NFKC', t).replace('⁄', '/')
    t = re.sub(r'\([^)]*\)', lambda m: m[0] if re.search(r'\d+\s*(g|ml|oz)\b', m[0]) else ' ', t)
    t = re.sub(r'\s+', ' ', t).strip(' -•*')
    # диапазон «2-3» → берём среднее
    t = re.sub(r'(\d+(?:[.,]\d+)?)\s*(?:-|–|to)\s*(\d+(?:[.,]\d+)?)', lambda m: str((float(m[1].replace(',','.'))+float(m[2].replace(',','.')))/2), t, count=1)
    m = re.match(r'^' + QTY + r'\s*(.*)$', t)
    q = num(m[1]) if m and m[1] and m[1].strip() else None
    rest = m[2] if m else t
    rest = re.sub(r'^\([^)]*\)\s*', '', rest)
    unit = None
    for pat, u in UNITS:
        mm = re.match(r'^(?:' + pat + r')(?:\s+|$)(?:of\s+)?(.*)$', rest, re.I)
        if mm and (q is not None or u in ('pinch',)):
            unit = u; rest = mm[1]; break
    # «1 (400 g) can tomatoes» / «200 g» внутри скобок
    gm = re.search(r'\((?:about |approx\.? |approximately )?(\d+(?:\.\d+)?)(?:\s*(?:-|–|to)\s*(\d+(?:\.\d+)?))?\s*(g|grams?|kg|ml|oz|ounces?|lbs?|pounds?)\b', line)
    if unit in ('can', 'pkg', 'pc', 'ea', None) and gm:
        v = (float(gm[1]) + float(gm[2] or gm[1])) / 2
        u0 = gm[3][0] if gm[3] not in ('kg', 'ml') else gm[3]
        v *= {'g': 1, 'kg': 1000, 'ml': 1, 'o': 28.35, 'l': 453.6, 'p': 453.6}[u0]
        q = v * (q if unit in ('can', 'pkg') and q and q < 10 else 1); unit = 'g'
    rest = re.sub(r'\([^)]*\)', ' ', rest)
    return q, unit, re.sub(r'\s+', ' ', rest).strip(' ,.;:').lower()

def grams(q, unit, ing):
    """ing — словарь продукта из справочника (k, tb, pc...)."""
    if q is None:
        q = 1 if unit in ('pinch', 'clove', 'pc', None) else None
        if q is None: return None
    if unit in G: return q * G[unit]
    if unit in ML:
        ml = q * ML[unit]
        if ing.get('cg'): return ml * ing['cg'] / 200  # американские меры — без горки
        tb = ing.get('tb')
        return ml / 15 * tb if tb else ml  # без плотности считаем 1 г/мл
    if unit == 'pinch': return 0.5 * q
    if unit == 'stick': return 113 * q  # американская пачка масла
    if unit == 'can': return 400 * q
    if unit == 'pkg': return 250 * q
    if unit == 'slice': return (ing.get('pc') or 30) * q if ing.get('pcName') == 'ломтик' else 25 * q
    if unit == 'bunch': return 50 * q
    if unit in ('head',): return 500 * q if 'капуст' in ing['n'].lower() or 'салат' in ing['n'].lower() else 50 * q
    if unit == 'sprig': return 2 * q
    if unit == 'stalk': return 40 * q
    if unit == 'handful': return 30 * q
    if unit == 'clove': return 5 * q
    if unit in ('pc', None):
        pc = ing.get('pc')
        return pc * q if pc else None
    return None
