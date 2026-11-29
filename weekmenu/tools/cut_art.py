"""Нарезка картинок блюд, сгенерированных сеткой 2x2.

  python -I tools/cut_art.py [папка_с_wm_NNN.png]   (по умолчанию ~/Downloads)

Берёт art-src/batches.json (номер партии -> id блюд по порядку: левый верх, правый верх,
левый низ, правый низ), находит на каждой wm_NNN.png четыре блюда, вырезает каждое по центру
(GPT ставит тарелки не строго по центру четвертей; фон вокруг достраивается), уменьшает до 480 px
и сохраняет в img/<id>.webp. В конце пишет dish-images.js — список готовых картинок
и цвет подложки для каждой, его подключает index.html.
"""
import hashlib
import json
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.expanduser('~'), 'Downloads')
OUT = os.path.join(ROOT, 'img')
SIZE = 480
BG = {'breakfast': '#FFF0BF', 'soup': '#DCE8F7', 'meat': '#FFE3C9', 'veg': '#DDEFD9', 'fish': '#E6E0FA', 'snack': '#F4DDF0'}


def bg_model(a):
    """Фон картинки: цвет подложки + диагональные светлые полосы. Возвращает функцию (xs, ys) -> RGB."""
    h, w, _ = a.shape
    edge = np.concatenate([a[:4].reshape(-1, 3), a[-4:].reshape(-1, 3), a[:, :4].reshape(-1, 3), a[:, -4:].reshape(-1, 3)])
    bg = np.median(edge, axis=0)
    room = np.maximum(255 - bg, 1)
    t = ((a - bg) / room).mean(axis=2)                      # насколько пиксель «побелел» относительно подложки
    resid = np.abs(a - (bg + t[..., None] * room)).max(axis=2)
    isbg = (resid < 22) & (t > -0.10) & (t < 0.75)
    yy, xx = np.mgrid[0:h, 0:w]
    best = None
    for sign in (1, -1):
        d = (xx + sign * yy) + (h if sign < 0 else 0)
        n = w + h
        cnt = np.bincount(d[isbg], minlength=n)
        sm = np.bincount(d[isbg], weights=t[isbg], minlength=n)
        prof = np.where(cnt > 20, sm / np.maximum(cnt, 1), np.nan)
        ok = ~np.isnan(prof)
        if ok.sum() < 10:
            continue
        prof = np.interp(np.arange(n), np.flatnonzero(ok), prof[ok])
        var = prof.var()
        if best is None or var > best[0]:
            best = (var, sign, prof)
    _, sign, prof = best

    def at(xs, ys):
        d = np.clip(xs + sign * ys + (h if sign < 0 else 0), 0, len(prof) - 1)
        return bg + prof[d][..., None] * room
    return at, isbg


def cut_centered(im):
    """Находит на сетке 2x2 четыре блюда и вырезает каждое по центру с одинаковыми полями."""
    a = np.asarray(im, dtype=np.float32)
    h, w, _ = a.shape
    at, isbg = bg_model(a)
    obj = ndimage.binary_opening(~isbg, iterations=2)
    lab, n = ndimage.label(obj)
    areas = ndimage.sum(obj, lab, range(1, n + 1))
    cents = ndimage.center_of_mass(obj, lab, range(1, n + 1))
    tiles = []
    for qy in (0, 1):
        for qx in (0, 1):
            ids = [i + 1 for i, (cy, cx) in enumerate(cents)
                   if int(cy >= h / 2) == qy and int(cx >= w / 2) == qx and areas[i] > 400]
            if not ids:
                tiles.append(None)
                continue
            m = ndimage.binary_fill_holes(np.isin(lab, ids))
            ys, xs = np.nonzero(m)
            y0, y1, x0, x1 = ys.min(), ys.max(), xs.min(), xs.max()
            side = int(max(y1 - y0, x1 - x0) / 0.88)
            cy, cx = (y0 + y1) // 2, (x0 + x1) // 2
            oy, ox = cy - side // 2, cx - side // 2
            gy, gx = np.mgrid[oy:oy + side, ox:ox + side]
            out = at(gx, gy)
            inside = (gy >= 0) & (gy < h) & (gx >= 0) & (gx < w)
            cyc, cxc = np.clip(gy, 0, h - 1), np.clip(gx, 0, w - 1)
            alpha = ndimage.binary_dilation(m, iterations=3).astype(np.float32)
            alpha = ndimage.gaussian_filter(alpha, 1.2)
            al = np.where(inside, alpha[cyc, cxc], 0)[..., None]
            out = out * (1 - al) + a[cyc, cxc] * al
            tiles.append(Image.fromarray(np.clip(out, 0, 255).astype(np.uint8)))
    return tiles


def main():
    os.makedirs(OUT, exist_ok=True)
    batches = json.load(open(os.path.join(ROOT, 'art-src', 'batches.json'), encoding='utf-8'))
    done, missing = {}, []
    for b in batches:
        path = os.path.join(SRC, 'wm_%03d.png' % b['n'])
        if not os.path.exists(path):
            missing.append(b['n'])
            continue
        im = Image.open(path).convert('RGB')
        w, h = im.size
        boxes = [(0, 0, w // 2, h // 2), (w // 2, 0, w, h // 2), (0, h // 2, w // 2, h), (w // 2, h // 2, w, h)]
        tiles = cut_centered(im)
        for rid, box, tile in zip(b['ids'], boxes, tiles):
            tile = (tile or im.crop(box)).resize((SIZE, SIZE), Image.LANCZOS)
            tile.save(os.path.join(OUT, rid + '.webp'), 'WEBP', quality=82, method=6)
            done[rid] = BG.get(b['cat'], '#FFF0BF')
    # картинки, нарезанные в прошлые запуски, тоже остаются в списке
    for f in os.listdir(OUT):
        rid = f[:-5]
        if f.endswith('.webp') and rid not in done:
            cat = next((b['cat'] for b in batches if rid in b['ids']), 'meat' if rid.startswith('ff-') else 'breakfast')
            done[rid] = BG.get(cat, '#FFF0BF')
    # версия картинок в адресе: иначе WebView после обновления может показывать старые из кэша
    hsh = hashlib.md5()
    for rid in sorted(done):
        hsh.update(open(os.path.join(OUT, rid + '.webp'), 'rb').read())
    ver = hsh.hexdigest()[:8]
    js = ('/* Сгенерировано tools/cut_art.py: картинки блюд (img/<id>.webp) и цвет их подложки. */\n'
          'window.DISH_IMG = ' + json.dumps(done, ensure_ascii=False, sort_keys=True) + ';\n'
          '(function(){ const draw = window.dishArt;\n'
          '  window.dishArt = (spec, id) => (window.DISH_IMG[id] ? "img/" + id + ".webp?v=' + ver + '" : draw(spec, id));\n'
          '  window.dishBg = id => window.DISH_IMG[id] || "";\n'
          '})();\n')
    open(os.path.join(ROOT, 'dish-images.js'), 'w', encoding='utf-8').write(js)
    print('блюд с картинкой:', len(done), '| нет партий:', len(missing), (missing[:10] if missing else ''))


if __name__ == '__main__':
    main()
