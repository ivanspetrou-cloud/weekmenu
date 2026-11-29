"""Собирает всё приложение в один HTML-файл в рамке телефона: открывается двойным щелчком, без сервера.

  python -I tools/bundle_html.py [путь_к_выходному.html]   (по умолчанию ../Меню-на-неделю.html)

Скрипты, шрифты и картинки встраиваются прямо в файл (картинки и шрифты — как data:-адреса).
Приложение кладётся строкой (APP_HTML) внутри phone.html и запускается в iframe через srcdoc.
"""
import base64
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(ROOT), 'Меню-на-неделю.html')


def read(p, mode='r'):
    with open(os.path.join(ROOT, p), mode, **({} if 'b' in mode else {'encoding': 'utf-8'})) as f:
        return f.read()


def data_uri(p, mime):
    return 'data:%s;base64,%s' % (mime, base64.b64encode(read(p, 'rb')).decode())


def inline_js(src):
    return '<script>\n' + re.sub(r'</(script)', r'<\\/\1', src, flags=re.I) + '\n</script>'


app = read('index.html')
# политика безопасности: всё встроено, поэтому разрешаем встроенные скрипты и data:-шрифты
app = re.sub(r"script-src 'self'", "script-src 'self' 'unsafe-inline'", app)
app = re.sub(r"font-src 'self'", "font-src 'self' data:", app)
app = re.sub(r'<link rel="artifact-thumbnail"[^>]*>\n?', '', app)

css = read('fonts/fonts.css')
css = re.sub(r'url\(([\w.-]+\.woff2)\)', lambda m: 'url(%s)' % data_uri('fonts/' + m.group(1), 'font/woff2'), css)
app = re.sub(r'<link rel="stylesheet" href="fonts/fonts\.css[^"]*">', lambda m: '<style>\n' + css + '\n</style>', app)

imgs = {f[:-5]: data_uri('img/' + f, 'image/webp') for f in sorted(os.listdir(os.path.join(ROOT, 'img'))) if f.endswith('.webp')}


def script(m):
    name = m.group(1)
    out = inline_js(read(name))
    if name == 'dish-images.js':
        out += '\n' + inline_js('window.IMG_DATA = ' + json.dumps(imgs) + ';\n'
                                '(function(){ const d = window.dishArt; window.dishArt = (s, id) => window.IMG_DATA[id] || d(s, id); })();')
    return out


app = re.sub(r'<script src="([\w.-]+\.js)(?:\?v=\w+)?"></script>', script, app)

phone = read('phone.html')
phone = phone.replace('<iframe src="index.html"', '<iframe')
# iframe с srcdoc наследует политику рамки: разрешаем data:-шрифты и встроенный документ
phone = phone.replace("img-src 'self' data:;", "img-src 'self' data:; font-src 'self' data:;")
# у страниц file:// в Safari и Firefox нет «своего» адреса, и 'self' в CSP не срабатывает —
# в однофайловой версии политики безопасности убираем (сеть приложению всё равно не нужна)
CSP = re.compile(r'<meta http-equiv="Content-Security-Policy"[^>]*>\n?')
phone = CSP.sub('', phone)
app = CSP.sub('', app)
phone = phone.replace("var fr = document.querySelector('iframe');",
                      "var fr = document.querySelector('iframe');\n"
                      "    fr.srcdoc = window.APP_HTML;")
blob = json.dumps(app, ensure_ascii=False).replace('</', '<\\/').replace('\u2028', '\\u2028').replace('\u2029', '\\u2029')
phone = phone.replace('<script>', '<script>window.APP_HTML = ' + blob + ';</script>\n<script>', 1)
with open(OUT, 'w', encoding='utf-8') as f:
    f.write(phone)
print(OUT, round(os.path.getsize(OUT) / 1e6, 1), 'MB')
