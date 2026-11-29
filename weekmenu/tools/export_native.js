// Выгружает данные веб-версии в JSON для нативного iOS-приложения.
//   node tools/export_native.js <папка_для_json>
// Берёт продукты, рецепты, цены, еду из заведений и переводы (ru/en/de) прямо из js-файлов веб-версии.
const fs = require('fs'), path = require('path'), vm = require('vm');
const ROOT = path.join(__dirname, '..');
const OUT = process.argv[2] || path.join(ROOT, '..', 'weekmenu-ios-native', 'WeekMenu', 'Resources', 'Data');
const FILES = ['ingredients.js', 'recipes.js', 'recipes-wikibooks.js', 'prices.js', 'recipes-en.js', 'recipes-de.js', 'i18n.js'];

function load(lang){
  const store = {'weekmenu.lang': lang};
  const doc = { documentElement:{}, body:null, title:'', addEventListener(){}, createTreeWalker(){ return {nextNode(){return null;}}; }, querySelectorAll(){ return []; } };
  const w = { localStorage:{ getItem:k=>store[k]||null, setItem(){} }, navigator:{language:lang}, document:doc,
              MutationObserver: class { observe(){} }, location:{reload(){}} };
  w.window = w;
  vm.createContext(w);
  FILES.forEach(f => vm.runInContext(fs.readFileSync(path.join(ROOT, f), 'utf8'), w, {filename:f}));
  return w;
}
const L = {ru:load('ru'), en:load('en'), de:load('de')};
const tri = get => ({ru:get(L.ru), en:get(L.en), de:get(L.de)});

// продукты
const ingredients = Object.keys(L.ru.ING).map(k => { const d = L.ru.ING[k];
  return {key:k, name:tri(w=>w.ING[k][0]), kcal:d[1], p:d[2], f:d[3], c:d[4], cat:d[5],
          unitG:d[6]||0, unit:d[7]||'', tags:(d[8]||'').split(' ').filter(Boolean)}; });
const categories = {}; Object.keys(L.ru.CATS).forEach(k => categories[k] = tri(w=>w.CATS[k]));

// рецепты: шаги на языке берём, только если перевод совпал по числу шагов (как в веб-версии)
const recipes = L.ru.RECIPES.map((r, i) => {
  const en = L.en.RECIPES[i], de = L.de.RECIPES[i];
  if(en.id !== r.id || de.id !== r.id) throw new Error('порядок рецептов разошёлся: ' + r.id);
  const ingr = r.ingr.split(',').map(s=>s.trim()).filter(Boolean).map(s=>{ const [k,g]=s.split(/\s+/); return {k, g:+g||0}; });
  const o = {id:r.id, meal:r.meal, cuisine:r.cuisine, time:r.time, keeps:r.keeps, art:r.art, ingr,
             name:{ru:r.name, en:en.name, de:de.name}, desc:{ru:r.desc, en:en.desc, de:de.desc},
             steps:{ru:r.steps, en:en.steps, de:de.steps}};
  if(r.src) o.src = r.src;
  return o;
});
const takeaway = L.ru.OUT_RECIPES.map((r, i) => ({id:r.id, meal:r.meal, cuisine:r.cuisine,
  name:{ru:r.name, en:L.en.OUT_RECIPES[i].name, de:L.de.OUT_RECIPES[i].name},
  desc:{ru:r.desc, en:L.en.OUT_RECIPES[i].desc, de:L.de.OUT_RECIPES[i].desc},
  kcal:r.out.kcal, p:r.out.p, f:r.out.f, c:r.out.c, tags:r.out.tags, price:r.out.price}));

// цены
const countries = {}; Object.keys(L.ru.COUNTRIES).forEach(k => { const c = L.ru.COUNTRIES[k];
  countries[k] = {cur:c.cur, name:{ru:c.name, en:L.en.T(c.name), de:L.de.T(c.name)}}; });
const prices = {countries, prices:L.ru.PRICES};

// словарь интерфейса: русская строка → en/de (массив W из i18n.js)
const src = fs.readFileSync(path.join(ROOT, 'i18n.js'), 'utf8');
const wText = src.slice(src.indexOf('const W = ['), src.indexOf('const D = Object.create(null);'));
const W = vm.runInNewContext(wText.replace('const W =', 'W =') + '; W', {W:null});
const strings = {}; W.forEach(([ru, en, de]) => { strings[ru] = {en, de}; });

fs.mkdirSync(OUT, {recursive:true});
const put = (n, o) => fs.writeFileSync(path.join(OUT, n), JSON.stringify(o, null, 1));
put('ingredients.json', ingredients); put('categories.json', categories); put('recipes.json', recipes);
put('takeaway.json', takeaway); put('prices.json', prices); put('strings.json', strings);
console.log('готово:', OUT, '| продуктов', ingredients.length, '| рецептов', recipes.length, '| строк', W.length);
