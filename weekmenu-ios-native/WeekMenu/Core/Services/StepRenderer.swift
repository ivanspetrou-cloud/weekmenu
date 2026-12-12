import Foundation

/// Шаги рецептов содержат метки приборов: {BAKE 200 25}, {BOIL 10}, {BLEND}…
/// Рендерер подставляет фразу под прибор, который есть на кухне (духовка ⇄ аэрогриль и т. д.).
enum StepRenderer {
    struct Tag {
        let op: String
        let args: [Int]
        let range: NSRange
    }

    /// Приборы, которыми можно выполнить операцию, — в порядке предпочтения.
    static let devices: [String: [String]] = [
        "BAKE": ["oven", "airfryer"], "AIR": ["airfryer", "oven"], "GRILL": ["grillpan", "airfryer", "stove", "oven"],
        "FRY": ["stove", "multicooker"], "BOIL": ["stove", "multicooker"], "STEW": ["stove", "multicooker", "oven"],
        "STEAM": ["steamer", "multicooker", "stove"], "BLEND": ["blender", "handblender"], "PUREE": ["handblender", "blender"],
        "TOAST": ["toaster", "airfryer", "stove", "oven"],
    ]

    private static let re = try! NSRegularExpression(pattern: "\\{([A-Z]+)([^}]*)\\}")

    static func tags(in text: String) -> [Tag] {
        let ns = text as NSString
        return re.matches(in: text, range: NSRange(location: 0, length: ns.length)).map { m in
            let op = ns.substring(with: m.range(at: 1))
            let args = ns.substring(with: m.range(at: 2)).split(separator: " ").compactMap { Int($0) }
            return Tag(op: op, args: args, range: m.range)
        }
    }

    static func device(for op: String, kitchen: [String: Bool]) -> String? {
        devices[op]?.first { kitchen[$0] ?? false }
    }

    struct Rendered {
        let text: String
        /// Пометки «вместо духовки», если прибор подменён.
        let substitutions: [String]
    }

    static func render(_ text: String, kitchen: [String: Bool]) -> Rendered {
        let ns = text as NSString
        var out = "", last = 0
        var chips: [String] = []
        for tag in tags(in: text) {
            out += ns.substring(with: NSRange(location: last, length: tag.range.location - last))
            guard let list = devices[tag.op] else { last = tag.range.location + tag.range.length; continue }
            let dev = device(for: tag.op, kitchen: kitchen) ?? list[0]
            if redundant(tag.op, dev, text) {
                let (cut, add) = attachCompact(out, compact(tag.op, tag.args))
                out = cut + add
                out += stopAfter(ns, tag.range, out)
                if dev != list[0], let d = Device.byId(list[0]) { chips.append(d.insteadOf) }
                last = tag.range.location + tag.range.length
                if doubleStop(ns, last, out) { last += 1 }
                continue
            }
            var phrase = self.phrase(tag.op, dev, tag.args)
            let before = ns.substring(to: tag.range.location).trimmingCharacters(in: .whitespaces)
            if before.isEmpty || ".!?".contains(before.last!) { phrase = phrase.prefix(1).uppercased() + phrase.dropFirst() }
            out += phrase
            out += stopAfter(ns, tag.range, out)
            if dev != list[0], let d = Device.byId(list[0]) { chips.append(d.insteadOf) }
            last = tag.range.location + tag.range.length
            if doubleStop(ns, last, out) { last += 1 }
        }
        out += ns.substring(from: last)
        out = out.trimmingCharacters(in: .whitespaces)
        if let l = out.last, !".!?…»)".contains(l) { out += "." }
        return Rendered(text: nb(out), substitutions: chips)
    }

    /// Корни глаголов: если шаг уже называет действие, фраза прибора его не повторяет.
    private static let actionRoots: [String: [String]] = [
        "FRY": ["обжар", "жар", "fry", "brown", "sear", "sauté", "saute", "brat", "röst"],
        "BOIL": ["вари", "отвар", "кипят", "boil", "simmer", "cook", "koch", "gar", "köchel"],
        "STEW": ["туши", "томи", "simmer", "braise", "stew", "schmor", "köchel", "dünst"],
        "BAKE": ["запек", "выпек", "bake", "roast", "back"],
        "AIR": ["аэрогрил", "запек", "air fr", "airfr", "heißluft", "bake", "back"],
        "STEAM": ["пару", "steam", "dampf", "dämpf"],
        "GRILL": ["гриль", "обжар", "grill"],
        "BLEND": ["измельч", "пюрир", "блендер", "blend", "purée", "puree", "pürier", "mix"],
        "PUREE": ["пюрир", "блендер", "измельч", "blend", "purée", "puree", "pürier", "mix"],
        "TOAST": ["подсуш", "тост", "toast", "röst"],
    ]

    /// Шаг уже говорит, что делать, и прибор основной — полная фраза была бы повтором.
    static func redundant(_ op: String, _ dev: String, _ text: String) -> Bool {
        guard devices[op]?.first == dev else { return false }
        let ns = text as NSString
        let plain = re.stringByReplacingMatches(in: text, range: NSRange(location: 0, length: ns.length), withTemplate: " ").lowercased()
        return (actionRoots[op] ?? []).contains { plain.contains($0) }
    }

    /// Короткая подпись вместо повтора: «5 мин», «190 °C, 35 мин»; nil — подпись не нужна.
    static func compact(_ op: String, _ a: [Int]) -> String? {
        let a0 = a.count > 0 ? a[0] : 0
        let a1 = a.count > 1 ? a[1] : 0
        let min = Loc.unit("мин")
        switch op {
        case "BAKE", "AIR": return a0 > 0 && a1 > 0 ? "\(a0)\u{00A0}°C, \(a1)\u{00A0}\(min)" : nil
        case "FRY", "BOIL", "STEW", "STEAM", "GRILL": return a0 > 0 ? "\(a0)\u{00A0}\(min)" : nil
        default: return nil
        }
    }

    /// Подпись присоединяется к предыдущей фразе: «Обжарь лук. {FRY 5}» → «Обжарь лук — 5 мин.»
    static func attachCompact(_ before: String, _ short: String?) -> (String, String) {
        var b = before
        while let l = b.last, l == " " { b.removeLast() }
        if b.hasSuffix(".") { b.removeLast() }
        return (b, short.map { " — \($0)" } ?? "")
    }

    /// Точка после метки, если за ней начинается новое предложение: «Обжарь лук. {FRY 5} Переложи…» → «… — 5 мин. Переложи…»
    static func stopAfter(_ text: NSString, _ tag: NSRange, _ shown: String) -> String {
        let before = text.substring(to: tag.location).trimmingCharacters(in: .whitespaces)
        if let l = before.last, !".!?".contains(l) { return "" }
        guard let end = shown.trimmingCharacters(in: .whitespaces).last, !".!?…".contains(end) else { return "" }
        let rest = text.substring(from: tag.location + tag.length)
        return rest.range(of: "^\\s+\\p{Lu}", options: .regularExpression) != nil ? "." : ""
    }

    /// «5 Min.» уже кончается точкой — вторую, из текста рецепта, не ставим.
    static func doubleStop(_ text: NSString, _ next: Int, _ shown: String) -> Bool {
        let rest = text.substring(from: next)
        return shown.hasSuffix(".") && rest.hasPrefix(".") && !rest.hasPrefix("..")
    }

    /// Как разогреть еду из контейнера тем, что есть.
    static func reheat(kitchen: [String: Bool]) -> String { nb(reheatRaw(kitchen)) }
    private static func reheatRaw(_ kitchen: [String: Bool]) -> String {
        if kitchen["microwave"] ?? false { return t("разогрей в микроволновке 2–3 минуты") }
        if kitchen["airfryer"] ?? false { return t("разогрей в аэрогриле при 160 °C 5–6 минут") }
        if kitchen["oven"] ?? false { return t("разогрей в духовке при 170 °C 10 минут под фольгой") }
        return t("разогрей на сковороде под крышкой с ложкой воды")
    }

    private static func r(_ v: Double) -> Int { Int(v.rounded()) }

    // swiftlint:disable cyclomatic_complexity function_body_length
    /// Фраза операции на текущем языке. Аргументы: температура и/или минуты.
    static func phrase(_ op: String, _ dev: String, _ a: [Int]) -> String {
        let a0 = a.count > 0 ? a[0] : 0, a1 = a.count > 1 ? a[1] : 0
        let L = Loc.lang
        switch (op, dev) {
        case ("BAKE", "oven"):
            return Loc.pick("запекай в духовке при \(a0) °C \(a1) мин", "bake in the oven at \(a0) °C for \(a1) min", "im Ofen bei \(a0) °C \(a1) Min. backen")
        case ("BAKE", _):
            let tt = a0 - 20, m = r(Double(a1) * 0.75)
            return Loc.pick("готовь в аэрогриле при \(tt) °C \(m) мин", "cook in the air fryer at \(tt) °C for \(m) min", "in der Heißluftfritteuse bei \(tt) °C \(m) Min. garen")
        case ("AIR", "airfryer"):
            return Loc.pick("готовь в аэрогриле при \(a0) °C \(a1) мин, на середине переверни", "cook in the air fryer at \(a0) °C for \(a1) min, turning halfway",
                            "in der Heißluftfritteuse bei \(a0) °C \(a1) Min. garen, nach der Hälfte wenden")
        case ("AIR", _):
            let tt = a0 + 20, m = r(Double(a1) * 1.4)
            return Loc.pick("запекай в духовке на решётке при \(tt) °C \(m) мин, на середине переверни", "bake on a rack in the oven at \(tt) °C for \(m) min, turning halfway",
                            "im Ofen auf dem Rost bei \(tt) °C \(m) Min. backen, nach der Hälfte wenden")
        case ("GRILL", "grillpan"):
            return Loc.pick("обжаривай на гриль-сковороде \(a0) мин, переворачивая", "cook on a grill pan for \(a0) min, turning", "in der Grillpfanne \(a0) Min. braten, dabei wenden")
        case ("GRILL", "airfryer"):
            return Loc.pick("готовь в аэрогриле при 200 °C \(a0 + 2) мин, на середине переверни", "cook in the air fryer at 200 °C for \(a0 + 2) min, turning halfway",
                            "in der Heißluftfritteuse bei 200 °C \(a0 + 2) Min. garen, nach der Hälfte wenden")
        case ("GRILL", "stove"):
            return Loc.pick("обжаривай на сковороде с каплей масла \(a0) мин, переворачивая", "fry in a pan with a drop of oil for \(a0) min, turning",
                            "in der Pfanne mit einem Tropfen Öl \(a0) Min. braten, dabei wenden")
        case ("GRILL", _):
            return Loc.pick("запекай в духовке в режиме гриля \(a0 + 5) мин, на середине переверни", "cook under the oven grill for \(a0 + 5) min, turning halfway",
                            "im Ofen mit Grillfunktion \(a0 + 5) Min. garen, nach der Hälfte wenden")
        case ("FRY", "stove"):
            return Loc.pick("готовь на сковороде на среднем огне \(a0) мин", "cook in a pan over medium heat for \(a0) min", "in der Pfanne bei mittlerer Hitze \(a0) Min. braten")
        case ("FRY", _):
            return Loc.pick("готовь в мультиварке в режиме «Жарка» \(a0 + 2) мин", "cook in the multicooker on “Fry” for \(a0 + 2) min", "im Multikocher im Modus „Braten“ \(a0 + 2) Min. garen")
        case ("BOIL", "stove"):
            return Loc.pick("вари на плите \(a0) мин", "boil on the stove for \(a0) min", "auf dem Herd \(a0) Min. kochen")
        case ("BOIL", _):
            return Loc.pick("вари в мультиварке в режиме «Варка» \(a0 + 5) мин", "cook in the multicooker on “Boil” for \(a0 + 5) min", "im Multikocher im Modus „Kochen“ \(a0 + 5) Min. garen")
        case ("STEW", "stove"):
            return Loc.pick("туши под крышкой на слабом огне \(a0) мин", "simmer covered over low heat for \(a0) min", "zugedeckt bei schwacher Hitze \(a0) Min. schmoren")
        case ("STEW", "multicooker"):
            return Loc.pick("туши в мультиварке в режиме «Тушение» \(a0 + 10) мин", "stew in the multicooker on “Stew” for \(a0 + 10) min", "im Multikocher im Modus „Schmoren“ \(a0 + 10) Min. garen")
        case ("STEW", _):
            return Loc.pick("томи в духовке под крышкой или фольгой при 180 °C \(a0 + 10) мин", "braise in the oven, covered with a lid or foil, at 180 °C for \(a0 + 10) min",
                            "im Ofen mit Deckel oder Folie bei 180 °C \(a0 + 10) Min. schmoren")
        case ("STEAM", "steamer"):
            return Loc.pick("готовь в пароварке \(a0) мин", "steam in the steamer for \(a0) min", "im Dampfgarer \(a0) Min. garen")
        case ("STEAM", "multicooker"):
            return Loc.pick("готовь в мультиварке в режиме «На пару» \(a0) мин", "cook in the multicooker on “Steam” for \(a0) min", "im Multikocher im Modus „Dampf“ \(a0) Min. garen")
        case ("STEAM", _):
            return Loc.pick("готовь на пару: дуршлаг над кипящей водой, под крышкой \(a0 + 2) мин", "steam in a colander over boiling water, covered, for \(a0 + 2) min",
                            "über Dampf garen: Sieb über kochendem Wasser, zugedeckt, \(a0 + 2) Min.")
        case ("BLEND", "blender"):
            return Loc.pick("измельчи в блендере до однородности", "blend until smooth", "im Mixer glatt pürieren")
        case ("BLEND", _):
            return Loc.pick("измельчи погружным блендером до однородности", "blend with a stick blender until smooth", "mit dem Stabmixer glatt pürieren")
        case ("PUREE", "handblender"):
            return Loc.pick("пюрируй погружным блендером прямо в кастрюле", "purée with a stick blender right in the pot", "mit dem Stabmixer direkt im Topf pürieren")
        case ("PUREE", _):
            return Loc.pick("перелей в блендер и пюрируй частями, заполняя чашу не больше чем наполовину", "pour into a blender and purée in batches, filling the jug no more than halfway",
                            "in den Mixer geben und portionsweise pürieren, den Behälter höchstens halb füllen")
        case ("TOAST", "toaster"):
            return Loc.pick("подсуши хлеб в тостере", "toast the bread in the toaster", "das Brot im Toaster rösten")
        case ("TOAST", "airfryer"):
            return Loc.pick("подсуши хлеб в аэрогриле при 190 °C 3–4 мин", "toast the bread in the air fryer at 190 °C for 3–4 min", "das Brot in der Heißluftfritteuse bei 190 °C 3–4 Min. rösten")
        case ("TOAST", "stove"):
            return Loc.pick("подсуши хлеб на сухой сковороде по 1–2 мин с каждой стороны", "toast the bread in a dry pan for 1–2 min per side", "das Brot in einer trockenen Pfanne 1–2 Min. pro Seite rösten")
        case ("TOAST", _):
            return Loc.pick("подсуши хлеб в духовке при 200 °C 5 мин", "toast the bread in the oven at 200 °C for 5 min", "das Brot im Ofen bei 200 °C 5 Min. rösten")
        default:
            _ = L
            return ""
        }
    }
}
