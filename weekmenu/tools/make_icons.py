"""Иконка приложения из картинки блюда (по умолчанию — шакшука).

  python -I tools/make_icons.py [id_блюда] [путь_для_icon-1024.png]

Пишет иконки Android (mipmap-*: обычная, круглая и передний слой адаптивной иконки)
в ../weekmenu-android и, если указан путь, иконку 1024×1024 для iOS (без прозрачности).
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(os.path.dirname(ROOT), 'weekmenu-android', 'android', 'app', 'src', 'main', 'res')
DISH = sys.argv[1] if len(sys.argv) > 1 else 'shakshuka'
IOS = sys.argv[2] if len(sys.argv) > 2 else None
DENS = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}

src = Image.open(os.path.join(ROOT, 'img', DISH + '.webp')).convert('RGB')
_e = [src.getpixel((x, y)) for x in range(0, 480, 8) for y in (2, 477)] + [src.getpixel((x, y)) for y in range(0, 480, 8) for x in (2, 477)]
BG = tuple(sorted(c[i] for c in _e)[len(_e) // 2] for i in range(3))   # медианный цвет края


def framed(size, k):
    """Блюдо на k долях квадрата, вокруг — цвет подложки картинки, край картинки растушёван."""
    bg = Image.new('RGB', (size, size), BG)
    s = int(size * k)
    im = src.resize((s, s), Image.LANCZOS)
    m = Image.new('L', (s, s), 0)
    ImageDraw.Draw(m).rectangle([s * .04, s * .04, s * .96, s * .96], fill=255)
    m = m.filter(ImageFilter.GaussianBlur(s * .03))
    o = (size - s) // 2
    bg.paste(im, (o, o), m)
    return bg


def masked(im, shape):
    m = Image.new('L', im.size, 0)
    d = ImageDraw.Draw(m)
    w = im.size[0] - 1
    if shape == 'circle':
        d.ellipse([0, 0, w, w], fill=255)
    else:
        d.rounded_rectangle([0, 0, w, w], radius=im.size[0] * .2, fill=255)
    out = Image.new('RGBA', im.size, (0, 0, 0, 0))
    out.paste(im, (0, 0), m)
    return out


for d, x in DENS.items():
    p = os.path.join(RES, 'mipmap-' + d)
    n = round(48 * x)
    masked(src.resize((n, n), Image.LANCZOS), 'round').save(os.path.join(p, 'ic_launcher.png'))
    masked(framed(n, .86), 'circle').save(os.path.join(p, 'ic_launcher_round.png'))
    # адаптивная иконка: 108dp, лаунчер показывает примерно центральный круг 66dp
    f = round(108 * x)
    framed(f, .58).save(os.path.join(p, 'ic_launcher_foreground.png'))

if IOS:
    src.resize((1024, 1024), Image.LANCZOS).save(IOS)
print('иконки готовы:', DISH)
