import Foundation

/// Расчёт калорий человека.
struct Calories {
    let bmr: Int
    let tdee: Int
    let kcal: Int
    let protein: Int
    let bmi: Double
    /// Ожидаемое похудение, кг в неделю.
    let perWeek: Double
    let minor: Bool
}

/// Строка списка покупок.
struct ShopItem: Identifiable, Hashable {
    let key: String
    let grams: Double
    var id: String { key }
}

/// Итог дня для одного человека.
struct DayTotal {
    let person: Person
    let kcal: Int
    let protein: Int
    let target: Int
    var fat: Int = 0
    var carbs: Int = 0
}

struct PlanStats {
    let kcal: Int
    let protein: Int
    let proteinPerPerson: [Int]
    let cookDays: Int
    let uniqueDishes: Int
    let hours: Double
}

/// Предметная логика поверх снимка состояния: кто что ест, порции, калории, цены, покупки.
/// Лёгкий value-тип — создаётся заново на каждый расчёт.
struct Planner {
    let catalog: Catalog
    let state: AppState
    /// Pro открыт: доступны все рецепты.
    var pro: Bool = Pro.shared.active

    var people: [Person] { state.people }
    var kitchen: [String: Bool] { state.kitchen }

    // MARK: приборы и доступность

    func missingDevices(_ r: Recipe) -> [String] { r.ops.filter { StepRenderer.device(for: $0, kitchen: kitchen) == nil } }

    func okFor(_ r: Recipe, _ p: Person) -> Bool { !r.tags.contains { p.exclude.contains($0) } }
    func vote(_ pid: String, _ rid: String) -> Int { state.vote(pid, rid) }
    func okEat(_ r: Recipe, _ p: Person) -> Bool { okFor(r, p) && vote(p.id, r.id) != -1 }
    func likers(_ r: Recipe) -> [Person] { people.filter { vote($0.id, r.id) == 1 } }
    func person(_ id: String) -> Person? { people.first { $0.id == id } }
    func okId(_ r: Recipe, _ id: String) -> Bool { person(id).map { okEat(r, $0) } ?? true }
    func okIdBase(_ r: Recipe, _ id: String) -> Bool { person(id).map { okFor(r, $0) } ?? true }
    func whoCant(_ r: Recipe) -> [Person] { people.filter { !okFor(r, $0) } }
    func peopleOf(_ b: Batch) -> [Person] { people.filter { b.who.contains($0.id) } }

    /// Совпадение — блюдо нравится всем, кто его ест, и таких хотя бы двое.
    func isMatch(_ r: Recipe) -> Bool {
        let e = people.filter { okFor(r, $0) }
        return e.count >= min(2, people.count) && e.allSatisfy { vote($0.id, r.id) == 1 }
    }

    /// Рецепты, которые можно приготовить на этой кухне за отведённое время и которые кто-то ест.
    func available(ignoreVotes: Bool = false) -> [Recipe] {
        catalog.all.filter { r in
            !r.isTakeaway && (pro || catalog.isFree(r)) && missingDevices(r).isEmpty && r.time <= state.prefs.maxTime
                && people.contains { ignoreVotes ? okFor(r, $0) : okEat(r, $0) }
        }
    }

    // MARK: калории

    static func isComplete(_ p: Person) -> Bool {
        guard p.sex == "m" || p.sex == "f", let a = p.age, let h = p.height, let w = p.weight else { return false }
        return ageRange.contains(a) && heightRange.contains(h) && weightRange.contains(w)
    }

    /// Допустимые значения: возраст, рост, вес.
    static let ageRange: ClosedRange<Int> = 10...100
    static let heightRange: ClosedRange<Double> = 120...230
    static let weightRange: ClosedRange<Double> = 30...300

    static func ageIssue(_ a: Int?) -> String? {
        guard let a, !ageRange.contains(a) else { return nil }
        return Loc.pick("Возраст — от 10 до 100 лет", "Age must be 10–100", "Alter: 10 bis 100 Jahre")
    }
    static func heightIssue(_ h: Double?) -> String? {
        guard let h, !heightRange.contains(h) else { return nil }
        return Loc.pick("Рост — от 120 до 230 см", "Height must be 120–230 cm", "Größe: 120 bis 230 cm")
    }
    static func weightIssue(_ w: Double?) -> String? {
        guard let w, !weightRange.contains(w) else { return nil }
        return Loc.pick("Вес — от 30 до 300 кг", "Weight must be 30–300 kg", "Gewicht: 30 bis 300 kg")
    }
    /// Что не так с введёнными числами (пустые поля не считаются ошибкой).
    static func rangeIssue(_ p: Person) -> String? { ageIssue(p.age) ?? heightIssue(p.height) ?? weightIssue(p.weight) }

    static func calc(_ p: Person, goal: String? = nil) -> Calories? {
        guard isComplete(p), let age = p.age, let h = p.height, let w = p.weight else { return nil }
        let sexK: Double = p.sex == "m" ? 5 : -161
        let bmr: Double = 10.0 * w + 6.25 * h - 5.0 * Double(age) + sexK
        let tdee = bmr * p.activity
        let g = Goal.of(goal ?? p.goal)
        let minor = age < 18
        let factor = minor ? 1 : g.factor
        let floor: Double = p.sex == "m" ? 1500 : 1200
        var kcal = max(tdee * factor, factor < 1 ? max(floor, tdee - 1000) : 0)
        kcal = (kcal / 10).rounded() * 10
        let m = h / 100
        let bmi = w / (m * m)
        let refW = min(w, 27 * m * m)
        let prot = Int((refW * g.proteinPerKg).rounded())
        return Calories(bmr: Int(bmr.rounded()), tdee: Int(tdee.rounded()), kcal: Int(kcal), protein: prot, bmi: bmi,
                        perWeek: (tdee - kcal) * 7 / 7700, minor: minor)
    }

    /// Доля дневных калорий на каждый включённый приём.
    func shares() -> [Slot: Double] {
        let sum = Slot.allCases.filter { state.prefs.has($0) }.reduce(0) { $0 + $1.baseShare }
        var o: [Slot: Double] = [:]
        for s in Slot.allCases { o[s] = state.prefs.has(s) && sum > 0 ? s.baseShare / sum : 0 }
        return o
    }

    static func round05(_ v: Double) -> Double { (v * 20).rounded() / 20 }
    static func clamp(_ v: Double, _ a: Double, _ b: Double) -> Double { max(a, min(b, v)) }

    func multBase(_ p: Person, _ r: Recipe, _ slot: Slot) -> Double {
        guard let c = Planner.calc(p), !r.isTakeaway else { return 1 }
        return Planner.clamp(Planner.round05(Double(c.kcal) * (shares()[slot] ?? 0) / Double(max(60, r.kcal))), 0.5, 2.5)
    }

    /// Еда из заведения — фиксированная порция; чтобы неделя осталась в норме, остальные порции человека чуть меняются.
    func weekFactor(_ p: Person, _ plan: Plan?) -> Double {
        guard let plan, plan.batches.contains(where: { catalog[$0.rid]?.isTakeaway == true && !$0.eat.isEmpty }),
              let c = Planner.calc(p) else { return 1 }
        var out = 0.0, rest = 0.0
        for b in plan.batches {
            guard let r = catalog[b.rid], b.who.contains(p.id) else { continue }
            for e in b.eat {
                if r.isTakeaway { out += Double(r.kcal) } else { rest += Double(r.kcal) * multBase(p, r, e.s) }
            }
        }
        return rest > 0 ? Planner.clamp((Double(c.kcal) * 7 - out) / rest, 0.75, 1.1) : 1
    }

    /// Порция человека: множитель к базовой порции.
    func mult(_ p: Person, _ r: Recipe, _ slot: Slot, plan: Plan? = nil) -> Double {
        let b = multBase(p, r, slot)
        if r.isTakeaway { return b }
        let f = weekFactor(p, plan ?? state.plan)
        return f == 1 ? b : Planner.clamp(Planner.round05(b * f), 0.5, 2.5)
    }

    func servings(_ b: Batch, plan: Plan? = nil) -> Double {
        guard let r = catalog[b.rid] else { return 0 }
        let ppl = peopleOf(b)
        return b.eat.reduce(0) { acc, e in acc + ppl.reduce(0) { $0 + mult($1, r, e.s, plan: plan) } }
    }

    func dayTotals(_ plan: Plan, day d: Int) -> [DayTotal] {
        people.map { p in
            var k = 0.0, pr = 0.0, fa = 0.0, ca = 0.0
            for s in Slot.allCases {
                guard let b = plan.ids(day: d, slot: s).map({ plan.batches[$0] }).first(where: { $0.who.contains(p.id) }),
                      let r = catalog[b.rid] else { continue }
                let m = mult(p, r, s, plan: plan)
                k += Double(r.kcal) * m
                pr += Double(r.p) * m
                fa += Double(r.f) * m
                ca += Double(r.c) * m
            }
            return DayTotal(person: p, kcal: Int(k.rounded()), protein: Int(pr.rounded()), target: Planner.calc(p)?.kcal ?? 0,
                            fat: Int(fa.rounded()), carbs: Int(ca.rounded()))
        }
    }

    func stats(_ plan: Plan) -> PlanStats {
        var kc = 0, pr = 0, n = 0
        var per = Array(repeating: 0.0, count: people.count)
        for d in 0..<7 {
            for (i, tot) in dayTotals(plan, day: d).enumerated() {
                kc += tot.kcal; pr += tot.protein; n += 1
                per[i] += Double(tot.protein) / 7
            }
        }
        let cookDays = Set(plan.batches.filter { (catalog[$0.rid]?.time ?? 0) > 6 }.map(\.cookDay)).count
        let uniq = Set(plan.batches.map(\.rid)).count
        let mins = plan.batches.reduce(0) { $0 + (catalog[$1.rid]?.time ?? 0) }
        return PlanStats(kcal: kc / max(1, n), protein: pr / max(1, n), proteinPerPerson: per.map { Int($0.rounded()) },
                         cookDays: cookDays, uniqueDishes: uniq, hours: (Double(mins) / 6).rounded() / 10)
    }

    // MARK: цены

    static let countryIndex = ["de": 0, "ru": 1, "it": 2]

    var country: String {
        if let c = state.prefs.country, Planner.countryIndex[c] != nil { return c }
        return Loc.lang == .ru ? "ru" : "de"
    }
    var countryName: String { catalog.countries[country]?.name.current ?? "" }
    var currency: String { country == "ru" ? "₽" : "€" }

    func pricePerKg(_ k: String) -> Double {
        guard let p = catalog.prices[k], let i = Planner.countryIndex[country], i < p.count else { return 0 }
        return p[i]
    }

    func costPortion(_ r: Recipe) -> Double {
        if r.isTakeaway { return r.takeawayPrice.indices.contains(Planner.countryIndex[country]!) ? r.takeawayPrice[Planner.countryIndex[country]!] : 0 }
        return r.ingredients.reduce(0) { $0 + $1.g / 1000 * pricePerKg($1.k) }
    }

    func money(_ v: Double, approx: Bool = false) -> String {
        let s: String
        if country == "ru" {
            let r: Double = v >= 1000 ? (v / 50).rounded() * 50 : (v / 10).rounded() * 10
            s = Loc.nf(r) + " ₽"
        } else if v >= 20 || abs(v - v.rounded()) < 0.05 {
            s = Loc.nf(v) + " €"
        } else {
            s = String(format: "%.2f", (v * 10).rounded() / 10).replacingOccurrences(of: ".", with: Loc.lang.decimal) + " €"
        }
        return (approx ? "≈ " : "") + s
    }

    /// Стоимость недели; shopOnly — только то, что покупаем в магазине.
    func planCost(_ plan: Plan, shopOnly: Bool = false) -> Double {
        plan.batches.reduce(0) { a, b in
            guard let r = catalog[b.rid], !b.eat.isEmpty else { return a }
            if r.isTakeaway { return shopOnly ? a : a + costPortion(r) * Double(b.eat.count * peopleOf(b).count) }
            return a + costPortion(r) * servings(b, plan: plan)
        }
    }

    // MARK: покупки

    static let liquids: Set<String> = ["milk", "kefir", "cream", "coconutmilk", "soy", "oil"]

    /// Продукты на неделю по категориям; pantry — специи «проверь, есть ли дома».
    func shopping(_ plan: Plan) -> [(cat: String, items: [ShopItem])] {
        var q: [String: Double] = [:]
        var pantry: [String] = []
        for b in plan.batches {
            guard let r = catalog[b.rid], !r.isTakeaway, !b.eat.isEmpty else { continue }
            let sv = servings(b, plan: plan)
            for a in r.ingredients {
                if a.g > 0 { q[a.k, default: 0] += a.g * sv } else if !pantry.contains(a.k) { pantry.append(a.k) }
            }
        }
        var groups: [String: [ShopItem]] = [:]
        for (k, g) in q { groups[catalog.ingredients[k]?.cat ?? "pantry", default: []].append(ShopItem(key: k, grams: g)) }
        for k in pantry where q[k] == nil { groups["pantry", default: []].append(ShopItem(key: k, grams: 0)) }
        let loc = Loc.lang.locale
        var result: [(cat: String, items: [ShopItem])] = []
        for c in shopCategories {
            guard let list = groups[c] else { continue }
            let sorted = list.sorted { catalog.ingredientName($0.key).compare(catalog.ingredientName($1.key), locale: loc) == .orderedAscending }
            result.append((cat: c, items: sorted))
        }
        return result
    }

    /// «2 шт (240 г)», «350 г», «1,2 кг», «по вкусу».
    func quantity(_ k: String, _ g: Double) -> (main: String, extra: String?) {
        guard g > 0 else { return (t("по вкусу"), nil) }
        let liquid = Planner.liquids.contains(k)
        let unit = liquid ? "мл" : "г"
        let step: Double = g < 50 ? 5 : (g < 1000 ? 10 : 50)
        let w: Double = (g / step).rounded(.up) * step
        let ws = w >= 1000 ? Loc.dec(w / 1000) + " " + Loc.unit(liquid ? "л" : "кг") : "\(Int(w)) " + Loc.unit(unit)
        if let d = catalog.ingredients[k], d.unitG > 0, !d.unit.isEmpty {
            var n = g / d.unitG
            let whole: Bool = k == "egg" || d.unit == "банк." || (d.unit == "шт" && d.unitG <= 60)
            n = whole ? n.rounded(.up) : (n * 2).rounded(.up) / 2
            return ("\(Loc.dec(n)) \(Loc.unit(d.unit))", ws)
        }
        return (ws, nil)
    }

    func quantityText(_ k: String, _ g: Double) -> String {
        let q = quantity(k, g)
        return q.extra.map { "\(q.main) (\($0))" } ?? q.main
    }

    /// Вес готового: «350 г» / «1,2 кг».
    static func grams(_ g: Double) -> String {
        if g >= 1000 { return Loc.dec(g / 1000) + " " + Loc.unit("кг") }
        let r: Int = Int((g / 10).rounded() * 10)
        return "\(r) " + Loc.unit("г")
    }
}
