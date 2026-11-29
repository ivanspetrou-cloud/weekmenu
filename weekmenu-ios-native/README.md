# «Меню на неделю» — нативное iOS-приложение

SwiftUI + UIKit, архитектура **MVVM + Coordinator**. iOS 16+, только iPhone, без сторонних зависимостей и без сети.

## Запуск
1. Открыть `WeekMenu.xcodeproj` (Xcode 15+).
2. Target **WeekMenu → Signing & Capabilities** → выбрать свою команду (Team), при необходимости поменять Bundle ID `ru.weekmenu.app`.
3. Выбрать симулятор или iPhone → Run (⌘R). Для TestFlight: Product → Archive.

## Структура

```
WeekMenu/
  App/                 AppDelegate + SceneDelegate (UIKit), AppEnvironment — зависимости
  Coordinators/        навигация (UIKit)
    AppCoordinator       выбор: настройка или основное приложение; перезапуск при смене языка/сбросе
    OnboardingCoordinator  UINavigationController: приветствие → люди → цели → кухня → предпочтения → выбор блюд → варианты
    MainCoordinator      UITabBarController: Меню, Покупки, Готовка, Рецепты + шторки настроек, языка, страны
    RecipeRouter         шторки рецепта и замены блюда (UISheetPresentationController)
  Core/
    Models/            Catalog (данные из JSON + расчёт КБЖУ рецептов), AppState (состояние), справочники
    Services/          Planner (калории, порции, цены, покупки), MenuGenerator (подбор меню),
                       StepRenderer (подстановка приборов в шаги), StateStore (хранение), Texts (строки с числами)
    Localization/      Loc — язык (ru/en/de), словарь, числа, даты
  DesignSystem/        Theme (цвета/шрифты), Components (карточки, чипы, кнопки…), ToastPresenter (UIKit-уведомления и анимация «Совпадение»)
  Features/            экраны: SwiftUI View + ViewModel (ObservableObject)
  Resources/
    Data/              JSON: ingredients, recipes (440, на 3 языках), takeaway, prices, categories, strings
    DishImages/        картинки блюд (webp)
    Assets.xcassets    иконка
```

**Как связаны слои:** экраны — SwiftUI, получают ViewModel. ViewModel берёт данные из `StateStore` (единое состояние, сохраняется JSON-файлом в Application Support) и `Catalog`, считает через `Planner`, а о переходах сообщает колбэками (`onNext`, `onOpenRecipe`…). Колбэки подключает координатор — он собирает экраны в `UIHostingController` и решает, что показать дальше.

## Данные
JSON выгружаются из веб-версии скриптом:
```
node ../weekmenu/tools/export_native.js
```
После добавления/удаления swift-файлов — пересобрать проект:
```
python3 tools/gen_xcodeproj.py
```

## Что отличается от веб-версии
- Нет генерации рецептов через Claude и облачной синхронизации — приложение полностью офлайн.
- Шрифты — системные округлые (SF Rounded) вместо Onest/Unbounded.
- «Совпадение» — анимация сердечка с вибрацией вместо текстового уведомления.
