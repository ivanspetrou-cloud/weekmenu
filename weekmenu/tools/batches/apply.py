"""Добавляет партию рецептов: R(...) в recipes.js, переводы в recipes-en/de.js, подробные шаги в detail/NNN.json.
   python -I tools/batches/apply.py tools/batches/b01_vegan_breakfast.py 080"""
import json, re, sys, runpy, os
mod = runpy.run_path(sys.argv[1]); num = sys.argv[2]
R = mod['RECIPES']

def js(s):
    b = chr(92)
    return "'" + s.replace(b, b+b).replace("'", b+"'") + "'"

def rw(path, fn):
    s = open(path, encoding='utf-8', newline='').read()
    nl = '\r\n' if '\r\n' in s else '\n'
    s2 = fn(s, nl); open(path, 'w', encoding='utf-8', newline='').write(s2)

title = os.path.basename(sys.argv[1])
def add_recipes(s, nl):
    if any(f"R('{r['id']}'" in s for r in R): raise SystemExit('уже добавлено')
    out = [f'{nl}/* ───────── Пополнение: {title} ───────── */']
    for r in R:
        n, d, st = r['ru']
        out.append(f"R({js(r['id'])},{js(n)},{js(d)},{js(r['meal'])},{js(r['cuisine'])},{r['time']},{r['keeps']},{nl} {js(r['art'])},{nl} {js(r['ingr'])},{nl} [" + ','.join(js(x) for x in st) + ']);')
    return s.rstrip() + nl + nl.join(out) + nl
rw('recipes.js', add_recipes)

for lang, var in (('en', 'RXL_EN'), ('de', 'RXL_DE')):
    def upd(s, nl, lang=lang, var=var):
        m = re.search(r'window\.' + var + r'\s*=\s*(\{.*\});?\s*$', s, re.S)
        obj = json.loads(m.group(1))
        for r in R: obj[r['id']] = [r[lang][0], r[lang][1], r[lang][2]]
        return s[:m.start(1)] + json.dumps(obj, ensure_ascii=False, separators=(',', ':')) + ';' + nl
    rw(f'recipes-{lang}.js', upd)

det = {r['id']: r['detail'] for r in R}
json.dump(det, open(f'detail/{num}.json', 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, indent=1)
print('добавлено', len(R))
