# Как писать партию рецептов для «Меню на неделю»

Приложение планирует меню на неделю. Главная аудитория — англо- и немецкоязычные пользователи, плюс русский.
Каждый рецепт нужен на трёх языках (ru, en, de) — короткие шаги и подробный режим готовки.

## Источники и качество
- Для каждого блюда найди 2–3 известных рецепта с высоким рейтингом (RecipeTin Eats, Love and Lemons, Minimalist Baker,
  Budget Bytes, Natasha's Kitchen, Cookie and Kate, NYT Cooking, BBC Good Food, Chefkoch, Lecker, Eat Smarter, Kitchen Stories и т. п.).
  Сверь пропорции, время и приёмы. Текст пиши сам — не копируй.
- Граммовки — на ОДНУ порцию (приложение само умножает). Основное блюдо — обычно 400–650 ккал на порцию.
  Граммы — сырой вес. Консервы — вес содержимого без жидкости (для бобовых — сколько кладёшь).
- Шаги логичные, в правильном порядке, с реальным временем; ничего не пропущено (разогрев духовки, промывка круп, слив воды и т. д.).
- Русский текст — кулинарные формулировки («пока специи не дадут аромат», «до золотистого цвета»), без канцелярита.
  Английский и немецкий — естественные для носителя, не дословный перевод. Немецкий — Imperativ-Infinitiv
  как в кулинарных книгах («Zwiebel fein würfeln.») или на «du» — выбери один стиль и держись его (в партии 1 — Infinitiv).

## Формат файла
Скопируй структуру из `tools/batches/b01_vegan_breakfast.py` (функция `S`, список `RECIPES`, список `FREE`).
Поля:
- `id` — латиница через дефис, уникальный (см. `tools/batches/existing.txt` — там все 451 существующих рецепта; не повторяй блюда).
- `meal`: 'ld' (обед/ужин), 'l', 'b', 's' и комбинации.
- `cuisine`: ame, home, eu, asia, ita, mid, mex, med, ind, fr, geo.
- `time` — минуты всего; `keeps` — сколько дней хранится в холодильнике (0 — есть сразу).
- `art` — запасная рисованная иконка: `посуда|#фон|элементы|посыпка`; посуда: plate, bowl, soup, pan, board, jar, glass.
  Элементы бери из существующих рецептов (`grep "art" ../../recipes.js` не нужен — посмотри строки R(...) в weekmenu/recipes.js).
- `ingr` — строка `'key граммы, key граммы, salt, pepper'`; ключи ТОЛЬКО из списка ниже. Специи без граммов можно,
  но зелень — с граммами (dill 5). Масло — граммами (oil 10).
- `ru/en/de` = (название, описание в одну фразу, [короткие шаги]). В коротких шагах нельзя `{Q …}`.
- `detail.ru/en/de` = dict(prep=[[ключ, как подготовить], ['', 'общий шаг подготовки']], steps=[S(...)], fix='…', swap='…').
  Число шагов и prep во всех трёх языках одинаковое.
- Теги в тексте: `{Q key}` или `{Q key 0.5}` — количество ингредиента (доля); `{ML n}`; `{FRY m}` («готовь на сковороде N мин»),
  `{BOIL m}` («вари N мин»), `{STEW m}` («туши под крышкой на слабом огне N мин»), `{BAKE t m}` (духовка t°C, m мин),
  `{AIR t m}` (аэрогриль), `{BLEND}`, `{TOAST}`. Тег — это вставка фразы; строй предложение так, чтобы оно читалось с ней.
- S(t, tool='посуда', fire='low|mid|high', sub=[подшаги], ok='как понять, что готово', why='зачем', par='что делать параллельно', warn='предупреждение').

## Ключи ингредиентов (только эти)
onion redonion garlic carrot potato sweetpotato tomato cherry cucumber bellpepper zucchini eggplant broccoli cauliflower cabbage
spinach lettuce arugula greenbeans peas corn mushrooms beet pumpkin avocado greenonion dill parsley cilantro basil ginger chili
lemon leek celery radish asparagus kale brussels pickles sauerkraut mint lime frozenmix banana apple berries orange pear raisins
pineapple mango chicken chickenthigh chickenmince turkey turkeymince turkeyham beef beefmince pork salmon smokedsalmon whitefish
tuna shrimp egg milk kefir yogurt plantmilk soyyogurt cottage cheese mozzarella feta parmesan curdcheese sourcream cream butter
ricotta paneer rice arborio buckwheat oats bulgur quinoa couscous millet semolina pasta lasagna spaghetti noodles ricenoodles bread
baguette ryebread tortilla bun flour barley cornmeal pita crispbread breadcrumbs ricepaper popcorn starch lentils chickpeas hummus
beans tofu peanutbutter nuts almonds sesame seeds chia greenlentils splitpeas whitebeans blackbeans peanuts cashew tahini miso
chickpeaflour tomatoescan tomatopaste soy honey maple mustard coconutmilk olives mayo fishsauce sugar capers oil salt pepper paprika
cumin curry herbs cinnamon chiliflakes bakingpowder bayleaf bouillon turmeric coriander garam thyme rosemary nutmeg vinegar yeast vanilla

Примечания: lentils — красная чечевица, greenlentils — зелёная/коричневая; beans — красная фасоль (консерв.); curry — порошок
карри; вместо пасты карри — curry + chili + garlic + ginger; vinegar — любой уксус (рисовый, винный); oil — любое масло;
bouillon — бульонный кубик/порошок (граммы); noodles — пшеничная лапша (в т. ч. удон), ricenoodles — рисовая.
Для веганских блюд: без egg, milk, butter, cream, cheese, honey, fishsauce, yogurt, mayo и т. п. (plantmilk, soyyogurt — можно).

## Проверка
`python -I tools/batches/check.py <твой файл>` (из папки weekmenu) — ключи, теги, число шагов, ккал и белок на порцию.
Ошибок должно быть 0. Не запускай apply.py и не трогай другие файлы проекта.
В шапке файла перечисли источники, по которым сверял каждое блюдо (сайт + название рецепта).

## Уточнения после партии 2
- Запуск проверки: `python -I -X utf8 tools/batches/check.py <файл>` (иначе кириллица падает в консоли).
- `{FRY m}` читается как «готовь на сковороде N мин» — не ставь его в шаги, которые идут в кастрюле/сотейнике; там пиши время словами.
- `{BOIL m}` — «вари N мин», `{STEW m}` — «туши под крышкой на слабом огне N мин».
- Без глютена: нельзя bulgur couscous semolina pasta lasagna spaghetti noodles bread baguette ryebread tortilla bun flour barley pita
  crispbread breadcrumbs soy (соевый соус помечен как глютен). Можно rice, ricenoodles, quinoa, buckwheat, millet, potato, cornmeal, starch, chickpeaflour, oats нежелательно.
- Без молочного: нельзя milk kefir yogurt cottage cheese mozzarella feta parmesan curdcheese sourcream cream butter ricotta paneer.
- fire: min, low, mid, midhigh, high.
