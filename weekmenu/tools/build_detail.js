// Собирает подробные рецепты из detail/*.json в recipes-detail.js (веб/APK) и details.json (iOS) и проверяет их.
//   node tools/build_detail.js
//
// Формат detail/NN.json: { "<id рецепта>": { "ru": D, "en": D, "de": D } }, где D:
//   prep:  [[ключ продукта или "", "как подготовить"], ...]   — граммовка подставится сама
//   steps: [{ t: "текст", sub?: ["подшаг", ...], fire?: "min|low|mid|midhigh|high",
//             ok?: "признак готовности", why?: "пояснение", par?: "что сделать параллельно" }, ...]
//   fix?:  "если что-то пошло не так", swap?: "чем заменить"
// В текстах можно писать:
//   {Q ключ}       — количество продукта из рецепта на выбранные порции;  {Q ключ 0.5} — половина
//   {ML 100}       — 100 мл на одну базовую порцию, пересчитается;        {G 50} — граммы так же
//   {BOIL 10} и др. — метки приборов, как в обычных шагах (из них же берётся таймер)
const fs = require('fs'), path = require('path'), vm = require('vm');
const ROOT = path.join(__dirname, '..');
const DIR = path.join(ROOT, 'detail');
const NATIVE = path.join(ROOT, '..', 'weekmenu-ios-native', 'WeekMenu', 'Resources', 'Data', 'details.json');

const ctx = {window: {}}; ctx.window.window = ctx.window; vm.createContext(ctx.window);
['ingredients.js', 'recipes.js', 'recipes-wikibooks.js'].forEach(f => vm.runInContext(fs.readFileSync(path.join(ROOT, f), 'utf8'), ctx.window));
const RECIPES = {}; ctx.window.RECIPES.forEach(r => { RECIPES[r.id] = r; });
const OPS = new Set(['BAKE', 'AIR', 'GRILL', 'FRY', 'BOIL', 'STEW', 'STEAM', 'BLEND', 'PUREE', 'TOAST']);
const FIRE = new Set(['min', 'low', 'mid', 'midhigh', 'high']);

const all = {}, errors = [];
const files = fs.existsSync(DIR) ? fs.readdirSync(DIR).filter(f => f.endsWith('.json')).sort() : [];
for (const f of files) {
  let data;
  try { data = JSON.parse(fs.readFileSync(path.join(DIR, f), 'utf8')); } catch (e) { errors.push(`${f}: не JSON — ${e.message}`); continue; }
  for (const [id, langs] of Object.entries(data)) {
    const r = RECIPES[id];
    if (!r) { errors.push(`${f}: нет рецепта ${id}`); continue; }
    if (all[id]) errors.push(`${f}: ${id} уже есть в другом файле`);
    const keys = new Set(r.ingr.split(',').map(s => s.trim().split(/\s+/)[0]).filter(Boolean));
    const counts = {};
    for (const L of ['ru', 'en', 'de']) {
      const d = langs[L];
      if (!d) { errors.push(`${id}: нет языка ${L}`); continue; }
      if (!Array.isArray(d.steps) || !d.steps.length) { errors.push(`${id}/${L}: нет шагов`); continue; }
      counts[L] = [d.steps.length, (d.prep || []).length];
      const texts = [];
      (d.prep || []).forEach(([k, t]) => { if (k && !keys.has(k)) errors.push(`${id}/${L}: в подготовке продукт ${k}, которого нет в рецепте`); texts.push(t); });
      d.steps.forEach((s, i) => {
        if (typeof s.t !== 'string' || !s.t) errors.push(`${id}/${L}: шаг ${i + 1} без текста`);
        if (s.fire && !FIRE.has(s.fire)) errors.push(`${id}/${L}: шаг ${i + 1}: огонь «${s.fire}»`);
        texts.push(s.t, ...(s.sub || []), s.ok, s.why, s.par, s.tool, s.warn);
      });
      texts.push(d.fix, d.swap);
      texts.filter(Boolean).forEach(t => {
        for (const m of t.matchAll(/\{([A-Z]+)([^}]*)\}/g)) {
          const [op, args] = [m[1], m[2].trim().split(/\s+/).filter(Boolean)];
          if (op === 'Q') { if (!keys.has(args[0])) errors.push(`${id}/${L}: {Q ${args[0]}} — нет в рецепте`); }
          else if (op === 'ML' || op === 'G') { if (!(+args[0] > 0)) errors.push(`${id}/${L}: {${op}} без числа`); }
          else if (!OPS.has(op)) errors.push(`${id}/${L}: неизвестная метка {${op}}`);
        }
      });
    }
    if (counts.ru && ['en', 'de'].some(L => counts[L] && (counts[L][0] !== counts.ru[0] || counts[L][1] !== counts.ru[1])))
      errors.push(`${id}: число шагов/подготовки разное в языках ${JSON.stringify(counts)}`);
    all[id] = langs;
  }
}
fs.writeFileSync(path.join(ROOT, 'recipes-detail.js'), '/* Сгенерировано tools/build_detail.js из detail/*.json: подробные рецепты. */\nwindow.RXD = ' + JSON.stringify(all) + ';\n');
fs.writeFileSync(NATIVE, JSON.stringify(all));
console.log(`подробных рецептов: ${Object.keys(all).length} из ${Object.keys(RECIPES).length}`);
if (errors.length) { console.log('ОШИБКИ:\n' + errors.join('\n')); process.exitCode = 1; }
