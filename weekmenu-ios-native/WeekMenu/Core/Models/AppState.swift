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

/// Своя подборка рецептов: «Быстрые ужины», «На праздник».
struct Folder: Codable, Identifiable, Equatable {
    var id: String
    var name: String
    var rids: [String] = []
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
    /// Подборки рецептов.
    var folders: [Folder] = []
    /// Что уже есть дома: ключи продуктов. Не попадают в список покупок, блюда из них идут в меню первыми.
    var home: [String] = []
    /// Блюда прошлых недель, новые сначала: генератор реже их повторяет.
    var recent: [[String]] = []

    func vote(_ pid: String, _ rid: String) -> Int { votes[pid]?[rid] ?? 0 }
    func has(_ device: String) -> Bool { kitchen[device] ?? false }

    /// Поставить новое меню, запомнив текущее (храним три недели).
    mutating func setPlan(_ p: Plan) {
        func dishes(_ x: Plan?) -> [String] {
            var out: [String] = []
            for b in x?.batches ?? [] where !out.contains(b.rid) { out.append(b.rid) }
            return out
        }
        let old = dishes(plan)
        if !old.isEmpty && old != dishes(p) {
            recent = Array(([old] + recent).prefix(3))
        }
        plan = p
    }
}

extension AppState {
    private enum Keys: String, CodingKey { case version, step, people, kitchen, prefs, votes, plan, checked, extra, folders, home, recent }

    /// Ручное чтение: поля, которых нет в старом сохранении (folders, home), берутся по умолчанию,
    /// иначе синтезированный декодер падает и сохранённое меню теряется.
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: Keys.self)
        let d = AppState.blank
        version = try c.decodeIfPresent(Int.self, forKey: .version) ?? d.version
        step = try c.decodeIfPresent(Step.self, forKey: .step) ?? d.step
        people = try c.decodeIfPresent([Person].self, forKey: .people) ?? d.people
        kitchen = try c.decodeIfPresent([String: Bool].self, forKey: .kitchen) ?? d.kitchen
        prefs = try c.decodeIfPresent(Prefs.self, forKey: .prefs) ?? d.prefs
        votes = try c.decodeIfPresent([String: [String: Int]].self, forKey: .votes) ?? d.votes
        plan = try c.decodeIfPresent(Plan.self, forKey: .plan)
        checked = try c.decodeIfPresent([String: Bool].self, forKey: .checked) ?? d.checked
        extra = try c.decodeIfPresent([ExtraItem].self, forKey: .extra) ?? d.extra
        folders = (try? c.decodeIfPresent([Folder].self, forKey: .folders)) ?? []
        home = (try? c.decodeIfPresent([String].self, forKey: .home)) ?? []
        recent = (try? c.decodeIfPresent([[String]].self, forKey: .recent)) ?? []
    }

    func encode(to encoder: Encoder) throws {
        var c = encoder.container(keyedBy: Keys.self)
        try c.encode(version, forKey: .version)
        try c.encode(step, forKey: .step)
        try c.encode(people, forKey: .people)
        try c.encode(kitchen, forKey: .kitchen)
        try c.encode(prefs, forKey: .prefs)
        try c.encode(votes, forKey: .votes)
        try c.encodeIfPresent(plan, forKey: .plan)
        try c.encode(checked, forKey: .checked)
        try c.encode(extra, forKey: .extra)
        try c.encode(folders, forKey: .folders)
        try c.encode(home, forKey: .home)
        try c.encode(recent, forKey: .recent)
    }

    private static var blank: AppState { AppState() }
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
