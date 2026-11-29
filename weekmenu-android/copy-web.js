// Копирует веб-приложение из ../weekmenu в www (без датасета и служебных файлов)
const fs = require('fs'), path = require('path');
const src = path.join(__dirname, '..', 'weekmenu'), dst = path.join(__dirname, 'www');
const files = ['index.html', 'app.js', 'art.js', 'dish-images.js', 'ingredients.js', 'recipes.js', 'recipes-wikibooks.js', 'prices.js', 'recipes-en.js', 'recipes-de.js', 'i18n.js', 'recipes-detail.js'];
fs.rmSync(dst, { recursive: true, force: true }); fs.mkdirSync(path.join(dst, 'fonts'), { recursive: true });
files.forEach(f => fs.copyFileSync(path.join(src, f), path.join(dst, f)));
fs.mkdirSync(path.join(dst, 'img'), { recursive: true });
fs.readdirSync(path.join(src, 'img')).forEach(f => fs.copyFileSync(path.join(src, 'img', f), path.join(dst, 'img', f)));
fs.readdirSync(path.join(src, 'fonts')).forEach(f => fs.copyFileSync(path.join(src, 'fonts', f), path.join(dst, 'fonts', f)));
console.log('www обновлён');
