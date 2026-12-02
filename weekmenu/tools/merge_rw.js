// Переносит переписанные рецепты из detail/rw/NNN.json в detail/NNN.json и удаляет черновик.
//   node tools/merge_rw.js
const fs = require('fs'), path = require('path');
const DIR = path.join(__dirname, '..', 'detail'), RW = path.join(DIR, 'rw');
if (!fs.existsSync(RW)) { console.log('нет черновиков'); process.exit(0); }
let n = 0;
for (const f of fs.readdirSync(RW).filter(f => f.endsWith('.json')).sort()) {
  const draft = JSON.parse(fs.readFileSync(path.join(RW, f), 'utf8'));
  const target = path.join(DIR, f);
  const cur = JSON.parse(fs.readFileSync(target, 'utf8'));
  for (const [id, langs] of Object.entries(draft)) {
    if (!cur[id]) throw new Error(`${f}: ${id} нет в ${f}`);
    for (const L of ['ru', 'en', 'de']) if (!langs[L]) throw new Error(`${f}: ${id} без языка ${L}`);
    cur[id] = langs; n++;
  }
  fs.writeFileSync(target, JSON.stringify(cur, null, 1));
  fs.unlinkSync(path.join(RW, f));
}
console.log('перенесено рецептов:', n);
