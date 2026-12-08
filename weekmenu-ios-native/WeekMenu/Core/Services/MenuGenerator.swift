import Foundation

/// Детерминированный генератор случайных чисел (mulberry32, как в веб-версии).
struct SeededRandom {
    private var a: UInt32
    init(seed: UInt32) { a = seed }
    mutating func next() -> Double {
        a = a &+ 0x6D2B79F5
        var t = (a ^ (a >> 15)) &* (1 | a)
        t = (t &+ ((t ^ (t >> 7)) &* (61 | t))) ^ t
        return Double(t ^ (t >> 14)) / 4_294_967_296
    }
}

/// Собирает меню на неделю под выбранный акцент (protein, variety, fast, budget).
final class MenuGenerator {
    private let pl: Planner
    private let key: String
    private var rnd: SeededRandom
    private var used: [String: Int] = [:]
    private var cuisines: Set<String> = []
    private var prevMain: Recipe?
    private var plan: Plan

    private let allIds: [String]
    private let td: Double
    private let gw: Double
    private let kAvg: Double
    private let sh: [Slot: Double]
    private let costRef: Double
    /// Продукты, которые уже лежат дома.
    private let home: Set<String>
    /// Сколько недель назад блюдо было в меню: 1 — в текущем (его и заменяем).
    private let ago: [String: Int]

    init(planner: Planner, key: String, seed: Int) {
        pl = planner
        self.key = key
        rnd = SeededRandom(seed: UInt32(truncatingIfNeeded: seed * 7919 + key.count * 131))
        let people = planner.people
        allIds = people.map(\.id)
        let n = Double(max(1, people.count))
        gw = people.reduce(0) { $0 + Goal.of($1.goal).weight } / n
        td = people.reduce(0) { acc, p in
            if let c = Planner.calc(p) { return acc + Double(c.protein) * 4 / Double(c.kcal) }
            return acc + 0.25
        } / n
        kAvg = people.reduce(0) { $0 + Double(Planner.calc($1)?.kcal ?? 1800) } / n
        sh = planner.shares()
        home = Set(planner.state.home)
        // текущее меню — то, что сейчас заменяем, дальше — недели до него
        var ago: [String: Int] = [:]
        for b in planner.state.plan?.batches ?? [] { ago[b.rid] = 1 }
        for (i, ids) in planner.state.recent.enumerated() { for id in ids where ago[id] == nil { ago[id] = i + 2 } }
        self.ago = ago
        let av = planner.available()
        costRef = av.reduce(0) { $0 + planner.costPortion($1) / Double(max(60, $1.kcal)) } / Double(max(1, av.count))
        plan = Plan(key: key, seed: seed, start: planner.state.prefs.start, days: Array(repeating: [:], count: 7), batches: [])
    }

    static func generate(planner: Planner, key: String, seed: Int) -> Plan {
        MenuGenerator(planner: planner, key: key, seed: seed).run()
    }

    // MARK: подбор

    private struct Ctx {
        var grp: [String]?
        var minKeeps = 0
        var avoid: [String] = []
    }

    private func add(_ r: Recipe, _ slot: Slot, _ cookDay: Int, _ eat: [Eat], _ who: [String]? = nil) {
        let id = plan.batches.count
        plan.batches.append(Batch(id: id, rid: r.id, slot: slot, cookDay: cookDay, eat: eat, who: who ?? allIds))
        for e in eat { plan.days[e.d][e.s.rawValue, default: []].append(id) }
    }

    private func score(_ x: Recipe, _ slot: Slot, _ ctx: Ctx) -> Double {
        var s = rnd.next() * 1.6
        let n = Double(used[x.id] ?? 0)
        let grp = ctx.grp ?? allIds
        let lk = grp.filter { pl.vote($0, x.id) == 1 }.count
        if lk > 0 && lk == grp.count { s += n > 0 ? 0.5 : 9 }      // нравится всем, для кого готовим: хотя бы раз в меню
        else if lk > 0 { s += n > 0 ? 0 : 2.5 }                     // нравится кому-то одному
        s -= n * (key == "variety" ? 7 : key == "fast" ? 2.5 : 4.5)
        let pr = Double(x.p) * 4 / Double(max(1, x.kcal)), cap = td + (key == "protein" ? 0.04 : 0.015)
        let protPart: Double = min(pr, cap) * 4.0 * gw
        let vegPart: Double = min(x.veg, 350.0) / 100.0 * 0.35 * gw
        s += protPart + vegPart
        if pr > cap { s -= (pr - cap) * (slot == .b || slot == .s ? 12 : 30) }
        if gw >= 2 && x.satiety == .heavy { s -= 1.6 }
        if key == "protein" { s += min(pr, cap) * 16 }
        if key == "variety" {
            if !cuisines.contains(x.cuisine) { s += 2.5 }
            if let pm = prevMain, pm.cuisine == x.cuisine { s -= 2 }
        }
        if key == "fast" { s -= Double(x.time) / 12; if x.keeps >= 3 { s += 1 } }
        if key == "budget" {
            s -= pl.costPortion(x) / Double(max(60, x.kcal)) / max(1e-6, costRef) * 2.2
            if homeFastFood.contains(x.id) { s -= 1.5 }
        }
        if slot == .b || slot == .s { s -= Double(x.time) / (key == "fast" ? 8 : 18) }
        if let share = sh[slot], share > 0 { s -= abs(log(kAvg * share / Double(max(60, x.kcal)))) * 3.5 }
        if let pm = prevMain, pm.id == x.id { s -= 9 }
        // недавние недели: чем ближе, тем реже повторяем (любимое всеми всё равно пробьётся)
        if let a = ago[x.id] { s -= a == 1 ? 7 : a == 2 ? 4.5 : 2.5 }
        if slot == .l && x.isSoup { s += 0.8 }
        if slot == .d && x.isSoup { s -= 0.6 }
        if ctx.minKeeps > 0 && x.keeps < ctx.minKeeps { s -= 60 }
        if ctx.avoid.contains(x.id) { s -= 25 }
        if let g = ctx.grp, g.allSatisfy({ pl.okId(x, $0) }) { s += 0.5 }
        // продукты, которые уже лежат дома, — в дело (за каждый до трёх)
        if !home.isEmpty {
            let atHome = x.ingredients.filter { $0.g > 0 && home.contains($0.k) }.count
            s += Double(min(3, atHome)) * 1.4
        }
        return s
    }

    private func choose(_ list: [Recipe], _ slot: Slot, _ ctx: Ctx) -> Recipe? {
        var best: Recipe?, bs = -1e9
        for x in list {
            let s = score(x, slot, ctx)
            if s > bs { bs = s; best = x }
        }
        if let b = best {
            used[b.id, default: 0] += 1
            cuisines.insert(b.cuisine)
            if slot == .l || slot == .d { prevMain = b }
        }
        return best
    }

    /// Подбирает блюдо на приём; если оно подходит не всем, остальным — своё.
    private func pickSlot(_ list: [Recipe], _ slot: Slot, _ ctx: Ctx = Ctx()) -> [(Recipe, [String])] {
        var rest = allIds
        var out: [(Recipe, [String])] = []
        while !rest.isEmpty {
            let grp = rest
            var cand = list.filter { x in grp.contains { pl.okId(x, $0) } }
            if cand.isEmpty { cand = list.filter { x in grp.contains { pl.okIdBase(x, $0) } } }   // всё «не нравится» — берём хоть что-то
            var c = ctx
            c.grp = grp
            guard let rec = choose(cand, slot, c) else { break }
            var who = grp.filter { pl.okId(rec, $0) }
            if who.isEmpty { who = grp.filter { pl.okIdBase(rec, $0) } }
            if who.isEmpty { break }
            out.append((rec, who))
            rest = rest.filter { !who.contains($0) }
        }
        return out
    }

    private func addSlot(_ list: [Recipe], _ slot: Slot, _ cookDay: Int, _ eat: [Eat], _ ctx: Ctx = Ctx()) {
        for (r, who) in pickSlot(list, slot, ctx) { add(r, slot, cookDay, eat, who) }
    }

    // MARK: неделя

    private func run() -> Plan {
        let av = pl.available()
        let prefs = pl.state.prefs
        let mains = av.filter(\.isMain), bf = av.filter(\.isBreakfast), sn = av.filter(\.isSnack)
        let style = prefs.style
        let hasL = prefs.has(.l), hasD = prefs.has(.d)
        let single: Slot? = hasL ? Slot.l : (hasD ? Slot.d : nil)

        // обеды и ужины
        if style == "daily" {
            for d in 0..<7 { for s in [Slot.l, .d] where prefs.has(s) { addSlot(mains, s, d, [Eat(d: d, s: s)]) } }
        } else if style == "leftovers" {
            if hasL && hasD {
                addSlot(mains, .l, 0, [Eat(d: 0, s: .l)])
                for d in 0..<7 {
                    addSlot(mains, .d, d, d < 6 ? [Eat(d: d, s: .d), Eat(d: d + 1, s: .l)] : [Eat(d: d, s: .d)], Ctx(minKeeps: d < 6 ? 1 : 0))
                }
            } else if let one = single {
                for d in stride(from: 0, to: 7, by: 2) {
                    addSlot(mains, one, d, d < 6 ? [Eat(d: d, s: one), Eat(d: d + 1, s: one)] : [Eat(d: d, s: one)], Ctx(minKeeps: 1))
                }
            }
        } else {
            for bl in [[0, 1, 2], [3, 4], [5, 6]] {
                for s in [Slot.l, .d] where prefs.has(s) {
                    addSlot(mains, s, bl[0], bl.map { Eat(d: $0, s: s) }, Ctx(minKeeps: bl.count))
                }
            }
        }

        // завтраки и перекусы
        if prefs.has(.b) { rotate(bf, .b, style == "daily" ? 4 : 3, style: style) }
        if prefs.has(.s) { rotate(sn, .s, 3, style: style) }

        // «Экономно»: пара приёмов — фастфуд (из заведения и домашний), остальные порции компенсируют калории
        if key == "budget" { addFastFood(av) }
        return plan
    }

    private func rotate(_ list: [Recipe], _ slot: Slot, _ k: Int, style: String) {
        guard !list.isEmpty else { return }
        if style == "prep" {
            for bl in [[0, 1, 2], [3, 4], [5, 6]] {
                let A = pickSlot(list, slot)
                if !A.isEmpty && A.allSatisfy({ $0.0.keeps >= bl.count && $0.0.time > 5 }) {
                    for (r, w) in A { add(r, slot, bl[0], bl.map { Eat(d: $0, s: slot) }, w) }
                } else {
                    let B = pickSlot(list, slot, Ctx(avoid: A.map { $0.0.id }))
                    for (i, d) in bl.enumerated() {
                        for (r, w) in (i % 2 == 1 && !B.isEmpty ? B : A) { add(r, slot, d, [Eat(d: d, s: slot)], w) }
                    }
                }
            }
            return
        }
        var picks: [[(Recipe, [String])]] = []
        for _ in 0..<k {
            let x = pickSlot(list, slot, Ctx(avoid: picks.flatMap { $0.map { $0.0.id } }))
            if !x.isEmpty { picks.append(x) }
        }
        guard !picks.isEmpty else { return }
        for d in 0..<7 { for (r, w) in picks[d % picks.count] { add(r, slot, d, [Eat(d: d, s: slot)], w) } }
    }

    private func addFastFood(_ av: [Recipe]) {
        let prefs = pl.state.prefs
        let n = max(0, min(3, prefs.fastFood))
        let main: Slot? = prefs.has(.d) ? .d : prefs.has(.l) ? .l : nil
        let lunchOrMain: Slot? = prefs.has(.l) ? Slot.l : main
        let allSpots: [(Int, Slot?, String)] = [(4, main, "out"), (1, main, "home"), (6, lunchOrMain, "out")]
        let spots = Array(allSpots.prefix(n))
        let outs = pl.catalog.takeaways.sorted { pl.likers($0).count > pl.likers($1).count }
        var oi = Int(rnd.next() * 2)
        for (d, slotOpt, kind) in spots {
            guard let s = slotOpt else { continue }
            var rec: Recipe?
            if kind == "out" {
                let ok = outs.filter { x in allIds.allSatisfy { pl.okId(x, $0) } }
                if ok.isEmpty { continue }
                rec = ok[oi % ok.count]
                oi += 1
            } else {
                let cand = av.filter { x in homeFastFood.contains(x.id) && allIds.allSatisfy { pl.okId(x, $0) } }
                if cand.isEmpty { continue }
                rec = choose(cand, s, Ctx(grp: allIds))
            }
            guard let r = rec else { continue }
            for id in plan.days[d][s.rawValue] ?? [] {
                plan.batches[id].eat.removeAll { $0.d == d && $0.s == s }
            }
            plan.days[d][s.rawValue] = []
            add(r, s, d, [Eat(d: d, s: s)])
        }
    }
}
