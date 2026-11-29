import Foundation

/// Язык интерфейса. Русский — исходный: все строки в коде написаны по-русски
/// и переводятся по словарю `strings.json` (как в веб-версии).
enum Lang: String, CaseIterable, Codable {
    case ru, en, de

    var title: String {
        switch self {
        case .ru: return "Русский"
        case .en: return "English"
        case .de: return "Deutsch"
        }
    }
    var locale: Locale { Locale(identifier: ["ru": "ru_RU", "en": "en_US", "de": "de_DE"][rawValue]!) }
    var decimal: String { self == .en ? "." : "," }
}

/// Строка на трёх языках (названия продуктов, рецептов, стран).
struct Tri: Codable, Hashable {
    var ru: String
    var en: String
    var de: String

    init(ru: String, en: String, de: String) { self.ru = ru; self.en = en; self.de = de }
    init(_ same: String) { ru = same; en = same; de = same }

    subscript(lang: Lang) -> String {
        switch lang {
        case .ru: return ru
        case .en: return en.isEmpty ? ru : en
        case .de: return de.isEmpty ? ru : de
        }
    }
    var current: String { self[Loc.lang] }
}

/// Текущий язык, словарь и форматирование чисел/дат.
enum Loc {
    private static let key = "weekmenu.lang"
    private(set) static var lang: Lang = {
        if let s = UserDefaults.standard.string(forKey: key), let l = Lang(rawValue: s) { return l }
        let code = Locale.preferredLanguages.first.map { String($0.prefix(2)).lowercased() } ?? "ru"
        return code == "de" ? .de : code == "en" ? .en : .ru
    }()

    static func set(_ l: Lang) {
        lang = l
        UserDefaults.standard.set(l.rawValue, forKey: key)
        numberFormatter = makeFormatter()
    }

    // MARK: словарь
    private static var dict: [String: [String: String]] = Bundle.main.decodeJSON("strings") ?? [:]

    /// Перевод статичной строки: ключ — русский текст.
    static func t(_ ru: String) -> String {
        guard lang != .ru, let row = dict[ru], let v = row[lang.rawValue] else { return ru }
        return v
    }
    /// Выбор варианта по языку для строк с параметрами.
    static func pick(_ ru: String, _ en: String, _ de: String) -> String {
        switch lang { case .ru: return ru; case .en: return en; case .de: return de }
    }

    // MARK: числа
    private static var numberFormatter = makeFormatter()
    private static func makeFormatter() -> NumberFormatter {
        let f = NumberFormatter()
        f.locale = lang.locale
        f.numberStyle = .decimal
        f.maximumFractionDigits = 0
        f.usesGroupingSeparator = true
        return f
    }
    /// Целое с разделителем тысяч (как toLocaleString в веб-версии).
    static func nf(_ v: Double) -> String { numberFormatter.string(from: NSNumber(value: v.rounded())) ?? String(Int(v.rounded())) }
    static func nf(_ v: Int) -> String { nf(Double(v)) }
    /// Дробное число с десятичным разделителем языка, без лишних нулей.
    static func dec(_ v: Double, digits: Int = 1) -> String {
        let p = pow(10.0, Double(digits))
        let r = (v * p).rounded() / p
        var s = r == r.rounded() ? String(Int(r)) : String(r)
        if s.hasSuffix(".0") { s.removeLast(2) }
        return s.replacingOccurrences(of: ".", with: lang.decimal)
    }

    // MARK: склонения
    /// Русское склонение по числу; для en/de — единственное/множественное.
    static func plural(_ n: Int, ru: [String], en: [String], de: [String]) -> String {
        switch lang {
        case .ru:
            let a = n % 10, b = n % 100
            if a == 1 && b != 11 { return ru[0] }
            if a >= 2 && a <= 4 && (b < 10 || b >= 20) { return ru[1] }
            return ru[2]
        case .en: return n == 1 ? en[0] : en[1]
        case .de: return n == 1 ? de[0] : de[1]
        }
    }

    // MARK: даты
    private static let wdShort: [Lang: [String]] = [
        .ru: ["Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"],
        .en: ["Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"],
        .de: ["So", "Mo", "Di", "Mi", "Do", "Fr", "Sa"],
    ]
    private static let wdLong: [Lang: [String]] = [
        .ru: ["Воскресенье", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"],
        .en: ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"],
        .de: ["Sonntag", "Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag"],
    ]
    private static let months: [Lang: [String]] = [
        .ru: ["янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек"],
        .en: ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"],
        .de: ["Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sep.", "Okt.", "Nov.", "Dez."],
    ]
    static var calendar: Calendar = {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = TimeZone.current
        return c
    }()
    static func weekdayShort(_ d: Date) -> String { wdShort[lang]![calendar.component(.weekday, from: d) - 1] }
    static func weekdayLong(_ d: Date) -> String { wdLong[lang]![calendar.component(.weekday, from: d) - 1] }
    /// «5 мая» / «May 5» / «5. Mai»
    static func dayMonth(_ d: Date) -> String {
        let day = calendar.component(.day, from: d), m = months[lang]![calendar.component(.month, from: d) - 1]
        switch lang {
        case .ru: return "\(day) \(m)"
        case .en: return "\(m) \(day)"
        case .de: return "\(day). \(m)"
        }
    }

    // MARK: единицы
    private static let units: [String: (String, String)] = [
        "г": ("g", "g"), "мл": ("ml", "ml"), "кг": ("kg", "kg"), "л": ("l", "l"), "мин": ("min", "Min."), "ч": ("h", "Std."),
        "шт": ("pcs", "Stk."), "пуч.": ("bunch", "Bund"), "банк.": ("can", "Dose"), "стеб.": ("stalk", "Stange"),
        "лист": ("leaf", "Blatt"), "зубч.": ("clove", "Zehe"), "ломт.": ("slice", "Scheibe"),
    ]
    static func unit(_ ru: String) -> String {
        guard lang != .ru, let u = units[ru] else { return ru }
        return lang == .en ? u.0 : u.1
    }
}

/// Короткая запись для перевода статичной строки.
func t(_ ru: String) -> String { Loc.t(ru) }

extension Bundle {
    /// JSON из папки Data в бандле.
    func decodeJSON<T: Decodable>(_ name: String, as type: T.Type = T.self) -> T? {
        let url = url(forResource: name, withExtension: "json", subdirectory: "Data")
            ?? url(forResource: name, withExtension: "json")
        guard let url, let data = try? Data(contentsOf: url) else { return nil }
        do { return try JSONDecoder().decode(T.self, from: data) } catch {
            assertionFailure("Не читается \(name).json: \(error)")
            return nil
        }
    }
}
