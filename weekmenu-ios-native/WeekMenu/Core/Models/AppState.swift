import Foundation

/// Приём пищи.
enum Slot: String, Codable, CaseIterable {
    case b, l, d, s
    var title: String { t(["b": "Завтрак", "l": "Обед", "d": "Ужин", "s": "Перекус"][rawValue]!) }
    var lower: String { t(["b": "завтрак", "l": "обед", "d": "ужин", "s": "перекус"][rawValue]!) }
    /// Доля дневных калорий, если включены все приёмы.
    var baseShare: Double { ["b": 0.25, "l": 0.35, "d": 0.3, "s": 0.1][rawValue]! }
}

/// Шаги первичной настройки (и экраны редактирования из настроек).
enum Step: String, Codable {
    case welcome, people, goals, kitchen, prefs, pick, variants, app
    static let wizard: [Step] = [.people, .goals, .kitchen, .prefs, .pick, .variants]
}

struct Person: Codable, Identifiable, Equatable {
    var id: String
    var name: String = ""
    /// "m", "f" или "" (не выбран).
    var sex: String = ""
    var age: Int?
    var height: Double?
    var weight: Double?
    var activity: Double = 1.375
    var goal: String = "gentle"
    /// Что этот человек не ест: теги из `Exclusion`.
    var exclude: [String] = []

    static func new(id: String = "p" + String(Int(Date().timeIntervalSince1970 * 1000))) -> Person { Person(id: id) }
}

struct Prefs: Codable, Equatable {
    var maxTime: Int = 60
    var meals: [String: Bool] = ["b": true, "l": true, "d": true, "s": true]
    /// daily — каждый день свежее, leftovers — ужин с запасом на обед, prep — мил-преп.
    var style: String = "leftovers"
    /// Дата начала недели, yyyy-MM-dd.
    var start: String = DateUtil.iso(DateUtil.nextMonday())
    /// Сколько раз в неделю фастфуд в варианте «Экономно» (0–3).
    var fastFood: Int = 2
    /// Страна для цен: de, ru, it (nil — по языку).
    var country: String?

    func has(_ s: Slot) -> Bool { meals[s.rawValue] ?? false }
}

/// Когда съедаем партию: день недели (0–6) и приём.
struct Eat: Codable, Hashable {
    var d: Int
    var s: Slot
}

/// Одна готовка: что, когда готовим, когда и кто ест.
struct Batch: Codable, Identifiable, Equatable {
    var id: Int
    var rid: String
    var slot: Slot
    var cookDay: Int
    var eat: [Eat]
    var who: [String]
}

struct Plan: Codable, Equatable {
    /// Вариант: protein, variety, fast, budget.
    var key: String
    var seed: Int
    var start: String
    /// По дням: приём → id партий.
    var days: [[String: [Int]]]
    var batches: [Batch]

    func ids(day: Int, slot: Slot) -> [Int] { days[day][slot.rawValue] ?? [] }
}

struct ExtraItem: Codable, Identifiable, Equatable {
    var id: String
    var text: String
}

struct AppState: Codable, Equatable {
    var version = 2
    var step: Step = .welcome
    var people: [Person] = [Person(id: "p1"), Person(id: "p2")]
    var kitchen: [String: Bool] = ["stove": true, "oven": false, "airfryer": true, "microwave": false, "multicooker": false,
                                   "steamer": false, "blender": false, "handblender": false, "grillpan": false, "toaster": false]
    var prefs = Prefs()
    /// Оценки: человек → рецепт → 1 (нравится) или -1 (не нравится).
    var votes: [String: [String: Int]] = [:]
    var plan: Plan?
    /// Отмеченное в списке покупок: ключ продукта или "x:<id>" для своих пунктов.
    var checked: [String: Bool] = [:]
    var extra: [ExtraItem] = []

    func vote(_ pid: String, _ rid: String) -> Int { votes[pid]?[rid] ?? 0 }
    func has(_ device: String) -> Bool { kitchen[device] ?? false }
}

enum DateUtil {
    static var cal: Calendar { Loc.calendar }
    private static let fmt: DateFormatter = {
        let f = DateFormatter()
        f.calendar = Calendar(identifier: .gregorian)
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        return f
    }()
    static func iso(_ d: Date) -> String { fmt.string(from: d) }
    static func parse(_ s: String) -> Date { fmt.date(from: s).map { cal.date(bySettingHour: 12, minute: 0, second: 0, of: $0) ?? $0 } ?? Date() }
    static func nextMonday(from now: Date = Date()) -> Date {
        let wd = cal.component(.weekday, from: now)   // 1 — воскресенье, 2 — понедельник
        if wd == 2 { return now }
        let k = (9 - wd) % 7
        return cal.date(byAdding: .day, value: k == 0 ? 7 : k, to: now) ?? now
    }
    static func date(start: String, plus i: Int) -> Date { cal.date(byAdding: .day, value: i, to: parse(start)) ?? Date() }
    static var todayISO: String { iso(Date()) }
    /// Номер сегодняшнего дня в плане: 0…6 — неделя идёт, <0 — ещё не началась, >6 — закончилась.
    static func todayIndex(start: String) -> Int {
        cal.dateComponents([.day], from: parse(start), to: parse(todayISO)).day ?? 0
    }
}
