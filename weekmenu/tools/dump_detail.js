// Показывает рецепты файла для переписывания: node tools/dump_detail.js 003
const fs=require('fs'),path=require('path');
const ROOT=path.join(__dirname,'..');
const R=JSON.parse(fs.readFileSync(path.join(ROOT,'..','weekmenu-android-native','app','src','main','assets','data','recipes.json'),'utf8'));
const d=JSON.parse(fs.readFileSync(path.join(ROOT,'detail',process.argv[2]+'.json'),'utf8'));
for(const [id,L] of Object.entries(d)){
  const r=R.find(x=>x.id===id);
  console.log('### '+id+(r?' | '+(r.name.ru||r.name)+' | '+r.ingr.map(i=>i.k+(i.g?' '+i.g:'')).join(', '):''));
  console.log(JSON.stringify(L.ru));
}
