# Меню на неделю

Планировщик меню для нескольких человек: каждый свайпами отмечает, что хочет, приложение собирает меню на неделю под калораж каждого, считает порции, список покупок, план готовки и примерную стоимость (Германия, Россия, Италия). Полностью офлайн, языки — русский, английский, немецкий.

| Папка | Что это |
|---|---|
| `weekmenu/` | веб-приложение (HTML + JS без сборки), данные рецептов, инструменты |
| `weekmenu-android-native/` | Нативное Android-приложение: Kotlin, Jetpack Compose, MVVM. При установке поверх старой версии переносит её данные |
| `weekmenu-android/` | Прежняя Android-обёртка на Capacitor 7 (веб-версия внутри WebView) |
| `weekmenu-ios-native/` | нативное iOS-приложение: Swift, SwiftUI + UIKit, MVVM + Coordinator |

## Запуск

- **В браузере:** `python -m http.server 8765 --directory weekmenu`, открыть `http://127.0.0.1:8765/phone.html` (в рамке телефона) или `index.html`.
- **Android (нативный):** в `weekmenu-android-native`: `gradlew assembleDebug`, тесты — `gradlew testDebugUnitTest` (нужен JDK 17+ и Android SDK). Данные (`data/*.json`) и картинки берутся из `weekmenu-ios-native/WeekMenu/Resources`.
- **Android (старая веб-обёртка):** в `weekmenu-android`: `npm install`, затем `node copy-web.js && npx cap sync android` и `android/gradlew assembleDebug` (нужен JDK 21 и Android SDK).
- **iOS:** открыть `weekmenu-ios-native/WeekMenu.xcodeproj` в Xcode 15+, выбрать свою команду в Signing, Run. Подробнее — в `weekmenu-ios-native/README.md`.

## Данные и инструменты (`weekmenu/tools`)

- `validate.js` — проверка рецептов; `stamp.py` — версии файлов в `index.html` (против кэша WebView).
- `cut_art.py` — нарезка картинок блюд; `make_icons.py` — иконки Android/iOS.
- `detail/*.json` + `build_detail.js` — подробные рецепты (режим «Подробно»): собираются в `recipes-detail.js` и в `details.json` iOS-приложения.
- `export_native.js` — выгрузка продуктов, рецептов, цен и переводов в JSON для iOS.
- `bundle_html.py` — всё приложение одним HTML-файлом.

## Лицензии

Рецепты с префиксом `wb-` основаны на [Wikibooks Cookbook](https://en.wikibooks.org/wiki/Cookbook:Table_of_Contents) и распространяются по лицензии **CC BY-SA 4.0**; источник указан у каждого такого рецепта. Цены — примерные оценки, не данные магазинов.
