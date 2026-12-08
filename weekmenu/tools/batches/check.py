"""Проверка файла партии до применения: ключи ингредиентов, {Q key} в шагах, одинаковое число шагов в ru/en/de,
   калорийность и белок на порцию.   python -I tools/batches/check.py tools/batches/b02_xxx.py"""
import json, re, runpy, sys, os
HERE = os.path.dirname(os.path.abspath(__file__))
ING = {i['key']: i for i in json.load(open(os.path.join(HERE, '../../../weekmenu-ios-native/WeekMenu/Resources/Data/ingredients.json'), encoding='utf-8'))}
EXIST = {r['id'] for r in json.load(open(os.path.join(HERE, '../../../weekmenu-ios-native/WeekMenu/Resources/Data/recipes.json'), encoding='utf-8'))}
R = runpy.run_path(sys.argv[1])['RECIPES']
TAGS = re.compile(r'\{(Q \w+(?: [\d.]+)?|ML \d+|FRY \d+|BOIL \d+|STEW \d+|BAKE \d+ \d+|AIR \d+ \d+|BLEND|TOAST)\}')
errs = 0
def err(*a):
    global errs; errs += 1; print('  !!', *a)
ids = set()
for r in R:
    rid = r['id']; print(rid)
    if rid in EXIST or rid in ids: err('id уже есть')
    ids.add(rid)
    ingr = {}
    for part in r['ingr'].split(','):
        p = part.strip().split()
        if p[0] not in ING: err('нет ингредиента', p[0])
        ingr[p[0]] = float(p[1]) if len(p) > 1 else 0
    kcal = sum(g * ING[k]['kcal'] / 100 for k, g in ingr.items() if k in ING)
    prot = sum(g * ING[k]['p'] / 100 for k, g in ingr.items() if k in ING)
    print(f'  {kcal:.0f} ккал, белок {prot:.0f} г, время {r["time"]}')
    for lang in ('ru', 'en', 'de'):
        n, d, st = r[lang]
        if not n or not d or not st: err(lang, 'пусто')
        det = r['detail'][lang]
        for s in det['steps']:
            for t in [s['t']] + s.get('sub', []):
                for m in re.finditer(r'\{([^}]*)\}', t):
                    if not TAGS.fullmatch(m.group(0)): err(lang, 'тег', m.group(0))
                    elif m.group(1).startswith('Q ') and m.group(1).split()[1] not in ingr: err(lang, 'Q не из списка', m.group(0))
        for k, _ in det['prep']:
            if k and k not in ingr: err(lang, 'prep не из списка', k)
        for t in st:
            for m in re.finditer(r'\{([^}]*)\}', t):
                if m.group(1).startswith(('Q ','ML ')): err(lang, 'Q/ML в коротких шагах', m.group(0))
                elif not TAGS.fullmatch(m.group(0)): err(lang, 'тег', m.group(0))
    for key in ('steps', 'prep'):
        c = {l: len(r['detail'][l][key]) for l in ('ru', 'en', 'de')}
        if len(set(c.values())) > 1: err('разное число', key, c)
    c = {l: len(r[l][2]) for l in ('ru', 'en', 'de')}
    if len(set(c.values())) > 1: err('разное число коротких шагов', c)
print('ошибок:', errs)
