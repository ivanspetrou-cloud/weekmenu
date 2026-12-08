/* Языки интерфейса: ru (исходный), en, de.
   Подключается после данных (ингредиенты, рецепты, их переводы) и до app.js.
   Данные переводятся на месте (названия продуктов, рецепты, фразы приборов в шагах),
   остальной интерфейс — по словарю: каждый русский текст в DOM заменяется переводом. */
(function(){
'use strict';
const KEY = 'weekmenu.lang';
let L = null;
try{ L = localStorage.getItem(KEY); }catch(e){}
if(L!=='ru' && L!=='en' && L!=='de'){ const n=(navigator.language||'ru').slice(0,2).toLowerCase(); L = n==='de' ? 'de' : n==='en' ? 'en' : 'ru'; }
window.LANG = L;
window.LANGS = [['ru','Русский'],['en','English'],['de','Deutsch']];
window.setLang = l => { try{ localStorage.setItem(KEY, l); }catch(e){} location.reload(); };
document.documentElement.lang = L;
window.DEC = L==='en' ? '.' : ',';
window.LOCALE = {ru:'ru-RU', en:'en-US', de:'de-DE'}[L];
if(L==='ru'){ window.T = s => s; return; }
const E = L==='en';
const pick = (en, de) => E ? en : de;

/* ───────── продукты ───────── */
const INGN = {
 onion:['Onion','Zwiebel'],redonion:['Red onion','Rote Zwiebel'],garlic:['Garlic','Knoblauch'],carrot:['Carrots','Karotten'],potato:['Potatoes','Kartoffeln'],sweetpotato:['Sweet potato','Süßkartoffel'],tomato:['Tomatoes','Tomaten'],cherry:['Cherry tomatoes','Kirschtomaten'],cucumber:['Cucumbers','Gurken'],bellpepper:['Bell pepper','Paprika (Gemüse)'],zucchini:['Zucchini','Zucchini'],eggplant:['Eggplant','Aubergine'],broccoli:['Broccoli','Brokkoli'],cauliflower:['Cauliflower','Blumenkohl'],cabbage:['White cabbage','Weißkohl'],spinach:['Spinach','Spinat'],lettuce:['Lettuce','Blattsalat'],arugula:['Arugula','Rucola'],greenbeans:['Green beans (frozen)','Grüne Bohnen (TK)'],peas:['Green peas (frozen)','Erbsen (TK)'],corn:['Canned sweetcorn','Mais (Dose)'],mushrooms:['Mushrooms','Champignons'],beet:['Beetroot','Rote Bete'],pumpkin:['Pumpkin','Kürbis'],avocado:['Avocado','Avocado'],greenonion:['Spring onions','Frühlingszwiebeln'],dill:['Dill','Dill'],parsley:['Parsley','Petersilie'],cilantro:['Coriander leaves','Koriandergrün'],basil:['Basil','Basilikum'],ginger:['Ginger','Ingwer'],chili:['Chili pepper','Chilischote'],lemon:['Lemon','Zitrone'],leek:['Leek','Lauch'],celery:['Celery','Staudensellerie'],radish:['Radishes','Radieschen'],asparagus:['Green asparagus','Grüner Spargel'],kale:['Kale','Grünkohl'],brussels:['Brussels sprouts','Rosenkohl'],pickles:['Pickled cucumbers','Salzgurken'],sauerkraut:['Sauerkraut','Sauerkraut'],mint:['Fresh mint','Frische Minze'],lime:['Lime','Limette'],frozenmix:['Frozen mixed vegetables','Gemüsemischung (TK)'],
 banana:['Bananas','Bananen'],apple:['Apples','Äpfel'],berries:['Berries (frozen or fresh)','Beeren (TK oder frisch)'],orange:['Oranges','Orangen'],pear:['Pears','Birnen'],raisins:['Raisins','Rosinen'],pineapple:['Canned pineapple (in juice)','Ananas (Dose, im Saft)'],
 chicken:['Chicken breast','Hähnchenbrustfilet'],chickenthigh:['Boneless skinless chicken thighs','Hähnchenschenkel ohne Haut und Knochen'],chickenmince:['Minced chicken','Hähnchenhackfleisch'],turkey:['Turkey breast','Putenbrustfilet'],turkeymince:['Minced turkey','Putenhackfleisch'],turkeyham:['Turkey ham','Putenschinken'],beef:['Lean beef','Rindfleisch (mager)'],beefmince:['Minced beef','Rinderhackfleisch'],pork:['Pork tenderloin','Schweinefilet'],salmon:['Salmon fillet','Lachsfilet'],smokedsalmon:['Lightly salted salmon','Graved Lachs / Räucherlachs'],whitefish:['White fish (cod, pollock)','Weißfisch (Kabeljau, Seelachs)'],tuna:['Tuna in water','Thunfisch im eigenen Saft'],shrimp:['Peeled shrimp','Garnelen, geschält'],
 egg:['Eggs','Eier'],milk:['Milk 1.5%','Milch 1,5 %'],kefir:['Kefir 1%','Kefir 1 %'],yogurt:['Greek yogurt 2%','Griechischer Joghurt 2 %'],plantmilk:['Plant milk (soy or oat)','Pflanzendrink (Soja oder Hafer)'],soyyogurt:['Unsweetened soy yogurt','Sojajoghurt ohne Zucker'],hummus:['Hummus','Hummus'],maple:['Maple syrup','Ahornsirup'],mango:['Mango','Mango'],cottage:['Cottage cheese 5%','Körniger Frischkäse / Quark'],cheese:['Semi-hard cheese','Schnittkäse'],mozzarella:['Mozzarella','Mozzarella'],feta:['Feta','Feta'],parmesan:['Parmesan','Parmesan'],curdcheese:['Cream cheese','Frischkäse'],sourcream:['Sour cream 15%','Saure Sahne / Schmand'],cream:['Cream 10%','Kochsahne 10 %'],butter:['Butter','Butter'],ricotta:['Ricotta','Ricotta'],paneer:['Paneer','Paneer'],
 rice:['Rice','Reis'],arborio:['Risotto rice (arborio)','Risottoreis (Arborio)'],buckwheat:['Buckwheat','Buchweizen'],oats:['Rolled oats','Haferflocken'],bulgur:['Bulgur','Bulgur'],quinoa:['Quinoa','Quinoa'],couscous:['Couscous','Couscous'],millet:['Millet','Hirse'],semolina:['Semolina','Grieß'],pasta:['Durum wheat pasta','Nudeln aus Hartweizen'],lasagna:['Lasagne sheets','Lasagneplatten'],spaghetti:['Spaghetti','Spaghetti'],noodles:['Wheat noodles','Weizennudeln'],ricenoodles:['Rice noodles','Reisnudeln'],bread:['Wholegrain bread','Vollkornbrot'],baguette:['Baguette or ciabatta','Baguette oder Ciabatta'],ryebread:['Rye bread','Roggenbrot'],tortilla:['Wheat tortillas','Weizentortillas'],bun:['Burger buns','Burgerbrötchen'],flour:['Wheat flour','Weizenmehl'],barley:['Pearl barley','Perlgraupen'],cornmeal:['Cornmeal (polenta)','Polenta (Maisgrieß)'],pita:['Pita bread','Pitabrot'],crispbread:['Wholegrain crispbread','Vollkorn-Knäckebrot'],breadcrumbs:['Breadcrumbs','Paniermehl'],ricepaper:['Rice paper','Reispapier'],popcorn:['Popcorn kernels','Popcornmais'],starch:['Cornstarch','Speisestärke'],
 lentils:['Red lentils','Rote Linsen'],chickpeas:['Canned chickpeas','Kichererbsen (Dose)'],beans:['Canned red beans','Kidneybohnen (Dose)'],tofu:['Tofu','Tofu'],peanutbutter:['Peanut butter','Erdnussbutter'],nuts:['Walnuts','Walnüsse'],almonds:['Almonds','Mandeln'],sesame:['Sesame seeds','Sesam'],seeds:['Pumpkin seeds','Kürbiskerne'],chia:['Chia seeds','Chiasamen'],greenlentils:['Green lentils','Grüne Linsen'],splitpeas:['Split peas','Schälerbsen'],whitebeans:['Canned white beans','Weiße Bohnen (Dose)'],blackbeans:['Canned black beans','Schwarze Bohnen (Dose)'],peanuts:['Roasted peanuts','Geröstete Erdnüsse'],cashew:['Cashews','Cashewkerne'],tahini:['Tahini (sesame paste)','Tahin (Sesampaste)'],miso:['Miso paste','Misopaste'],chickpeaflour:['Chickpea flour','Kichererbsenmehl'],
 tomatoescan:['Canned tomatoes','Tomaten (Dose)'],tomatopaste:['Tomato paste','Tomatenmark'],soy:['Soy sauce','Sojasoße'],honey:['Honey','Honig'],mustard:['Mustard','Senf'],coconutmilk:['Light coconut milk','Kokosmilch (light)'],olives:['Olives','Oliven'],mayo:['Light mayonnaise','Leichte Mayonnaise'],fishsauce:['Fish sauce','Fischsoße'],sugar:['Sugar','Zucker'],capers:['Capers','Kapern'],
 oil:['Olive or vegetable oil','Oliven- oder Pflanzenöl'],salt:['Salt','Salz'],pepper:['Ground black pepper','Schwarzer Pfeffer, gemahlen'],paprika:['Paprika (spice)','Paprikapulver'],cumin:['Cumin','Kreuzkümmel'],curry:['Curry powder','Currypulver'],herbs:['Italian herbs','Italienische Kräuter'],cinnamon:['Cinnamon','Zimt'],chiliflakes:['Chili flakes','Chiliflocken'],bakingpowder:['Baking powder','Backpulver'],bayleaf:['Bay leaf','Lorbeerblatt'],bouillon:['Stock cube or ready stock','Brühwürfel oder fertige Brühe'],turmeric:['Turmeric','Kurkuma'],coriander:['Ground coriander','Koriander, gemahlen'],garam:['Garam masala','Garam Masala'],thyme:['Thyme','Thymian'],rosemary:['Rosemary','Rosmarin'],nutmeg:['Nutmeg','Muskatnuss'],vinegar:['Vinegar (wine or apple)','Essig (Wein- oder Apfelessig)'],yeast:['Dry yeast','Trockenhefe'],vanilla:['Vanilla sugar','Vanillezucker']
};
Object.keys(INGN).forEach(k=>{ if(window.ING && ING[k]) ING[k][0] = INGN[k][E?0:1]; });
if(window.CATS){ const C = {veg:['Vegetables and herbs','Gemüse und Kräuter'],fruit:['Fruit and berries','Obst und Beeren'],meat:['Meat and poultry','Fleisch und Geflügel'],fish:['Fish and seafood','Fisch und Meeresfrüchte'],dairy:['Dairy and eggs','Milchprodukte und Eier'],grain:['Grains, bread, pasta','Getreide, Brot, Nudeln'],legume:['Legumes, tofu, nuts','Hülsenfrüchte, Tofu, Nüsse'],sauce:['Sauces and cans','Soßen und Konserven'],pantry:['Oil and spices','Öl und Gewürze']};
  Object.keys(C).forEach(k=>{ CATS[k] = C[k][E?0:1]; }); }

/* ───────── рецепты ───────── */
const RXL = E ? window.RXL_EN : window.RXL_DE;
const OUTL = {
 'ff-doner':[['Döner or shawarma','From the nearest kebab shop: meat, vegetables and sauce in flatbread.'],['Döner oder Dürüm','Vom Dönerladen um die Ecke: Fleisch, Gemüse und Soße im Fladenbrot.']],
 'ff-pizza':[['Pizza Margherita, half','Half a large pizza from a pizzeria — save the other half for later or share it.'],['Pizza Margherita, halbe','Eine halbe große Pizza aus der Pizzeria — die andere Hälfte fürs nächste Mal oder zum Teilen.']],
 'ff-burger':[['Burger with fries','A burger combo, without the soda.'],['Burger mit Pommes','Burger-Menü, ohne Softdrink.']],
 'ff-falafel':[['Falafel in pita','Chickpea balls, vegetables and tahini sauce from a Middle Eastern café.'],['Falafel im Pitabrot','Kichererbsenbällchen, Gemüse und Tahinsoße aus dem orientalischen Imbiss.']]
};
(window.OUT_RECIPES||[]).forEach(r=>{ const t=OUTL[r.id]; if(t){ r.name=t[E?0:1][0]; r.desc=t[E?0:1][1]; } });
if(RXL && window.RECIPES) RECIPES.forEach(r=>{ const t = RXL[r.id]; if(!t) return; r.steps_ru = r.steps; r.name = t[0]; r.desc = t[1]; if(t[2] && t[2].length===r.steps.length) r.steps = t[2]; });

/* ───────── фразы приборов в шагах ───────── */
window.OPS_L = E ? {
 BAKE:{oven:(t,m)=>`bake in the oven at ${t} °C for ${m} min`,airfryer:(t,m)=>`cook in the air fryer at ${t-20} °C for ${Math.round(m*.75)} min`},
 AIR:{airfryer:(t,m)=>`cook in the air fryer at ${t} °C for ${m} min, turning halfway`,oven:(t,m)=>`bake on a rack in the oven at ${+t+20} °C for ${Math.round(m*1.4)} min, turning halfway`},
 GRILL:{grillpan:m=>`cook on a grill pan for ${m} min, turning`,airfryer:m=>`cook in the air fryer at 200 °C for ${+m+2} min, turning halfway`,stove:m=>`fry in a pan with a drop of oil for ${m} min, turning`,oven:m=>`cook under the oven grill for ${+m+5} min, turning halfway`},
 FRY:{stove:m=>`cook in a pan over medium heat for ${m} min`,multicooker:m=>`cook in the multicooker on “Fry” for ${+m+2} min`},
 BOIL:{stove:m=>`boil on the stove for ${m} min`,multicooker:m=>`cook in the multicooker on “Boil” for ${+m+5} min`},
 STEW:{stove:m=>`simmer covered over low heat for ${m} min`,multicooker:m=>`stew in the multicooker on “Stew” for ${+m+10} min`,oven:m=>`braise in the oven, covered with a lid or foil, at 180 °C for ${+m+10} min`},
 STEAM:{steamer:m=>`steam in the steamer for ${m} min`,multicooker:m=>`cook in the multicooker on “Steam” for ${m} min`,stove:m=>`steam in a colander over boiling water, covered, for ${+m+2} min`},
 BLEND:{blender:()=>`blend until smooth`,handblender:()=>`blend with a stick blender until smooth`},
 PUREE:{handblender:()=>`purée with a stick blender right in the pot`,blender:()=>`pour into a blender and purée in batches, filling the jug no more than halfway`},
 TOAST:{toaster:()=>`toast the bread in the toaster`,airfryer:()=>`toast the bread in the air fryer at 190 °C for 3–4 min`,stove:()=>`toast the bread in a dry pan for 1–2 min per side`,oven:()=>`toast the bread in the oven at 200 °C for 5 min`}
} : {
 BAKE:{oven:(t,m)=>`im Ofen bei ${t} °C ${m} Min. backen`,airfryer:(t,m)=>`in der Heißluftfritteuse bei ${t-20} °C ${Math.round(m*.75)} Min. garen`},
 AIR:{airfryer:(t,m)=>`in der Heißluftfritteuse bei ${t} °C ${m} Min. garen, nach der Hälfte wenden`,oven:(t,m)=>`im Ofen auf dem Rost bei ${+t+20} °C ${Math.round(m*1.4)} Min. backen, nach der Hälfte wenden`},
 GRILL:{grillpan:m=>`in der Grillpfanne ${m} Min. braten, dabei wenden`,airfryer:m=>`in der Heißluftfritteuse bei 200 °C ${+m+2} Min. garen, nach der Hälfte wenden`,stove:m=>`in der Pfanne mit einem Tropfen Öl ${m} Min. braten, dabei wenden`,oven:m=>`im Ofen mit Grillfunktion ${+m+5} Min. garen, nach der Hälfte wenden`},
 FRY:{stove:m=>`in der Pfanne bei mittlerer Hitze ${m} Min. braten`,multicooker:m=>`im Multikocher im Modus „Braten“ ${+m+2} Min. garen`},
 BOIL:{stove:m=>`auf dem Herd ${m} Min. kochen`,multicooker:m=>`im Multikocher im Modus „Kochen“ ${+m+5} Min. garen`},
 STEW:{stove:m=>`zugedeckt bei schwacher Hitze ${m} Min. schmoren`,multicooker:m=>`im Multikocher im Modus „Schmoren“ ${+m+10} Min. garen`,oven:m=>`im Ofen mit Deckel oder Folie bei 180 °C ${+m+10} Min. schmoren`},
 STEAM:{steamer:m=>`im Dampfgarer ${m} Min. garen`,multicooker:m=>`im Multikocher im Modus „Dampf“ ${m} Min. garen`,stove:m=>`über Dampf garen: Sieb über kochendem Wasser, zugedeckt, ${+m+2} Min.`},
 BLEND:{blender:()=>`im Mixer glatt pürieren`,handblender:()=>`mit dem Stabmixer glatt pürieren`},
 PUREE:{handblender:()=>`mit dem Stabmixer direkt im Topf pürieren`,blender:()=>`in den Mixer geben und portionsweise pürieren, den Behälter höchstens halb füllen`},
 TOAST:{toaster:()=>`das Brot im Toaster rösten`,airfryer:()=>`das Brot in der Heißluftfritteuse bei 190 °C 3–4 Min. rösten`,stove:()=>`das Brot in einer trockenen Pfanne 1–2 Min. pro Seite rösten`,oven:()=>`das Brot im Ofen bei 200 °C 5 Min. rösten`}
};

/* ───────── словарь интерфейса: русский текст → перевод ───────── */
const W = [
 // приборы
 ['Плита','Stove','Herd'],['конфорки, сковорода, кастрюли','hobs, pan, pots','Kochfelder, Pfanne, Töpfe'],['Духовка','Oven','Backofen'],['запекание, противень','baking, tray','Backen, Blech'],['Аэрогриль','Air fryer','Heißluftfritteuse'],['или аэрофритюрница','or convection fryer','oder Airfryer'],['Микроволновка','Microwave','Mikrowelle'],['разогрев','reheating','Aufwärmen'],['Мультиварка','Multicooker','Multikocher'],['или скороварка','or pressure cooker','oder Schnellkochtopf'],['Пароварка','Steamer','Dampfgarer'],['готовка на пару','steam cooking','Dampfgaren'],['Блендер','Blender','Standmixer'],['стационарный, для смузи','countertop, for smoothies','für Smoothies'],['Погружной блендер','Stick blender','Stabmixer'],['для супов-пюре','for puréed soups','für Cremesuppen'],['Гриль-сковорода','Grill pan','Grillpfanne'],['или электрогриль','or electric grill','oder Elektrogrill'],['Тостер','Toaster','Toaster'],['для хлеба','for bread','für Brot'],
 ['плита','stove','Herd'],['духовка','oven','Backofen'],['аэрогриль','air fryer','Heißluftfritteuse'],['микроволновка','microwave','Mikrowelle'],['мультиварка','multicooker','Multikocher'],['пароварка','steamer','Dampfgarer'],['блендер','blender','Standmixer'],['погружной блендер','stick blender','Stabmixer'],['гриль-сковорода','grill pan','Grillpfanne'],['тостер','toaster','Toaster'],
 ['разогрей в микроволновке 2–3 минуты','reheat in the microwave for 2–3 minutes','in der Mikrowelle 2–3 Minuten aufwärmen'],['разогрей в аэрогриле при 160 °C 5–6 минут','reheat in the air fryer at 160 °C for 5–6 minutes','in der Heißluftfritteuse bei 160 °C 5–6 Minuten aufwärmen'],['разогрей в духовке при 170 °C 10 минут под фольгой','reheat in the oven at 170 °C for 10 minutes under foil','im Ofen bei 170 °C 10 Minuten unter Folie aufwärmen'],['разогрей на сковороде под крышкой с ложкой воды','reheat in a covered pan with a spoonful of water','in der Pfanne zugedeckt mit einem Löffel Wasser aufwärmen'],
 // кухни, приёмы, сытность
 ['Домашняя','Home-style','Hausmannskost'],['Итальянская','Italian','Italienisch'],['Азиатская','Asian','Asiatisch'],['Средиземноморская','Mediterranean','Mediterran'],['Мексиканская','Mexican','Mexikanisch'],['Индийская','Indian','Indisch'],['Грузинская','Georgian','Georgisch'],['Ближневосточная','Middle Eastern','Nahöstlich'],['Французская','French','Französisch'],['Американская','American','Amerikanisch'],['Европейская','European','Europäisch'],
 ['Завтрак','Breakfast','Frühstück'],['Обед','Lunch','Mittagessen'],['Ужин','Dinner','Abendessen'],['Перекус','Snack','Snack'],['завтрак','breakfast','Frühstück'],['обед','lunch','Mittagessen'],['ужин','dinner','Abendessen'],['перекус','snack','Snack'],
 ['Лёгкое','Light','Leicht'],['Умеренное','Moderate','Mittel'],['Сытное','Hearty','Sättigend'],
 // активность и цели
 ['Сидячий образ жизни','Sedentary','Sitzend'],['офис, почти без спорта','office work, little exercise','Büro, kaum Sport'],['Лёгкая активность','Light activity','Leicht aktiv'],['прогулки, 1–3 тренировки в неделю','walks, 1–3 workouts a week','Spaziergänge, 1–3 Trainings pro Woche'],['Средняя активность','Moderate activity','Mäßig aktiv'],['3–5 тренировок или работа на ногах','3–5 workouts or on your feet at work','3–5 Trainings oder Arbeit im Stehen'],['Высокая активность','High activity','Sehr aktiv'],['6–7 тренировок или физический труд','6–7 workouts or physical work','6–7 Trainings oder körperliche Arbeit'],['Очень высокая','Very high','Extrem aktiv'],['спорт дважды в день','training twice a day','Training zweimal täglich'],
 ['Интенсивное похудение','Intensive weight loss','Intensiv abnehmen'],['Быстрый результат, держать не дольше 4–6 недель','Fast results, keep it to 4–6 weeks at most','Schnelles Ergebnis, höchstens 4–6 Wochen'],['Похудение','Weight loss','Abnehmen'],['Стабильный темп, без жёстких ограничений','Steady pace, no harsh restrictions','Stetiges Tempo, ohne strenge Verbote'],['Похудение и баланс','Weight loss and balance','Abnehmen und Balance'],['Мягко, почти незаметно для режима','Gentle, hardly noticeable','Sanft, kaum spürbar'],['Баланс','Balance','Balance'],['Поддерживать вес и есть разнообразно','Keep your weight and eat a varied diet','Gewicht halten und abwechslungsreich essen'],
 ['План обновился: кто-то внёс изменения','The plan was updated by someone else','Der Plan wurde von jemand anderem geändert'],
 ['Больше белка','More protein','Mehr Eiweiß'],['Дольше сытость и проще держать дефицит','Stay full longer and keep a deficit more easily','Länger satt, Defizit leichter halten'],['Разнообразие','Variety','Abwechslung'],['Разные кухни и вкусы каждый день','Different cuisines and flavours every day','Jeden Tag andere Küchen und Geschmäcker'],['Быстро и просто','Quick and easy','Schnell und einfach'],['Меньше времени у плиты, больше заготовок','Less time at the stove, more batch cooking','Weniger Zeit am Herd, mehr Vorkochen'],
 ['по вкусу','to taste','nach Geschmack'],
 // дни недели
 ['Пн','Mo','Mo'],['Вт','Tu','Di'],['Ср','We','Mi'],['Чт','Th','Do'],['Пт','Fr','Fr'],['Сб','Sa','Sa'],['Вс','Su','So'],
 // экраны
 ['Назад','Back','Zurück'],['Меню на неделю','Weekly Menu','Wochenmenü'],
 ['Выберите, что хочется съесть, и получите готовый план: блюда на каждый день, порции под калораж каждого, список покупок и график готовки.','Pick what you feel like eating and get a ready plan: dishes for every day, portions for each person’s calorie needs, a shopping list and a cooking schedule.','Wählt aus, worauf ihr Lust habt, und bekommt einen fertigen Plan: Gerichte für jeden Tag, Portionen passend zum Kalorienbedarf jedes Einzelnen, Einkaufsliste und Kochplan.'],
 ['Рост, вес и активность — чтобы посчитать калории для каждого','Height, weight and activity — to work out calories for each person','Größe, Gewicht und Aktivität — um die Kalorien für jeden zu berechnen'],
 ['Что есть на кухне — рецепты подстроятся под ваши приборы','What’s in your kitchen — recipes adapt to your appliances','Was in eurer Küche steht — die Rezepte passen sich an eure Geräte an'],
 ['Каждый отмечает, что ему нравится, — совпадения попадут в меню первыми','Everyone marks what they like — matches go into the menu first','Jeder markiert, was ihm gefällt — Treffer kommen zuerst ins Menü'],
 ['Без регистрации и интернета: всё хранится только на этом телефоне. Настройка займёт пару минут.','No sign-up and no internet needed: everything stays on this phone. Setup takes a couple of minutes.','Ohne Anmeldung und ohne Internet: alles bleibt nur auf diesem Handy. Die Einrichtung dauert ein paar Minuten.'],
 ['Начать','Start','Los geht’s'],
 ['Кто ест?','Who’s eating?','Wer isst mit?'],['Данные нужны только для расчёта калорий и остаются в этом плане.','This is only used to work out calories and stays in this plan.','Die Daten dienen nur zur Kalorienberechnung und bleiben in diesem Plan.'],['Добавить человека','Add a person','Person hinzufügen'],['Дальше: цели','Next: goals','Weiter: Ziele'],
 ['Листать карточки','Swipe through dishes','Gerichte durchwischen'],['Вправо — хочу, влево — нет. Меню не изменится, оценки учтутся при следующей сборке.','Right — want it, left — no. The menu stays as is; ratings count next time you build one.','Rechts — will ich, links — nein. Das Menü bleibt, die Bewertungen zählen beim nächsten Mal.'],['Впиши имя каждому','Enter a name for everyone','Gib jedem einen Namen'],['Имена должны отличаться','Names must be different','Die Namen müssen sich unterscheiden'],['Выбери пол у каждого — от него зависит расчёт калорий','Choose a sex for everyone — it affects the calorie calculation','Wähle für jeden das Geschlecht — davon hängt die Kalorienberechnung ab'],['Заполни возраст, рост и вес у всех','Fill in age, height and weight for everyone','Trage Alter, Größe und Gewicht für alle ein'],['Возраст — от 10 до 100 лет','Age must be 10–100','Alter: 10 bis 100 Jahre'],['Рост — от 120 до 230 см','Height must be 120–230 cm','Größe: 120 bis 230 cm'],['Вес — от 30 до 300 кг','Weight must be 30–300 kg','Gewicht: 30 bis 300 kg'],
 ['Расход в день','Daily burn','Verbrauch pro Tag'],['Базовый обмен','Basal rate','Grundumsatz'],['ккал','kcal','kcal'],['Заполни возраст, рост и вес — посчитаю расход калорий.','Fill in age, height and weight — I’ll work out the calorie burn.','Trage Alter, Größe und Gewicht ein — dann berechne ich den Kalorienverbrauch.'],
 ['Имя','Name','Name'],['Убрать','Remove','Entfernen'],['Пол','Sex','Geschlecht'],['Женщина','Female','Frau'],['Мужчина','Male','Mann'],['Возраст','Age','Alter'],['лет','years','Jahre'],['Рост, см','Height, cm','Größe, cm'],['см','cm','cm'],['Вес, кг','Weight, kg','Gewicht, kg'],['кг','kg','kg'],['Активность в среднем за день','Average daily activity','Durchschnittliche Aktivität'],
 ['Какая цель у каждого?','What’s everyone’s goal?','Welches Ziel hat jeder?'],['От режима зависит калораж и то, какие блюда попадут в меню чаще.','The goal sets the calories and which dishes appear more often.','Das Ziel bestimmt die Kalorien und welche Gerichte öfter im Menü landen.'],['Дальше: кухня','Next: kitchen','Weiter: Küche'],
 ['Белок: около','Protein: about','Eiweiß: etwa'],['в день. Ожидаемый темп: примерно','per day. Expected pace: about','pro Tag. Erwartetes Tempo: etwa'],['в день.','per day.','pro Tag.'],['Ожидаемый темп: примерно','Expected pace: about','Erwartetes Tempo: etwa'],['в неделю.','per week.','pro Woche.'],
 ['До 18 лет — только «Баланс»: организм ещё растёт, дефицит калорий не нужен.','Under 18 — “Balance” only: the body is still growing and doesn’t need a calorie deficit.','Unter 18 nur „Balance“: der Körper wächst noch, ein Kaloriendefizit ist nicht nötig.'],
 ['Индекс массы тела ниже нормы, худеть не стоит. Лучше выбрать «Баланс».','BMI is below normal, so losing weight isn’t a good idea. Better choose “Balance”.','Der BMI liegt unter dem Normalwert, Abnehmen ist nicht ratsam. Besser „Balance“ wählen.'],
 ['Интенсивный режим лучше держать не дольше 4–6 недель, потом перейти на «Похудение».','Keep the intensive mode to 4–6 weeks at most, then switch to “Weight loss”.','Den intensiven Modus höchstens 4–6 Wochen halten, dann zu „Abnehmen“ wechseln.'],
 ['Что есть на кухне?','What’s in your kitchen?','Was steht in eurer Küche?'],
 ['Отметь приборы. Похожие подменяют друг друга: аэрогриль ⇄ духовка, пароварка ⇄ мультиварка ⇄ кастрюля с дуршлагом, блендер ⇄ погружной. Рецепты покажут время и температуру для того, что есть у вас.','Tick your appliances. Similar ones stand in for each other: air fryer ⇄ oven, steamer ⇄ multicooker ⇄ pot with a colander, blender ⇄ stick blender. Recipes show times and temperatures for what you have.','Markiere deine Geräte. Ähnliche ersetzen sich gegenseitig: Heißluftfritteuse ⇄ Backofen, Dampfgarer ⇄ Multikocher ⇄ Topf mit Sieb, Standmixer ⇄ Stabmixer. Die Rezepte zeigen Zeit und Temperatur für das, was ihr habt.'],
 ['Подходит рецептов:','Matching recipes:','Passende Rezepte:'],['Дальше: предпочтения','Next: preferences','Weiter: Vorlieben'],['С таким набором почти нечего готовить. Отметь хотя бы плиту.','There’s hardly anything to cook with this setup. Tick at least the stove.','Damit lässt sich kaum etwas kochen. Markiere mindestens den Herd.'],
 ['Мясо вообще','Any meat','Fleisch generell'],['Птицу','Poultry','Geflügel'],['Говядину','Beef','Rind'],['Свинину','Pork','Schwein'],['Рыбу','Fish','Fisch'],['Морепродукты','Seafood','Meeresfrüchte'],['Молочное','Dairy','Milchprodukte'],['Творог','Cottage cheese','Quark'],['Яйца','Eggs','Eier'],['Глютен','Gluten','Gluten'],['Бобовые','Legumes','Hülsenfrüchte'],['Орехи','Nuts','Nüsse'],['Грибы','Mushrooms','Pilze'],['Острое','Spicy food','Scharfes'],
 ['Каждый день свежее','Fresh every day','Jeden Tag frisch'],['Обед и ужин готовим в тот же день','Lunch and dinner are cooked the same day','Mittag- und Abendessen werden am selben Tag gekocht'],['Ужин с запасом на обед','Dinner plus next day’s lunch','Abendessen mit Rest fürs Mittagessen'],['Готовим вечером на двоих и на завтрашний обед','Cook in the evening for dinner and tomorrow’s lunch','Abends kochen, für das Abendessen und das Mittagessen am nächsten Tag'],['Мил-преп 3 раза в неделю','Meal prep 3 times a week','Meal Prep 3-mal pro Woche'],['Большая готовка в 1-й, 4-й и 6-й день, дальше из контейнеров','Big cooking sessions on days 1, 4 and 6, then eat from containers','Großes Kochen an Tag 1, 4 und 6, dann aus Boxen essen'],
 ['Как вы едите?','How do you eat?','Wie esst ihr?'],['Под это подстроится расписание готовки и порции.','The cooking schedule and portions will follow this.','Kochplan und Portionen richten sich danach.'],['Приёмы пищи','Meals','Mahlzeiten'],['Как готовим','How we cook','Wie wir kochen'],['Кто что не ест','Who doesn’t eat what','Wer isst was nicht'],['Если блюдо не подходит одному, ему подберётся своё, а остальным оставим выбранное.','If a dish doesn’t suit someone, they get their own and everyone else keeps the chosen one.','Passt ein Gericht für jemanden nicht, bekommt er ein eigenes, die anderen behalten das gewählte.'],
 ['Сколько времени готовить одно блюдо','Cooking time per dish','Kochzeit pro Gericht'],['до 30 мин','up to 30 min','bis 30 Min.'],['до часа','up to an hour','bis 1 Stunde'],['не важно','any','egal'],['Начало недели','Week starts','Wochenbeginn'],['Дальше: выбрать блюда','Next: choose dishes','Weiter: Gerichte wählen'],['Слишком строгие фильтры: подходит меньше 12 рецептов','Filters are too strict: fewer than 12 recipes match','Die Filter sind zu streng: weniger als 12 Rezepte passen'],
 ['Все','All','Alle'],['Завтраки','Breakfasts','Frühstück'],['Обеды и ужины','Lunch and dinner','Mittag- und Abendessen'],['Супы','Soups','Suppen'],['Перекусы','Snacks','Snacks'],['Совпадения','Matches','Treffer'],['Мои ♥','My ♥','Meine ♥'],
 ['Время приготовления','Cooking time','Kochzeit'],['Суп','Soup','Suppe'],['Обед и ужин','Main meal','Hauptgericht'],
 ['Кто сейчас выбирает','Who’s choosing now','Wer wählt gerade'],['нет','no','nein'],['♥ совпадение','♥ match','♥ Treffer'],['Нравится','Like','Gefällt mir'],['Не нравится','Dislike','Gefällt mir nicht'],
 ['← не хочу · хочу →','← nope · want →','← nein · will ich →'],['↶ вернуть','↶ undo','↶ zurück'],['ХОЧУ','WANT','WILL'],['НЕТ','NOPE','NEIN'],
 ['Фильтры','Filters','Filter'],['Что показывать','Show','Anzeigen'],['Сытность','Heartiness','Sättigung'],['Вид','View','Ansicht'],['Карточками','Cards','Karten'],['Списком','List','Liste'],['Готово','Done','Fertig'],
 ['Что хочется?','What do you fancy?','Worauf habt ihr Lust?'],['Собрать меню','Build menu','Menü erstellen'],['Здесь пусто. Попробуй другой фильтр.','Nothing here. Try another filter.','Hier ist nichts. Probier einen anderen Filter.'],
 ['Три варианта меню','Three menu options','Drei Menüvarianten'],['Все три попадают в калораж каждого — отличаются акцентом. Выбери, какой ближе.','All three fit everyone’s calories — they differ in focus. Pick the one you like.','Alle drei passen zu den Kalorien jedes Einzelnen — sie setzen nur andere Schwerpunkte. Wählt eure Variante.'],
 ['блюдо','dish','Gericht'],['блюда','dishes','Gerichte'],['блюд','dishes','Gerichte'],['у плиты за неделю','at the stove per week','am Herd pro Woche'],['Показать другие варианты','Show other options','Andere Varianten zeigen'],['Меню готово. Приятного аппетита!','Your menu is ready. Enjoy!','Das Menü ist fertig. Guten Appetit!'],
 ['Меню','Menu','Menü'],['Покупки','Shopping','Einkauf'],['Готовка','Cooking','Kochen'],['Рецепты','Recipes','Rezepte'],['Список покупок','Shopping list','Einkaufsliste'],['План готовки','Cooking plan','Kochplan'],['Настройки','Settings','Einstellungen'],['Пересобрать','Rebuild','Neu erstellen'],['Неделя этого меню закончилась. Соберём новое?','This menu’s week is over. Build a new one?','Die Woche dieses Menüs ist vorbei. Ein neues erstellen?'],['Меню ещё не началось — первый день впереди.','This menu hasn’t started yet — day one is ahead.','Dieses Menü hat noch nicht begonnen — der erste Tag liegt noch vor dir.'],
 ['Заменить блюдо','Swap dish','Gericht tauschen'],['Калории в кружках — сколько съест каждый за день с учётом своей порции.','The rings show how much each person eats in a day with their own portions.','Die Ringe zeigen, wie viel jeder pro Tag mit seiner Portion isst.'],
 ['Куплено','Bought','Gekauft'],['Скопировать','Copy','Kopieren'],['На всю неделю, с учётом порций каждого.','For the whole week, based on everyone’s portions.','Für die ganze Woche, passend zu den Portionen jedes Einzelnen.'],['Проверь, есть ли дома','Check if you have at home','Prüfe, ob zu Hause vorhanden'],['Проверить дома','Check at home','Zu Hause prüfen'],['Список скопирован — вставь его в заметки или мессенджер','List copied — paste it into your notes or a messenger','Liste kopiert — füge sie in Notizen oder einen Messenger ein'],['Не получилось скопировать','Couldn’t copy','Kopieren hat nicht geklappt'],
 ['Когда и что готовить, на сколько порций. Нажми на блюдо — откроется рецепт с уже пересчитанными граммами.','What to cook when, and how many portions. Tap a dish to open the recipe with amounts already scaled.','Was wann gekocht wird und wie viele Portionen. Tippe auf ein Gericht — das Rezept öffnet sich mit bereits umgerechneten Mengen.'],
 ['Найти рецепт','Find a recipe','Rezept suchen'],['Поиск рецепта','Recipe search','Rezeptsuche'],['Ничего не нашлось.','Nothing found.','Nichts gefunden.'],['Придумать новый рецепт','Create a new recipe','Neues Rezept ausdenken'],['Claude соберёт рецепт под ваши приборы, ограничения и калораж','Claude will create a recipe for your appliances, restrictions and calories','Claude erstellt ein Rezept passend zu euren Geräten, Einschränkungen und Kalorien'],
 ['Свернуть','Collapse','Schließen'],['Закрыть','Close','Schließen'],
 ['Кому сколько','Who gets how much','Wer bekommt wie viel'],['Придумано Claude','Created by Claude','Von Claude erdacht'],['белки, г','protein, g','Eiweiß, g'],['жиры, г','fat, g','Fett, g'],['углев., г','carbs, g','KH, g'],
 ['Ингредиенты','Ingredients','Zutaten'],['Сколько порций','Servings','Portionen'],['как в плане — всем на все приёмы','as in the plan — for everyone, all meals','wie im Plan — für alle, alle Mahlzeiten'],['граммы ниже пересчитаются','amounts below adjust','die Mengen unten passen sich an'],['Меньше порций','Fewer servings','Weniger Portionen'],['Больше порций','More servings','Mehr Portionen'],['порция','serving','Portion'],['порции','servings','Portionen'],['порций','servings','Portionen'],['порция, как в плане','serving, as in the plan','Portion, wie im Plan'],['порции, как в плане','servings, as in the plan','Portionen, wie im Plan'],['порций, как в плане','servings, as in the plan','Portionen, wie im Plan'],
 ['Как готовить','How to cook','Zubereitung'],['Нажимай на шаг, когда он сделан, — так не собьёшься.','Tap a step when it’s done so you don’t lose your place.','Tippe auf einen Schritt, wenn er erledigt ist — so verlierst du nicht den Faden.'],['Храни в морозилке до месяца, вари сразу из замороженного.','Keep in the freezer for up to a month and cook straight from frozen.','Bis zu einem Monat einfrieren und direkt gefroren kochen.'],
 ['По мотивам рецепта','Based on the recipe','Nach dem Rezept'],['источник','source','Quelle'],['Кому нравится','Who likes it','Wem es gefällt'],['Оценка','Rating','Bewertung'],['Удалить этот рецепт','Delete this recipe','Dieses Rezept löschen'],['Совпадение! Нравится всем','It’s a match! Everyone likes it','Treffer! Allen gefällt es'],['Рецепт удалён','Recipe deleted','Rezept gelöscht'],
 ['Чем заменить?','Swap for what?','Wodurch ersetzen?'],['Заменено. Список покупок обновлён.','Swapped. The shopping list is updated.','Getauscht. Die Einkaufsliste ist aktualisiert.'],
 ['После изменений меню соберётся заново.','The menu will be rebuilt after changes.','Nach Änderungen wird das Menü neu erstellt.'],['Люди','People','Personen'],['Цели и калораж','Goals and calories','Ziele und Kalorien'],['Кухня','Kitchen','Küche'],['Предпочтения','Preferences','Vorlieben'],['Оценить блюда','Rate dishes','Gerichte bewerten'],['Начать всё с нуля','Start over','Neu beginnen'],['Точно? Нажми ещё раз — всё сотрётся','Sure? Tap again — everything will be erased','Sicher? Nochmal tippen — alles wird gelöscht'],
 ['Язык','Language','Sprache'],
 ['Новый рецепт','New recipe','Neues Rezept'],['Опиши, чего хочется. Claude учтёт ваши приборы, ограничения и цель по калориям.','Describe what you’d like. Claude will consider your appliances, restrictions and calorie goal.','Beschreibe, worauf du Lust hast. Claude berücksichtigt Geräte, Einschränkungen und Kalorienziel.'],['Обед или ужин','Lunch or dinner','Mittag- oder Abendessen'],['Например: что-то с тыквой и курицей, тёплое и не острое','For example: something warm with pumpkin and chicken, not spicy','Zum Beispiel: etwas Warmes mit Kürbis und Hähnchen, nicht scharf'],['Придумать','Create','Ausdenken'],['Сейчас Claude недоступен на этой странице.','Claude isn’t available on this page right now.','Claude ist auf dieser Seite gerade nicht verfügbar.'],['Придумываю…','Thinking…','Denke nach…'],['Готово! Рецепт добавлен в библиотеку','Done! The recipe is added to the library','Fertig! Das Rezept ist in der Bibliothek'],['Попробовать ещё раз','Try again','Nochmal versuchen'],['Слишком много запросов подряд. Подожди минуту.','Too many requests in a row. Wait a minute.','Zu viele Anfragen hintereinander. Warte eine Minute.'],['Нужно разрешить странице обращаться к Claude.','Allow this page to talk to Claude.','Erlaube dieser Seite den Zugriff auf Claude.'],['Не получилось собрать рецепт. Попробуй переформулировать.','Couldn’t create a recipe. Try rephrasing.','Das Rezept konnte nicht erstellt werden. Formuliere es anders.'],
 ['хранится в морозилке','keeps in the freezer','hält sich im Gefrierfach'],
 ['Своё','My items','Eigenes'],['Совпадение!','It’s a match!','Treffer!'],['Кратко','Short','Kurz'],['Подробно','Detailed','Ausführlich'],['Перед началом','Before you start','Vorbereitung'],['Если что-то пошло не так','If something goes wrong','Wenn etwas schiefgeht'],['Чем заменить','Substitutes','Ersatz'],['минимальный огонь','lowest heat','kleinste Stufe'],['слабый огонь','low heat','schwache Hitze'],['средний огонь','medium heat','mittlere Hitze'],['выше среднего','medium-high heat','mittlere bis starke Hitze'],['сильный огонь','high heat','starke Hitze'],['Совпадение','It’s a match','Treffer'],
 ['Экономно','Budget','Sparsam'],['Дешёвые продукты и фастфуд пару раз в неделю','Cheap ingredients and fast food a couple of times a week','Günstige Zutaten und ein paarmal Fast Food pro Woche'],['за неделю','per week','pro Woche'],
 ['В магазине примерно','In the shop about','Im Laden etwa'],['Страна для цен','Country for prices','Land für Preise'],['Германия','Germany','Deutschland'],['Россия','Russia','Russland'],['Италия','Italy','Italien'],
 ['Цены продуктов примерные — чтобы сравнивать блюда и прикидывать бюджет недели.','Food prices are approximate — for comparing dishes and estimating the weekly budget.','Die Preise sind ungefähr — zum Vergleichen der Gerichte und zur Planung des Wochenbudgets.'],
 ['Фастфуд в варианте «Экономно»','Fast food in the “Budget” option','Fast Food in der Variante „Sparsam“'],['без него','none','keins'],['1 раз','once','1-mal'],['2 раза','twice','2-mal'],['3 раза','3 times','3-mal'],
 ['В неделю: еда из заведения и домашний фастфуд. Калории остальных блюд подстроятся.','Per week: takeaway and homemade fast food. The other dishes adjust their calories.','Pro Woche: Essen zum Mitnehmen und selbstgemachtes Fast Food. Die Kalorien der übrigen Gerichte passen sich an.'],
 ['Это готовая еда из заведения — покупать продукты и готовить не нужно. Чтобы неделя осталась в норме по калориям, порции остальных блюд чуть меньше.','This is ready-made takeaway — no shopping or cooking needed. To keep the week within your calories, the other portions are slightly smaller.','Das ist fertiges Essen zum Mitnehmen — kein Einkaufen und Kochen nötig. Damit die Woche im Kalorienrahmen bleibt, sind die übrigen Portionen etwas kleiner.'],['Похожие по калориям и БЖУ — сверху. Цифры на 1 базовую порцию, порции каждому пересчитаются сами.','Closest in calories and macros first. Numbers are per 1 base serving; everyone’s portions are recalculated automatically.','Ähnlichste nach Kalorien und Makros zuerst. Werte pro Grundportion, die Portionen werden automatisch angepasst.'],['Б','P','E'],['Ж','F','F'],['У','C','KH'],['Подходящих замен нет — попробуй ослабить фильтры в настройках.','No suitable swaps — try loosening the filters in settings.','Keine passenden Alternativen — lockere die Filter in den Einstellungen.'],['Например, кофе','E.g. coffee','Z. B. Kaffee'],
  ['Подборки','Collections','Sammlungen'],
  ['Собирай рецепты в свои подборки: «Быстрые ужины», «На праздник». Они появятся во вкладке «Рецепты».','Save recipes to your own collections, like “Quick dinners” or “Holiday meals.” They’ll appear in the Recipes tab.','Sammle Rezepte in eigenen Sammlungen, etwa „Schnelle Abendessen“ oder „Für Feiertage“. Sie erscheinen im Tab „Rezepte“.'],
  ['Отметь, в какие подборки положить рецепт.','Choose the collections for this recipe.','Wähle die Sammlungen für dieses Rezept.'],
  ['Новая подборка','New collection','Neue Sammlung'],
  ['Например, быстрые ужины','E.g. quick dinners','Z. B. schnelle Abendessen'],
  ['Создать подборку','Create collection','Sammlung anlegen'],
  ['Что есть дома','What’s at home','Schon zu Hause'],
  ['Отметь продукты, которые уже лежат дома. Их не будет в списке покупок, а при следующей сборке меню блюда из них пойдут первыми.','Mark what you already have at home. It won’t be on the shopping list, and the next menu will use it first.','Markiere, was du schon zu Hause hast. Es kommt nicht auf die Einkaufsliste, und das nächste Menü verwendet es zuerst.'],
  ['Найти продукт','Find a product','Produkt suchen'],
  ['Уже дома','Already at home','Schon zu Hause'],
  ['Специи и прочее','Spices and more','Gewürze und mehr'],
  ['Поделиться','Share','Teilen'],
  ['Отправить список покупок','Send shopping list','Einkaufsliste senden'],
  ['Отметь продукты из холодильника — их не будет в списке, а меню соберётся с ними','Mark what’s already in your fridge: it comes off the list, and the next menu uses it','Markiere, was schon im Kühlschrank ist: Es kommt von der Liste, und das nächste Menü verwendet es'],
  ['Уже есть дома','Already at home','Schon zu Hause'],
  ['Нажми, чтобы вернуть продукт в список покупок.','Tap to put an item back on the shopping list.','Tippe, um ein Produkt wieder auf die Liste zu setzen.'],
  ['Удалить подборку','Delete collection','Sammlung löschen'],
  ['В подборку','Add to collection','Zur Sammlung hinzufügen'],
  ['В подборках','In collections','In Sammlungen'],
  ['Готовить по шагам','Cook step by step','Schritt für Schritt kochen'],
  ['Выйти из пошагового режима','Exit step-by-step mode','Schrittmodus beenden'],
  ['Подготовка','Prep','Vorbereitung'],
  ['Готово, дальше','Done, next','Fertig, weiter'],
  ['Не гасить экран при готовке','Keep screen on while cooking','Display beim Kochen eingeschaltet lassen'],
  ['Пока открыт рецепт, экран не выключается — не нужно трогать телефон грязными руками.','While a recipe is open, the screen stays on, so you don’t have to touch the phone with messy hands.','Solange ein Rezept offen ist, bleibt der Bildschirm an – du musst das Handy nicht mit schmutzigen Händen anfassen.'],['Удалить','Delete','Löschen'],['Оформление','Appearance','Darstellung'],['Тема','Theme','Design'],['Система','System','System'],['Светлая','Light','Hell'],['Тёмная','Dark','Dunkel'],['Вибрация','Vibration','Vibration'],['Выкл','Off','Aus'],['Слабая','Light','Leicht'],['Средняя','Medium','Mittel'],['Сильная','Strong','Stark'],['При выборе телефон коротко вибрирует — так сразу понятна сила.','When you pick one, the phone gives a short buzz so you can feel the strength.','Beim Auswählen vibriert das Handy kurz – so spürst du die Stärke direkt.'],['Добавить','Add','Hinzufügen']
];
const D = Object.create(null);
W.forEach(([ru,en,de])=>{ D[ru] = E ? en : de; });

/* ───────── шаблоны с числами и именами ───────── */
const MON = {янв:['Jan','Jan.'],фев:['Feb','Feb.'],мар:['Mar','März'],апр:['Apr','Apr.'],мая:['May','Mai'],июн:['Jun','Juni'],июл:['Jul','Juli'],авг:['Aug','Aug.'],сен:['Sep','Sep.'],окт:['Oct','Okt.'],ноя:['Nov','Nov.'],дек:['Dec','Dez.']};
const DAYL = {понедельник:['Monday','Montag'],вторник:['Tuesday','Dienstag'],среда:['Wednesday','Mittwoch'],четверг:['Thursday','Donnerstag'],пятница:['Friday','Freitag'],суббота:['Saturday','Samstag'],воскресенье:['Sunday','Sonntag']};
const DAYS = {пн:['Mon','Mo'],вт:['Tue','Di'],ср:['Wed','Mi'],чт:['Thu','Do'],пт:['Fri','Fr'],сб:['Sat','Sa'],вс:['Sun','So']};
const UNIT = {г:'g',мл:'ml',кг:'kg',л:'l',см:'cm',мин:pick('min','Min.'),ч:pick('h','Std.'),шт:pick('pcs','Stk.'),'пуч.':pick('bunch','Bund'),'банк.':pick('can','Dose'),'стеб.':pick('stalk','Stange'),лист:pick('leaf','Blatt'),'зубч.':pick('clove','Zehe'),'ломт.':pick('slice','Scheibe')};
const num = s => s;   // числа уже в формате выбранного языка (nf и DEC в app.js)
const pl = (n, one, many) => (+String(n).replace(',','.'))===1 ? one : many;
const mon = m => MON[m] ? MON[m][E?0:1] : m;
const day = d => { const k=d.toLowerCase(); return DAYS[k] ? DAYS[k][E?0:1] : d; };
const slotW = s => tr(s);
const date = (d, m) => E ? `${mon(m)} ${d}` : `${d}. ${mon(m)}`;
const meals = n => E ? `${n} ${pl(n,'meal','meals')}` : `${n} ${pl(n,'Mahlzeit','Mahlzeiten')}`;
const devs = s => s.split('; ').map(x=>x.split(' или ').map(tr).join(pick(' or ',' oder '))).join('; ');
const R = [
 [/^([≈~]\s?)?([−-]?[\d\s.,]+)\s?(г|мл|кг|л|см|мин|ч|шт|пуч\.|банк\.|стеб\.|лист|зубч\.|ломт\.)$/, (m,a,n,u)=>(a||'')+num(n.trim())+' '+UNIT[u]],
 [/^([≈~]\s?)?(\d+) ч (\d+) мин$/, (m,a,h,mi)=>(a||'')+h+' '+UNIT['ч']+' '+mi+' '+UNIT['мин']],
 [/^([\d\s.,]+) ккал$/, (m,n)=>num(n.trim())+' kcal'],
 [/^· ([\d\s.,]+) ккал$/, (m,n)=>'· '+num(n.trim())+' kcal'],
 [/^\((.+)\)$/, (m,x)=>'('+tr(x)+')'],
 [/^из ([\d\s.,]+)$/, (m,n)=>pick('of ','von ')+num(n.trim())],
 [/^из ([\d\s.,]+) ккал · белок (\d+) г$/, (m,a,p)=>pick(`of ${num(a)} kcal · protein ${p} g`,`von ${num(a)} kcal · Eiweiß ${p} g`)],
 [/^(\d+) (совпадение|совпадения|совпадений)$/, (m,n)=>n+' '+pick(pl(n,'match','matches'),pl(n,'Treffer','Treffer'))],
 [/^(\d+) (блюдо|блюда|блюд)$/, (m,n)=>n+' '+pick(pl(n,'dish','dishes'),pl(n,'Gericht','Gerichte'))],
 [/^(\d+) (рецепт|рецепта|рецептов)$/, (m,n)=>n+' '+pick(pl(n,'recipe','recipes'),pl(n,'Rezept','Rezepte'))],
 [/^Совпадений: (\d+)$/, (m,n)=>pick('Matches: ','Treffer: ')+n],
 [/^Совпадение! «(.+)» нравится всем$/, (m,x)=>pick(`It’s a match! Everyone likes “${x}”`,`Treffer! Allen gefällt „${x}“`)],
 [/^Вариант «(.+)»\.$/, (m,x)=>pick(`Option “${tr(x)}”.`,`Variante „${tr(x)}“.`)],
 [/^(.+), всё оценено$/, (m,x)=>pick(`${x}, you’ve rated everything`,`${x}, alles bewertet`)],
 [/^В этом разделе не осталось блюд без оценки\. Выбери другой фильтр( или передай телефон)? — или собирай меню\.$/, (m,ph)=>pick(`No unrated dishes left here. Choose another filter${ph?' or pass the phone on':''} — or build the menu.`,`Hier gibt es keine unbewerteten Gerichte mehr. Wähle einen anderen Filter${ph?' oder gib das Handy weiter':''} — oder erstelle das Menü.`)],
 [/^(.+) хочет ♥$/, (m,x)=>pick(`${x} wants ♥`,`${x} will ♥`)],
 [/^(.+) не хочет$/, (m,x)=>pick(`${x} doesn’t want it`,`${x} will nicht`)],
 [/^(.+): нравится$/, (m,x)=>pick(`${x}: likes`,`${x}: gefällt`)],
 [/^(.+): не нравится$/, (m,x)=>pick(`${x}: dislikes`,`${x}: gefällt nicht`)],
 [/^(.+) не едят$/, (m,x)=>pick(`${x} don’t eat it`,`${x} essen das nicht`)],
 [/^(.+) не ест$/, (m,x)=>pick(`${x} doesn’t eat`,`${x} isst nicht`)],
 [/^(.+): порция ×(.+)$/, (m,x,k)=>pick(`${x}: portion ×${k}`,`${x}: Portion ×${k}`)],
 [/^белок в день: (.*)$/, (m,x)=>pick('protein per day: ','Eiweiß pro Tag: ')+x],
 [/^(Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье), (\d+) (\S+)$/, (m,d,n,mo)=>{ const w=DAYL[d.toLowerCase()][E?0:1]; return `${w}, ${date(n,mo)}`; }],
 [/^(Пн|Вт|Ср|Чт|Пт|Сб|Вс), (\d+) (\S+?)( · мил-преп)?$/, (m,d,n,mo,mp)=>`${day(d)}, ${date(n,mo)}${mp?pick(' · meal prep',' · Meal Prep'):''}`],
 [/^(С понедельника|С завтра|С сегодня), (\d+) (\S+)$/, (m,w,n,mo)=>({'С понедельника':pick('From Monday','Ab Montag'),'С завтра':pick('From tomorrow','Ab morgen'),'С сегодня':pick('From today','Ab heute')})[w]+', '+date(n,mo)],
 [/^Приготовлено в (\S+)$/, (m,d)=>pick('Cooked on ','Gekocht am ')+day(d)],
 [/^Готовим сразу на (\d+) (приём|приёма|приёмов)$/, (m,n)=>pick(`Cook once for ${n} meals`,`Einmal kochen für ${n} Mahlzeiten`)],
 [/^([\d,.]+) порц\.( для: (.+?))? · готовка (\d+) мин · на (.+)$/, (m,sv,_,who,t,w)=>{
   const when = w.split(', ').map(x=>{ const [s,d]=x.split(' '); return `${tr(s)} ${day(d)}`; }).join(', ');
   return pick(`${num(sv)} serv.${who?' for: '+who:''} · cooking ${t} min · for ${when}`,`${num(sv)} Port.${who?' für: '+who:''} · Kochen ${t} Min. · für ${when}`); }],
 [/^Начни с самого долгого блюда, пока оно готовится — режь и вари остальное\. Разложи по контейнерам сразу после остывания, храни до 3 дней\. Перед едой (.+)\.$/, (m,x)=>pick(`Start with the longest dish; while it cooks, chop and cook the rest. Pack into containers as soon as it cools and keep for up to 3 days. Before eating, ${tr(x)}.`,`Beginne mit dem Gericht, das am längsten dauert; währenddessen das Übrige schneiden und kochen. Nach dem Abkühlen gleich in Boxen füllen und bis zu 3 Tage aufbewahren. Vor dem Essen ${tr(x)}.`)],
 [/^Храни в контейнере в холодильнике до (\d+) (дня|дней)\. Перед едой (.+)\.$/, (m,n,_,x)=>pick(`Keep in a container in the fridge for up to ${n} days. Before eating, ${tr(x)}.`,`Im Behälter im Kühlschrank bis zu ${n} Tage aufbewahren. Vor dem Essen ${tr(x)}.`)],
 [/^хранится (\d+) (день|дня|дней)$/, (m,n)=>pick(`keeps ${n} ${pl(n,'day','days')}`,`hält ${n} ${pl(n,'Tag','Tage')}`)],
 [/^Для этого рецепта не хватает: (.+)\.$/, (m,x)=>pick('This recipe needs: ','Für dieses Rezept fehlt: ')+devs(x)+'.'],
 [/^На 1 базовую порцию( — примерно ([\d\s.,]+ (?:г|кг)) готового блюда)?\.( Не подходит: (.+)\.)?$/, (m,a,w,b,who)=>pick(`Per 1 base serving${a?` — about ${tr(w)} of the finished dish`:''}.${b?` Not suitable for: ${who}.`:''}`,`Für 1 Grundportion${a?` — etwa ${tr(w)} fertiges Gericht`:''}.${b?` Nicht geeignet für: ${who}.`:''}`)],
 [/^всего ≈ ([\d\s.,]+ (?:г|кг))( на (\d+) (приём|приёма|приёмов))?$/, (m,w,a,n)=>pick(`total ≈ ${tr(w)}${a?` for ${meals(n)}`:''}`,`insgesamt ≈ ${tr(w)}${a?` für ${meals(n)}`:''}`)],
 [/^Граммы готового блюда примерные\. Точнее — взвесить всё готовое блюдо и разделить: (.+)\.$/, (m,x)=>pick(`Grams of the finished dish are approximate. For accuracy, weigh the whole dish and split it: ${x}.`,`Die Grammangaben sind ungefähr. Genauer: das ganze fertige Gericht wiegen und aufteilen: ${x}.`)],
 [/^Сейчас( · на (\d+) (приём|приёма|приёмов))?( · для: (.+))?$/, (m,a,n,_,b,who)=>pick('Now','Jetzt')+(a?pick(` · for ${meals(n)}`,` · für ${meals(n)}`):'')+(b?pick(` · for: ${who}`,` · für: ${who}`):'')],
 [/^(Сейчас: )(.+?)( \(для: (.+)\))?( · на (\d+) (приём|приёма|приёмов))?$/, (m,_,x,a,who,b,n)=>pick('Now: ','Jetzt: ')+x+(a?pick(` (for: ${who})`,` (für: ${who})`):'')+(b?pick(` · for ${meals(n)}`,` · für ${meals(n)}`):'')],
 [/^([\d\s.,]+) ккал · белок (\d+) г$/, (m,k,p)=>pick(`${num(k.trim())} kcal · protein ${p} g`,`${num(k.trim())} kcal · Eiweiß ${p} g`)],
 [/^(≈ [\d\s.,]+ [€₽]) за порцию$/, (m,x)=>x+pick(' per serving',' pro Portion')],
 [/^Из заведения · (.+)$/, (m,x)=>pick('Takeaway · ','Zum Mitnehmen · ')+x],
 [/^— цены ориентировочные \((.+)\)\.$/, (m,x)=>pick(`— prices are approximate (${tr(x)}).`,`— Preise sind ungefähr (${tr(x)}).`)],
 [/^(Германия|Россия|Италия), ([€₽])$/, (m,x,c)=>tr(x)+', '+c],
 [/^⏱ (\d+) мин$/, (m,n)=>'⏱ '+n+' '+UNIT['мин']],
 [/^≈ (\d+) мин$/, (m,n)=>'≈ '+n+' '+UNIT['мин']],
 [/^Шаг (\d+): время вышло$/, (m,n)=>pick(`Step ${n}: time’s up`,`Schritt ${n}: Zeit ist um`)],
 [/^готовка (\d+) мин$/, (m,t)=>pick(`cooking ${t} min`,`Kochen ${t} Min.`)],
 [/^вместо (.+)$/, (m,x)=>pick('instead of ','statt ')+({плиты:pick('stove','Herd'),духовки:pick('oven','Backofen'),аэрогриля:pick('air fryer','Heißluftfritteuse'),микроволновки:pick('microwave','Mikrowelle'),мультиварки:pick('multicooker','Multikocher'),пароварки:pick('steamer','Dampfgarer'),блендера:pick('blender','Standmixer'),'погружного блендера':pick('stick blender','Stabmixer'),'гриль-сковороды':pick('grill pan','Grillpfanne'),тостера:pick('toaster','Toaster')})[x]||x],
 [/^(\d+) (порция|порции|порций)(, как в плане)?$/, (m,n,_,p)=>n+' '+pick(pl(n,'serving','servings'),pl(n,'Portion','Portionen'))+(p?pick(', as in the plan',', wie im Plan'):'')],
];
/* запасной вариант: отдельные слова внутри строки с именами и числами */
const WORDS = [['ккал','kcal'],['мин',UNIT['мин']],['белок',pick('protein','Eiweiß')],['г','g'],['из',pick('of','von')]];
function tr(s){
  if(D[s]!==undefined) return D[s];
  for(const [re,f] of R){ const m = s.match(re); if(m) return f(...m); }
  if(s.includes(', ')){ const parts = s.split(', '); if(parts.every(x=>D[x]!==undefined)) return parts.map(x=>D[x]).join(', '); }
  let out = s, hit = false;
  WORDS.forEach(([ru,t])=>{ const re = new RegExp('(^|[^А-Яа-яЁё])'+ru+'(?![А-Яа-яЁё])','g'); if(re.test(out)){ hit=true; out = out.replace(re,'$1'+t); } });
  return hit ? out : s;
}
window.T = s => { if(!s || !/[А-Яа-яЁё]/.test(s)) return s; const m = s.match(/^(\s*)([\s\S]*?)(\s*)$/); const t = tr(m[2]); return t===m[2] ? s : m[1]+t+m[3]; };

/* ───────── перевод того, что появляется на экране ───────── */
const ATTRS = ['placeholder','aria-label','title','alt'];
const CYR = /[А-Яа-яЁё]/;
function doNode(n){
  if(n.nodeType===3){ const v=n.data; if(CYR.test(v)){ const t=T(v); if(t!==v) n.data=t; } return; }
  if(n.nodeType!==1 || n.tagName==='SCRIPT' || n.tagName==='STYLE' || n.tagName==='TEXTAREA') return;
  ATTRS.forEach(a=>{ const v=n.getAttribute(a); if(v && CYR.test(v)){ const t=T(v); if(t!==v) n.setAttribute(a,t); } });
  if(n.tagName==='INPUT' && (n.type==='button'||n.type==='submit') && CYR.test(n.value)) n.value=T(n.value);
  for(let c=n.firstChild; c; c=c.nextSibling) doNode(c);
}
const mo = new MutationObserver(list=>{ list.forEach(m=>{ if(m.type==='characterData') doNode(m.target); else if(m.type==='attributes') doNode(m.target); else m.addedNodes.forEach(doNode); }); });
const start = () => { doNode(document.body); mo.observe(document.body, {childList:true, subtree:true, characterData:true, attributes:true, attributeFilter:ATTRS}); };
document.title = T(document.title);
if(document.body) start(); else document.addEventListener('DOMContentLoaded', start);
/* для отладки: какие русские строки остались на экране */
window.untranslated = () => { const out=new Set(); const w=document.createTreeWalker(document.body,4); let n; while((n=w.nextNode())){ if(CYR.test(n.data) && !n.parentElement.closest('textarea')) out.add(n.data.trim()); } document.querySelectorAll('[placeholder],[aria-label],[title]').forEach(e=>ATTRS.forEach(a=>{ const v=e.getAttribute(a); if(v&&CYR.test(v)) out.add('@'+a+': '+v); })); return [...out]; };
})();
