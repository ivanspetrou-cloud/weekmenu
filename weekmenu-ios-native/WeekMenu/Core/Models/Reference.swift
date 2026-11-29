import Foundation

/// Кухонный прибор.
struct Device: Identifiable {
    let id: String
    let titleRu: String
    let subtitleRu: String
    /// Родительный падеж — для пометки «вместо духовки».
    let genitiveRu: String
    let nominativeRu: String
    /// Символ SF Symbols для иконки.
    let symbol: String

    var title: String { t(titleRu) }
    var subtitle: String { t(subtitleRu) }
    var nominative: String { t(nominativeRu) }
    var insteadOf: String {
        Loc.pick("вместо \(genitiveRu)", "instead of \(t(nominativeRu))", "statt \(t(nominativeRu))")
    }

    static let all: [Device] = [
        Device(id: "stove", titleRu: "Плита", subtitleRu: "конфорки, сковорода, кастрюли", genitiveRu: "плиты", nominativeRu: "плита", symbol: "flame"),
        Device(id: "oven", titleRu: "Духовка", subtitleRu: "запекание, противень", genitiveRu: "духовки", nominativeRu: "духовка", symbol: "oven"),
        Device(id: "airfryer", titleRu: "Аэрогриль", subtitleRu: "или аэрофритюрница", genitiveRu: "аэрогриля", nominativeRu: "аэрогриль", symbol: "fan"),
        Device(id: "microwave", titleRu: "Микроволновка", subtitleRu: "разогрев", genitiveRu: "микроволновки", nominativeRu: "микроволновка", symbol: "microwave"),
        Device(id: "multicooker", titleRu: "Мультиварка", subtitleRu: "или скороварка", genitiveRu: "мультиварки", nominativeRu: "мультиварка", symbol: "cooktop"),
        Device(id: "steamer", titleRu: "Пароварка", subtitleRu: "готовка на пару", genitiveRu: "пароварки", nominativeRu: "пароварка", symbol: "humidity"),
        Device(id: "blender", titleRu: "Блендер", subtitleRu: "стационарный, для смузи", genitiveRu: "блендера", nominativeRu: "блендер", symbol: "cup.and.saucer"),
        Device(id: "handblender", titleRu: "Погружной блендер", subtitleRu: "для супов-пюре", genitiveRu: "погружного блендера", nominativeRu: "погружной блендер", symbol: "wand.and.stars"),
        Device(id: "grillpan", titleRu: "Гриль-сковорода", subtitleRu: "или электрогриль", genitiveRu: "гриль-сковороды", nominativeRu: "гриль-сковорода", symbol: "square.grid.3x3"),
        Device(id: "toaster", titleRu: "Тостер", subtitleRu: "для хлеба", genitiveRu: "тостера", nominativeRu: "тостер", symbol: "rectangle.split.2x1"),
    ]
    static func byId(_ id: String) -> Device? { all.first { $0.id == id } }
}

struct Activity {
    let factor: Double
    let titleRu: String
    let hintRu: String
    var title: String { t(titleRu) }
    var hint: String { t(hintRu) }

    static let all: [Activity] = [
        Activity(factor: 1.2, titleRu: "Сидячий образ жизни", hintRu: "офис, почти без спорта"),
        Activity(factor: 1.375, titleRu: "Лёгкая активность", hintRu: "прогулки, 1–3 тренировки в неделю"),
        Activity(factor: 1.55, titleRu: "Средняя активность", hintRu: "3–5 тренировок или работа на ногах"),
        Activity(factor: 1.725, titleRu: "Высокая активность", hintRu: "6–7 тренировок или физический труд"),
        Activity(factor: 1.9, titleRu: "Очень высокая", hintRu: "спорт дважды в день"),
    ]
    static func of(_ f: Double) -> Activity { all.first { abs($0.factor - f) < 0.001 } ?? all[1] }
}

struct Goal {
    let id: String
    let titleRu: String
    let factor: Double
    let hintRu: String
    /// Вес цели при подборе блюд: чем сильнее дефицит, тем важнее белок и овощи.
    let weight: Double
    /// Белок, г на кг «расчётного» веса.
    let proteinPerKg: Double
    var title: String { t(titleRu) }
    var hint: String { t(hintRu) }

    static let all: [Goal] = [
        Goal(id: "intense", titleRu: "Интенсивное похудение", factor: 0.75, hintRu: "Быстрый результат, держать не дольше 4–6 недель", weight: 3, proteinPerKg: 2),
        Goal(id: "loss", titleRu: "Похудение", factor: 0.82, hintRu: "Стабильный темп, без жёстких ограничений", weight: 2, proteinPerKg: 1.8),
        Goal(id: "gentle", titleRu: "Похудение и баланс", factor: 0.9, hintRu: "Мягко, почти незаметно для режима", weight: 1.2, proteinPerKg: 1.6),
        Goal(id: "balance", titleRu: "Баланс", factor: 1, hintRu: "Поддерживать вес и есть разнообразно", weight: 0.5, proteinPerKg: 1.4),
    ]
    static func of(_ id: String) -> Goal { all.first { $0.id == id } ?? all[3] }
}

struct Exclusion {
    let id: String
    let titleRu: String
    var title: String { t(titleRu) }
    static let all: [Exclusion] = [
        Exclusion(id: "meat", titleRu: "Мясо вообще"), Exclusion(id: "poultry", titleRu: "Птицу"), Exclusion(id: "beef", titleRu: "Говядину"),
        Exclusion(id: "pork", titleRu: "Свинину"), Exclusion(id: "fish", titleRu: "Рыбу"), Exclusion(id: "seafood", titleRu: "Морепродукты"),
        Exclusion(id: "dairy", titleRu: "Молочное"), Exclusion(id: "cottage", titleRu: "Творог"), Exclusion(id: "egg", titleRu: "Яйца"),
        Exclusion(id: "gluten", titleRu: "Глютен"), Exclusion(id: "legume", titleRu: "Бобовые"), Exclusion(id: "nuts", titleRu: "Орехи"),
        Exclusion(id: "mushroom", titleRu: "Грибы"), Exclusion(id: "spicy", titleRu: "Острое"),
    ]
}

struct CookStyle {
    let id: String
    let titleRu: String
    let hintRu: String
    var title: String { t(titleRu) }
    var hint: String { t(hintRu) }
    static let all: [CookStyle] = [
        CookStyle(id: "daily", titleRu: "Каждый день свежее", hintRu: "Обед и ужин готовим в тот же день"),
        CookStyle(id: "leftovers", titleRu: "Ужин с запасом на обед", hintRu: "Готовим вечером на двоих и на завтрашний обед"),
        CookStyle(id: "prep", titleRu: "Мил-преп 3 раза в неделю", hintRu: "Большая готовка в 1-й, 4-й и 6-й день, дальше из контейнеров"),
    ]
    static func of(_ id: String) -> CookStyle { all.first { $0.id == id } ?? all[1] }
}

struct MenuVariant {
    let id: String
    let titleRu: String
    let hintRu: String
    var title: String { t(titleRu) }
    var hint: String { t(hintRu) }
    static let all: [MenuVariant] = [
        MenuVariant(id: "protein", titleRu: "Больше белка", hintRu: "Дольше сытость и проще держать дефицит"),
        MenuVariant(id: "variety", titleRu: "Разнообразие", hintRu: "Разные кухни и вкусы каждый день"),
        MenuVariant(id: "fast", titleRu: "Быстро и просто", hintRu: "Меньше времени у плиты, больше заготовок"),
        MenuVariant(id: "budget", titleRu: "Экономно", hintRu: "Дешёвые продукты и фастфуд пару раз в неделю"),
    ]
    static func of(_ id: String) -> MenuVariant? { all.first { $0.id == id } }
}

enum Cuisine {
    static let titlesRu: [String: String] = ["home": "Домашняя", "ita": "Итальянская", "asia": "Азиатская", "med": "Средиземноморская",
                                             "mex": "Мексиканская", "ind": "Индийская", "geo": "Грузинская", "mid": "Ближневосточная",
                                             "fr": "Французская", "ame": "Американская", "eu": "Европейская"]
    static func title(_ id: String) -> String { t(titlesRu[id] ?? "") }
}

/// Блюда домашнего фастфуда для варианта «Экономно».
let homeFastFood: Set<String> = ["home-burger", "tortilla-pizza", "shawarma", "quesadilla", "wb-sloppy-joes", "wb-chicken-gyros", "wb-nachos",
                                 "wb-general-tso", "wb-loco-moco", "wb-tuna-melt", "wb-tonkatsu", "wb-sweet-sour-pork"]

/// Порядок категорий в списке покупок и их значки.
let shopCategories = ["veg", "fruit", "meat", "fish", "dairy", "grain", "legume", "sauce", "pantry"]
let shopCategoryIcon = ["veg": "🥦", "fruit": "🍎", "meat": "🥩", "fish": "🐟", "dairy": "🥛", "grain": "🌾", "legume": "🫘", "sauce": "🥫", "pantry": "🧂"]
