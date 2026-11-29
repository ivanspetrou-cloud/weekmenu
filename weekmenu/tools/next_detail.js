// Показывает следующие рецепты без подробной версии: node tools/next_detail.js [сколько]
const fs = require('fs'), path = require('path');
const D = path.join(__dirname, '..', '..', 'weekmenu-ios-native', 'WeekMenu', 'Resources', 'Data');
const r = JSON.parse(fs.readFileSync(path.join(D, 'recipes.json'), 'utf8'));
const done = new Set(Object.keys(JSON.parse(fs.readFileSync(path.join(D, 'details.json'), 'utf8'))));
const left = r.filter(x => !done.has(x.id));
console.log(`осталось: ${left.length}`);
left.slice(0, +process.argv[2] || 5).forEach(x => {
  console.log(`### ${x.id} | ${x.name.ru} | ${x.time} мин | хранится ${x.keeps}`);
  console.log(x.ingr.map(i => i.k + ' ' + i.g).join(', '));
  x.steps.ru.forEach((s, i) => console.log(`${i + 1}. ${s}`));
});
