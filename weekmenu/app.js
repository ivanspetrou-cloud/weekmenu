/* Меню на неделю — приложение */
(function(){
'use strict';
const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
const $ = s => document.querySelector(s);
const esc = s => String(s==null?'':s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const DEC = window.DEC || ',';
const nf = n => Math.round(n).toLocaleString(window.LOCALE || 'ru-RU');
const clamp = (v,a,b) => Math.max(a, Math.min(b, v));
const round05 = v => Math.round(v*20)/20;
const fmtMult = v => String(round05(v)).replace('.',DEC);
function rngF(seed){let a=seed>>>0;return()=>{a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};}

/* ───────── приборы и операции ───────── */
const DEV = [
 ['stove','Плита','конфорки, сковорода, кастрюли'],
 ['oven','Духовка','запекание, противень'],
 ['airfryer','Аэрогриль','или аэрофритюрница'],
 ['microwave','Микроволновка','разогрев'],
 ['multicooker','Мультиварка','или скороварка'],
 ['steamer','Пароварка','готовка на пару'],
 ['blender','Блендер','стационарный, для смузи'],
 ['handblender','Погружной блендер','для супов-пюре'],
 ['grillpan','Гриль-сковорода','или электрогриль'],
 ['toaster','Тостер','для хлеба'],
];
const DEV_GEN = {stove:'плиты',oven:'духовки',airfryer:'аэрогриля',microwave:'микроволновки',multicooker:'мультиварки',steamer:'пароварки',blender:'блендера',handblender:'погружного блендера',grillpan:'гриль-сковороды',toaster:'тостера'};
const DEV_NOM = {stove:'плита',oven:'духовка',airfryer:'аэрогриль',microwave:'микроволновка',multicooker:'мультиварка',steamer:'пароварка',blender:'блендер',handblender:'погружной блендер',grillpan:'гриль-сковорода',toaster:'тостер'};
const ICON = {
 stove:'<rect x="6" y="8" width="36" height="32" rx="5"/><circle cx="16" cy="18" r="4.5"/><circle cx="32" cy="18" r="4.5"/><circle cx="16" cy="30" r="4.5"/><circle cx="32" cy="30" r="4.5"/>',
 oven:'<rect x="6" y="6" width="36" height="36" rx="5"/><rect x="12" y="18" width="24" height="17" rx="3"/><circle cx="14" cy="12" r="1.8"/><circle cx="21" cy="12" r="1.8"/><path d="M30 12h6"/>',
 airfryer:'<path d="M12 10c0-3 3-4 12-4s12 1 12 4v26c0 4-4 6-12 6s-12-2-12-6z"/><path d="M12 24h24"/><path d="M20 30h8"/><circle cx="24" cy="15" r="3"/>',
 microwave:'<rect x="4" y="10" width="40" height="28" rx="4"/><rect x="9" y="15" width="22" height="18" rx="2"/><circle cx="38" cy="19" r="2.2"/><path d="M36 28h4"/>',
 multicooker:'<path d="M8 20h32v14c0 5-5 8-16 8s-16-3-16-8z"/><path d="M6 20c2-7 9-11 18-11s16 4 18 11z"/><path d="M20 9h8"/>',
 steamer:'<path d="M10 16h28v8H10zM10 24h28v8H10z"/><path d="M8 32h32v4c0 3-3 5-16 5S8 39 8 36z"/><path d="M18 11c0-2 2-2 2-4M28 11c0-2 2-2 2-4"/>',
 blender:'<path d="M14 6h20l-3 24H17z"/><rect x="13" y="30" width="22" height="12" rx="3"/><circle cx="24" cy="36" r="2"/><path d="M19 14h10"/>',
 handblender:'<rect x="19" y="4" width="10" height="20" rx="4"/><path d="M22 24h4v12h-4z"/><path d="M16 36h16l-3 6h-10z"/>',
 grillpan:'<rect x="5" y="12" width="28" height="24" rx="5"/><path d="M33 24h11"/><path d="M11 18l16 12M11 26l10 8M17 14l12 9"/>',
 toaster:'<rect x="6" y="18" width="36" height="22" rx="6"/><path d="M15 18v-9h8v9M25 18v-9h8v9"/><path d="M40 26h4"/>',
};
const icon = k => `<svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICON[k]}</svg>`;
const OPS = {
 BAKE:{dev:['oven','airfryer'],t:{oven:(t,m)=>`запекай в духовке при ${t} °C ${m} мин`,airfryer:(t,m)=>`готовь в аэрогриле при ${t-20} °C ${Math.round(m*.75)} мин`}},
 AIR:{dev:['airfryer','oven'],t:{airfryer:(t,m)=>`готовь в аэрогриле при ${t} °C ${m} мин, на середине переверни`,oven:(t,m)=>`запекай в духовке на решётке при ${+t+20} °C ${Math.round(m*1.4)} мин, на середине переверни`}},
 GRILL:{dev:['grillpan','airfryer','stove','oven'],t:{grillpan:m=>`обжаривай на гриль-сковороде ${m} мин, переворачивая`,airfryer:m=>`готовь в аэрогриле при 200 °C ${+m+2} мин, на середине переверни`,stove:m=>`обжаривай на сковороде с каплей масла ${m} мин, переворачивая`,oven:m=>`запекай в духовке в режиме гриля ${+m+5} мин, на середине переверни`}},
 FRY:{dev:['stove','multicooker'],t:{stove:m=>`готовь на сковороде на среднем огне ${m} мин`,multicooker:m=>`готовь в мультиварке в режиме «Жарка» ${+m+2} мин`}},
 BOIL:{dev:['stove','multicooker'],t:{stove:m=>`вари на плите ${m} мин`,multicooker:m=>`вари в мультиварке в режиме «Варка» ${+m+5} мин`}},
 STEW:{dev:['stove','multicooker','oven'],t:{stove:m=>`туши под крышкой на слабом огне ${m} мин`,multicooker:m=>`туши в мультиварке в режиме «Тушение» ${+m+10} мин`,oven:m=>`томи в духовке под крышкой или фольгой при 180 °C ${+m+10} мин`}},
 STEAM:{dev:['steamer','multicooker','stove'],t:{steamer:m=>`готовь в пароварке ${m} мин`,multicooker:m=>`готовь в мультиварке в режиме «На пару» ${m} мин`,stove:m=>`готовь на пару: дуршлаг над кипящей водой, под крышкой ${+m+2} мин`}},
 BLEND:{dev:['blender','handblender'],t:{blender:()=>`измельчи в блендере до однородности`,handblender:()=>`измельчи погружным блендером до однородности`}},
 PUREE:{dev:['handblender','blender'],t:{handblender:()=>`пюрируй погружным блендером прямо в кастрюле`,blender:()=>`перелей в блендер и пюрируй частями, заполняя чашу не больше чем наполовину`}},
 TOAST:{dev:['toaster','airfryer','stove','oven'],t:{toaster:()=>`подсуши хлеб в тостере`,airfryer:()=>`подсуши хлеб в аэрогриле при 190 °C 3–4 мин`,stove:()=>`подсуши хлеб на сухой сковороде по 1–2 мин с каждой стороны`,oven:()=>`подсуши хлеб в духовке при 200 °C 5 мин`}},
};
const OP_RE = /\{([A-Z]+)([^}]*)\}/g;
function devFor(op, kit){ const o=OPS[op]; return o ? o.dev.find(d=>kit[d]) : null; }
/* Если шаг уже называет действие («Обжарь лук. {FRY 5}») и прибор основной, фраза прибора его не повторяет:
   вместо неё короткая подпись «— 5 мин» («— 190 °C, 35 мин» для духовки). */
const ACT_ROOTS = {FRY:['обжар','жар','fry','brown','sear','sauté','saute','brat','röst'],BOIL:['вари','отвар','кипят','boil','simmer','cook','koch','gar','köchel'],
  STEW:['туши','томи','simmer','braise','stew','schmor','köchel','dünst'],BAKE:['запек','выпек','bake','roast','back'],AIR:['аэрогрил','запек','air fr','airfr','heißluft','bake','back'],
  STEAM:['пару','steam','dampf','dämpf'],GRILL:['гриль','обжар','grill'],BLEND:['измельч','пюрир','блендер','blend','purée','puree','pürier','mix'],
  PUREE:['пюрир','блендер','измельч','blend','purée','puree','pürier','mix'],TOAST:['подсуш','тост','toast','röst']};
function opRedundant(op, d, text){ const o=OPS[op]; if(!o || o.dev[0]!==d) return false;
  const p = text.replace(/\{[A-Z]+[^}]*\}/g,' ').toLowerCase(); return (ACT_ROOTS[op]||[]).some(x=>p.includes(x)); }
function opCompact(op, a){ const a0=+a[0]||0, a1=+a[1]||0;
  if(op==='BAKE'||op==='AIR') return a0&&a1 ? `${a0}\u00A0°C, ${a1}\u00A0мин` : '';
  if(['FRY','BOIL','STEW','STEAM','GRILL'].includes(op)) return a0 ? `${a0}\u00A0мин` : '';
  return ''; }
// точка после метки, если за ней начинается новое предложение
const stopAfter = (text, from, to, html) => { const b = text.slice(0, from).trim();
  return (!b || /[.!?]$/.test(b)) && !/[.!?…]\s*$/.test(html) && /^\s+\p{Lu}/u.test(text.slice(to)) ? '.' : ''; };
const attachCompact = (html, c) => html.replace(/\s*\.?\s*$/, '') + (c ? ' — ' + c : '');
function renderStep(text, kit){
  let html = '', last = 0, m; const chips = []; OP_RE.lastIndex = 0;
  while((m = OP_RE.exec(text))){
    html += esc(text.slice(last, m.index));
    const op = OPS[m[1]], args = m[2].trim().split(/\s+/).filter(Boolean);
    const d = devFor(m[1], kit) || (op && op.dev[0]);
    const fl = window.OPS_L && OPS_L[m[1]] && OPS_L[m[1]][d];
    if(op && opRedundant(m[1], d, text)){ html = attachCompact(html, opCompact(m[1], args)); html += stopAfter(text, m.index, m.index + m[0].length, html); last = m.index + m[0].length; continue; }
    let t = op ? (fl || op.t[d])(...args) : '';
    const before = text.slice(0, m.index).trim();
    if(!before || /[.!?]$/.test(before)) t = t.charAt(0).toUpperCase() + t.slice(1);
    html += esc(t); html += stopAfter(text, m.index, m.index + m[0].length, html);
    if(op && d !== op.dev[0]) chips.push(`<span class="dev">вместо ${DEV_GEN[op.dev[0]]}</span>`);
    last = m.index + m[0].length;
  }
  html += esc(text.slice(last));
  html = html.trim();
  if(!/[.!?…»)]$/.test(html)) html += '.';
  return html + (chips.length ? ' ' + chips.join(' ') : '');
}
function reheatText(kit){
  if(kit.microwave) return 'разогрей в микроволновке 2–3 минуты';
  if(kit.airfryer) return 'разогрей в аэрогриле при 160 °C 5–6 минут';
  if(kit.oven) return 'разогрей в духовке при 170 °C 10 минут под фольгой';
  return 'разогрей на сковороде под крышкой с ложкой воды';
}

/* ───────── рецепты: расчёт КБЖУ и свойств ───────── */
const CUIS = {home:'Домашняя',ita:'Итальянская',asia:'Азиатская',med:'Средиземноморская',mex:'Мексиканская',ind:'Индийская',geo:'Грузинская',mid:'Ближневосточная',fr:'Французская',ame:'Американская',eu:'Европейская'};
const SLOT = {b:'Завтрак',l:'Обед',d:'Ужин',s:'Перекус'};
const SLOTS = ['b','l','d','s'];
const CLS = {light:'Лёгкое',mid:'Умеренное',heavy:'Сытное'};
const VEG = new Set(['veg','fruit']);
let RX = {};
/* Примерный вес готового блюда на 1 порцию: крупы и сухие бобовые набухают, мясо и овощи ужариваются, в суп доливают воду */
const SWELL = {rice:3, arborio:2.5, buckwheat:2.6, bulgur:2.5, quinoa:2.8, couscous:2.4, millet:3, pasta:2.2, spaghetti:2.2, lasagna:2, noodles:2.2, ricenoodles:2.2, barley:3, cornmeal:3, lentils:2.5, greenlentils:2.5, splitpeas:2.5};
function cookedWeight(rec, ingr, ops){
  const heat = ops.some(o=>o!=='BLEND'&&o!=='PUREE'), wet = ops.some(o=>o==='BOIL'||o==='STEW'||o==='STEAM');
  let w = 0;
  ingr.forEach(({k,g})=>{ const c=ING[k][5];
    w += g * (wet && SWELL[k] ? SWELL[k] : heat && (c==='meat'||c==='fish') ? .75 : heat && c==='veg' ? .85 : 1); });
  if(rec.art.startsWith('soup')) (rec.steps_ru || rec.steps).forEach(st=>{ const re=/(\d+)\s*мл\s+(?:кипящей\s+|горячей\s+|холодной\s+)?(?:воды|бульона)/g; let m; while((m=re.exec(st))) w += +m[1]; });
  return Math.round(w);
}
function prep(rec){
  if(rec.out){ const o=rec.out; return Object.assign({}, rec, {I:[], steps:[], kcal:o.kcal, p:o.p, f:o.f, c:o.c, veg:0, tags:o.tags.slice(), ops:[], cls:o.kcal<400?'light':o.kcal<=600?'mid':'heavy', soup:false, wt:0}); }
  const ingr = rec.ingr.split(',').map(s=>s.trim()).filter(Boolean).map(s=>{const [k,g]=s.split(/\s+/);return {k, g:+g||0};}).filter(x=>ING[x.k]);
  let kcal=0,p=0,fa=0,c=0,veg=0; const tags=new Set();
  ingr.forEach(({k,g})=>{const d=ING[k];kcal+=d[1]*g/100;p+=d[2]*g/100;fa+=d[3]*g/100;c+=d[4]*g/100;if(VEG.has(d[5]))veg+=g;(d[8]||'').split(' ').filter(Boolean).forEach(t=>tags.add(t));});
  const ops = new Set(); rec.steps.forEach(s=>{let m;OP_RE.lastIndex=0;while((m=OP_RE.exec(s)))ops.add(m[1]);});
  const main = /[ld]/.test(rec.meal) ? 'main' : rec.meal.includes('b') ? 'b' : 's';
  const th = main==='main'?[400,600]:main==='b'?[300,450]:[150,250];
  const cls = kcal<th[0]?'light':kcal<=th[1]?'mid':'heavy';
  return Object.assign({}, rec, {I:ingr, kcal:Math.round(kcal), p:Math.round(p), f:Math.round(fa), c:Math.round(c), veg, tags:[...tags], ops:[...ops], cls, soup:rec.art.startsWith('soup'), wt:cookedWeight(rec, ingr, [...ops])});
}
function indexRecipes(){ RX = {}; RECIPES.concat(window.OUT_RECIPES||[], S.custom||[]).forEach(r=>{ try{ RX[r.id]=prep(r); }catch(e){} }); }
const missingDev = (r, kit) => r.ops.filter(op=>!devFor(op, kit));
const okFor = (r, p) => !r.tags.some(t => (p.exclude||[]).includes(t));
/* оценки: 1 — нравится, -1 — не нравится (для этого человека блюдо не подбираем) */
const V = (pid, rid) => ((S.votes||{})[pid]||{})[rid]||0;
const okEat = (r, p) => okFor(r,p) && V(p.id,r.id)!==-1;
const likers = r => S.people.filter(p=>V(p.id,r.id)===1);
// совпадение — блюдо нравится всем, кто его ест, и таких хотя бы двое:
// если второй человек это не ест, один лайк совпадением не считается
const isMatch = r => { const e=S.people.filter(p=>okFor(r,p)); return e.length>=Math.min(2,S.people.length) && e.every(p=>V(p.id,r.id)===1); };
function setVote(pid, rid, v){ S.votes=S.votes||{}; const m=S.votes[pid]=S.votes[pid]||{}; if(v) m[rid]=v; else delete m[rid]; save(); }
const okId = (r, id) => { const p = S.people.find(x=>x.id===id); return !p || okEat(r,p); };
const okIdBase = (r, id) => { const p = S.people.find(x=>x.id===id); return !p || okFor(r,p); };
const whoCant = r => S.people.filter(p=>!okFor(r,p));
const peopleOf = b => S.people.filter(p => !b.who || b.who.includes(p.id));
function available(ignoreVotes){
  const kit = S.kitchen, maxT = S.prefs.maxTime;
  return Object.values(RX).filter(r => !r.out && !missingDev(r,kit).length && r.time<=maxT && S.people.some(p=>ignoreVotes?okFor(r,p):okEat(r,p)));
}

/* ───────── калории ───────── */
const ACT = [[1.2,'Сидячий образ жизни','офис, почти без спорта'],[1.375,'Лёгкая активность','прогулки, 1–3 тренировки в неделю'],[1.55,'Средняя активность','3–5 тренировок или работа на ногах'],[1.725,'Высокая активность','6–7 тренировок или физический труд'],[1.9,'Очень высокая','спорт дважды в день']];
const GOALS = [['intense','Интенсивное похудение',.75,'Быстрый результат, держать не дольше 4–6 недель'],['loss','Похудение',.82,'Стабильный темп, без жёстких ограничений'],['gentle','Похудение и баланс',.9,'Мягко, почти незаметно для режима'],['balance','Баланс',1,'Поддерживать вес и есть разнообразно']];
const numOf = v => v===''||v==null ? null : +v;
const ageIssue = v => { const a=numOf(v); return a==null||(a>=10&&a<=100) ? null : 'Возраст — от 10 до 100 лет'; };
const hIssue = v => { const a=numOf(v); return a==null||(a>=120&&a<=230) ? null : 'Рост — от 120 до 230 см'; };
const wIssue = v => { const a=numOf(v); return a==null||(a>=30&&a<=300) ? null : 'Вес — от 30 до 300 кг'; };
const rangeIssue = p => ageIssue(p.age)||hIssue(p.h)||wIssue(p.w);
const personOk = p => (p.sex==='m'||p.sex==='f') && p.age>=10 && p.age<=100 && p.h>=120 && p.h<=230 && p.w>=30 && p.w<=300;
function calc(p, goalKey){
  if(!personOk(p)) return null;
  const bmr = 10*p.w + 6.25*p.h - 5*p.age + (p.sex==='m'?5:-161);
  const tdee = bmr*p.act;
  const g = GOALS.find(x=>x[0]===(goalKey||p.goal)) || GOALS[3];
  const minor = p.age < 18;
  const factor = minor ? 1 : g[2];
  const floor = p.sex==='m' ? 1500 : 1200;
  let kcal = Math.max(tdee*factor, factor<1 ? Math.max(floor, tdee-1000) : 0);
  kcal = Math.round(kcal/10)*10;
  const bmi = p.w/((p.h/100)**2);
  const refW = Math.min(p.w, 27*(p.h/100)**2);
  const prot = Math.round(refW*({intense:2,loss:1.8,gentle:1.6,balance:1.4}[g[0]]));
  const perWeek = (tdee-kcal)*7/7700;
  return {bmr:Math.round(bmr), tdee:Math.round(tdee), kcal, prot, bmi, perWeek, minor};
}
function shares(){
  const base = {b:.25,l:.35,d:.3,s:.1}, m = S.prefs.meals; let sum=0; SLOTS.forEach(s=>{if(m[s])sum+=base[s];});
  const o={}; SLOTS.forEach(s=>o[s]=m[s]?base[s]/sum:0); return o;
}
function multBase(p, r, slot){ const c=calc(p); if(!c||!r) return 1; if(r.out) return 1; return clamp(round05(c.kcal*shares()[slot]/Math.max(60,r.kcal)), .5, 2.5); }
/* еда из заведения — фиксированная порция; чтобы неделя осталась в норме, остальные порции этого человека чуть меняются */
function weekFactor(p, plan){
  if(!plan || !plan.batches.some(b=>RX[b.rid] && RX[b.rid].out && b.eat.length)) return 1;
  const c=calc(p); if(!c) return 1;
  let out=0, rest=0;
  plan.batches.forEach(b=>{ const r=RX[b.rid]; if(!r || (b.who && !b.who.includes(p.id))) return; b.eat.forEach(([,s])=>{ if(r.out) out+=r.kcal; else rest+=r.kcal*multBase(p,r,s); }); });
  return rest ? clamp((c.kcal*7 - out)/rest, .75, 1.1) : 1;
}
function mult(p, r, slot, plan){ const b=multBase(p,r,slot); if(!r || r.out) return b; const f=weekFactor(p, plan===undefined ? S.plan : plan); return f===1 ? b : clamp(round05(b*f), .5, 2.5); }

/* ───────── цены ───────── */
const CIDX = {de:0, ru:1, it:2};
const country = () => (S.prefs && CIDX[S.prefs.country]!=null) ? S.prefs.country : (window.LANG==='ru' ? 'ru' : 'de');
const priceKg = k => { const p=(window.PRICES||{})[k]; return p ? p[CIDX[country()]] : 0; };
function costPortion(r){ if(!r) return 0; if(r.out) return r.out.price[CIDX[country()]]; return r.I.reduce((a,{k,g})=>a+g/1000*priceKg(k),0); }
function money(v, approx){ const ru = country()==='ru';
  const t = ru ? nf(v>=1000 ? Math.round(v/50)*50 : Math.round(v/10)*10)+' ₽' : (v>=20 || Math.abs(v-Math.round(v))<.05 ? nf(v) : (Math.round(v*10)/10).toFixed(2).replace('.',DEC))+' €';
  return (approx?'≈ ':'')+t; }
const FF_HOME = new Set(['home-burger','tortilla-pizza','shawarma','quesadilla','wb-sloppy-joes','wb-chicken-gyros','wb-nachos','wb-general-tso','wb-loco-moco','wb-tuna-melt','wb-tonkatsu','wb-sweet-sour-pork']);

/* ───────── состояние и синхронизация ───────── */
const CLIENT = Math.random().toString(36).slice(2,8);
// локальная дата YYYY-MM-DD (toISOString даёт UTC и ночью ошибается на день)
const ymd = d => `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;
const todayYmd = (plus=0) => { const d=new Date(); d.setHours(12,0,0,0); d.setDate(d.getDate()+plus); return ymd(d); };
const nextMonday = () => { const d=new Date(); d.setHours(12,0,0,0); const k=(8-d.getDay())%7||7; d.setDate(d.getDate()+(d.getDay()===1?0:k)); return ymd(d); };
// номер сегодняшнего дня внутри плана: 0..6 — неделя идёт, <0 — ещё не началась, >6 — закончилась
const todayIdx = start => Math.round((new Date(todayYmd()+'T12:00:00') - new Date(start+'T12:00:00')) / 864e5);
function defaults(){
  return { v:2, step:'welcome', ts:0, rev:'',
    people:[{id:'p1',name:'',sex:'',age:'',h:'',w:'',act:1.375,goal:'gentle',exclude:[]},{id:'p2',name:'',sex:'',age:'',h:'',w:'',act:1.375,goal:'gentle',exclude:[]}],
    kitchen:{stove:true,oven:false,airfryer:true,microwave:false,multicooker:false,steamer:false,blender:false,handblender:false,grillpan:false,toaster:false},
    prefs:{exclude:[],maxTime:60,meals:{b:true,l:true,d:true,s:true},style:'leftovers',start:nextMonday()},
    favs:[], votes:{}, plan:null, checked:{}, custom:[], extra:[] };
}
let S = defaults();
function normalize(){
  const old = (S.prefs && S.prefs.exclude) || [];
  S.people.forEach(p=>{ if(!Array.isArray(p.exclude)) p.exclude = old.slice(); });
  if(S.prefs) S.prefs.exclude = [];
  // старые общие «сердечки» → «нравится» у каждого
  if(!S.votes || typeof S.votes!=='object') S.votes = {};
  if((S.favs||[]).length){ S.people.forEach(p=>{ const m=S.votes[p.id]=S.votes[p.id]||{}; S.favs.forEach(id=>{ if(!m[id]) m[id]=1; }); }); S.favs = []; }
  if(S.plan){ const all = S.people.map(p=>p.id);
    S.plan.days.forEach(day=>Object.keys(day).forEach(k=>{ if(!Array.isArray(day[k])) day[k] = day[k]==null ? [] : [day[k]]; }));
    S.plan.batches.forEach(b=>{ if(!Array.isArray(b.who)) b.who = all.slice(); }); }
}
let UI = {tab:'menu', day:0, pickFilter:'all', pickCls:'', rq:'', rFilter:'all', variants:null, seed:1, editing:false};
try{ const raw = localStorage.getItem('weekmenu.v2'); if(raw){ const d=JSON.parse(raw); if(d && d.v===2) S = Object.assign(defaults(), d); } }catch(e){}
normalize();
const SYNC_KEYS = ['v','step','ts','rev','people','kitchen','prefs','favs','votes','plan','checked','custom','extra'];
const serialize = () => { const o={}; SYNC_KEYS.forEach(k=>o[k]=S[k]); return JSON.parse(JSON.stringify(o)); };
let db=null, docRef=null, writing=false, again=false, wTimer=null, readOnly=false;
function save(){
  S.ts = Date.now(); S.rev = CLIENT+':'+S.ts;
  try{ localStorage.setItem('weekmenu.v2', JSON.stringify(serialize())); }catch(e){}
  clearTimeout(wTimer); wTimer = setTimeout(flush, 700);
}
async function flush(){
  if(!docRef || readOnly) return;
  if(writing){ again=true; return; }
  writing = true;
  try{ await docRef.set(serialize()); }
  catch(e){ if(e && e.code==='invalid_argument') readOnly = true; else if(e && e.code==='unavailable') setTimeout(flush, 1500+Math.random()*1000); }
  writing = false;
  if(again){ again=false; flush(); }
}
(async function initDb(){
  try{ if(!window.claude || !claude.use) return; db = await claude.use('db'); }catch(e){ db=null; }
  if(!db) return;
  try{ docRef = db.doc('household/state'); }catch(e){ return; }
  let first = true;
  docRef.onSnapshot(snap => {
    if(snap.metadata && snap.metadata.hasPendingWrites) return;
    const d = snap.exists ? snap.data() : null;
    if(d && d.v===2 && d.rev !== S.rev && (d.ts||0) > (S.ts||0)){
      const keepStep = S.step;
      S = Object.assign(defaults(), JSON.parse(JSON.stringify(d)));
      if(!S.plan && keepStep!=='app') S.step = keepStep;
      normalize();
      try{ localStorage.setItem('weekmenu.v2', JSON.stringify(serialize())); }catch(e){}
      indexRecipes(); route(true);
      if(!first) toast('План обновился: кто-то внёс изменения');
    } else if(first && S.ts && (!d || (d.ts||0) < S.ts)){ flush(); }
    first = false;
  }, () => {});
})();
let sampleP = null;
function getSample(){ if(!sampleP) sampleP = (window.claude && claude.use) ? claude.use('sample').catch(()=>null) : Promise.resolve(null); return sampleP; }

/* ───────── генерация меню ───────── */
const goalW = {intense:3, loss:2, gentle:1.2, balance:.5};
function generate(key, seed){
  const r = rngF(seed*7919 + key.length*131);
  const av = available();
  const costRef = av.reduce((a,x)=>a+costPortion(x)/Math.max(60,x.kcal),0)/Math.max(1,av.length);   // средняя цена калории
  const gw = S.people.reduce((a,p)=>a+(goalW[p.goal]||1),0)/Math.max(1,S.people.length);
  const tds = S.people.map(p=>{const c=calc(p);return c?c.prot*4/c.kcal:.25;}), td = tds.reduce((a,b)=>a+b,0)/Math.max(1,tds.length);
  const sh = shares(), kAvg = S.people.reduce((a,p)=>a+((calc(p)||{}).kcal||1800),0)/Math.max(1,S.people.length);
  const used = {}, cuis = {};
  const meals = S.prefs.meals, style = S.prefs.style;
  const mains = av.filter(x=>/[ld]/.test(x.meal));
  const bf = av.filter(x=>x.meal.includes('b')), sn = av.filter(x=>x.meal.includes('s'));
  const plan = {key, seed, start:S.prefs.start, days:[...Array(7)].map(()=>({})), batches:[]};
  const allIds = S.people.map(p=>p.id);
  const add = (rec, slot, cookDay, eat, who) => { if(!rec) return; const id = plan.batches.length; plan.batches.push({id, rid:rec.id, slot, cookDay, eat, who:(who||allIds).slice()}); eat.forEach(([d,s])=>(plan.days[d][s]=plan.days[d][s]||[]).push(id)); };
  let prevMain = null;
  function score(x, slot, ctx){
    let s = r()*1.6;
    const n = used[x.id]||0;
    const grp = (ctx && ctx.grp) || allIds, lk = grp.filter(id=>V(id,x.id)===1).length;
    if(lk && lk===grp.length) s += n ? 0.5 : 9;  // понравилось всем, для кого готовим: в меню хотя бы раз
    else if(lk) s += n ? 0 : 2.5;                 // понравилось кому-то одному
    s -= n*(key==='variety'?7:key==='fast'?2.5:4.5);
    const pr = x.p*4/Math.max(1,x.kcal), cap = td + (key==='protein'?.04:.015);
    s += Math.min(pr,cap)*4*gw + Math.min(x.veg,350)/100*.35*gw;
    if(pr>cap) s -= (pr-cap)*(slot==='b'||slot==='s'?12:30);
    if(gw>=2 && x.cls==='heavy') s -= 1.6;
    if(key==='protein') s += Math.min(pr,cap)*16;
    if(key==='variety'){ if(!cuis[x.cuisine]) s += 2.5; if(prevMain && prevMain.cuisine===x.cuisine) s -= 2; }
    if(key==='fast'){ s -= x.time/12; if(x.keeps>=3) s += 1; }
    if(key==='budget'){ s -= costPortion(x)/Math.max(60,x.kcal)/Math.max(1e-6,costRef)*2.2; if(FF_HOME.has(x.id)) s -= 1.5; }
    if(slot==='b'||slot==='s') s -= x.time/(key==='fast'?8:18);
    if(sh[slot]) s -= Math.abs(Math.log(kAvg*sh[slot]/Math.max(60,x.kcal)))*3.5;
    if(prevMain && prevMain.id===x.id) s -= 9;
    if(slot==='l' && x.soup) s += .8;
    if(slot==='d' && x.soup) s -= .6;
    if(ctx && ctx.minKeeps && x.keeps < ctx.minKeeps) s -= 60;
    if(ctx && ctx.avoid && ctx.avoid.includes(x.id)) s -= 25;
    if(ctx && ctx.grp && ctx.grp.every(id=>okId(x,id))) s += .5;
    return s;
  }
  function choose(list, slot, ctx){
    let best=null, bs=-1e9;
    for(const x of list){ const s=score(x,slot,ctx); if(s>bs){bs=s;best=x;} }
    if(best){ used[best.id]=(used[best.id]||0)+1; cuis[best.cuisine]=1; if(slot==='l'||slot==='d') prevMain=best; }
    return best;
  }
  function pickSlot(list, slot, ctx){
    let rest = allIds.slice(); const out = [];
    while(rest.length){
      const grp = rest; let cand = list.filter(x=>grp.some(id=>okId(x,id)));
      if(!cand.length) cand = list.filter(x=>grp.some(id=>okIdBase(x,id)));   // всё «не нравится» — берём хоть что-то
      const rec = choose(cand, slot, Object.assign({}, ctx||{}, {grp}));
      if(!rec) break;
      let who = grp.filter(id=>okId(rec,id)); if(!who.length) who = grp.filter(id=>okIdBase(rec,id));
      out.push([rec, who]); rest = rest.filter(id=>!who.includes(id));
    }
    return out;
  }
  const addSlot = (list, slot, cookDay, eat, ctx) => pickSlot(list, slot, ctx).forEach(([rec,who])=>add(rec, slot, cookDay, eat, who));
  // обеды и ужины
  const both = meals.l && meals.d, one = meals.l ? 'l' : meals.d ? 'd' : null;
  if(style==='daily'){
    for(let d=0; d<7; d++) ['l','d'].forEach(s=>{ if(meals[s]) addSlot(mains, s, d, [[d,s]]); });
  } else if(style==='leftovers'){
    if(both){
      addSlot(mains, 'l', 0, [[0,'l']]);
      for(let d=0; d<7; d++) addSlot(mains, 'd', d, d<6?[[d,'d'],[d+1,'l']]:[[d,'d']], {minKeeps:d<6?1:0});
    } else if(one){
      for(let d=0; d<7; d+=2) addSlot(mains, one, d, d<6?[[d,one],[d+1,one]]:[[d,one]], {minKeeps:1});
    }
  } else {
    [[0,1,2],[3,4],[5,6]].forEach(bl => ['l','d'].forEach(s=>{ if(meals[s]) addSlot(mains, s, bl[0], bl.map(d=>[d,s]), {minKeeps:bl.length}); }));
  }
  // завтраки и перекусы
  function rotate(list, slot, k){
    if(!list.length) return;
    if(style==='prep'){
      [[0,1,2],[3,4],[5,6]].forEach(bl=>{
        const A = pickSlot(list, slot, {});
        if(A.length && A.every(([r])=>r.keeps>=bl.length && r.time>5)) A.forEach(([r,w])=>add(r, slot, bl[0], bl.map(d=>[d,slot]), w));
        else { const B = pickSlot(list, slot, {avoid:A.map(x=>x[0].id)}); bl.forEach((d,i)=>((i%2&&B.length)?B:A).forEach(([r,w])=>add(r, slot, d, [[d,slot]], w))); }
      });
      return;
    }
    const picks=[]; for(let i=0;i<k;i++){ const x=pickSlot(list,slot,{avoid:picks.flat().map(p=>p[0].id)}); if(x.length) picks.push(x); }
    if(!picks.length) return;
    for(let d=0; d<7; d++) picks[d%picks.length].forEach(([r,w])=>add(r, slot, d, [[d,slot]], w));
  }
  if(meals.b) rotate(bf, 'b', style==='daily'?4:3);
  if(meals.s) rotate(sn, 's', 3);
  // «Экономно»: пара приёмов — фастфуд (из заведения и домашний), остальные порции компенсируют калории
  if(key==='budget'){
    const n = clamp(S.prefs.ff==null ? 2 : +S.prefs.ff, 0, 3);
    const main = meals.d ? 'd' : meals.l ? 'l' : null;
    const spots = [[4,main,'out'],[1,main,'home'],[6,meals.l?'l':main,'out']].slice(0,n);
    const outs = (window.OUT_RECIPES||[]).map(x=>RX[x.id]).filter(Boolean).sort((a,b)=>likers(b).length-likers(a).length);
    let oi = Math.floor(r()*2);
    spots.forEach(([d,s,kind])=>{ if(!s) return;
      let rec = null;
      if(kind==='out'){ const ok = outs.filter(x=>allIds.every(id=>okId(x,id))); if(!ok.length) return; rec = ok[(oi++)%ok.length]; }
      else { const cand = av.filter(x=>FF_HOME.has(x.id) && allIds.every(id=>okId(x,id))); if(!cand.length) return; rec = choose(cand, s, {grp:allIds}); }
      if(!rec) return;
      (plan.days[d][s]||[]).forEach(id=>{ const b=plan.batches[id]; b.eat = b.eat.filter(([dd,ss])=>!(dd===d && ss===s)); });
      plan.days[d][s] = [];
      add(rec, s, d, [[d,s]]);
    });
  }
  return plan;
}
const VARIANTS = [
  ['protein','Больше белка','Дольше сытость и проще держать дефицит'],
  ['variety','Разнообразие','Разные кухни и вкусы каждый день'],
  ['fast','Быстро и просто','Меньше времени у плиты, больше заготовок'],
  ['budget','Экономно','Дешёвые продукты и фастфуд пару раз в неделю'],
];
function servings(b, plan){ const r=RX[b.rid]; return b.eat.reduce((a,[d,s])=>a+peopleOf(b).reduce((x,p)=>x+mult(p,r,s,plan),0),0); }
function planCost(plan, shopOnly){ return plan.batches.reduce((a,b)=>{ const r=RX[b.rid]; if(!r || !b.eat.length) return a; if(r.out) return shopOnly ? a : a + costPortion(r)*b.eat.length*peopleOf(b).length; return a + costPortion(r)*servings(b,plan); }, 0); }
function dayTotals(plan, d){
  return S.people.map(p=>{ let k=0, pr=0; SLOTS.forEach(s=>{const b=(plan.days[d][s]||[]).map(id=>plan.batches[id]).find(x=>x && (!x.who || x.who.includes(p.id))); if(!b)return; const r=RX[b.rid]; if(!r)return; const m=mult(p,r,s,plan); k+=r.kcal*m; pr+=r.p*m;}); return {p, kcal:Math.round(k), prot:Math.round(pr), target:(calc(p)||{}).kcal||0}; });
}
function planStats(plan){
  let kc=0, pr=0, n=0; const per = S.people.map(()=>0);
  for(let d=0; d<7; d++) dayTotals(plan,d).forEach((t,i)=>{kc+=t.kcal;pr+=t.prot;n++;per[i]+=t.prot/7;});
  const cookDays = new Set(plan.batches.filter(b=>RX[b.rid] && RX[b.rid].time>6).map(b=>b.cookDay));
  const uniq = new Set(plan.batches.map(b=>b.rid));
  const mins = plan.batches.reduce((a,b)=>a+(RX[b.rid]?RX[b.rid].time:0),0);
  return {kcal:Math.round(kc/Math.max(1,n)), prot:Math.round(pr/Math.max(1,n)), per:per.map(Math.round), cookDays:cookDays.size, uniq:uniq.size, hours:Math.round(mins/6)/10};
}

/* ───────── покупки ───────── */
const LIQ = new Set(['milk','kefir','cream','coconutmilk','soy','oil']);
const CAT_ORDER = ['veg','fruit','meat','fish','dairy','grain','legume','sauce','pantry'];
function shopping(plan){
  const q = {}, pantry = new Set();
  plan.batches.forEach(b=>{ const r=RX[b.rid]; if(!r || r.out || !b.eat.length) return; const sv=servings(b, plan); r.I.forEach(({k,g})=>{ if(g>0) q[k]=(q[k]||0)+g*sv; else pantry.add(k); }); });
  const groups = {};
  Object.keys(q).forEach(k=>{ const c=ING[k][5]; (groups[c]=groups[c]||[]).push({k, g:q[k]}); });
  pantry.forEach(k=>{ if(q[k]==null){ (groups.pantry=groups.pantry||[]).push({k, g:0}); } });
  CAT_ORDER.forEach(c=>groups[c]&&groups[c].sort((a,b)=>ING[a.k][0].localeCompare(ING[b.k][0],'ru')));
  return groups;
}
function fmtQty(k, g){
  if(!g) return 'по вкусу';
  const d = ING[k], unit = LIQ.has(k) ? 'мл' : 'г';
  let w = g<50 ? Math.ceil(g/5)*5 : g<1000 ? Math.ceil(g/10)*10 : Math.ceil(g/50)*50;
  const ws = w>=1000 ? (String(Math.round(w/100)/10).replace('.',DEC)+(unit==='мл'?' л':' кг')) : w+' '+unit;
  if(d[6] && d[7]){
    let n = g/d[6]; n = (k==='egg'||d[7]==='банк.'||d[7]==='шт'&&d[6]<=60) ? Math.ceil(n) : Math.ceil(n*2)/2;
    return `${String(n).replace('.',DEC)} ${d[7]} <span class="small">(${ws})</span>`;
  }
  return ws;
}
function fmtQtyPlain(k,g){ return fmtQty(k,g).replace(/<[^>]+>/g,''); }

/* ───────── даты ───────── */
const WD = ['Вс','Пн','Вт','Ср','Чт','Пт','Сб'], WDL = ['воскресенье','понедельник','вторник','среда','четверг','пятница','суббота'];
const MON = ['янв','фев','мар','апр','мая','июн','июл','авг','сен','окт','ноя','дек'];
function dateOf(start, i){ const d = new Date(start+'T12:00:00'); d.setDate(d.getDate()+i); return d; }
const dShort = d => `${d.getDate()} ${MON[d.getMonth()]}`;

/* Неразрывные пробелы: «160 °C», «15 мин», «при 160» не разрываются переносом строки.
   Применяется к тексту на экране уже после перевода (отдельный наблюдатель). */
const NB_UNIT = /(\d) (?=(°C|°|ккал|kcal|мин\p{L}*|min\p{L}*|Min\p{L}*|ч|час\p{L}*|h|hour\p{L}*|Std\p{L}*|Stunde\p{L}*|г|g|мл|ml|кг|kg|л|l|шт|Stk|pcs|EL|TL|ст|tbsp|tsp|%|×)(?!\p{L}))/gu;
const NB_BEFORE = /(?<!\p{L})(при|до|at|bei|auf|ca\.|≈|~) (?=\d)/gu;
const nb = s => s.replace(NB_UNIT, '$1\u00A0').replace(NB_BEFORE, '$1\u00A0');
(function(){
  const fix = n => { if(n.nodeType===3){ const v=n.data, t=nb(v); if(t!==v) n.data=t; return; }
    if(n.nodeType!==1 || n.tagName==='SCRIPT' || n.tagName==='STYLE' || n.tagName==='TEXTAREA' || n.tagName==='INPUT') return;
    for(let c=n.firstChild; c; c=c.nextSibling) fix(c); };
  const go = () => { fix(document.body); new MutationObserver(l=>l.forEach(m=>{ if(m.type==='characterData') fix(m.target); else m.addedNodes.forEach(fix); })).observe(document.body,{childList:true,subtree:true,characterData:true}); };
  if(document.body) go(); else document.addEventListener('DOMContentLoaded', go);
})();

/* ───────── экраны ───────── */
const stage = $('#stage');
function go(render){
  const old = stage.querySelector('.screen');
  const swap = () => { UI.refresh=null; stage.innerHTML=''; const el=document.createElement('section'); el.className='screen'; stage.appendChild(el); render(el); window.scrollTo(0,0); };
  if(old && !reduce){ old.classList.add('leaving'); setTimeout(swap, 190); } else swap();
}
/* совпадение: маленькая плашка сверху, сердце «бьётся», через пару секунд плашка уезжает */
function matchFx(r){
  const old = document.querySelector('.matchfx'); if(old) old.remove();
  const el = document.createElement('div'); el.className='matchfx'; el.setAttribute('role','status');
  el.innerHTML = `<svg viewBox="0 0 24 24"><path d="M12 20.5S3 15 3 8.8A4.6 4.6 0 0 1 12 7a4.6 4.6 0 0 1 9 1.8C21 15 12 20.5 12 20.5Z"/></svg><b>${T('Совпадение!')}</b>`;
  document.body.appendChild(el);
  try{ navigator.vibrate && navigator.vibrate([12,40,18]); }catch(e){}
  setTimeout(()=>el.remove(), reduce?900:2400);
}
function toast(t, ms){ const el=$('#toast'); el.textContent=t; el.classList.add('on'); clearTimeout(toast.t); toast.t=setTimeout(()=>el.classList.remove('on'), ms||2600); }
const WSTEPS = ['people','goals','kitchen','prefs','pick','variants'];
function wtop(step){
  const i = WSTEPS.indexOf(step);
  return `<div class="wtop"><button class="icon-btn" data-back aria-label="Назад"><svg width="20" height="20" viewBox="0 0 20 20" fill="none"><path d="M12.5 4 6.5 10l6 6" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg></button><div class="progress">${WSTEPS.map((_,k)=>`<i class="${k<=i?'on':''}"></i>`).join('')}</div></div>`;
}
function bindBack(el, step){
  const b = el.querySelector('[data-back]'); if(!b) return;
  b.onclick = () => { const i=WSTEPS.indexOf(step); if(UI.editing && S.plan){ UI.editing=false; S.step='app'; save(); return route(); } S.step = i>0 ? WSTEPS[i-1] : 'welcome'; save(); route(); };
}
function setStep(s){ S.step=s; save(); route(); }
function route(silent){
  $('#tabs').hidden = S.step!=='app';
  const map = {welcome:scWelcome, people:scPeople, goals:scGoals, kitchen:scKitchen, prefs:scPrefs, pick:scPick, variants:scVariants, app:scApp};
  if(S.step==='app' && !S.plan) S.step='variants';
  (map[S.step]||scWelcome)(silent);
}

function scWelcome(){
  const pics = ['teriyaki','shakshuka','salmon-sweetpotato'].map(id=>RX[id]);
  go(el=>{
    el.innerHTML = `<div class="hero-ill" aria-hidden="true">${pics.map(r=>`<img src="${dishArt(r.art,r.id)}" alt="">`).join('')}</div>
      <h1>Меню на неделю</h1>
      <p class="sub">Выберите, что хочется съесть, и получите готовый план: блюда на каждый день, порции под калораж каждого, список покупок и график готовки.</p>
      <div class="bullets">
        <div><i>1</i><span>Рост, вес и активность — чтобы посчитать калории для каждого</span></div>
        <div><i>2</i><span>Что есть на кухне — рецепты подстроятся под ваши приборы</span></div>
        <div><i>3</i><span>Каждый отмечает, что ему нравится, — совпадения попадут в меню первыми</span></div>
      </div>
      <div class="wnote"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/></svg><span>Без регистрации и интернета: всё хранится только на этом телефоне. Настройка займёт пару минут.</span></div>
      <div class="foot"><button class="btn primary" id="go">Начать</button></div>`;
    el.querySelector('#go').onclick = () => setStep('people');
  });
}

/* люди */
function scPeople(){
  go(el=>{
    const draw = () => {
      el.innerHTML = wtop('people') + `<h2>Кто ест?</h2><p class="sub">Данные нужны только для расчёта калорий и остаются в этом плане.</p>
      <div class="stack" id="ppl">${S.people.map((p,i)=>personCard(p,i)).join('')}</div>
      ${S.people.length<6?'<button class="btn sm" id="add" style="margin-top:16px;align-self:flex-start">Добавить человека</button>':''}
      <div class="foot"><button class="btn primary" id="next">Дальше: цели</button></div>`;
      bindBack(el,'people');
      el.querySelectorAll('[data-f]').forEach(inp=>{
        const ev = inp.tagName==='SELECT' ? 'change' : 'input';
        inp.addEventListener(ev, ()=>{ const p=S.people[+inp.dataset.i], f=inp.dataset.f; p[f] = f==='name'?inp.value: f==='act'?+inp.value : (inp.value===''?'':+inp.value); if(f==='act'){ el.querySelector('#actd'+inp.dataset.i).textContent=(ACT.find(a=>a[0]===p.act)||ACT[1])[2]; } if(f==='name'){ const av=inp.closest('.card').querySelector('.avatar'); av.textContent=(p.name.trim().charAt(0)||'?').toUpperCase(); } upd(+inp.dataset.i); save(); });
      });
      el.querySelectorAll('[data-sex]').forEach(b=>b.onclick=()=>{ const i=+b.dataset.i; S.people[i].sex=b.dataset.sex; save(); draw(); });
      el.querySelectorAll('[data-del]').forEach(b=>b.onclick=()=>{ S.people.splice(+b.dataset.del,1); save(); draw(); });
      const add = el.querySelector('#add'); if(add) add.onclick=()=>{ S.people.push({id:'p'+Date.now(),name:'',sex:'',age:'',h:'',w:'',act:1.375,goal:'gentle',exclude:[]}); save(); draw(); };
      el.querySelector('#next').onclick = () => {
        S.people.forEach(p=>{ p.name=(p.name||'').trim(); });
        if(S.people.some(p=>!p.name)) return toast('Впиши имя каждому');
        if(new Set(S.people.map(p=>p.name.toLowerCase())).size<S.people.length) return toast('Имена должны отличаться');
        if(S.people.some(p=>p.sex!=='m'&&p.sex!=='f')) return toast('Выбери пол у каждого — от него зависит расчёт калорий');
        const bad = S.people.find(p=>rangeIssue(p)); if(bad) return toast(bad.name+': '+T(rangeIssue(bad)));
        const inc = S.people.find(p=>!personOk(p)); if(inc) return toast(inc.name+': '+T('Заполни возраст, рост и вес у всех'));
        save(); setStep('goals'); };
      S.people.forEach((_,i)=>upd(i));
    };
    const upd = i => { const p = S.people[i];
      [['a',ageIssue(p.age)],['h',hIssue(p.h)],['w',wIssue(p.w)]].forEach(([k,bad])=>{ const f=el.querySelector('#'+k+i); if(f) f.classList.toggle('bad',!!bad); });
      const c = calc(p); const box = el.querySelector('#calc'+i); const issue = rangeIssue(p);
      if(box) box.innerHTML = issue ? `<span class="badtxt">${esc(T(issue))}</span>` : c ? `<span>Расход в день<br><b class="num">${nf(c.tdee)}</b> ккал</span><span style="text-align:right">Базовый обмен<br><b class="num">${nf(c.bmr)}</b> ккал</span>` : '<span class="small">Заполни возраст, рост и вес — посчитаю расход калорий.</span>'; };
    draw();
  });
}
const COLORS = ['var(--peach)','var(--sky)','var(--mint)','var(--pink)','var(--lilac)','var(--lemon)'];
function personCard(p,i){
  return `<div class="card">
    <div class="person-head"><span class="avatar" style="background:${COLORS[i%6]}">${esc((p.name||'?').trim().charAt(0).toUpperCase()||'?')}</span>
      <input class="in" data-f="name" data-i="${i}" value="${esc(p.name)}" aria-label="Имя" placeholder="Имя" maxlength="24" autocomplete="off">
      ${S.people.length>1?`<button class="link" data-del="${i}">Убрать</button>`:''}</div>
    <div class="stack">
      <div class="seg" role="group" aria-label="Пол"><button data-sex="f" data-i="${i}" aria-pressed="${p.sex==='f'}">Женщина</button><button data-sex="m" data-i="${i}" aria-pressed="${p.sex==='m'}">Мужчина</button></div>
      <div class="grid3">
        <div class="field"><label for="a${i}">Возраст</label><input class="in num" id="a${i}" inputmode="numeric" type="number" min="10" max="100" data-f="age" data-i="${i}" value="${esc(p.age)}" placeholder="лет"></div>
        <div class="field"><label for="h${i}">Рост, см</label><input class="in num" id="h${i}" inputmode="numeric" type="number" min="120" max="230" data-f="h" data-i="${i}" value="${esc(p.h)}" placeholder="см"></div>
        <div class="field"><label for="w${i}">Вес, кг</label><input class="in num" id="w${i}" inputmode="decimal" type="number" step="0.1" min="30" max="300" data-f="w" data-i="${i}" value="${esc(p.w)}" placeholder="кг"></div>
      </div>
      <div class="field"><label for="act${i}">Активность в среднем за день</label>
        <select class="in" id="act${i}" data-f="act" data-i="${i}">${ACT.map(a=>`<option value="${a[0]}" ${+p.act===a[0]?'selected':''}>${a[1]}</option>`).join('')}</select><span class="small" id="actd${i}">${(ACT.find(a=>a[0]===+p.act)||ACT[1])[2]}</span></div>
    </div>
    <div class="calc" id="calc${i}"></div>
  </div>`;
}

/* цели */
function scGoals(){
  go(el=>{
    const draw = () => {
      el.innerHTML = wtop('goals') + `<h2>Какая цель у каждого?</h2><p class="sub">От режима зависит калораж и то, какие блюда попадут в меню чаще.</p>
      <div class="stack">${S.people.map((p,i)=>{
        const c0 = calc(p);
        return `<div class="card"><div class="person-head" style="margin-bottom:12px"><span class="avatar" style="background:${COLORS[i%6]}">${esc(p.name.charAt(0).toUpperCase())}</span><h3>${esc(p.name)}</h3></div>
        <div class="stack" style="gap:10px">${GOALS.map(g=>{ const c=calc(p,g[0]); const dis = c0 && c0.minor && g[0]!=='balance';
          return `<button class="opt" data-g="${g[0]}" data-i="${i}" aria-pressed="${p.goal===g[0]}" ${dis?'disabled style="opacity:.45"':''}><span class="t"><b>${g[1]}</b><span>${g[3]}</span></span><span class="kc num">${c?nf(c.kcal):'—'}<span class="small"> ккал</span></span></button>`;}).join('')}</div>
        ${goalNote(p)}</div>`;}).join('')}</div>
      <div class="foot"><button class="btn primary" id="next">Дальше: кухня</button></div>`;
      bindBack(el,'goals');
      el.querySelectorAll('[data-g]').forEach(b=>b.onclick=()=>{ S.people[+b.dataset.i].goal=b.dataset.g; save(); draw(); });
      el.querySelector('#next').onclick = () => setStep(UI.editing ? 'variants' : 'kitchen');
    };
    draw();
  });
}
function goalNote(p){
  const c = calc(p); if(!c) return '';
  const parts = [`Белок: около <b>${c.prot} г</b> в день.`];
  if(c.perWeek>0.05) parts.push(`Ожидаемый темп: примерно <b>−${String(Math.round(c.perWeek*10)/10).replace('.',DEC)} кг</b> в неделю.`);
  let warn = '';
  if(c.minor) warn = 'До 18 лет — только «Баланс»: организм ещё растёт, дефицит калорий не нужен.';
  else if(c.bmi<18.5 && p.goal!=='balance') warn = 'Индекс массы тела ниже нормы, худеть не стоит. Лучше выбрать «Баланс».';
  else if(p.goal==='intense') warn = 'Интенсивный режим лучше держать не дольше 4–6 недель, потом перейти на «Похудение».';
  return `<p class="small" style="margin-top:12px">${parts.join(' ')}</p>${warn?`<div class="note">${warn}</div>`:''}`;
}

/* кухня */
function scKitchen(){
  go(el=>{
    const draw = () => {
      const n = available().length, total = Object.keys(RX).length;
      el.innerHTML = wtop('kitchen') + `<h2>Что есть на кухне?</h2><p class="sub">Отметь приборы. Похожие подменяют друг друга: аэрогриль ⇄ духовка, пароварка ⇄ мультиварка ⇄ кастрюля с дуршлагом, блендер ⇄ погружной. Рецепты покажут время и температуру для того, что есть у вас.</p>
      <div class="kit">${DEV.map(([k,t,s])=>`<button class="kbtn" data-k="${k}" aria-pressed="${!!S.kitchen[k]}">${icon(k)}<b>${t}</b><span>${s}</span><span class="tick"><svg viewBox="0 0 12 12" fill="none"><path d="M2 6.5 5 9l5-6" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg></span></button>`).join('')}</div>
      <p class="small" style="margin-top:16px" id="cnt">Подходит рецептов: <b class="num">${n}</b> из ${total}</p>
      <div class="foot"><button class="btn primary" id="next">Дальше: предпочтения</button></div>`;
      bindBack(el,'kitchen');
      el.querySelectorAll('[data-k]').forEach(b=>b.onclick=()=>{ const k=b.dataset.k; S.kitchen[k]=!S.kitchen[k]; b.setAttribute('aria-pressed', S.kitchen[k]); save(); el.querySelector('#cnt').innerHTML=`Подходит рецептов: <b class="num">${available().length}</b> из ${total}`; });
      el.querySelector('#next').onclick = () => { if(available().length<12) return toast('С таким набором почти нечего готовить. Отметь хотя бы плиту.'); setStep(UI.editing ? 'variants' : 'prefs'); };
    };
    draw();
  });
}

/* предпочтения */
const EXCL = [['meat','Мясо вообще'],['poultry','Птицу'],['beef','Говядину'],['pork','Свинину'],['fish','Рыбу'],['seafood','Морепродукты'],['dairy','Молочное'],['cottage','Творог'],['egg','Яйца'],['gluten','Глютен'],['legume','Бобовые'],['nuts','Орехи'],['mushroom','Грибы'],['spicy','Острое']];
const STYLES = [['daily','Каждый день свежее','Обед и ужин готовим в тот же день'],['leftovers','Ужин с запасом на обед','Готовим вечером на двоих и на завтрашний обед'],['prep','Мил-преп 3 раза в неделю','Большая готовка в 1-й, 4-й и 6-й день, дальше из контейнеров']];
function scPrefs(){
  go(el=>{
    const draw = () => {
      const pr = S.prefs;
      const starts = [[nextMonday(),'С понедельника'],[todayYmd(1),'С завтра'],[todayYmd(),'С сегодня']];
      el.innerHTML = wtop('prefs') + `<h2>Как вы едите?</h2><p class="sub">Под это подстроится расписание готовки и порции.</p>
      <div class="section"><span class="lbl">Приёмы пищи</span><div class="chips">${SLOTS.map(s=>`<button class="chip" data-meal="${s}" aria-pressed="${pr.meals[s]}">${SLOT[s]}</button>`).join('')}</div></div>
      <div class="section"><span class="lbl">Как готовим</span><div class="stack" style="gap:10px">${STYLES.map(s=>`<button class="opt" data-style="${s[0]}" aria-pressed="${pr.style===s[0]}"><span class="t"><b>${s[1]}</b><span>${s[2]}</span></span></button>`).join('')}</div></div>
      <div class="section"><span class="lbl">Кто что не ест</span><p class="small" style="margin:-4px 0 12px">Если блюдо не подходит одному, ему подберётся своё, а остальным оставим выбранное.</p>
        <div class="stack">${S.people.map((p,i)=>`<div class="card"><div class="person-head" style="margin-bottom:10px"><span class="avatar" style="background:${COLORS[i%6]}">${esc((p.name||'?').charAt(0).toUpperCase())}</span><h3>${esc(p.name)} не ест</h3></div><div class="chips">${EXCL.map(x=>`<button class="chip no" data-ex="${x[0]}" data-pi="${i}" aria-pressed="${(p.exclude||[]).includes(x[0])}">${x[1]}</button>`).join('')}</div></div>`).join('')}</div></div>
      <div class="section"><span class="lbl">Сколько времени готовить одно блюдо</span><div class="seg">${[[30,'до 30 мин'],[60,'до часа'],[999,'не важно']].map(t=>`<button data-t="${t[0]}" aria-pressed="${pr.maxTime===t[0]}">${t[1]}</button>`).join('')}</div></div>
      <div class="section"><span class="lbl">Фастфуд в варианте «Экономно»</span><div class="seg">${[0,1,2,3].map(n=>`<button data-ff="${n}" aria-pressed="${(pr.ff==null?2:+pr.ff)===n}">${n===0?'без него':n+' '+plural(n,['раз','раза','раз'])}</button>`).join('')}</div><p class="small" style="margin-top:6px">В неделю: еда из заведения и домашний фастфуд. Калории остальных блюд подстроятся.</p></div>
      <div class="section"><span class="lbl">Начало недели</span><div class="chips">${starts.map(s=>`<button class="chip" data-start="${s[0]}" aria-pressed="${pr.start===s[0]}">${s[1]}, ${dShort(new Date(s[0]+'T12:00:00'))}</button>`).join('')}</div></div>
      <p class="small" style="margin-top:16px">Подходит рецептов: <b class="num" id="avc">${available().length}</b></p>
      <div class="foot"><button class="btn primary" id="next">Дальше: выбрать блюда</button></div>`;
      bindBack(el,'prefs');
      el.querySelectorAll('[data-meal]').forEach(b=>b.onclick=()=>{ const s=b.dataset.meal; pr.meals[s]=!pr.meals[s]; if(!SLOTS.some(x=>pr.meals[x])) pr.meals[s]=true; save(); draw(); });
      el.querySelectorAll('[data-style]').forEach(b=>b.onclick=()=>{ pr.style=b.dataset.style; save(); draw(); });
      el.querySelectorAll('[data-ex]').forEach(b=>b.onclick=()=>{ const p=S.people[+b.dataset.pi], x=b.dataset.ex; p.exclude = (p.exclude||[]).includes(x)?p.exclude.filter(y=>y!==x):(p.exclude||[]).concat(x); b.setAttribute('aria-pressed', p.exclude.includes(x)); save(); el.querySelector('#avc').textContent = available().length; });
      el.querySelectorAll('[data-t]').forEach(b=>b.onclick=()=>{ pr.maxTime=+b.dataset.t; save(); draw(); });
      el.querySelectorAll('[data-ff]').forEach(b=>b.onclick=()=>{ pr.ff=+b.dataset.ff; save(); draw(); });
      el.querySelectorAll('[data-start]').forEach(b=>b.onclick=()=>{ pr.start=b.dataset.start; save(); draw(); });
      el.querySelector('#next').onclick = () => { if(available().length<12) return toast('Слишком строгие фильтры: подходит меньше 12 рецептов'); setStep(UI.editing ? 'variants' : 'pick'); };
    };
    draw();
  });
}

/* выбор блюд: каждый ставит свои оценки */
const PF = [['all','Все'],['b','Завтраки'],['main','Обеды и ужины'],['soup','Супы'],['s','Перекусы'],['match','Совпадения'],['mine','Мои ♥']];
const HEART = '<svg viewBox="0 0 24 24"><path d="M12 20.5S3 15 3 8.8A4.6 4.6 0 0 1 12 7a4.6 4.6 0 0 1 9 1.8C21 15 12 20.5 12 20.5Z" fill="currentColor" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/></svg>';
const HEART_O = HEART.replace('fill="currentColor"','fill="none"');
const CROSS = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round"><path d="M6 6l12 12M18 6 6 18"/></svg>';
const UNDO = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M9 14 4 9l5-5"/><path d="M4 9h11a5 5 0 0 1 0 10h-3"/></svg>';
const INFO = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/></svg>';
const CLOCK = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>';
const tmin = t => `<span class="tag tm" title="Время приготовления">${CLOCK}${t} мин</span>`;
const bgOf = id => (window.dishBg ? window.dishBg(id) : '');
const mealLabel = r => r.soup ? 'Суп' : /[ld]/.test(r.meal) ? 'Обед и ужин' : r.meal.includes('b') ? 'Завтрак' : 'Перекус';
const ico = (p,i) => `<span class="avatar" style="background:${COLORS[i%6]}">${esc((p.name||'?').trim().charAt(0).toUpperCase()||'?')}</span>`;
function voterId(){ if(!S.people.some(p=>p.id===UI.voter)) UI.voter = S.people[0] && S.people[0].id; return UI.voter; }
const likeCount = pid => Object.values((S.votes||{})[pid]||{}).filter(v=>v===1).length;
function voterBar(){
  if(S.people.length<2) return '';
  return `<div class="voter" role="group" aria-label="Кто сейчас выбирает">${S.people.map((p,i)=>`<button data-voter="${esc(p.id)}" aria-pressed="${voterId()===p.id}">${ico(p,i)}<span>${esc(p.name)}</span><small>♥ ${likeCount(p.id)}</small></button>`).join('')}</div>`;
}
function bindVoter(root, redraw){ root.querySelectorAll('[data-voter]').forEach(b=>b.onclick=()=>{ UI.voter=b.dataset.voter; root.querySelectorAll('[data-voter]').forEach(x=>x.setAttribute('aria-pressed',x===b)); redraw(); }); }
function filterList(list, f, cls, q){
  const vid = voterId();
  return list.filter(r => (f==='all' || (f==='b'&&r.meal.includes('b')) || (f==='main'&&/[ld]/.test(r.meal)&&!r.soup) || (f==='soup'&&r.soup) || (f==='s'&&r.meal.includes('s')) || (f==='match'&&isMatch(r)) || (f==='mine'&&V(vid,r.id)===1))
    && (!cls || r.cls===cls) && (!q || r.name.toLowerCase().includes(q.toLowerCase())));
}
function whoBadges(r, skipId, full){
  return S.people.map((p,i)=>[p,i]).filter(([p])=>p.id!==skipId && V(p.id,r.id)).map(([p,i])=>{ const v=V(p.id,r.id);
    return `<span class="${v>0?'l':'n'}" title="${esc(p.name)}: ${v>0?'нравится':'не нравится'}">${full?'':`<i style="background:${COLORS[i%6]}">${esc(p.name.charAt(0).toUpperCase())}</i>`}${full?esc(p.name)+(v>0?' хочет ♥':' не хочет'):(v>0?'♥':'нет')}</span>`; }).join('');
}
function rcard(r, opts){
  const vid = voterId(), v = V(vid, r.id), noBtns = opts && opts.heart===false;
  const others = whoBadges(r, vid);
  return `<div class="rcard ${v<0?'disliked':''}" data-open="${esc(r.id)}" role="button" tabindex="0" aria-label="${esc(r.name)}">
    <div class="pic"><img loading="lazy" src="${dishArt(r.art,r.id)}" alt=""></div>
    <div class="rb"><span class="rn">${esc(r.name)}</span>
      <div class="meta"><span class="tag ${r.cls}">${nf(r.kcal)} ккал</span>${tmin(r.time)}${isMatch(r)&&S.people.length>1?'<span class="tag match">♥ совпадение</span>':''}${r.ai?'<span class="tag ai">Claude</span>':''}${(()=>{const c=whoCant(r);return c.length&&c.length<S.people.length?`<span class="tag" style="background:var(--pink)">${c.map(p=>esc(p.name)).join(', ')} ${c.length>1?'не едят':'не ест'}</span>`:'';})()}</div></div>
    ${others?`<div class="who">${others}</div>`:''}
    ${noBtns?'':`<div class="vbtns"><button class="vb like" data-vote="${esc(r.id)}" data-v="1" aria-pressed="${v===1}" aria-label="Нравится">${v===1?HEART:HEART_O}</button><button class="vb nope" data-vote="${esc(r.id)}" data-v="-1" aria-pressed="${v===-1}" aria-label="Не нравится">${CROSS}</button></div>`}
  </div>`;
}
function bindCard(c, after){
  c.querySelectorAll('[data-vote]').forEach(b=>b.onclick=e=>{ e.stopPropagation(); const id=b.dataset.vote, v=+b.dataset.v, vid=voterId(); const nv = V(vid,id)===v?0:v;
    setVote(vid, id, nv);
    if(nv===1 && S.people.length>1 && isMatch(RX[id])) matchFx(RX[id]);
    const t=document.createElement('div'); t.innerHTML=rcard(RX[id]); const n=t.firstElementChild; c.replaceWith(n); bindCard(n, after); after&&after(); });
  const open=()=>openRecipe(c.dataset.open); c.onclick=open; c.onkeydown=e=>{ if(e.key==='Enter'||e.key===' '){e.preventDefault();open();} };
}
function bindCards(root, after){ root.querySelectorAll('.rcard[data-open]').forEach(c=>bindCard(c, after)); }

/* колода: свайп вправо — нравится, влево — нет */
function deckQueue(av){
  const vid = voterId(), others = S.people.filter(p=>p.id!==vid).map(p=>p.id);
  const h = s => { let x=2166136261; for(const ch of s){ x^=ch.charCodeAt(0); x=Math.imul(x,16777619); } return x>>>0; };
  const liked = r => others.some(o=>V(o,r.id)===1) ? 1 : 0;
  const me = S.people.find(p=>p.id===vid);
  // в колоде — только то, что этот человек вообще ест
  return filterList(av, UI.pickFilter, UI.pickCls).filter(r=>!V(vid,r.id) && (!me || okFor(r,me))).sort((a,b)=>(liked(b)-liked(a)) || (h(a.id+vid)-h(b.id+vid)));
}
function drawDeck(box, av, after){
  const q = deckQueue(av), vid = voterId(), me = S.people.find(p=>p.id===vid);
  UI.undo = UI.undo || [];
  const top3 = q.slice(0,3);
  const hint = `<div class="dhint2"><span>← не хочу · хочу →</span>${UI.undo.length?'<button id="undo" class="link">↶ вернуть</button>':''}</div>`;
  if(!top3.length){
    box.innerHTML = `<div class="deck"><div class="deckdone"><h3>${esc(me?me.name:'')}, всё оценено</h3><p class="small">В этом разделе не осталось блюд без оценки. Выбери другой фильтр${S.people.length>1?' или передай телефон':''} — или собирай меню.</p></div></div>` + hint;
  } else {
    box.innerHTML = `<div class="deck">${top3.map((r,i)=>[r,i]).reverse().map(([r,i])=>`<div class="dcard ${i===1?'behind':i===2?'behind2'+(UI.deckAnim?' enter':''):''} ${bgOf(r.id)?'sq':''}" data-rid="${esc(r.id)}" ${i?'aria-hidden="true"':''} style="--cbg:${bgOf(r.id)}">
        <img class="dimg" src="${dishArt(r.art,r.id)}" alt="">${i===0?'<span class="stamp yes">ХОЧУ</span><span class="stamp no">НЕТ</span>':''}${whoBadges(r,vid)?`<div class="who">${whoBadges(r,vid,1)}</div>`:''}
        <div class="dov"><h3>${esc(r.name)}</h3><p>${esc(r.desc)}</p><div class="meta"><span class="tag">${mealLabel(r)}</span>${tmin(r.time)}<span class="tag ${r.cls}">${nf(r.kcal)} ккал</span></div></div></div>`).join('')}</div>` + hint;
  }
  UI.deckAnim = false;
  const redraw = () => { drawDeck(box, av, after); after && after(); };
  const und = box.querySelector('#undo'); if(und) und.onclick = () => { const u=UI.undo.pop(); if(!u) return; setVote(u.pid,u.rid,u.prev); UI.voter=u.pid; document.querySelectorAll('[data-voter]').forEach(x=>x.setAttribute('aria-pressed',x.dataset.voter===u.pid)); redraw(); };
  if(!top3.length) return;
  const card = box.querySelector('.dcard:not(.behind):not(.behind2)'), rid = card.dataset.rid, r = RX[rid];
  const yes = card.querySelector('.stamp.yes'), no = card.querySelector('.stamp.no');
  let busy = false;
  const vote = v => { if(busy) return; busy = true;
    UI.undo.push({pid:vid, rid, prev:V(vid,rid)}); if(UI.undo.length>30) UI.undo.shift();
    card.classList.remove('drag'); card.style.transform = `translateX(${v>0?130:-130}%) rotate(${v>0?18:-18}deg)`; card.style.opacity = '0';
    const b1 = box.querySelector('.dcard.behind'), b2 = box.querySelector('.dcard.behind2');
    if(b1) b1.classList.remove('behind'); if(b2){ b2.classList.remove('behind2'); b2.classList.add('behind'); }
    UI.deckAnim = true;
    setVote(vid, rid, v);
    if(v===1 && S.people.length>1 && isMatch(r)) matchFx(r);
    setTimeout(redraw, reduce?0:300); };
  let sx=0, sy=0, dx=0, on=false, horiz=null, moved=false;
  card.onpointerdown = e => { on=true; horiz=null; moved=false; sx=e.clientX; sy=e.clientY; dx=0; };
  card.onpointermove = e => { if(!on) return; const mx=e.clientX-sx, my=e.clientY-sy;
    if(horiz===null && (Math.abs(mx)>8||Math.abs(my)>8)){ moved=true; horiz = Math.abs(mx)>Math.abs(my); if(horiz){ try{card.setPointerCapture(e.pointerId);}catch(_){} card.classList.add('drag'); } }
    if(!horiz) return; dx=mx; card.style.transform=`translateX(${dx}px) rotate(${dx/16}deg)`;
    yes.style.opacity = clamp(dx/90,0,1); no.style.opacity = clamp(-dx/90,0,1); };
  const reset = () => { card.classList.remove('drag'); card.style.transform=''; yes.style.opacity=0; no.style.opacity=0; };
  card.onpointerup = () => { if(!on) return; on=false;
    if(horiz && Math.abs(dx)>90) return vote(dx>0?1:-1);
    if(horiz) reset(); };
  card.onpointercancel = () => { on=false; reset(); };
  // открываем рецепт только по «чистому» нажатию — после свайпа клик игнорируем
  card.onclick = () => { if(!moved && !busy) openRecipe(rid); };
}

const FILTER_ICO = '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M4 7h10M18 7h2M4 17h4M12 17h8"/><circle cx="16" cy="7" r="2"/><circle cx="10" cy="17" r="2"/></svg>';
function openPickFilters(two, redraw){
  const html = () => `<div class="sb" style="padding-top:22px"><div style="display:flex;justify-content:space-between;align-items:center;gap:12px"><h2>Фильтры</h2>${closeBtn.replace('close','')}</div>
    <span class="lbl" style="display:block;margin:18px 0 8px">Что показывать</span>
    <div class="chips">${PF.filter(f=>two||f[0]!=='match').map(f=>`<button class="chip" data-pf="${f[0]}" aria-pressed="${UI.pickFilter===f[0]}">${f[1]}</button>`).join('')}</div>
    <span class="lbl" style="display:block;margin:18px 0 8px">Сытность</span>
    <div class="chips">${Object.entries(CLS).map(([k,v])=>`<button class="chip" data-pc="${k}" aria-pressed="${UI.pickCls===k}">${v}</button>`).join('')}</div>
    <span class="lbl" style="display:block;margin:18px 0 8px">Вид</span>
    <div class="seg"><button data-mode="deck" aria-pressed="${UI.pickMode==='deck'}">Карточками</button><button data-mode="grid" aria-pressed="${UI.pickMode==='grid'}">Списком</button></div>
    <button class="btn primary" data-close style="margin-top:22px">Готово</button></div>`;
  openSheet(html(), sh => {
    const sync = () => { sh.querySelectorAll('[data-pf]').forEach(x=>x.setAttribute('aria-pressed',x.dataset.pf===UI.pickFilter)); sh.querySelectorAll('[data-pc]').forEach(x=>x.setAttribute('aria-pressed',x.dataset.pc===UI.pickCls)); sh.querySelectorAll('[data-mode]').forEach(x=>x.setAttribute('aria-pressed',x.dataset.mode===UI.pickMode)); redraw(); };
    sh.querySelectorAll('[data-pf]').forEach(b=>b.onclick=()=>{ UI.pickFilter=b.dataset.pf; sync(); });
    sh.querySelectorAll('[data-pc]').forEach(b=>b.onclick=()=>{ UI.pickCls = UI.pickCls===b.dataset.pc?'':b.dataset.pc; sync(); });
    sh.querySelectorAll('[data-mode]').forEach(b=>b.onclick=()=>{ UI.pickMode=b.dataset.mode; sync(); });
  });
}
function scPick(){
  go(el=>{
    const av = available(true);
    if(!UI.pickMode) UI.pickMode = 'deck';
    const two = S.people.length>1;
    el.innerHTML = `<div class="ptop"><button class="icon-btn" data-back aria-label="Назад"><svg width="20" height="20" viewBox="0 0 20 20" fill="none"><path d="M12.5 4 6.5 10l6 6" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg></button><h2>Что хочется?</h2><button class="icon-btn" id="filt" aria-label="Фильтры">${FILTER_ICO}<i class="fdot"></i></button></div>
      ${voterBar()}
      <div id="pbody"></div>
      <div class="foot"><button class="btn primary gobtn" id="next">${UI.browse?'Готово':'Собрать меню'}<span class="cnt" id="fc"></span></button></div>`;
    bindBack(el,'pick');
    // открыто из «Рецептов»: «Назад» и «Готово» просто возвращают в приложение, меню не пересобирается
    const leave = () => { UI.browse=false; UI.refresh=null; route(); };
    if(UI.browse) el.querySelector('[data-back]').onclick = leave;
    const body = el.querySelector('#pbody');
    const fc = () => { const n = two ? av.filter(isMatch).length : av.filter(r=>V(voterId(),r.id)===1).length;
      el.querySelector('#fc').textContent = n ? `${n} ${two?plural(n,['совпадение','совпадения','совпадений']):plural(n,['блюдо','блюда','блюд'])}` : '';
      el.querySelectorAll('[data-voter] small').forEach(s=>{ s.textContent='♥ '+likeCount(s.closest('[data-voter]').dataset.voter); }); };
    const draw = () => {
      el.classList.toggle('fit', UI.pickMode==='deck');
      el.querySelector('#filt').classList.toggle('on', UI.pickFilter!=='all' || !!UI.pickCls);
      if(UI.pickMode==='deck') drawDeck(body, av, fc);
      else { const l = filterList(av, UI.pickFilter, UI.pickCls); body.innerHTML = `<div class="rgrid">${l.length ? l.map(r=>rcard(r)).join('') : '<p class="empty">Здесь пусто. Попробуй другой фильтр.</p>'}</div>`; bindCards(body, fc); }
      fc(); };
    UI.refresh = draw;
    bindVoter(el, draw);
    el.querySelector('#filt').onclick = () => openPickFilters(two, draw);
    el.querySelector('#next').onclick = UI.browse ? leave : () => { UI.variants=null; setStep('variants'); };
    draw();
  });
}

/* варианты */
function scVariants(){
  if(!UI.variants) UI.variants = VARIANTS.map(v=>generate(v[0], UI.seed));
  go(el=>{
    el.innerHTML = wtop('variants') + `<h2>Три варианта меню</h2><p class="sub">Все три попадают в калораж каждого — отличаются акцентом. Выбери, какой ближе.</p>
      <div class="stack" id="vs">${UI.variants.map((pl,i)=>{ const v=VARIANTS[i], st=planStats(pl); const ids=[...new Set(pl.batches.filter(b=>b.slot!=='s').map(b=>b.rid))].slice(0,8);
        return `<button class="variant" data-v="${i}"><div><h3>${v[1]}</h3><p class="small">${v[2]}</p></div>
          <div class="strip">${ids.map(id=>`<img src="${dishArt(RX[id].art,id)}" alt="">`).join('')}</div>
          <div class="stats"><span><b class="num">${st.uniq}</b> ${plural(st.uniq,['блюдо','блюда','блюд'])}</span><span>≈ <b class="num">${String(st.hours).replace('.',DEC)} ч</b> у плиты за неделю</span><span>белок в день: ${S.people.map((p,k)=>`${esc(p.name)} <b class="num">${st.per[k]} г</b>`).join(', ')}</span><span><b class="num">${money(planCost(pl),1)}</b> за неделю</span></div></button>`;}).join('')}</div>
      <button class="link" id="reroll" style="margin:16px auto 0">Показать другие варианты</button>
      <div class="foot" style="padding-top:4px"></div>`;
    bindBack(el,'variants');
    el.querySelectorAll('[data-v]').forEach(b=>b.onclick=()=>{ S.plan = UI.variants[+b.dataset.v]; S.checked = {}; UI.editing=false; UI.tab='menu'; UI.day=0; UI.dayAuto=null; S.step='app'; save(); route(); toast('Меню готово. Приятного аппетита!'); });
    el.querySelector('#reroll').onclick = () => { UI.seed++; UI.variants=null; scVariants(); };
  });
}
const plural = (n,f) => f[(n%10===1&&n%100!==11)?0:(n%10>=2&&n%10<=4&&(n%100<10||n%100>=20))?1:2];

/* ───────── приложение ───────── */
const TABS = [['menu','Меню','<path d="M4 6h16M4 12h16M4 18h10"/>'],['shop','Покупки','<path d="M5 7h14l-1.2 11.2a2 2 0 0 1-2 1.8H8.2a2 2 0 0 1-2-1.8z"/><path d="M9 7a3 3 0 0 1 6 0"/>'],['cook','Готовка','<path d="M4 11h16v5a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4z"/><path d="M2 11h20M9 7c0-1.5 1-1.5 1-3M14 7c0-1.5 1-1.5 1-3"/>'],['recipes','Рецепты','<path d="M6 4h10a2 2 0 0 1 2 2v14l-3-2-3 2-3-2-3 2V6a2 2 0 0 1 2-2z"/><path d="M9 9h6M9 13h4"/>']];
function drawTabs(){
  const t=$('#tabs');
  t.innerHTML = `<div class="in2">${TABS.map(([k,n,p])=>`<button class="tab" data-tab="${k}" aria-current="${UI.tab===k}"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${p}</svg>${n}</button>`).join('')}</div>`;
  t.querySelectorAll('[data-tab]').forEach(b=>b.onclick=()=>{ if(UI.tab===b.dataset.tab) return; UI.tab=b.dataset.tab; drawTabs(); scApp(); });
}
function scApp(silent){
  drawTabs();
  const render = el => {
    el.innerHTML = `<div class="apptop"><h3>${{menu:'Меню на неделю',shop:'Список покупок',cook:'План готовки',recipes:'Рецепты'}[UI.tab]}</h3><button class="icon-btn" id="settings" aria-label="Настройки"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M4 7h10M18 7h2M4 17h4M12 17h8"/><circle cx="16" cy="7" r="2"/><circle cx="10" cy="17" r="2"/></svg></button></div><div id="body"></div><div class="tabpad"></div>`;
    el.querySelector('#settings').onclick = openSettings;
    ({menu:tabMenu, shop:tabShop, cook:tabCook, recipes:tabRecipes})[UI.tab](el.querySelector('#body'));
  };
  if(silent){ const cur = stage.querySelector('.screen'); if(cur){ render(cur); return; } }
  go(render);
}
function tabMenu(el){
  const pl = S.plan; if(!pl) return;
  const v = VARIANTS.find(x=>x[0]===pl.key);
  // при первом показе за день открываем сегодняшний день недели плана
  const ti = todayIdx(pl.start), autoKey = pl.key+'|'+pl.start+'|'+todayYmd();
  if(UI.dayAuto !== autoKey){ UI.dayAuto = autoKey; if(ti>=0 && ti<=6) UI.day = ti; }
  UI.day = clamp(UI.day,0,6);
  const cookSet = new Set(pl.batches.filter(b=>RX[b.rid]&&RX[b.rid].time>6).map(b=>b.cookDay));
  const mon = nextMonday(), tod = todayYmd();
  const weekNote = ti>6 ? `<div class="card weekover"><p><b>Неделя этого меню закончилась. Соберём новое?</b></p><div class="chips">
      <button class="chip" data-newstart="${tod}">С сегодня, ${dShort(new Date(tod+'T12:00:00'))}</button>
      ${mon!==tod?`<button class="chip" data-newstart="${mon}">С понедельника, ${dShort(new Date(mon+'T12:00:00'))}</button>`:''}</div></div>`
    : ti<0 ? `<p class="small weeksoon">Меню ещё не началось — первый день впереди.</p>` : '';
  el.innerHTML = `<p class="small" style="margin:-4px 0 10px">${v?`Вариант «${v[1]}».`:''} <button class="link" id="regen">Пересобрать</button></p>
    ${weekNote}
    <div class="days" role="tablist">${[...Array(7)].map((_,i)=>{const d=dateOf(pl.start,i);return `<button class="dbtn ${cookSet.has(i)?'cook':''} ${i===ti?'today':''}" data-day="${i}" aria-pressed="${UI.day===i}"${i===ti?' aria-current="date"':''}><b>${WD[d.getDay()]}</b><span>${d.getDate()}</span><i></i></button>`;}).join('')}</div>
    <div id="dayv"></div>`;
  el.querySelector('#regen').onclick = () => { UI.variants=null; UI.seed++; setStep('variants'); };
  el.querySelectorAll('[data-newstart]').forEach(b=>b.onclick=()=>{ S.prefs.start=b.dataset.newstart; UI.variants=null; UI.seed++; UI.dayAuto=null; save(); setStep('variants'); });
  const setDay = i => { UI.day=clamp(i,0,6); el.querySelectorAll('[data-day]').forEach(x=>x.setAttribute('aria-pressed',+x.dataset.day===UI.day)); const v=el.querySelector('#dayv'); v.style.animation='none'; v.offsetHeight; v.style.animation=''; drawDay(v); };
  el.querySelectorAll('[data-day]').forEach(b=>b.onclick=()=>setDay(+b.dataset.day));
  // свайп влево/вправо по дню — соседний день
  const dv = el.querySelector('#dayv'); let tx=null, ty=0;
  dv.addEventListener('touchstart', e=>{ tx=e.touches[0].clientX; ty=e.touches[0].clientY; }, {passive:true});
  dv.addEventListener('touchend', e=>{ if(tx===null) return; const dx=e.changedTouches[0].clientX-tx, dy=e.changedTouches[0].clientY-ty; tx=null;
    if(Math.abs(dx)>70 && Math.abs(dx)>Math.abs(dy)*1.5){ const n=UI.day+(dx<0?1:-1); if(n>=0&&n<=6) setDay(n); } }, {passive:true});
  drawDay(dv);
}
function ring(frac, color, size){ const r=(size-8)/2, c=2*Math.PI*r, f=clamp(frac,0,1);
  return `<svg class="ring" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}" aria-hidden="true"><circle cx="${size/2}" cy="${size/2}" r="${r}" fill="none" stroke="rgba(43,27,85,.12)" stroke-width="7"/><circle cx="${size/2}" cy="${size/2}" r="${r}" fill="none" stroke="${color}" stroke-width="7" stroke-linecap="round" stroke-dasharray="${c}" stroke-dashoffset="${c*(1-f)}" transform="rotate(-90 ${size/2} ${size/2})" style="transition:stroke-dashoffset .7s var(--soft)"/></svg>`; }
function drawDay(el){
  const pl=S.plan, d=UI.day, date=dateOf(pl.start,d);
  const tot = dayTotals(pl,d);
  const sum = `<div class="card dsum">${tot.map((t,i)=>{ const fr=t.kcal/Math.max(1,t.target), ok=Math.abs(1-fr)<=.08;
      return `<div class="dsp">${ring(fr, ok?'var(--leaf)':'var(--cherry)', 52)}<div class="dsi"><span class="dsn">${ico(t.p, S.people.indexOf(t.p))}${esc(t.p.name)}</span><b class="num">${nf(t.kcal)}</b><span class="small num">из ${nf(t.target)} ккал · белок ${t.prot} г</span></div></div>`; }).join('')}</div>`;
  const groups = SLOTS.map(s=>[s,(pl.days[d][s]||[])]).filter(([,ids])=>ids.length).map(([s,ids])=>{
    const rows = ids.map(id=>{ const b=pl.batches[id], r=RX[b.rid]; if(!r) return '';
      const ppl = peopleOf(b);
      const cooked = r.out ? `<span class="lefto">Из заведения · ${money(costPortion(r),1)}</span>` : b.cookDay<d ? `<span class="lefto">Приготовлено в ${WD[dateOf(pl.start,b.cookDay).getDay()].toLowerCase()}</span>` : b.eat.length>1 ? `<span class="lefto">Готовим сразу на ${b.eat.length} ${plural(b.eat.length,['приём','приёма','приёмов'])}</span>` : '';
      return `<div class="meal" data-open="${esc(r.id)}" data-batch="${b.id}" role="button" tabindex="0">
        <img src="${dishArt(r.art,r.id)}" alt="">
        <div class="mb"><span class="mn">${esc(r.name)}</span>${cooked}
          <div class="portions">${ppl.map(p=>{const m=mult(p,r,s),i=S.people.indexOf(p);return `<span class="pp" title="${esc(p.name)}: порция ×${fmtMult(m)}"><i style="background:${COLORS[i%6]}">${esc(p.name.charAt(0).toUpperCase())}</i>${nf(r.kcal*m)} ккал</span>`;}).join('')}${r.out?'':tmin(r.time)}</div></div>
        <button class="swap" data-swap="${b.id}" aria-label="Заменить блюдо"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9h13l-3-3M20 15H7l3 3"/></svg></button></div>`; }).join('');
    return `<section class="slotg"><h4 class="slot-h">${SLOT[s]}</h4><div class="stack" style="gap:10px">${rows}</div></section>`; }).join('');
  el.innerHTML = `<h2 class="dayh">${WDL[date.getDay()].replace(/^./,c=>c.toUpperCase())}, ${dShort(date)}</h2>${sum}${groups}
    <p class="small" style="margin-top:14px">Калории в кружках — сколько съест каждый за день с учётом своей порции.</p>`;
  el.querySelectorAll('[data-open]').forEach(c=>{ const open=()=>openRecipe(c.dataset.open, +c.dataset.batch); c.onclick=e=>{ if(e.target.closest('[data-swap]')) return; open(); }; c.onkeydown=e=>{ if(e.key==='Enter'){open();} }; });
  el.querySelectorAll('[data-swap]').forEach(b=>b.onclick=e=>{ e.stopPropagation(); openSwap(+b.dataset.swap); });
}
const CAT_ICO = {veg:'🥦',fruit:'🍎',meat:'🥩',fish:'🐟',dairy:'🥛',grain:'🌾',legume:'🫘',sauce:'🥫',pantry:'🧂'};
function tabShop(el){
  const groups = shopping(S.plan);
  S.extra = Array.isArray(S.extra) ? S.extra : [];
  const all = Object.values(groups).flat().filter(x=>x.g>0).map(x=>x.k).concat(S.extra.map(x=>'x:'+x.id));
  UI.shopOpen = UI.shopOpen || {};
  const cnt = () => all.filter(k=>S.checked[k]).length;
  const BOX = '<span class="box"><svg viewBox="0 0 12 12" fill="none"><path d="M2 6.5 5 9l5-6" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg></span>';
  const itemHtml = x => `<button class="item ${S.checked[x.k]?'done':''}" data-ck="${x.k}">${BOX}<span class="nm">${esc(ING[x.k][0])}</span><span class="q">${fmtQty(x.k,x.g)}</span></button>`;
  const extraHtml = x => `<div class="item xitem ${S.checked['x:'+x.id]?'done':''}" data-ck="x:${esc(x.id)}" role="button" tabindex="0">${BOX}<span class="nm">${esc(x.t)}</span><button class="xdel" data-xdel="${esc(x.id)}" aria-label="Удалить">${CROSS}</button></div>`;
  const openMine = UI.shopOpen.mine!==false;
  const mine = `<div class="shopcat ${openMine?'':'shut'}" data-cat="mine"><button class="cath" data-tog="mine" aria-expanded="${openMine}"><span class="ci" aria-hidden="true">📝</span><b>Своё</b><span class="cc num">${S.extra.filter(x=>S.checked['x:'+x.id]).length}/${S.extra.length}</span><svg class="chev" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6"/></svg></button>
      <div class="catb"><div class="card list">${S.extra.map(extraHtml).join('')}<form class="xadd" id="xadd"><input class="in" id="xin" maxlength="60" placeholder="Например, кофе" autocomplete="off" enterkeyhint="done"><button class="btn sm primary" type="submit" aria-label="Добавить">+</button></form></div></div></div>`;
  el.innerHTML = `<div class="card shophead"><div class="trow"><b>Куплено <span class="num" id="dn">${cnt()}</span> из ${all.length}</b><button class="btn sm" id="copy">Скопировать</button></div><div class="bar"><i id="pb" style="width:${clamp(cnt()/Math.max(1,all.length)*100,0,100)}%"></i></div><p class="small" style="margin-top:8px">На всю неделю, с учётом порций каждого.</p><p class="small" style="margin-top:4px">В магазине примерно <b class="num">${money(planCost(S.plan,true))}</b> — цены ориентировочные (${esc(((window.COUNTRIES||{})[country()]||{}).name||'')}).</p></div>
    ${mine}
    ${CAT_ORDER.filter(c=>groups[c]).map(c=>{ const list=groups[c].slice().sort((a,b)=>(!!S.checked[a.k])-(!!S.checked[b.k])); const real=list.filter(x=>x.g>0||c==='pantry'); const done=real.filter(x=>S.checked[x.k]).length; const open = UI.shopOpen[c]!==false;
      return `<div class="shopcat ${open?'':'shut'}" data-cat="${c}"><button class="cath" data-tog="${c}" aria-expanded="${open}"><span class="ci" aria-hidden="true">${CAT_ICO[c]||''}</span><b>${c==='pantry'?'Проверь, есть ли дома':CATS[c]}</b><span class="cc num">${done}/${real.length}</span><svg class="chev" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6"/></svg></button>
        <div class="catb"><div class="card list">${list.map(itemHtml).join('')}</div></div></div>`; }).join('')}`;
  const upd = () => { const n=cnt(); el.querySelector('#dn').textContent=n; el.querySelector('#pb').style.width=clamp(n/Math.max(1,all.length)*100,0,100)+'%';
    el.querySelectorAll('.shopcat').forEach(sc=>{ const items=[...sc.querySelectorAll('[data-ck]')]; sc.querySelector('.cc').textContent=`${items.filter(i=>i.classList.contains('done')).length}/${items.length}`; }); };
  el.querySelectorAll('[data-ck]').forEach(b=>b.onclick=e=>{ if(e.target.closest('[data-xdel]')) return; const k=b.dataset.ck; S.checked[k]=!S.checked[k]; if(!S.checked[k]) delete S.checked[k]; b.classList.toggle('done', !!S.checked[k]); upd(); save(); });
  el.querySelectorAll('[data-xdel]').forEach(b=>b.onclick=e=>{ e.stopPropagation(); const id=b.dataset.xdel; S.extra=S.extra.filter(x=>x.id!==id); delete S.checked['x:'+id]; save(); tabShop(el); });
  el.querySelector('#xadd').onsubmit = e => { e.preventDefault(); const t=el.querySelector('#xin').value.trim(); if(!t) return; S.extra.push({id:Date.now().toString(36), t}); save(); UI.shopOpen.mine=true; tabShop(el); const i=el.querySelector('#xin'); i && i.focus(); };
  el.querySelectorAll('[data-tog]').forEach(b=>b.onclick=()=>{ const c=b.dataset.tog, sc=b.closest('.shopcat'), open=sc.classList.contains('shut'); sc.classList.toggle('shut', !open); b.setAttribute('aria-expanded', open); UI.shopOpen[c]=open; });
  el.querySelector('#copy').onclick = async () => {
    const T = window.T || (x=>x);
    const own = S.extra.filter(x=>!S.checked['x:'+x.id]);
    const txt = (own.length ? T('Своё')+':\n'+own.map(x=>'— '+x.t).join('\n')+'\n\n' : '') + CAT_ORDER.filter(c=>groups[c]).map(c=>`${c==='pantry'?T('Проверить дома'):CATS[c]}:\n`+groups[c].filter(x=>!S.checked[x.k]).map(x=>`— ${ING[x.k][0]}: ${T(fmtQtyPlain(x.k,x.g))}`).join('\n')).join('\n\n');
    try{ await navigator.clipboard.writeText(txt); toast('Список скопирован — вставь его в заметки или мессенджер'); }catch(e){ toast('Не получилось скопировать'); }
  };
}
function tabCook(el){
  const pl = S.plan, kit = S.kitchen;
  const byDay = {}; pl.batches.forEach(b=>{ if(!b.eat.length || !RX[b.rid] || RX[b.rid].out) return; (byDay[b.cookDay]=byDay[b.cookDay]||[]).push(b); });
  el.innerHTML = `<p class="small" style="margin:-4px 0 4px">Когда и что готовить, на сколько порций. Нажми на блюдо — откроется рецепт с уже пересчитанными граммами.</p>` +
  Object.keys(byDay).map(Number).sort((a,b)=>a-b).map(d=>{
    const list = byDay[d].slice().sort((a,b)=>SLOTS.indexOf(a.slot)-SLOTS.indexOf(b.slot));
    const times = list.map(b=>RX[b.rid]?RX[b.rid].time:0).sort((a,b)=>b-a);
    const est = Math.round(times[0] + times.slice(1).reduce((a,t)=>a+t*.45,0));
    const big = list.some(b=>b.eat.length>2);
    const date = dateOf(pl.start,d);
    return `<div class="card session"><div class="sh"><h3>${WD[date.getDay()]}, ${dShort(date)}${big?' · мил-преп':''}</h3><span class="small num">≈ ${est>=60?Math.floor(est/60)+' ч '+(est%60)+' мин':est+' мин'}</span></div>
      ${list.map(b=>{ const r=RX[b.rid]; if(!r) return ''; const sv=servings(b); const when=b.eat.map(([dd,s])=>`${SLOT[s].toLowerCase()} ${WD[dateOf(pl.start,dd).getDay()].toLowerCase()}`).join(', ');
        return `<button class="citem" data-open="${esc(r.id)}" data-batch="${b.id}"><img src="${dishArt(r.art,r.id)}" alt=""><span class="ct"><b>${esc(r.name)}</b><span class="small">${String(Math.round(sv*10)/10).replace('.',DEC)} порц.${peopleOf(b).length<S.people.length?' для: '+peopleOf(b).map(p=>esc(p.name)).join(', '):''} · готовка ${r.time} мин · на ${when}</span></span></button>`; }).join('')}
      ${big?`<p class="small" style="margin-top:8px">Начни с самого долгого блюда, пока оно готовится — режь и вари остальное. Разложи по контейнерам сразу после остывания, храни до 3 дней. Перед едой ${reheatText(kit)}.</p>`:''}
    </div>`;}).join('');
  el.querySelectorAll('[data-open]').forEach(c=>c.onclick=()=>openRecipe(c.dataset.open, +c.dataset.batch));
}
function tabRecipes(el){
  const all = Object.values(RX).filter(r=>!r.out);
  el.innerHTML = `<button class="opt" id="browse" style="margin-bottom:12px"><span class="t"><b>Листать карточки</b><span>Вправо — хочу, влево — нет. Меню не изменится, оценки учтутся при следующей сборке.</span></span></button>` + voterBar() + `<input class="in" id="q" type="search" placeholder="Найти рецепт" value="${esc(UI.rq)}" aria-label="Поиск рецепта" style="margin-bottom:12px">
    <div class="chips scroll" style="margin-bottom:10px">${PF.map(f=>`<button class="chip" data-rf="${f[0]}" aria-pressed="${UI.rFilter===f[0]}">${f[1]}</button>`).join('')}</div>
    <div id="aiSlot"></div>
    <p class="small" id="rc" style="margin:4px 0 10px"></p><div class="rgrid" id="grid"></div>`;
  const grid = el.querySelector('#grid');
  el.querySelector('#browse').onclick = () => { UI.browse = true; $('#tabs').hidden = true; scPick(); };
  const draw = () => { const l = filterList(all, UI.rFilter, '', UI.rq).sort((a,b)=>(missingDev(a,S.kitchen).length-missingDev(b,S.kitchen).length)||a.name.localeCompare(b.name,'ru')); el.querySelector('#rc').textContent = `${l.length} ${plural(l.length,['рецепт','рецепта','рецептов'])}`; grid.innerHTML = l.map(r=>rcard(r)).join('') || '<p class="empty">Ничего не нашлось.</p>'; bindCards(grid); };
  el.querySelector('#q').oninput = e => { UI.rq = e.target.value; draw(); };
  UI.refresh = draw; bindVoter(el, draw);
  el.querySelectorAll('[data-rf]').forEach(b=>b.onclick=()=>{ UI.rFilter=b.dataset.rf; el.querySelectorAll('[data-rf]').forEach(x=>x.setAttribute('aria-pressed',x===b)); draw(); });
  draw();
  getSample().then(s=>{ if(!s) return; const slot = el.querySelector('#aiSlot'); if(!slot) return;
    slot.innerHTML = `<button class="card" id="ai" style="display:flex;gap:14px;align-items:center;width:100%;text-align:left;margin-bottom:14px;background:var(--lilac)"><span style="font-size:28px" aria-hidden="true">✦</span><span><b style="display:block">Придумать новый рецепт</b><span class="small">Claude соберёт рецепт под ваши приборы, ограничения и калораж</span></span></button>`;
    slot.querySelector('#ai').onclick = openAI; });
}

/* ───────── шторка ───────── */
let sheetClose = null;
function openSheet(html, bind){
  const sh=$('#sheet'), sc=$('#scrim');
  sh.innerHTML = '<div class="grab"><button data-grab aria-label="Свернуть"></button></div>' + html; sh.hidden=false; sh.style.transform=''; sh.style.transition=''; sc.style.opacity='';
  const openedAt = Date.now(); sc.hidden=false; sh.scrollTop=0;
  requestAnimationFrame(()=>requestAnimationFrame(()=>{ sh.classList.add('on'); sc.classList.add('on'); }));
  document.body.style.overflow='hidden';
  const close = () => { sh.style.transition=''; if(sh.style.transform) sh.style.transform='translateY(100%)'; sc.style.opacity=''; sh.classList.remove('on'); sc.classList.remove('on'); document.body.style.overflow=''; setTimeout(()=>{ if(sh.classList.contains('on')) return; sh.hidden=true; sc.hidden=true; sh.innerHTML=''; sh.style.transform=''; }, reduce?0:440); document.removeEventListener('keydown', onKey); sheetClose=null; };
  const onKey = e => { if(e.key==='Escape') close(); };
  document.addEventListener('keydown', onKey);
  sc.onclick = () => { if(Date.now()-openedAt > 400) close(); }; sheetClose = close;
  sh.querySelector('[data-grab]').onclick = () => { if(!sheetDragged) close(); };
  sh.querySelectorAll('[data-close]').forEach(b=>b.onclick=close);
  bind && bind(sh, close);
  const f = sh.querySelector('[data-close]'); f && f.focus({preventScroll:true});
}
/* смахнуть шторку вниз: за ручку или с верха содержимого */
let sheetDragged = false;
(function sheetDrag(){
  const sh=$('#sheet'), sc=$('#scrim'); let act=false, base=null, dy=0, t0=0, pulling=false, fromGrab=false;
  // base — точка, где содержимое упёрлось в верх; от неё считаем, насколько тянем вниз
  const start = (y, grab) => { if(!sheetClose) return; act=true; fromGrab=grab; base = (grab || sh.scrollTop<=0) ? y : null; dy=0; t0=Date.now(); pulling=false; sheetDragged=false; };
  const move = (y, e) => { if(!act) return;
    if(!pulling){
      if(base===null){ if(sh.scrollTop<=0){ base=y; t0=Date.now(); } return; }
      dy = y-base;
      if(dy>6 && (fromGrab || sh.scrollTop<=0)){ pulling=true; sheetDragged=true; base+=6; sh.style.transition='none'; }
      else { if(dy<-4 && !fromGrab) base=null; return; }
    }
    e.cancelable && e.preventDefault();
    dy = y-base; const d = Math.max(0,dy);
    sh.style.transform=`translateY(${d}px)`; sc.style.opacity = String(clamp(1-d/(sh.offsetHeight*.9),0,1)); };
  const end = () => { if(!act) return; act=false; base=null; if(!pulling) return; pulling=false;
    const fast = dy>40 && dy/Math.max(1,Date.now()-t0) > .5;
    sh.style.transition='';
    if(dy > Math.min(140, sh.offsetHeight*.22) || fast){ sheetClose && sheetClose(); }
    else { sh.style.transform=''; sc.style.opacity=''; }
    setTimeout(()=>{ sheetDragged=false; }, 60); };
  sh.addEventListener('touchstart', e=>start(e.touches[0].clientY, !!e.target.closest('[data-grab]')), {passive:true});
  sh.addEventListener('touchmove', e=>move(e.touches[0].clientY, e), {passive:false});
  sh.addEventListener('touchend', end); sh.addEventListener('touchcancel', end);
  // мышью — только за ручку
  sh.addEventListener('pointerdown', e=>{ if(e.pointerType==='mouse' && e.target.closest('[data-grab]')){ start(e.clientY, true); e.target.setPointerCapture(e.pointerId); } });
  sh.addEventListener('pointermove', e=>{ if(e.pointerType==='mouse') move(e.clientY, e); });
  sh.addEventListener('pointerup', e=>{ if(e.pointerType==='mouse') end(); });
})();
const closeBtn = `<button class="icon-btn close" data-close aria-label="Закрыть"><svg width="18" height="18" viewBox="0 0 18 18"><path d="M4 4l10 10M14 4 4 14" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"/></svg></button>`;
const gr = g => g>=1000 ? String(Math.round(g/100)/10).replace('.',DEC)+' кг' : Math.round(g/10)*10+' г';
/* Кому сколько положить: множитель, граммы готового блюда и ккал на тарелку, плюс вес всей кастрюли */
function portionBlock(r, b){
  const ppl = peopleOf(b), slots = [...new Set(b.eat.map(([,s])=>s))], tot = servings(b);
  const rows = ppl.map(p=>{ const i=S.people.indexOf(p);
    const parts = slots.map(s=>{ const m=mult(p,r,s); return {s, m}; }).filter((x,j,a)=>a.findIndex(y=>y.m===x.m)===j);
    const txt = parts.map(({s,m})=>`<span class="pw"><b class="num">×${fmtMult(m)}</b>${r.wt?` · <b class="num">≈ ${gr(r.wt*m)}</b>`:''} · ${nf(r.kcal*m)} ккал${parts.length>1?` <span class="small">(${SLOT[s].toLowerCase()})</span>`:''}</span>`).join('');
    return `<div class="prow">${ico(p,i)}<b class="pn">${esc(p.name)}</b><span class="pv">${txt}</span></div>`; }).join('');
  const meals = b.eat.length;
  return `<div class="pblock"><div class="ph"><b>Кому сколько</b>${r.wt?`<span class="small">всего ≈ ${gr(r.wt*tot)}${meals>1?` на ${meals} ${plural(meals,['приём','приёма','приёмов'])}`:''}</span>`:''}</div>${rows}
    ${r.out?'':`<p class="small" style="margin-top:6px">Граммы готового блюда примерные. Точнее — взвесить всё готовое блюдо и разделить: ${ppl.map(p=>`${esc(p.name)} ${Math.round(b.eat.reduce((a,[,s])=>a+mult(p,r,s),0)/Math.max(.01,tot)*100)} %`).join(', ')}.</p>`}</div>`;
}
/* ───────── подробные рецепты: подготовка, подшаги, огонь, признаки готовности, таймеры ───────── */
const detailOf = id => { const d=(window.RXD||{})[id]; return d ? (d[window.LANG||'ru'] || d.ru) : null; };
const detailMode = () => { try{ return localStorage.getItem('weekmenu.detail')!=='0'; }catch(e){ return true; } };
const setDetailMode = on => { try{ localStorage.setItem('weekmenu.detail', on?'1':'0'); }catch(e){} };
const FIRE = {min:'минимальный огонь', low:'слабый огонь', mid:'средний огонь', midhigh:'выше среднего', high:'сильный огонь'};
function effMin(op, d, a){ const m=+a[0]||0, t=+a[1]||0;
  switch(op){ case 'BAKE': return d==='oven'?t:Math.round(t*.75); case 'AIR': return d==='airfryer'?t:Math.round(t*1.4);
    case 'GRILL': return d==='airfryer'?m+2:d==='oven'?m+5:m; case 'FRY': return d==='stove'?m:m+2; case 'BOIL': return d==='stove'?m:m+5;
    case 'STEW': return d==='stove'?m:m+10; case 'STEAM': return d==='stove'?m+2:m; default: return 0; } }
/* текст подробного шага: количества на выбранные порции выделены, приборы подставлены; минуты — для таймера */
/* фраза сковороды говорит «на среднем огне», а у шага свой огонь — берём огонь шага */
const FIRE_IN = (()=>{ const lang=(document.documentElement.lang||'ru').slice(0,2);
  if(lang==='en') return {min:'over the lowest heat',low:'over low heat',mid:'over medium heat',midhigh:'over medium-high heat',high:'over high heat'};
  if(lang==='de') return {min:'bei kleinster Hitze',low:'bei schwacher Hitze',mid:'bei mittlerer Hitze',midhigh:'bei mittlerer bis starker Hitze',high:'bei starker Hitze'};
  return {min:'на минимальном огне',low:'на слабом огне',mid:'на среднем огне',midhigh:'на огне выше среднего',high:'на сильном огне'}; })();
const withFire = (x, f) => (f && f!=='mid' && FIRE_IN[f]) ? Object.assign({}, x, {html: x.html.split(FIRE_IN.mid).join(FIRE_IN[f])}) : x;
function detText(text, r, sv, kit, sentence){
  let html='', last=0, m, min=0; const chips=[]; const re=/\{([A-Z]+)([^}]*)\}/g;
  while((m=re.exec(text))){
    html += esc(text.slice(last, m.index));
    const op=m[1], a=m[2].trim().split(/\s+/).filter(Boolean);
    if(op==='Q'){ const it=r.I.find(x=>x.k===a[0]); html += `<span class="am">${it&&it.g ? fmtQtyPlain(a[0], it.g*sv*fracOf(a[1])).replace(/\s*\(.*\)$/,'') : 'по вкусу'}</span>`; }
    else if(op==='ML'||op==='G'){ const b=(+a[0]||0)*sv, v=Math.max(5, b<50?Math.round(b/5)*5:Math.round(b/10)*10);
      html += `<span class="am">${v>=1000 ? String(Math.round(v/100)/10).replace('.',DEC)+(op==='ML'?' л':' кг') : v+(op==='ML'?' мл':' г')}</span>`; }
    else if(OPS[op] && opRedundant(op, devFor(op,kit)||OPS[op].dev[0], text)){ const d=devFor(op,kit)||OPS[op].dev[0]; html = attachCompact(html, opCompact(op, a)); html += stopAfter(text, m.index, m.index + m[0].length, html); min += effMin(op,d,a); }
    else if(OPS[op]){ const o=OPS[op], d=devFor(op,kit)||o.dev[0]; const fl=window.OPS_L&&OPS_L[op]&&OPS_L[op][d];
      let t=(fl||o.t[d])(...a); const before=html.replace(/<[^>]+>/g,'').trim(); if(!before||/[.!?]$/.test(before)) t=t.charAt(0).toUpperCase()+t.slice(1);
      html += esc(t); html += stopAfter(text, m.index, m.index + m[0].length, html); min += effMin(op,d,a); if(d!==o.dev[0]) chips.push(`<span class="dev">вместо ${DEV_GEN[o.dev[0]]}</span>`); }
    last = m.index + m[0].length;
  }
  html += esc(text.slice(last)); html = html.trim();
  if(sentence!==false && !/[.!?…»):;,]$/.test(html.replace(/<[^>]+>/g,''))) html += '.';
  return {html, min, chips};
}
// доля из метки {Q ключ 1/2} или {Q ключ 0.5}
const fracOf = v => { if(!v) return 1; const p=String(v).split('/'); const x = p.length===2 ? (+p[0])/(+p[1]) : +v; return x>0 && isFinite(x) ? x : 1; };
function howHtml(r, sv, kit){
  const d = detailMode() && detailOf(r.id);
  if(!d) return `<div class="steps">${r.steps.map(s=>`<div class="st" role="button" tabindex="0"><p>${renderStep(s,kit)}</p></div>`).join('')}</div>`;
  const T = x => detText(x, r, sv, kit);
  const prep = (d.prep||[]).length ? `<div class="card dprep"><div class="dph"><b>Перед началом</b><span class="small">≈ ${Math.max(5,Math.round((d.prep.length*2+2)/5)*5)} мин</span></div>${d.prep.map(([k,how])=>{ const it=k&&r.I.find(x=>x.k===k);
      return `<div class="dpr">${k?`<div class="dpn"><b>${esc(ING[k][0])}</b>${it&&it.g?`<span class="am">${fmtQty(k, it.g*sv)}</span>`:''}</div>`:''}<div class="${k?'small':''}">${T(how).html}</div></div>`; }).join('')}</div>` : '';
  const steps = d.steps.map((s,i)=>{ const main=withFire(T(s.t), s.fire), subs=(s.sub||[]).map(T), min=main.min+subs.reduce((a,x)=>a+x.min,0), chips=main.chips.concat(...subs.map(x=>x.chips));
    const key = r.id+':'+i, run = TIMERS[key];
    return `<div class="dst" data-dst="${i}" role="button" tabindex="0"><span class="dn" data-ring="${esc(key)}"><svg viewBox="0 0 36 36" aria-hidden="true"><circle cx="18" cy="18" r="16" fill="none" stroke="rgba(43,27,85,.12)" stroke-width="3"/><circle class="rg" cx="18" cy="18" r="16" fill="none" stroke="#D91E46" stroke-width="3" stroke-linecap="round" stroke-dasharray="100.5" stroke-dashoffset="${run?100.5*(1-tProg(run)):100.5}" transform="rotate(-90 18 18)"/></svg><i>${i+1}</i></span>
      <div class="dtx">${s.tool?`<p class="dtool">${esc(s.tool)}</p>`:''}<p>${main.html}</p>${subs.length?`<ul>${subs.map(x=>`<li>${x.html}</li>`).join('')}</ul>`:''}
      ${s.fire||min||chips.length?`<div class="dchips">${s.fire?`<span class="fire">${FIRE[s.fire]||''}</span>`:''}${min?`<button class="tmr ${run?'run':''}" data-tmr="${esc(key)}" data-min="${min}" data-n="${i+1}">${run?tLeft(run):'⏱ '+min+' мин'}</button>`:''}${chips.join('')}</div>`:''}
      ${s.ok?`<p class="dok">${T(s.ok).html}</p>`:''}${s.warn?`<p class="dwarn">${T(s.warn).html}</p>`:''}${s.why?`<p class="dwhy">${T(s.why).html}</p>`:''}${s.par?`<p class="dpar">${T(s.par).html}</p>`:''}</div></div>`; }).join('');
  const box = (h, x) => x ? `<div class="dbox"><b>${h}</b><p>${T(x).html}</p></div>` : '';
  return `${prep}<div class="dsteps">${steps}</div>${box('Если что-то пошло не так', d.fix)}${box('Чем заменить', d.swap)}`;
}
/* таймеры шагов: идут, даже если шторку закрыть; по окончании — звук, вибрация и сообщение */
const TIMERS = {};
const tProg = t => clamp((Date.now()-t.start)/(t.end-t.start), 0, 1);
const tLeft = t => { const s=Math.max(0,Math.ceil((t.end-Date.now())/1000)); return Math.floor(s/60)+':'+String(s%60).padStart(2,'0'); };
function beep(){ try{ const A=window.AudioContext||window.webkitAudioContext; const c=new A(); [0,.28,.56].forEach(d=>{ const o=c.createOscillator(), g=c.createGain(); o.frequency.value=880; o.connect(g); g.connect(c.destination); g.gain.setValueAtTime(.0001,c.currentTime+d); g.gain.exponentialRampToValueAtTime(.3,c.currentTime+d+.02); g.gain.exponentialRampToValueAtTime(.0001,c.currentTime+d+.22); o.start(c.currentTime+d); o.stop(c.currentTime+d+.25); }); }catch(e){} }
setInterval(()=>{ Object.entries(TIMERS).forEach(([k,t])=>{
  document.querySelectorAll(`[data-tmr="${CSS.escape(k)}"]`).forEach(b=>{ b.textContent=tLeft(t); });
  document.querySelectorAll(`[data-ring="${CSS.escape(k)}"] .rg`).forEach(c=>c.setAttribute('stroke-dashoffset', 100.5*(1-tProg(t))));
  if(Date.now()>=t.end){ delete TIMERS[k]; beep(); try{ navigator.vibrate && navigator.vibrate([300,120,300,120,300]); }catch(e){}
    toast(`Шаг ${t.n}: время вышло`, 5000);
    document.querySelectorAll(`[data-tmr="${CSS.escape(k)}"]`).forEach(b=>{ b.classList.remove('run'); b.textContent='⏱ '+t.min+' мин'; });
    document.querySelectorAll(`[data-ring="${CSS.escape(k)}"] .rg`).forEach(c=>c.setAttribute('stroke-dashoffset', 0)); } }); }, 500);
function bindHow(sh, r){
  sh.querySelectorAll('.st').forEach(st=>st.onclick=()=>st.classList.toggle('done'));
  sh.querySelectorAll('[data-dst]').forEach(st=>st.onclick=e=>{ if(e.target.closest('[data-tmr]')) return; st.classList.toggle('done'); });
  sh.querySelectorAll('[data-tmr]').forEach(b=>b.onclick=e=>{ e.stopPropagation(); const k=b.dataset.tmr;
    if(TIMERS[k]){ delete TIMERS[k]; b.classList.remove('run'); b.textContent='⏱ '+b.dataset.min+' мин'; const c=sh.querySelector(`[data-ring="${CSS.escape(k)}"] .rg`); if(c) c.setAttribute('stroke-dashoffset',100.5); return; }
    const now=Date.now(); TIMERS[k]={start:now, end:now+(+b.dataset.min)*60000, n:+b.dataset.n, min:+b.dataset.min}; b.classList.add('run'); b.textContent=tLeft(TIMERS[k]);
    try{ navigator.vibrate && navigator.vibrate(15); }catch(e){} });
}
function openRecipe(id, batchId){
  const r = RX[id]; if(!r) return;
  const kit = S.kitchen;
  const b = (batchId!=null && S.plan) ? S.plan.batches[batchId] : null;
  let sv = b ? Math.ceil(servings(b)*2)/2 : Math.max(1,S.people.length);
  const miss = missingDev(r,kit);
  const html = () => `<div class="hero"><img src="${dishArt(r.art,r.id)}" alt="">${closeBtn}</div>
    <div class="sb"><h2>${esc(r.name)}</h2><p class="sub" style="margin-bottom:10px">${esc(r.desc)}</p>
      <div class="meta"><span class="tag ${r.cls}">${CLS[r.cls]}</span>${r.out?'':tmin(r.time)}<span class="tag">${esc(CUIS[r.cuisine]||'')}</span><span class="tag eur">${money(costPortion(r),1)}${r.out?'':' за порцию'}</span>${r.keeps>0?`<span class="tag">хранится ${r.keeps>=7?'в морозилке':r.keeps+' '+plural(r.keeps,['день','дня','дней'])}</span>`:''}${r.ai?'<span class="tag ai">Придумано Claude</span>':''}</div>
      ${miss.length?`<div class="note">Для этого рецепта не хватает: ${miss.map(op=>OPS[op].dev.map(d=>DEV_NOM[d]).join(' или ')).join('; ')}.</div>`:''}
      <div class="kbju"><div class="k1"><b class="num">${nf(r.kcal)}</b><span>ккал</span></div><div class="k2"><b class="num">${r.p}</b><span>белки, г</span></div><div class="k3"><b class="num">${r.f}</b><span>жиры, г</span></div><div class="k4"><b class="num">${r.c}</b><span>углев., г</span></div></div>
      <p class="small" style="margin:-6px 0 18px${r.out?';display:none':''}">На 1 базовую порцию${r.wt?` — примерно ${gr(r.wt)} готового блюда`:''}.${whoCant(r).length?` Не подходит: ${whoCant(r).map(p=>esc(p.name)).join(', ')}.`:''}</p>
      ${b?portionBlock(r,b):''}
      ${r.out ? `<div class="note">Это готовая еда из заведения — покупать продукты и готовить не нужно. Чтобы неделя осталась в норме по калориям, порции остальных блюд чуть меньше.</div>` : `
      <h3 style="margin-bottom:10px">Ингредиенты</h3>
      <div class="svrow"><span class="svl"><b>Сколько порций</b><span class="small">${b?'как в плане — всем на все приёмы':'граммы ниже пересчитаются'}</span></span><div class="stepper"><button data-sv="-1" aria-label="Меньше порций">−</button><b class="num" id="sv">${String(sv).replace('.',DEC)}</b><button data-sv="1" aria-label="Больше порций">+</button></div></div>
      <div class="card list" id="ings">${ingList(r,sv)}</div>
      <div class="howh"><h3>Как готовить</h3>${detailOf(r.id)?`<div class="seg mini" id="dmode"><button data-dm="0" aria-pressed="${!detailMode()}">Кратко</button><button data-dm="1" aria-pressed="${detailMode()}">Подробно</button></div>`:''}</div>
      <p class="small" style="margin-bottom:12px">Нажимай на шаг, когда он сделан, — так не собьёшься.</p>
      <div id="howb">${howHtml(r, sv, kit)}</div>
      ${r.keeps>0&&r.keeps<7?`<p class="small" style="margin-top:16px">Храни в контейнере в холодильнике до ${r.keeps} ${plural(r.keeps,['дня','дней','дней'])}. Перед едой ${reheatText(kit)}.</p>`:''}
      ${r.keeps>=7?'<p class="small" style="margin-top:16px">Храни в морозилке до месяца, вари сразу из замороженного.</p>':''}
`}
      ${r.src&&r.src.url&&/^https:\/\//.test(r.src.url)?`<p class="small" style="margin-top:12px">По мотивам рецепта <a href="${esc(r.src.url)}" target="_blank" rel="noopener">${esc(r.src.title||'источник')}</a>${r.src.license?` (${esc(r.src.license)})`:''}.</p>`:''}
      <div class="rate"><span class="lbl">${S.people.length>1?'Кому нравится':'Оценка'}</span>${S.people.map((p,i)=>`<div class="rr" data-rr="${esc(p.id)}">${ico(p,i)}<b>${esc(p.name)}</b><button class="vb like" data-rv="1" aria-pressed="${V(p.id,r.id)===1}" aria-label="${esc(p.name)}: нравится">${V(p.id,r.id)===1?HEART:HEART_O}</button><button class="vb nope" data-rv="-1" aria-pressed="${V(p.id,r.id)===-1}" aria-label="${esc(p.name)}: не нравится">${CROSS}</button></div>`).join('')}</div>
      ${r.ai?'<button class="link" id="delai" style="margin-top:12px">Удалить этот рецепт</button>':''}
    </div>`;
  openSheet(html(), (sh, close)=>{
    sh.querySelectorAll('[data-sv]').forEach(btn=>btn.onclick=()=>{ sv = clamp(sv + (+btn.dataset.sv)*.5, .5, 30); sh.querySelector('#sv').textContent=String(sv).replace('.',DEC); sh.querySelector('#ings').innerHTML=ingList(r,sv); if(detailMode() && detailOf(r.id)){ sh.querySelector('#howb').innerHTML=howHtml(r,sv,kit); bindHow(sh,r); } });
    sh.querySelectorAll('[data-dm]').forEach(b=>b.onclick=()=>{ setDetailMode(b.dataset.dm==='1'); sh.querySelectorAll('[data-dm]').forEach(x=>x.setAttribute('aria-pressed',x===b)); const box=sh.querySelector('#howb'); box.style.animation='none'; box.offsetHeight; box.style.animation=''; box.innerHTML=howHtml(r,sv,kit); bindHow(sh,r); });
    bindHow(sh, r);
    sh.querySelectorAll('[data-rr]').forEach(row=>row.querySelectorAll('[data-rv]').forEach(btn=>btn.onclick=()=>{ const pid=row.dataset.rr, v=+btn.dataset.rv, nv=V(pid,r.id)===v?0:v; setVote(pid, r.id, nv);
      row.querySelectorAll('[data-rv]').forEach(x=>{ const on=+x.dataset.rv===nv; x.setAttribute('aria-pressed',on); if(x.classList.contains('like')) x.innerHTML = on?HEART:HEART_O; });
      if(nv===1 && S.people.length>1 && isMatch(r)) matchFx(r); UI.refresh && UI.refresh(); }));
    const del = sh.querySelector('#delai'); if(del) del.onclick = () => { S.custom = S.custom.filter(x=>x.id!==r.id); indexRecipes(); save(); close(); scApp(true); toast('Рецепт удалён'); };
  });
}
function ingList(r, sv){
  return r.I.map(({k,g})=>`<div class="ing"><span>${esc(ING[k][0])}</span><span class="q">${g?fmtQty(k,g*sv):'по вкусу'}</span></div>`).join('');
}
function openSwap(batchId){
  const pl=S.plan, b=pl.batches[batchId], cur=RX[b.rid];
  const av = available().filter(r => r.id!==b.rid && (b.slot==='b'?r.meal.includes('b'):b.slot==='s'?r.meal.includes('s'):/[ld]/.test(r.meal)) && (b.eat.length<2 || r.keeps>=b.eat.length-(S.prefs.style==='leftovers'?1:0)) && peopleOf(b).every(p=>okEat(r,p)));
  // ближе всего по калориям и БЖУ; совпадения и то, что нравится, — чуть выше; повторы в плане — ниже
  const dist = r => Math.abs(r.kcal-cur.kcal)/Math.max(150,cur.kcal)*3 + Math.abs(r.p-cur.p)/Math.max(10,cur.p) + Math.abs(r.f-cur.f)/Math.max(8,cur.f)*.6 + Math.abs(r.c-cur.c)/Math.max(15,cur.c)*.6
    - (isMatch(r)?.35:likers(r).length?.15:0) + pl.batches.filter(x=>x.rid===r.id).length*.3;
  const list = av.map(r=>[r,dist(r)]).sort((a,c)=>a[1]-c[1]).slice(0,12).map(x=>x[0]);
  const dlt = (v, u) => { const d=Math.round(v); return d===0 ? '' : `<em class="${d>0?'up':'dn'}">${d>0?'+':'−'}${Math.abs(d)}${u}</em>`; };
  const macro = r => `<span class="mac"><span>Б <b>${r.p}</b>${dlt(r.p-cur.p,'')}</span><span>Ж <b>${r.f}</b>${dlt(r.f-cur.f,'')}</span><span>У <b>${r.c}</b>${dlt(r.c-cur.c,'')}</span></span>`;
  openSheet(`<div class="sb" style="padding-top:20px"><div style="display:flex;justify-content:space-between;align-items:center;gap:12px"><h2>Чем заменить?</h2>${closeBtn.replace('close','')}</div>
    <p class="sub">Похожие по калориям и БЖУ — сверху. Цифры на 1 базовую порцию, порции каждому пересчитаются сами.</p>
    <div class="meal cur"><img src="${dishArt(cur.art,cur.id)}" alt=""><span class="mb"><span class="slot">Сейчас${b.eat.length>1?` · на ${b.eat.length} ${plural(b.eat.length,['приём','приёма','приёмов'])}`:''}${peopleOf(b).length<S.people.length?' · для: '+peopleOf(b).map(p=>esc(p.name)).join(', '):''}</span><span class="mn">${esc(cur.name)}</span><span class="portions"><span><b>${nf(cur.kcal)}</b> ккал</span>${macro(Object.assign({},cur))}</span></span></div>
    <div class="alts">${list.length ? list.map(r=>`<button class="meal" data-pickalt="${esc(r.id)}"><img loading="lazy" src="${dishArt(r.art,r.id)}" alt=""><span class="mb"><span class="mn">${esc(r.name)}</span><span class="portions"><span><b>${nf(r.kcal)}</b> ккал${dlt(r.kcal-cur.kcal,'')}</span>${macro(r)}</span><span class="portions">${tmin(r.time)}${isMatch(r)&&S.people.length>1?'<span class="tag match">♥ совпадение</span>':''}</span></span></button>`).join('') : '<p class="empty">Подходящих замен нет — попробуй ослабить фильтры в настройках.</p>'}</div></div>`,
  (sh, close)=>{ sh.querySelectorAll('[data-pickalt]').forEach(x=>x.onclick=()=>{ b.rid = x.dataset.pickalt; Object.keys(S.checked).forEach(k=>{ if(!k.startsWith('x:')) delete S.checked[k]; }); save(); close(); scApp(true); toast('Заменено. Список покупок обновлён.'); }); });
}
function openSettings(){
  openSheet(`<div class="sb" style="padding-top:20px"><div style="display:flex;justify-content:space-between;align-items:center;gap:12px"><h2>Настройки</h2>${closeBtn.replace('close','')}</div>
    <p class="sub">После изменений меню соберётся заново.</p>
    <div class="stack" style="gap:10px">
      <button class="opt" data-edit="people"><span class="t"><b>Люди</b><span>${S.people.map(p=>esc(p.name)).join(', ')}</span></span></button>
      <button class="opt" data-edit="goals"><span class="t"><b>Цели и калораж</b><span>${S.people.map(p=>`${esc(p.name)}: ${nf((calc(p)||{}).kcal||0)} ккал`).join(' · ')}</span></span></button>
      <button class="opt" data-edit="kitchen"><span class="t"><b>Кухня</b><span>${DEV.filter(d=>S.kitchen[d[0]]).map(d=>d[1]).join(', ')}</span></span></button>
      <button class="opt" data-edit="prefs"><span class="t"><b>Предпочтения</b><span>${STYLES.find(s=>s[0]===S.prefs.style)[1]}</span></span></button>
      <button class="opt" data-edit="pick"><span class="t"><b>Оценить блюда</b><span>Совпадений: ${Object.values(RX).filter(isMatch).length}</span></span></button>
      <button class="opt" id="lang"><span class="t"><b>Язык · Language · Sprache</b><span>${(window.LANGS||[]).map(l=>l[0]===(window.LANG||'ru')?l[1]:'').join('')||'Русский'}</span></span></button>
      <button class="opt" id="country"><span class="t"><b>Страна для цен</b><span>${esc(((window.COUNTRIES||{})[country()]||{}).name||'')}, ${country()==='ru'?'₽':'€'}</span></span></button>
    </div>
    <button class="link" id="reset" style="margin-top:18px">Начать всё с нуля</button></div>`,
  (sh, close)=>{
    sh.querySelectorAll('[data-edit]').forEach(b=>b.onclick=()=>{ close(); UI.editing = b.dataset.edit!=='pick'; UI.variants=null; S.step=b.dataset.edit; save(); route(); });
    sh.querySelector('#lang').onclick = () => { close(); setTimeout(openLang, 120); };
    sh.querySelector('#country').onclick = () => { close(); setTimeout(openCountry, 120); };
    let armed=false; sh.querySelector('#reset').onclick = e => { if(!armed){ armed=true; e.target.textContent='Точно? Нажми ещё раз — всё сотрётся'; return; } close(); const custom=S.custom; S=defaults(); S.custom=custom; save(); indexRecipes(); route(); };
  });
}

function openCountry(){
  const cur = country();
  openSheet(`<div class="sb" style="padding-top:20px"><div style="display:flex;justify-content:space-between;align-items:center;gap:12px"><h2>Страна для цен</h2>${closeBtn.replace('close','')}</div>
    <p class="sub">Цены продуктов примерные — чтобы сравнивать блюда и прикидывать бюджет недели.</p>
    <div class="stack" style="gap:10px;margin-top:6px">${Object.entries(window.COUNTRIES||{}).map(([k,c])=>`<button class="opt" data-country="${k}" aria-pressed="${k===cur}"><span class="t"><b>${esc(c.name)}</b><span>${c.cur}</span></span></button>`).join('')}</div></div>`,
  (sh, close)=>{ sh.querySelectorAll('[data-country]').forEach(b=>b.onclick=()=>{ S.prefs.country=b.dataset.country; save(); close(); UI.variants=null; if(S.step==='app') scApp(true); }); });
}
function openLang(){
  const cur = window.LANG || 'ru';
  openSheet(`<div class="sb" style="padding-top:20px"><div style="display:flex;justify-content:space-between;align-items:center;gap:12px"><h2>Язык · Language · Sprache</h2>${closeBtn.replace('close','')}</div>
    <div class="stack" style="gap:10px;margin-top:16px">${(window.LANGS||[['ru','Русский']]).map(([k,n])=>`<button class="opt" data-lang="${k}" aria-pressed="${k===cur}"><span class="t"><b>${n}</b></span></button>`).join('')}</div></div>`,
  (sh, close)=>{ sh.querySelectorAll('[data-lang]').forEach(b=>b.onclick=()=>{ if(b.dataset.lang===cur) return close(); window.setLang && window.setLang(b.dataset.lang); }); });
}
/* ───────── рецепт от Claude ───────── */
function openAI(){
  let meal = 'ld';
  openSheet(`<div class="sb" style="padding-top:20px"><div style="display:flex;justify-content:space-between;align-items:center;gap:12px"><h2>Новый рецепт</h2>${closeBtn.replace('close','')}</div>
    <p class="sub">Опиши, чего хочется. Claude учтёт ваши приборы, ограничения и цель по калориям.</p>
    <div class="chips" style="margin-bottom:12px">${[['b','Завтрак'],['ld','Обед или ужин'],['s','Перекус']].map(m=>`<button class="chip" data-m="${m[0]}" aria-pressed="${m[0]===meal}">${m[1]}</button>`).join('')}</div>
    <textarea class="in" id="want" rows="3" placeholder="Например: что-то с тыквой и курицей, тёплое и не острое" maxlength="300"></textarea>
    <button class="btn primary" id="gen" style="margin-top:14px">Придумать</button>
    <p class="small" id="aist" style="margin-top:12px"></p></div>`,
  (sh, close)=>{
    sh.querySelectorAll('[data-m]').forEach(b=>b.onclick=()=>{ meal=b.dataset.m; sh.querySelectorAll('[data-m]').forEach(x=>x.setAttribute('aria-pressed',x===b)); });
    const btn = sh.querySelector('#gen'), st = sh.querySelector('#aist');
    btn.onclick = async () => {
      const sample = await getSample(); if(!sample){ st.textContent='Сейчас Claude недоступен на этой странице.'; return; }
      btn.disabled = true; btn.innerHTML = '<span class="spin"></span> Придумываю…'; st.textContent='';
      try{
        const raw = await sample.json(aiPrompt(sh.querySelector('#want').value.trim(), meal), {modelTier:'default'});
        const rec = validateAI(raw, meal);
        S.custom = (S.custom||[]).concat(rec); indexRecipes(); save();
        close(); setTimeout(()=>{ openRecipe(rec.id); if(UI.tab==='recipes') scApp(true); }, reduce?0:450);
        toast('Готово! Рецепт добавлен в библиотеку');
      }catch(e){
        btn.disabled=false; btn.textContent='Попробовать ещё раз';
        st.textContent = e && e.code==='rate_limited' ? 'Слишком много запросов подряд. Подожди минуту.' : e && e.code==='not_granted' ? 'Нужно разрешить странице обращаться к Claude.' : 'Не получилось собрать рецепт. Попробуй переформулировать.';
      }
    };
  });
}
function aiPrompt(want, meal){
  const kit = DEV.filter(d=>S.kitchen[d[0]]).map(d=>d[1]).join(', ');
  const ex = [...new Set(S.people.flatMap(p=>p.exclude||[]))].map(x=>(EXCL.find(e=>e[0]===x)||[0,x])[1].toLowerCase()).join(', ') || 'нет';
  const gw = S.people.reduce((a,p)=>a+(goalW[p.goal]||1),0)/Math.max(1,S.people.length);
  const target = meal==='b' ? '300–450' : meal==='s' ? '120–250' : gw>=2 ? '400–550' : '450–650';
  return `Ты — шеф и диетолог. Придумай ОДИН оригинальный домашний рецепт на русском языке и верни ТОЛЬКО JSON без пояснений.
Пожелание: ${want || 'что-нибудь вкусное и полезное'}.
Приём пищи: ${{b:'завтрак',ld:'обед или ужин',s:'перекус'}[meal]}. Калорийность одной порции: ${target} ккал, много белка и овощей.
Кухонные приборы: ${kit}. Не использовать: ${ex}. Время приготовления не больше ${Math.min(S.prefs.maxTime,90)} минут.
Ингредиенты — только из этого списка ключей (граммы на 1 порцию; специи и соль — 0): ${Object.keys(ING).map(k=>k+'='+ING[k][0]).join('; ')}.
В шагах используй метки приборов, приложение подставит нужный прибор: {BAKE температура минуты} духовка/аэрогриль; {AIR температура минуты} хрустящее в аэрогриле; {GRILL минуты}; {FRY минуты} сковорода; {BOIL минуты} варка; {STEW минуты} тушение; {STEAM минуты} на пару; {BLEND} блендер; {PUREE} суп-пюре; {TOAST} подсушить хлеб. Метка заменяется фразой вида «вари на плите 10 мин», пиши шаги в повелительном наклонении, 4–7 шагов.
Картинка: vessel одно из plate,bowl,soup,pan,board,glass,jar; base — цвет основы в hex или пустая строка; items — 1–5 ключей из: ${ART_ITEMS.join(',')}; garnish — 0–2 из: ${ART_GARNISH.join(',')}.
Формат: {"name":"...","desc":"одно короткое предложение","cuisine":"одно из ${Object.keys(CUIS).join(',')}","time":минуты,"keeps":сколько дней хранится в холодильнике (0 если есть сразу),"art":{"vessel":"...","base":"#RRGGBB или пусто","items":["..."],"garnish":["..."]},"ingredients":[["ключ",граммы]],"steps":["..."]}`;
}
function validateAI(o, meal){
  if(!o || typeof o!=='object' || !o.name || !Array.isArray(o.ingredients) || !Array.isArray(o.steps)) throw new Error('bad');
  const ingr = o.ingredients.filter(x=>Array.isArray(x)&&ING[x[0]]).map(x=>`${x[0]} ${Math.max(0,Math.min(600,Math.round(+x[1]||0)))}`);
  if(ingr.length<2) throw new Error('bad');
  const a = o.art||{}; const vessels=['plate','bowl','soup','pan','board','glass','jar'];
  const items = (a.items||[]).filter(x=>ART_ITEMS.includes(x)).slice(0,5), garn=(a.garnish||[]).filter(x=>ART_GARNISH.includes(x)).slice(0,2);
  const base = /^#[0-9a-fA-F]{6}$/.test(a.base||'') ? a.base : '';
  const steps = o.steps.map(s=>String(s).slice(0,400).replace(/\{([A-Z]+)([^}]*)\}/g,(m,op)=>OPS[op]?m:'')).filter(Boolean).slice(0,10);
  return { id:'ai-'+Date.now().toString(36), ai:true, name:String(o.name).slice(0,70), desc:String(o.desc||'').slice(0,140), meal, cuisine:CUIS[o.cuisine]?o.cuisine:'home',
    time:clamp(Math.round(+o.time||30),5,180), keeps:clamp(Math.round(+o.keeps||0),0,4),
    art:`${vessels.includes(a.vessel)?a.vessel:'plate'}|${base}|${(items.length?items:['chicken']).join(',')}|${garn.join(',')}`,
    ingr:ingr.join(', '), steps };
}

/* ───────── старт ───────── */
indexRecipes();
route();
/* ───────── кнопка «Назад» на Android ───────── */
try{ history.pushState({wm:1}, ''); }catch(e){}
addEventListener('popstate', () => {
  let handled = true;
  if(sheetClose) sheetClose();
  else if(S.step!=='app' && S.step!=='welcome' && document.querySelector('#stage [data-back]')) document.querySelector('#stage [data-back]').click();
  else if(S.step==='app' && UI.tab!=='menu'){ UI.tab='menu'; scApp(); }
  else handled = false;
  if(handled){ try{ history.pushState({wm:1}, ''); }catch(e){} } else { try{ history.back(); }catch(e){} }
});
})();
