# Картинки шагов: сетки steps_<id>.png → панели без белых полос → Real-ESRGAN ×4 → 768 px WebP.
# Новые сетки берутся из «Загрузок» и складываются в step-art/raw; уже нарезанные рецепты пропускаются
# (повторно — с ключом --all).
import json, os, shutil, sys, glob, subprocess
from PIL import Image

DL = 'C:/Users/mihas/Downloads'
RAW = 'D:/FOODICH/step-art/raw'
TMP = 'D:/FOODICH/step-art/tmp'
OUT = 'D:/FOODICH/weekmenu-android-native/steps_pack/src/main/assets/steps'
ESRGAN = 'C:/Users/mihas/AppData/Local/Temp/claude/5f9b8c06461034d0/8b1b5708-24d8-4895-8637-f84478724e58/scratchpad/esrgan_dl/x/realesrgan-ncnn-vulkan.exe'
SIZE = 768
ALL = '--all' in sys.argv
for d in (RAW, TMP, OUT): os.makedirs(d, exist_ok=True)
jobs = {j['id']: j for j in json.load(open('D:/FOODICH/step-art/jobs.json', encoding='utf-8'))}

for f in glob.glob(DL + '/steps_*.png'):
    rid = os.path.basename(f)[6:-4].split(' (')[0]
    shutil.move(f, f'{RAW}/steps_{rid}.png')

def near_white(p): return min(p[:3]) > 215

def cuts(im, axis, parts):
    """Границы панелей: белый просвет рядом с равной долей; если не нашли — поровну."""
    W, H = im.size; px = im.load(); n = W if axis == 0 else H
    def white(i):
        cnt = tot = 0
        for k in range(0, H if axis == 0 else W, 6):
            p = px[i, k] if axis == 0 else px[k, i]; tot += 1; cnt += near_white(p)
        return cnt / tot > 0.9
    res = [0]
    for j in range(1, parts):
        c = round(n * j / parts); best = None
        for d in range(0, n // (parts * 6)):
            for x in (c - d, c + d):
                if 0 < x < n and white(x): best = x; break
            if best: break
        res.append(best or c)
    res.append(n); return res

def cut_floor_band(t):
    """ChatGPT часто обрывает плиту/стол ровной линией, а ниже оставляет полосу фона — срезаем эту полосу,
    чтобы предмет уходил за нижний край. Срезаем, только если над полосой действительно тёмный прямой край."""
    W, H = t.size; px = t.load()
    bg = px[3, 3]
    def is_bg(p): return sum(abs(a - b) for a, b in zip(p, bg)) < 40
    def bg_row(y): return sum(is_bg(px[x, y]) for x in range(0, W, 3)) / len(range(0, W, 3)) > 0.97
    band = 0
    while band < H // 6 and bg_row(H - 1 - band): band += 1
    if band < 4: return t
    y = H - 1 - band - 2
    dark = sum(sum(px[x, y][:3]) < 330 for x in range(0, W, 3)) / len(range(0, W, 3))
    return t.crop((0, 0, W, H - band)) if dark > 0.35 else t

def trim_strips(t):
    """Срезает с краёв полосы, почти целиком белые (просветы сетки), — иначе снизу оставался пустой отступ."""
    W, H = t.size; px = t.load()
    def row(y): return sum(near_white(px[x, y]) for x in range(0, W, 3)) / len(range(0, W, 3)) > 0.85
    def col(x): return sum(near_white(px[x, y]) for y in range(0, H, 3)) / len(range(0, H, 3)) > 0.85
    top = 0
    while top < H // 4 and row(top): top += 1
    bot = H - 1
    while bot > H * 3 // 4 and row(bot): bot -= 1
    left = 0
    while left < W // 4 and col(left): left += 1
    right = W - 1
    while right > W * 3 // 4 and col(right): right -= 1
    t = t.crop((left, top, right + 1, bot + 1))
    t = cut_floor_band(t)
    s = min(t.size)          # к квадрату по центру
    return t.crop(((t.width - s) // 2, (t.height - s) // 2, (t.width - s) // 2 + s, (t.height - s) // 2 + s))

shutil.rmtree(TMP, ignore_errors=True); os.makedirs(TMP, exist_ok=True)
names = []
for f in sorted(glob.glob(RAW + '/steps_*.png')):
    rid = os.path.basename(f)[6:-4]
    j = jobs.get(rid)
    if not j or (not ALL and os.path.exists(f'{OUT}/{rid}-1.webp') and os.path.getsize(f'{OUT}/{rid}-1.webp') > 0 and Image.open(f'{OUT}/{rid}-1.webp').width == SIZE):
        continue
    im = Image.open(f).convert('RGB')
    xs = cuts(im, 0, j['cols']); ys = cuts(im, 1, j['rows']); k = 0
    for r in range(j['rows']):
        for c in range(j['cols']):
            k += 1
            if k > j['n']: break
            trim_strips(im.crop((xs[c], ys[r], xs[c + 1], ys[r + 1]))).save(f'{TMP}/{rid}-{k}.png')
            names.append(f'{rid}-{k}')
print('panels', len(names))
if names:
    up = TMP + '/up'; os.makedirs(up, exist_ok=True)
    subprocess.run([ESRGAN, '-i', TMP, '-o', up, '-n', 'realesrgan-x4plus-anime', '-s', '4', '-f', 'png'], check=True, capture_output=True)
    for n in names:
        u = Image.open(f'{up}/{n}.png').convert('RGB')
        # по краю панели после увеличения остаётся 1–2 px светлой кромки от просвета сетки — срезаем 1,5% со всех сторон
        m = round(u.width * 0.015)
        u.crop((m, m, u.width - m, u.height - m)).resize((SIZE, SIZE), Image.LANCZOS).save(f'{OUT}/{n}.webp', quality=82, method=6)
print('done')
