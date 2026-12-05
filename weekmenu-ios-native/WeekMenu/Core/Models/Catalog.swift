import Foundation

// MARK: - Сырые данные из JSON

struct Ingredient: Decodable {
    let key: String
    let name: Tri
    let kcal: Double
    let p: Double
    let f: Double
    let c: Double
    /// Категория для списка покупок: veg, fruit, meat, fish, dairy, grain, legume, sauce, pantry.
    let cat: String
    /// Вес одной штуки в граммах (0 — считаем только граммами).
    let unitG: Double
    /// Как считать штуки: «шт», «зубч.», «банк.»…
    let unit: String
    /// Теги исключений: meat, dairy, gluten…
    let tags: [String]
}

struct IngredientAmount: Codable, Hashable {
    let k: String
    let g: Double
}

struct RecipeSource: Codable, Hashable {
    let title: String?
    let url: String?
    let license: String?
}

struct RawRecipe: Decodable {
    struct Steps: Decodable { let ru: [String]; let en: [String]; let de: [String] }
    let id: String
    let meal: String
    let cuisine: String
    let time: Int
    let keeps: Int
    let art: String
    let ingr: [IngredientAmount]
    let name: Tri
    let desc: Tri
    let steps: Steps
    let src: RecipeSource?
}

struct RawTakeaway: Decodable {
    let id: String
    let meal: String
    let cuisine: String
    let name: Tri
    let desc: Tri
    let kcal: Int
    let p: Int
    let f: Int
    let c: Int
    let tags: [String]
    /// Цена порции: [de, ru, it].
    let price: [Double]
}

struct Country: Decodable {
    let cur: String
    let name: Tri
}

struct PriceTable: Decodable {
    let countries: [String: Country]
    let prices: [String: [Double]]
}

// MARK: - Подготовленный рецепт (с КБЖУ и свойствами)

enum Satiety: String {
    case light, mid, heavy
    var title: String { t(["light": "Лёгкое", "mid": "Умеренное", "heavy": "Сытное"][rawValue]!) }
}

struct Recipe: Identifiable, Hashable {
    let id: String
    /// Приёмы: b — завтрак, l — обед, d — ужин, s — перекус (строка вида "ld").
    let meal: String
    let cuisine: String
    let time: Int
    let keeps: Int
    let art: String
    let ingredients: [IngredientAmount]
    let names: Tri
    let descs: Tri
    let stepsRu: [String]
    let stepsEn: [String]
    let stepsDe: [String]
    let source: RecipeSource?
    /// Еда из заведения (вариант «Экономно»): порция фиксированная, продукты не покупаем.
    let isTakeaway: Bool
    let takeawayPrice: [Double]

    let kcal: Int
    let p: Int
    let f: Int
    let c: Int
    /// Граммы овощей и фруктов в порции.
    let veg: Double
    let tags: [String]
    /// Операции с приборами из шагов: BAKE, BOIL…
    let ops: [String]
    let satiety: Satiety
    let isSoup: Bool
    /// Примерный вес готового блюда на 1 порцию, г.
    let weight: Int

    var name: String { names.current }
    var desc: String { descs.current }
    var steps: [String] {
        switch Loc.lang {
        case .ru: return stepsRu
        case .en: return stepsEn.count == stepsRu.count ? stepsEn : stepsRu
        case .de: return stepsDe.count == stepsRu.count ? stepsDe : stepsRu
        }
    }
    var isMain: Bool { meal.contains("l") || meal.contains("d") }
    var isBreakfast: Bool { meal.contains("b") }
    var isSnack: Bool { meal.contains("s") }

    static func == (a: Recipe, b: Recipe) -> Bool { a.id == b.id }
    func hash(into h: inout Hasher) { h.combine(id) }
}

// MARK: - Каталог: всё, что не меняется во время работы

final class Catalog {
    let ingredients: [String: Ingredient]
    let categories: [String: Tri]
    let countries: [String: Country]
    let prices: [String: [Double]]
    /// Рецепты бесплатной версии; остальные — в Pro. Пустой список — все бесплатные.
    let free: Set<String>
    private(set) var recipes: [String: Recipe] = [:]
    /// Порядок рецептов как в исходных данных — для стабильной генерации.
    private(set) var order: [String] = []

    static let swell: [String: Double] = ["rice": 3, "arborio": 2.5, "buckwheat": 2.6, "bulgur": 2.5, "quinoa": 2.8, "couscous": 2.4,
                                          "millet": 3, "pasta": 2.2, "spaghetti": 2.2, "lasagna": 2, "noodles": 2.2, "ricenoodles": 2.2,
                                          "barley": 3, "cornmeal": 3, "lentils": 2.5, "greenlentils": 2.5, "splitpeas": 2.5]

    init(bundle: Bundle = .main) {
        let ing: [Ingredient] = bundle.decodeJSON("ingredients") ?? []
        ingredients = Dictionary(uniqueKeysWithValues: ing.map { ($0.key, $0) })
        categories = bundle.decodeJSON("categories") ?? [:]
        let table: PriceTable? = bundle.decodeJSON("prices")
        countries = table?.countries ?? [:]
        prices = table?.prices ?? [:]
        let freeList: [String] = bundle.decodeJSON("free") ?? []
        free = Set(freeList)
        let raw: [RawRecipe] = bundle.decodeJSON("recipes") ?? []
        let out: [RawTakeaway] = bundle.decodeJSON("takeaway") ?? []
        for r in raw { add(prepare(r)) }
        for o in out { add(prepare(o)) }
    }

    private func add(_ r: Recipe) {
        if recipes[r.id] == nil { order.append(r.id) }
        recipes[r.id] = r
    }

    var all: [Recipe] { order.compactMap { recipes[$0] } }
    var takeaways: [Recipe] { all.filter(\.isTakeaway) }
    subscript(id: String) -> Recipe? { recipes[id] }

    /// Рецепт есть в бесплатной версии (готовая еда из заведения — всегда).
    func isFree(_ r: Recipe) -> Bool { free.isEmpty || r.isTakeaway || free.contains(r.id) }

    func ingredientName(_ k: String) -> String { ingredients[k]?.name.current ?? k }

    // MARK: подготовка

    private func prepare(_ r: RawRecipe) -> Recipe {
        let ingr = r.ingr.filter { ingredients[$0.k] != nil }
        var kcal = 0.0, p = 0.0, fa = 0.0, c = 0.0, veg = 0.0
        var tags: [String] = []
        for a in ingr {
            let d = ingredients[a.k]!
            kcal += d.kcal * a.g / 100; p += d.p * a.g / 100; fa += d.f * a.g / 100; c += d.c * a.g / 100
            if d.cat == "veg" || d.cat == "fruit" { veg += a.g }
            for tg in d.tags where !tags.contains(tg) { tags.append(tg) }
        }
        var ops: [String] = []
        for s in r.steps.ru { for m in StepRenderer.tags(in: s) where !ops.contains(m.op) { ops.append(m.op) } }
        let isMain = r.meal.contains("l") || r.meal.contains("d")
        let th: (Double, Double) = isMain ? (400, 600) : r.meal.contains("b") ? (300, 450) : (150, 250)
        let sat: Satiety = kcal < th.0 ? .light : kcal <= th.1 ? .mid : .heavy
        let soup = r.art.hasPrefix("soup")
        return Recipe(id: r.id, meal: r.meal, cuisine: r.cuisine, time: r.time, keeps: r.keeps, art: r.art, ingredients: ingr,
                      names: r.name, descs: r.desc, stepsRu: r.steps.ru, stepsEn: r.steps.en, stepsDe: r.steps.de, source: r.src,
                      isTakeaway: false, takeawayPrice: [],
                      kcal: Int(kcal.rounded()), p: Int(p.rounded()), f: Int(fa.rounded()), c: Int(c.rounded()), veg: veg,
                      tags: tags, ops: ops, satiety: sat, isSoup: soup,
                      weight: cookedWeight(ingr: ingr, ops: ops, soup: soup, stepsRu: r.steps.ru))
    }

    private func prepare(_ o: RawTakeaway) -> Recipe {
        let sat: Satiety = o.kcal < 400 ? .light : o.kcal <= 600 ? .mid : .heavy
        return Recipe(id: o.id, meal: o.meal, cuisine: o.cuisine, time: 0, keeps: 0, art: "", ingredients: [],
                      names: o.name, descs: o.desc, stepsRu: [], stepsEn: [], stepsDe: [], source: nil,
                      isTakeaway: true, takeawayPrice: o.price,
                      kcal: o.kcal, p: o.p, f: o.f, c: o.c, veg: 0, tags: o.tags, ops: [], satiety: sat, isSoup: false, weight: 0)
    }

    /// Примерный вес готового блюда: крупы набухают, мясо и овощи ужариваются, в суп доливают воду.
    private func cookedWeight(ingr: [IngredientAmount], ops: [String], soup: Bool, stepsRu: [String]) -> Int {
        let heat = ops.contains { $0 != "BLEND" && $0 != "PUREE" }
        let wet = ops.contains { $0 == "BOIL" || $0 == "STEW" || $0 == "STEAM" }
        var w = 0.0
        for a in ingr {
            let cat = ingredients[a.k]?.cat ?? ""
            let k: Double
            if wet, let s = Catalog.swell[a.k] { k = s }
            else if heat && (cat == "meat" || cat == "fish") { k = 0.75 }
            else if heat && cat == "veg" { k = 0.85 }
            else { k = 1 }
            w += a.g * k
        }
        if soup {
            let re = try! NSRegularExpression(pattern: "(\\d+)\\s*мл\\s+(?:кипящей\\s+|горячей\\s+|холодной\\s+)?(?:воды|бульона)")
            for st in stepsRu {
                let ns = st as NSString
                for m in re.matches(in: st, range: NSRange(location: 0, length: ns.length)) {
                    w += Double(ns.substring(with: m.range(at: 1))) ?? 0
                }
            }
        }
        return Int(w.rounded())
    }
}
