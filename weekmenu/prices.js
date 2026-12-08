/* Примерные цены продуктов за 1 кг (жидкости — за 1 л), без акций.
   de — евро, типичные цены дискаунтеров (Lidl, Aldi); ru — рубли, ориентир на средние цены Росстата;
   it — евро, ориентир на средние цены по крупным городам (Osservatorio prezzi).
   Цены ориентировочные: нужны, чтобы сравнивать блюда и прикидывать бюджет недели.
   Формат: ключ: [de, ru, it]. Обновлено: ноябрь 2026. */
window.COUNTRIES = {de:{cur:'€', name:'Германия'}, ru:{cur:'₽', name:'Россия'}, it:{cur:'€', name:'Италия'}};
window.PRICES = {
 // овощи и зелень
 onion:[1.2,50,1.5], redonion:[2,80,2], garlic:[6,300,6], carrot:[1.1,55,1.3], potato:[1.2,45,1.2], sweetpotato:[3,300,3],
 tomato:[3,200,2.5], cherry:[5,400,4], cucumber:[2.5,150,2], bellpepper:[4,300,3.5], zucchini:[2.5,150,2], eggplant:[3,200,2.5],
 broccoli:[3.5,350,3], cauliflower:[3,250,2.5], cabbage:[1.2,40,1.5], spinach:[5,600,5], lettuce:[4,400,4], arugula:[10,1000,8],
 greenbeans:[3,300,3], peas:[2.5,250,2.5], corn:[3.2,250,3], mushrooms:[5,400,5], beet:[1.5,60,2], pumpkin:[2,80,2],
 avocado:[6,600,6], greenonion:[6,500,5], dill:[15,700,15], parsley:[15,700,12], cilantro:[15,800,15], basil:[20,1200,15],
 ginger:[6,450,7], chili:[10,800,10], lemon:[3,250,2.5], leek:[3,300,2.5], celery:[2.5,300,2.5], radish:[4,250,4],
 asparagus:[10,1000,8], kale:[4,700,5], brussels:[4,500,4], pickles:[3,250,4], sauerkraut:[2,150,4], mint:[20,1200,15],
 lime:[5,500,5], frozenmix:[3,250,3],
 // фрукты
 banana:[1.5,130,1.8], apple:[2.5,140,2], berries:[6,600,7], orange:[2.5,160,2], pear:[3,220,2.5], raisins:[6,450,7], pineapple:[3.5,350,4], mango:[4,350,4],
 // мясо и рыба
 chicken:[9,450,10], chickenthigh:[9,400,9], chickenmince:[8,380,9], turkey:[12,600,13], turkeymince:[9,500,10], turkeyham:[12,800,15],
 beef:[18,900,18], beefmince:[10,600,11], pork:[12,550,11], salmon:[22,1600,22], smokedsalmon:[30,2200,30], whitefish:[12,500,14],
 tuna:[10,900,12], shrimp:[18,1300,18],
 // молочное и яйца
 egg:[4.5,230,5], milk:[1.1,90,1.5], kefir:[2,110,4], yogurt:[4,400,5], plantmilk:[1.9,190,2.2], soyyogurt:[3.5,450,4], hummus:[9,800,10], maple:[22,1800,24], cottage:[4,450,6], cheese:[10,850,12], mozzarella:[7,900,8],
 feta:[10,1000,10], parmesan:[20,2500,18], curdcheese:[7,800,8], sourcream:[3,300,5], cream:[3,350,4], butter:[9,1000,9],
 ricotta:[6,800,6], paneer:[18,700,20],
 // крупы, хлеб, макароны
 rice:[2,120,2.2], arborio:[3.5,300,3], buckwheat:[3.5,100,4], oats:[1.2,90,2], bulgur:[3,180,4], quinoa:[8,700,8], couscous:[3,250,3],
 millet:[3,70,4], semolina:[1.5,70,1.5], pasta:[1.5,150,1.6], lasagna:[2.5,250,2.5], spaghetti:[1.5,150,1.6], noodles:[4,300,4],
 ricenoodles:[6,400,6], bread:[3,150,3.5], baguette:[3,250,3], ryebread:[2.5,120,4], tortilla:[5,400,6], bun:[4,300,5], flour:[0.8,55,1],
 barley:[2.5,60,3], cornmeal:[2.5,120,2], pita:[4,300,5], crispbread:[6,500,7], breadcrumbs:[3,200,3], ricepaper:[12,1200,12],
 popcorn:[3,200,4], starch:[3,150,4],
 // бобовые, тофу, орехи
 lentils:[3,200,4], chickpeas:[3,250,3], beans:[2.5,250,2.5], tofu:[9,700,10], peanutbutter:[8,700,10], nuts:[16,1200,18],
 almonds:[14,1200,16], sesame:[8,600,9], seeds:[12,900,14], chia:[10,800,12], greenlentils:[3,200,4], splitpeas:[2,80,3],
 whitebeans:[2.5,250,2.5], blackbeans:[3,300,3], peanuts:[6,500,7], cashew:[18,1400,20], tahini:[12,1000,14], miso:[15,1500,18],
 chickpeaflour:[5,300,5],
 // соусы и консервы
 tomatoescan:[1.5,250,1.5], tomatopaste:[4,300,4], soy:[5,350,6], honey:[8,600,9], mustard:[3,300,4], coconutmilk:[4,500,5],
 olives:[8,700,8], mayo:[4,300,5], fishsauce:[8,800,10], sugar:[1,70,1.2], capers:[20,1500,15],
 // масло и специи
 oil:[4,180,5], salt:[0.5,30,0.5], pepper:[25,2000,25], paprika:[20,1500,20], cumin:[25,2000,25], curry:[25,2000,25], herbs:[30,2500,30],
 cinnamon:[25,1800,25], chiliflakes:[30,2500,30], bakingpowder:[10,800,10], bayleaf:[40,2500,40], bouillon:[10,800,10], turmeric:[20,1500,20],
 coriander:[25,2000,25], garam:[30,2500,30], thyme:[40,3000,40], rosemary:[40,3000,40], nutmeg:[60,4000,60], vinegar:[1.5,100,2],
 yeast:[15,1200,15], vanilla:[20,1500,20]
};

/* Готовая еда из заведений для варианта «Экономно». Калории — типичные для одной порции, цена — [de, ru, it]. */
window.OUT_RECIPES = [
 {id:'ff-doner', name:'Дёнер или шаурма', desc:'Из ближайшей шаурмичной: мясо, овощи и соус в лаваше.', meal:'ld', cuisine:'mid', time:0, keeps:0,
  art:'board||wrap,chicken,cabbage|', out:{kcal:700, p:35, f:30, c:70, tags:['meat','poultry','dairy','gluten'], price:[7,350,6]}},
 {id:'ff-pizza', name:'Пицца Маргарита, половина', desc:'Половина большой пиццы из пиццерии — вторая на следующий раз или на двоих.', meal:'ld', cuisine:'ita', time:0, keeps:0,
  art:'board||pizza|basil', out:{kcal:650, p:27, f:22, c:85, tags:['dairy','gluten'], price:[6,400,4]}},
 {id:'ff-burger', name:'Бургер с картошкой фри', desc:'Комбо из бургерной, без газировки.', meal:'ld', cuisine:'ame', time:0, keeps:0,
  art:'board||burger,chips|', out:{kcal:850, p:32, f:40, c:90, tags:['meat','beef','gluten','dairy'], price:[9,450,9]}},
 {id:'ff-falafel', name:'Фалафель в пите', desc:'Нутовые шарики, овощи и соус тахини — из ближневосточного кафе.', meal:'ld', cuisine:'mid', time:0, keeps:0,
  art:'plate||falafel,tomato,cucumber|parsley', out:{kcal:600, p:20, f:25, c:75, tags:['gluten','legume'], price:[6,300,6]}}
];
