import Foundation

/// Превращает текст подробного шага в кусочки для отображения: обычный текст и выделенные количества,
/// подставляет фразы приборов и считает минуты для таймера.
enum DetailRenderer {
    struct Segment: Hashable {
        let text: String
        /// Количество продукта — выделяется.
        let amount: Bool
    }
    struct Rendered {
        let segments: [Segment]
        /// Минуты по меткам приборов (с поправкой на подменённый прибор).
        let minutes: Int
        let substitutions: [String]
        var plain: String { segments.map(\.text).joined() }
    }

    private static let re = try! NSRegularExpression(pattern: "\\{([A-Z]+)([^}]*)\\}")

    /// - amount: количество продукта по ключу на выбранные порции (доля — для «половину лука»).
    static func render(_ text: String, kitchen: [String: Bool], servings: Double, sentence: Bool = true,
                       amount: (String, Double) -> String) -> Rendered {
        let ns = text as NSString
        var segs: [Segment] = []
        var minutes = 0
        var subs: [String] = []
        var last = 0
        func plain(_ s: String) { if !s.isEmpty { segs.append(Segment(text: nb(s), amount: false)) } }
        for m in re.matches(in: text, range: NSRange(location: 0, length: ns.length)) {
            plain(ns.substring(with: NSRange(location: last, length: m.range.location - last)))
            let op = ns.substring(with: m.range(at: 1))
            let args = ns.substring(with: m.range(at: 2)).split(separator: " ").map(String.init)
            switch op {
            case "Q":
                let frac = args.count > 1 ? fraction(args[1]) : 1
                segs.append(Segment(text: nb(amount(args.first ?? "", frac)), amount: true))
            case "ML", "G":
                let base = (Double(args.first ?? "") ?? 0) * servings
                let step: Double = base < 50 ? 5 : 10
                let v: Double = (base / step).rounded() * step
                let unit = op == "ML" ? (v >= 1000 ? "л" : "мл") : (v >= 1000 ? "кг" : "г")
                let shown = v >= 1000 ? Loc.dec(v / 1000) : String(Int(max(5, v)))
                segs.append(Segment(text: "\(shown)\u{00A0}\(Loc.unit(unit))", amount: true))
            default:
                guard let list = StepRenderer.devices[op] else { break }
                let ints = args.compactMap { Int($0) }
                let dev = StepRenderer.device(for: op, kitchen: kitchen) ?? list[0]
                minutes += effectiveMinutes(op, dev, ints)
                if StepRenderer.redundant(op, dev, text) {
                    // убираем точку в конце предыдущего куска и добавляем короткую подпись
                    if let lastSeg = segs.last, !lastSeg.amount {
                        let (cut, add) = StepRenderer.attachCompact(lastSeg.text, StepRenderer.compact(op, ints))
                        segs[segs.count - 1] = Segment(text: cut, amount: false)
                        plain(add)
                    } else if let c = StepRenderer.compact(op, ints) {
                        plain(" — " + c)
                    }
                    plain(StepRenderer.stopAfter(ns, m.range, segs.map(\.text).joined()))
                    break
                }
                var phrase = StepRenderer.phrase(op, dev, ints)
                let before = segs.map(\.text).joined().trimmingCharacters(in: .whitespaces)
                if before.isEmpty || ".!?".contains(before.last!) { phrase = phrase.prefix(1).uppercased() + phrase.dropFirst() }
                plain(phrase)
                plain(StepRenderer.stopAfter(ns, m.range, segs.map(\.text).joined()))
                if dev != list[0], let d = Device.byId(list[0]) { subs.append(d.insteadOf) }
            }
            last = m.range.location + m.range.length
            if StepRenderer.devices[op] != nil, StepRenderer.doubleStop(ns, last, segs.last?.text ?? "") { last += 1 }
        }
        plain(ns.substring(from: last))
        if sentence, let l = segs.last?.text.trimmingCharacters(in: .whitespaces).last, !".!?…»):;,".contains(l) {
            segs.append(Segment(text: ".", amount: false))
        }
        return Rendered(segments: segs, minutes: minutes, substitutions: subs)
    }

    /// «1/2», «0.5» → доля; непонятное — 1.
    static func fraction(_ s: String) -> Double {
        let p = s.split(separator: "/")
        let v: Double? = p.count == 2 ? (Double(p[0]).flatMap { a in Double(p[1]).map { a / $0 } }) : Double(s)
        guard let v, v > 0, v.isFinite else { return 1 }
        return v
    }

    /// Те же поправки времени, что во фразах приборов.
    static func effectiveMinutes(_ op: String, _ dev: String, _ a: [Int]) -> Int {
        let t = a.count > 1 ? a[1] : 0, m = a.first ?? 0
        switch (op, dev) {
        case ("BAKE", "oven"): return t
        case ("BAKE", _): return Int((Double(t) * 0.75).rounded())
        case ("AIR", "airfryer"): return t
        case ("AIR", _): return Int((Double(t) * 1.4).rounded())
        case ("GRILL", "airfryer"): return m + 2
        case ("GRILL", "oven"): return m + 5
        case ("GRILL", _): return m
        case ("FRY", "stove"): return m
        case ("FRY", _): return m + 2
        case ("BOIL", "stove"): return m
        case ("BOIL", _): return m + 5
        case ("STEW", "stove"): return m
        case ("STEW", _): return m + 10
        case ("STEAM", "stove"): return m + 2
        case ("STEAM", _): return m
        default: return 0
        }
    }

    /// «на сильном огне» — для подстановки во фразу сковороды вместо «на среднем огне».
    static func fireInPhrase(_ f: String) -> String {
        switch f {
        case "min": return Loc.pick("на минимальном огне", "over the lowest heat", "bei kleinster Hitze")
        case "low": return Loc.pick("на слабом огне", "over low heat", "bei schwacher Hitze")
        case "mid": return Loc.pick("на среднем огне", "over medium heat", "bei mittlerer Hitze")
        case "midhigh": return Loc.pick("на огне выше среднего", "over medium-high heat", "bei mittlerer bis starker Hitze")
        default: return Loc.pick("на сильном огне", "over high heat", "bei starker Hitze")
        }
    }

    /// Фраза прибора говорит «на среднем огне», а у шага свой огонь — берём огонь шага, чтобы не было противоречия.
    static func withFire(_ r: Rendered, _ fire: String?) -> Rendered {
        guard let fire else { return r }
        let mid = fireInPhrase("mid"), want = fireInPhrase(fire)
        if mid == want { return r }
        let segs = r.segments.map { $0.amount ? $0 : Segment(text: $0.text.replacingOccurrences(of: mid, with: want), amount: false) }
        return Rendered(segments: segs, minutes: r.minutes, substitutions: r.substitutions)
    }
}

