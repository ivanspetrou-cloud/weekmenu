"""Ставит в index.html версию к каждому подключаемому файлу: src="app.js?v=1a2b3c4d".
Версия — хэш содержимого, поэтому после обновления телефон и браузер берут свежий файл, а не старый из кэша.
Запуск: python -I tools/stamp.py (перед сборкой APK)."""
import hashlib, os, re
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
p = os.path.join(ROOT, 'index.html')
s = open(p, encoding='utf-8').read()
def ver(m):
    attr, name = m.group(1), m.group(2)
    f = os.path.join(ROOT, name)
    if not os.path.exists(f):
        return m.group(0)
    h = hashlib.md5(open(f, 'rb').read()).hexdigest()[:8]
    return f'{attr}="{name}?v={h}"'
s2 = re.sub(r'(src|href)="([\w./-]+\.(?:js|css))(?:\?v=[0-9a-f]+)?"', ver, s)
open(p, 'w', encoding='utf-8').write(s2)
print('ok:', len(re.findall(r'\?v=', s2)), 'файлов с версией')
