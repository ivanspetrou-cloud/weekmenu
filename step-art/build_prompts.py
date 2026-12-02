# Собирает задания для ChatGPT: по одному на рецепт — сетка картинок шагов в стиле картинки блюда.
import json, re, os
D = 'D:/FOODICH/weekmenu-ios-native/WeekMenu/Resources/Data/'
details = json.load(open(D + 'details.json', encoding='utf-8'))
ing = {i['key']: i['name']['en'].lower() for i in json.load(open(D + 'ingredients.json', encoding='utf-8'))}
recipes = json.load(open(D + 'recipes.json', encoding='utf-8'))
names = {}
for r in (recipes if isinstance(recipes, list) else recipes.values()):
    rid = r.get('id') or r.get('key')
    n = r.get('name')
    names[rid] = n.get('en') if isinstance(n, dict) else n

OPS = {'FRY': 'cook in a frying pan on the stove', 'BOIL': 'boil in a pot on the stove', 'STEW': 'simmer covered in a pot',
       'BAKE': 'bake in the oven', 'AIR': 'cook in an air fryer basket', 'BLEND': 'blend in a blender',
       'GRILL': 'grill on a grill pan', 'TOAST': 'toast', 'PUREE': 'puree with a hand blender', 'STEAM': 'steam in a steamer'}

def clean(t):
    t = re.sub(r'\s*\(\{(?:Q|ML|G) [^}]*\}\)', '', t)   # «лук ({Q onion})» → «лук»: количество в скобках не нужно
    t = re.sub(r'\{Q (\w+)[^}]*\}', lambda m: ing.get(m.group(1), m.group(1)), t)
    t = re.sub(r'\{ML [^}]*\}', '', t)
    t = re.sub(r'\{G [^}]*\}', '', t)
    t = re.sub(r'\{([A-Z]+)[^}]*\}', lambda m: '(' + OPS.get(m.group(1), '') + ')', t)
    t = re.sub(r'\(\s*\)', '', t)
    return re.sub(r'\s+', ' ', t).strip()

jobs = []
for rid, v in details.items():
    steps = v['en']['steps']
    n = len(steps)
    cols, rows = (3, 2) if n <= 6 else (4, 2)
    panels = cols * rows
    lines = []
    for i, s in enumerate(steps):
        tool = s.get('tool')
        lines.append(f"{i + 1}. " + (f"[{tool}] " if tool else '') + clean(s['t']))
    for k in range(n, panels):
        lines.append(f"{k + 1}. The finished dish served on a plate (same as the attached picture).")
    title = names.get(rid) or rid
    prompt = (
        f"Create ONE image: a {cols}x{rows} grid of {panels} square illustrations ({cols} columns, {rows} rows), equal size, separated by thin white gaps. "
        f"Each panel shows one cooking step of \u201c{title}\u201d \u2014 the dish in the attached picture. "
        "Match the attached picture's style EXACTLY: flat cartoon illustration, thick dark navy outlines, soft warm colors, gentle shading, "
        "plain light background in the same tint as the attached picture in every panel, same palette, same line weight. "
        "No text, no numbers, no letters anywhere. Simple cartoon hands are allowed where needed. Show the cookware named in brackets. "
        "Each panel centered with breathing room around the subject. "
        "If a stove, counter or table is shown, let it run off the bottom edge of the panel — never end it with a flat line above an empty strip of background. "
        "Panels, left to right, top row then bottom row: " + ' '.join(lines)
    )
    jobs.append({'id': rid, 'n': n, 'cols': cols, 'rows': rows, 'prompt': prompt})

jobs.sort(key=lambda j: j['id'])
json.dump(jobs, open('D:/FOODICH/step-art/jobs.json', 'w', encoding='utf-8'), ensure_ascii=False)
print(len(jobs))
print(jobs[0]['prompt'][:900])
