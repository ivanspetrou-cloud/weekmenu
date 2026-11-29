// Проверка библиотеки рецептов: node tools/validate.js
// Грузит ingredients.js, art.js и все recipes*.js из корня, проверяет ключи, метки приборов, картинки и считает КБЖУ.
const fs = require('fs'), path = require('path'), vm = require('vm');
const root = path.join(__dirname, '..');
const ctx = { window: {}, encodeURIComponent, console };
ctx.window = ctx; vm.createContext(ctx);
const load = f => vm.runInContext(fs.readFileSync(path.join(root, f), 'utf8'), ctx, { filename: f });
load('ingredients.js'); load('art.js');
const recFiles = fs.readdirSync(root).filter(f => /^recipes.*\.js$/.test(f)).sort((a,b)=>a==='recipes.js'?-1:b==='recipes.js'?1:a.localeCompare(b));
recFiles.forEach(load);
const { ING, RECIPES, ART_ITEMS, ART_GARNISH } = ctx;
const OPS = { BAKE:2, AIR:2, GRILL:1, FRY:1, BOIL:1, STEW:1, STEAM:1, BLEND:0, PUREE:0, TOAST:0 };
const CUIS = ['home','ita','asia','med','mex','ind','geo','mid','fr','ame','eu'];
const VESSELS = ['plate','bowl','soup','pan','board','glass','jar','pizza'];
const errors = [], warns = [], ids = new Set();
for (const r of RECIPES) {
  const e = m => errors.push(`${r.id}: ${m}`), w = m => warns.push(`${r.id}: ${m}`);
  if (!/^[a-z0-9-]+$/.test(r.id)) e('id только латиница, цифры и дефис');
  if (ids.has(r.id)) e('id повторяется'); ids.add(r.id);
  if (!r.name || r.name.length > 70) e('название пустое или длиннее 70 символов');
  if (!/^[blds]+$/.test(r.meal)) e(`meal "${r.meal}" — только буквы b l d s`);
  if (!CUIS.includes(r.cuisine)) e(`cuisine "${r.cuisine}" не из списка`);
  if (!(r.time > 0 && r.time <= 180)) e('time вне 1–180');
  if (!(r.keeps >= 0 && r.keeps <= 30)) e('keeps вне 0–30');
  const [vessel, base, items, garn] = String(r.art).split('|');
  if (!VESSELS.includes(vessel)) e(`art: посуда "${vessel}"`);
  if (base && !/^#[0-9A-Fa-f]{6}$/.test(base)) e(`art: основа "${base}" не hex`);
  (items||'').split(',').filter(Boolean).forEach(x => { if (!ART_ITEMS.includes(x)) e(`art: нет картинки "${x}"`); });
  (garn||'').split(',').filter(Boolean).forEach(x => { if (!ART_GARNISH.includes(x)) e(`art: нет посыпки "${x}"`); });
  let kcal = 0, p = 0;
  for (const part of r.ingr.split(',').map(s => s.trim()).filter(Boolean)) {
    const [k, g] = part.split(/\s+/);
    if (!ING[k]) { e(`нет ингредиента "${k}" в ingredients.js`); continue; }
    if (g !== undefined && !(+g >= 0)) e(`граммы "${g}" у ${k}`);
    if (g === undefined && ING[k][1] > 30 && k !== 'oil') w(`${k} без граммов (будет «по вкусу», в калории не попадёт)`);
    kcal += ING[k][1] * (+g || 0) / 100; p += ING[k][2] * (+g || 0) / 100;
  }
  if (!Array.isArray(r.steps) || r.steps.length < 1 || r.steps.length > 10) e('шагов должно быть 1–10');
  (r.steps||[]).forEach(s => { for (const m of s.matchAll(/\{([A-Z]+)([^}]*)\}/g)) {
    const n = OPS[m[1]]; const args = m[2].trim().split(/\s+/).filter(Boolean);
    if (n === undefined) e(`неизвестная метка {${m[1]}}`); else if (args.length !== n || args.some(a => !/^\d+$/.test(a))) e(`метка {${m[1]}${m[2]}} — нужно чисел: ${n}`);
  }});
  const main = /[ld]/.test(r.meal), b = r.meal.includes('b');
  const [lo, hi] = main ? [250, 800] : b ? [180, 600] : [60, 350];
  if (kcal < lo || kcal > hi) w(`калорийность порции ${Math.round(kcal)} ккал выглядит странно для этого приёма пищи`);
  if (r.src && !(r.src.url && /^https:\/\//.test(r.src.url))) e('src.url должен начинаться с https://');
  r._k = Math.round(kcal); r._p = Math.round(p);
}
console.log(`Рецептов: ${RECIPES.length} (файлы: ${recFiles.join(', ')})`);
if (process.argv.includes('--table')) RECIPES.forEach(r => console.log(`${r.id.padEnd(28)} ${String(r._k).padStart(4)} ккал  ${String(r._p).padStart(3)} г белка  ${r.meal}`));
warns.forEach(x => console.log('⚠ ' + x));
errors.forEach(x => console.log('✗ ' + x));
console.log(errors.length ? `Ошибок: ${errors.length}` : 'Ошибок нет');
process.exit(errors.length ? 1 : 0);
