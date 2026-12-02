import Foundation

/// Строки с числами и именами на трёх языках (в веб-версии это были правила перевода по шаблонам).
enum Txt {
    static func kcal(_ n: Double) -> String { "\(Loc.nf(n))\u{00A0}" + Loc.pick("ккал", "kcal", "kcal") }
    static func kcal(_ n: Int) -> String { kcal(Double(n)) }
    static func minutes(_ n: Int) -> String { "\(n)\u{00A0}" + Loc.unit("мин") }
    static func hoursMinutes(_ m: Int) -> String {
        m >= 60 ? "\(m / 60) \(Loc.unit("ч")) \(m % 60) \(Loc.unit("мин"))" : minutes(m)
    }

    static func dishes(_ n: Int) -> String { "\(n) " + Loc.plural(n, ru: ["блюдо", "блюда", "блюд"], en: ["dish", "dishes"], de: ["Gericht", "Gerichte"]) }
    static func matches(_ n: Int) -> String { "\(n) " + Loc.plural(n, ru: ["совпадение", "совпадения", "совпадений"], en: ["match", "matches"], de: ["Treffer", "Treffer"]) }
    static func recipes(_ n: Int) -> String { "\(n) " + Loc.plural(n, ru: ["рецепт", "рецепта", "рецептов"], en: ["recipe", "recipes"], de: ["Rezept", "Rezepte"]) }
    static func meals(_ n: Int) -> String { "\(n) " + Loc.plural(n, ru: ["приём", "приёма", "приёмов"], en: ["meal", "meals"], de: ["Mahlzeit", "Mahlzeiten"]) }
    static func servingsWord(_ n: Int) -> String { Loc.plural(n, ru: ["порция", "порции", "порций"], en: ["serving", "servings"], de: ["Portion", "Portionen"]) }
    static func days(_ n: Int) -> String { "\(n) " + Loc.plural(n, ru: ["день", "дня", "дней"], en: ["day", "days"], de: ["Tag", "Tage"]) }
    static func fastFoodTimes(_ n: Int) -> String {
        if n == 0 { return t("без него") }
        return Loc.pick("\(n) " + Loc.plural(n, ru: ["раз", "раза", "раз"], en: ["", ""], de: ["", ""]),
                        n == 1 ? "once" : n == 2 ? "twice" : "\(n) times", "\(n)-mal")
    }

    static func matchToast(_ name: String) -> String {
        Loc.pick("Совпадение! «\(name)» нравится всем", "It’s a match! Everyone likes “\(name)”", "Treffer! Allen gefällt „\(name)“")
    }
    static func matchCount(_ n: Int) -> String { Loc.pick("Совпадений: \(n)", "Matches: \(n)", "Treffer: \(n)") }
    static func recipesFit(_ n: Int, of total: Int? = nil) -> String {
        let base = t("Подходит рецептов:") + " \(n)"
        guard let total else { return base }
        return base + " " + Loc.pick("из", "of", "von") + " \(total)"
    }
    static func allRated(_ name: String) -> String { Loc.pick("\(name), всё оценено", "\(name), you’ve rated everything", "\(name), alles bewertet") }
    static func allRatedHint(passPhone: Bool) -> String {
        Loc.pick("В этом разделе не осталось блюд без оценки. Выбери другой фильтр\(passPhone ? " или передай телефон" : "") — или собирай меню.",
                 "No unrated dishes left here. Choose another filter\(passPhone ? " or pass the phone on" : "") — or build the menu.",
                 "Hier gibt es keine unbewerteten Gerichte mehr. Wähle einen anderen Filter\(passPhone ? " oder gib das Handy weiter" : "") — oder erstelle das Menü.")
    }
    static func wants(_ name: String, _ yes: Bool) -> String {
        yes ? Loc.pick("\(name) хочет ♥", "\(name) wants ♥", "\(name) will ♥") : Loc.pick("\(name) не хочет", "\(name) doesn’t want it", "\(name) will nicht")
    }
    static func doesntEat(_ names: [String]) -> String {
        let s = names.joined(separator: ", ")
        return names.count > 1 ? Loc.pick("\(s) не едят", "\(s) don’t eat it", "\(s) essen das nicht") : Loc.pick("\(s) не ест", "\(s) doesn’t eat it", "\(s) isst das nicht")
    }
    static func variantName(_ v: String) -> String { Loc.pick("Вариант «\(v)».", "Option “\(v)”.", "Variante „\(v)“.") }
    static func proteinPerDay(_ parts: String) -> String { Loc.pick("белок в день: ", "protein per day: ", "Eiweiß pro Tag: ") + parts }
    static func perWeek(_ money: String) -> String { money + " " + t("за неделю") }
    static func hoursAtStove(_ h: Double) -> String { "≈ \(Loc.dec(h)) \(Loc.unit("ч")) " + t("у плиты за неделю") }

    static func of(_ total: Int) -> String { Loc.pick("из \(Loc.nf(total)) ккал", "of \(Loc.nf(total)) kcal", "von \(Loc.nf(total)) kcal") }
    static func ofWithProtein(_ total: Int, _ prot: Int) -> String {
        Loc.pick("из \(Loc.nf(total)) ккал · белок \(prot) г", "of \(Loc.nf(total)) kcal · protein \(prot) g", "von \(Loc.nf(total)) kcal · Eiweiß \(prot) g")
    }
    static func dayTitle(_ d: Date) -> String { "\(Loc.weekdayLong(d)), \(Loc.dayMonth(d))" }
    static func cookedOn(_ d: Date) -> String {
        Loc.pick("Приготовлено в \(Loc.weekdayShort(d).lowercased())", "Cooked on \(Loc.weekdayShort(d))", "Gekocht am \(Loc.weekdayShort(d))")
    }
    static func cookOnceFor(_ n: Int) -> String { Loc.pick("Готовим сразу на \(Txt.meals(n))", "Cook once for \(n) meals", "Einmal kochen für \(n) Mahlzeiten") }
    static func takeaway(_ price: String) -> String { Loc.pick("Из заведения · ", "Takeaway · ", "Zum Mitnehmen · ") + price }
    static func perServing(_ price: String) -> String { price + Loc.pick(" за порцию", " per serving", " pro Portion") }
    static func keeps(_ n: Int) -> String {
        n >= 7 ? t("хранится в морозилке") : Loc.pick("хранится \(Txt.days(n))", "keeps \(Txt.days(n))", "hält \(Txt.days(n))")
    }
    static func missing(_ devs: String) -> String {
        Loc.pick("Для этого рецепта не хватает: ", "This recipe needs: ", "Für dieses Rezept fehlt: ") + devs + "."
    }
    static func perBase(weight: String?, notFor: [String]) -> String {
        var s = Loc.pick("На 1 базовую порцию", "Per 1 base serving", "Für 1 Grundportion")
        if let weight { s += Loc.pick(" — примерно \(weight) готового блюда", " — about \(weight) of the finished dish", " — etwa \(weight) fertiges Gericht") }
        s += "."
        if !notFor.isEmpty { s += Loc.pick(" Не подходит: ", " Not suitable for: ", " Nicht geeignet für: ") + notFor.joined(separator: ", ") + "." }
        return s
    }
    static func totalWeight(_ w: String, meals: Int) -> String {
        Loc.pick("всего ≈ \(w)", "total ≈ \(w)", "insgesamt ≈ \(w)")
            + (meals > 1 ? Loc.pick(" на \(Txt.meals(meals))", " for \(Txt.meals(meals))", " für \(Txt.meals(meals))") : "")
    }
    static func weighHint(_ parts: String) -> String {
        Loc.pick("Граммы готового блюда примерные. Точнее — взвесить всё готовое блюдо и разделить: \(parts).",
                 "Grams of the finished dish are approximate. For accuracy, weigh the whole dish and split it: \(parts).",
                 "Die Grammangaben sind ungefähr. Genauer: das ganze fertige Gericht wiegen und aufteilen: \(parts).")
    }
    static func servings(_ n: Double, asInPlan: Bool) -> String {
        let w = servingsWord(Int(n.rounded(.up)))
        return w + (asInPlan ? Loc.pick(", как в плане", ", as in the plan", ", wie im Plan") : "")
    }
    static func storeFridge(_ n: Int, reheat: String) -> String {
        Loc.pick("Храни в контейнере в холодильнике до \(n) \(Loc.plural(n, ru: ["дня", "дней", "дней"], en: ["", ""], de: ["", ""])). Перед едой \(reheat).",
                 "Keep in a container in the fridge for up to \(n) days. Before eating, \(reheat).",
                 "Im Behälter im Kühlschrank bis zu \(n) Tage aufbewahren. Vor dem Essen \(reheat).")
    }
    static func prepAdvice(reheat: String) -> String {
        Loc.pick("Начни с самого долгого блюда, пока оно готовится — режь и вари остальное. Разложи по контейнерам сразу после остывания, храни до 3 дней. Перед едой \(reheat).",
                 "Start with the longest dish; while it cooks, chop and cook the rest. Pack into containers as soon as it cools and keep for up to 3 days. Before eating, \(reheat).",
                 "Beginne mit dem Gericht, das am längsten dauert; währenddessen das Übrige schneiden und kochen. Nach dem Abkühlen gleich in Boxen füllen und bis zu 3 Tage aufbewahren. Vor dem Essen \(reheat).")
    }
    static func sessionTitle(_ d: Date, prep: Bool) -> String {
        "\(Loc.weekdayShort(d)), \(Loc.dayMonth(d))" + (prep ? Loc.pick(" · мил-преп", " · meal prep", " · Meal Prep") : "")
    }
    static func cookLine(servings: Double, forWho: String?, time: Int, when: String) -> String {
        let sv = Loc.dec(servings)
        return Loc.pick("\(sv) порц.\(forWho.map { " для: \($0)" } ?? "") · готовка \(time) мин · на \(when)",
                        "\(sv) serv.\(forWho.map { " for: \($0)" } ?? "") · cooking \(time) min · for \(when)",
                        "\(sv) Port.\(forWho.map { " für: \($0)" } ?? "") · Kochen \(time) Min. · für \(when)")
    }
    static func swapNow(meals: Int, forWho: String?) -> String {
        var s = Loc.pick("Сейчас", "Now", "Jetzt")
        if meals > 1 { s += Loc.pick(" · на \(Txt.meals(meals))", " · for \(Txt.meals(meals))", " · für \(Txt.meals(meals))") }
        if let forWho { s += Loc.pick(" · для: ", " · for: ", " · für: ") + forWho }
        return s
    }
    static func shopTotal(_ money: String, country: String) -> String {
        Loc.pick("В магазине примерно \(money) — цены ориентировочные (\(country)).",
                 "In the shop about \(money) — prices are approximate (\(country)).",
                 "Im Laden etwa \(money) — Preise sind ungefähr (\(country)).")
    }
    static func bought(_ n: Int, of total: Int) -> String { Loc.pick("Куплено \(n) из \(total)", "Bought \(n) of \(total)", "Gekauft \(n) von \(total)") }
    static func proteinGoal(_ g: Int) -> String { Loc.pick("Белок: около \(g) г в день.", "Protein: about \(g) g per day.", "Eiweiß: etwa \(g) g pro Tag.") }
    static func pace(_ kg: Double) -> String {
        Loc.pick("Ожидаемый темп: примерно −\(Loc.dec(kg)) кг в неделю.", "Expected pace: about −\(Loc.dec(kg)) kg per week.", "Erwartetes Tempo: etwa −\(Loc.dec(kg)) kg pro Woche.")
    }
    static func startOption(_ which: Int, _ d: Date) -> String {
        let w = [Loc.pick("С понедельника", "From Monday", "Ab Montag"), Loc.pick("С завтра", "From tomorrow", "Ab morgen"), Loc.pick("С сегодня", "From today", "Ab heute")][which]
        return "\(w), \(Loc.dayMonth(d))"
    }
    static func portion(_ m: Double) -> String { "×" + Loc.dec(m, digits: 2) }
}
