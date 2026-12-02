import Foundation

/// Подробный рецепт (режим «Подробно»). Хранится в Data/details.json: id → язык → RecipeDetail.
/// В текстах — метки: {Q ключ [доля]} количество продукта, {ML n}/{G n} — мл/г на базовую порцию,
/// {BOIL 10} и др. — приборы (из них же таймер шага).
struct RecipeDetail: Decodable {
    struct Step: Decodable {
        let t: String
        let sub: [String]?
        /// Огонь: min, low, mid, midhigh, high.
        let fire: String?
        /// Признак готовности.
        let ok: String?
        /// Зачем так делать / как понять, что что-то не так.
        let why: String?
        /// Что сделать параллельно.
        let par: String?
        /// Посуда для шага.
        let tool: String?
        /// Частая ошибка и как её исправить прямо сейчас.
        let warn: String?
    }
    /// Подготовка: [ключ продукта или "", как подготовить].
    let prep: [[String]]
    let steps: [Step]
    let fix: String?
    let swap: String?

    enum CodingKeys: String, CodingKey { case prep, steps, fix, swap }
    init(from d: Decoder) throws {
        let c = try d.container(keyedBy: CodingKeys.self)
        prep = try c.decodeIfPresent([[String]].self, forKey: .prep) ?? []
        steps = try c.decode([Step].self, forKey: .steps)
        fix = try c.decodeIfPresent(String.self, forKey: .fix)
        swap = try c.decodeIfPresent(String.self, forKey: .swap)
    }

    static func fireTitle(_ f: String) -> String {
        switch f {
        case "min": return Loc.pick("минимальный огонь", "lowest heat", "kleinste Stufe")
        case "low": return Loc.pick("слабый огонь", "low heat", "schwache Hitze")
        case "mid": return Loc.pick("средний огонь", "medium heat", "mittlere Hitze")
        case "midhigh": return Loc.pick("выше среднего", "medium-high heat", "mittlere bis starke Hitze")
        default: return Loc.pick("сильный огонь", "high heat", "starke Hitze")
        }
    }
}

/// Все подробные рецепты; грузятся при первом обращении.
enum RecipeDetails {
    private static let all: [String: [String: RecipeDetail]] = Bundle.main.decodeJSON("details") ?? [:]

    static func detail(_ id: String) -> RecipeDetail? {
        guard let langs = all[id] else { return nil }
        return langs[Loc.lang.rawValue] ?? langs["ru"]
    }
}
