package ru.weekmenu.app.core

import java.time.LocalDate
import kotlin.math.ceil

/** Строки с числами и именами на трёх языках. */
object Txt {
    fun kcal(n: Double) = "${Loc.nf(n)} " + Loc.pick("ккал", "kcal", "kcal")
    fun kcal(n: Int) = kcal(n.toDouble())
    fun minutes(n: Int) = "$n " + Loc.unit("мин")
    fun hoursMinutes(m: Int) = if (m >= 60) "${m / 60} ${Loc.unit("ч")} ${m % 60} ${Loc.unit("мин")}" else minutes(m)

    fun dishes(n: Int) = "$n " + Loc.plural(n, listOf("блюдо", "блюда", "блюд"), listOf("dish", "dishes"), listOf("Gericht", "Gerichte"))
    fun matches(n: Int) = "$n " + Loc.plural(n, listOf("совпадение", "совпадения", "совпадений"), listOf("match", "matches"), listOf("Treffer", "Treffer"))
    fun recipes(n: Int) = "$n " + Loc.plural(n, listOf("рецепт", "рецепта", "рецептов"), listOf("recipe", "recipes"), listOf("Rezept", "Rezepte"))
    fun meals(n: Int) = "$n " + Loc.plural(n, listOf("приём", "приёма", "приёмов"), listOf("meal", "meals"), listOf("Mahlzeit", "Mahlzeiten"))
    fun servingsWord(n: Int) = Loc.plural(n, listOf("порция", "порции", "порций"), listOf("serving", "servings"), listOf("Portion", "Portionen"))
    fun days(n: Int) = "$n " + Loc.plural(n, listOf("день", "дня", "дней"), listOf("day", "days"), listOf("Tag", "Tage"))
    fun fastFoodTimes(n: Int): String {
        if (n == 0) return t("без него")
        return Loc.pick("$n " + Loc.plural(n, listOf("раз", "раза", "раз"), listOf("", ""), listOf("", "")),
            if (n == 1) "once" else if (n == 2) "twice" else "$n times", "$n-mal")
    }

    fun matchCount(n: Int) = Loc.pick("Совпадений: $n", "Matches: $n", "Treffer: $n")
    fun recipesFit(n: Int, total: Int? = null): String {
        val base = t("Подходит рецептов:") + " $n"
        return if (total == null) base else base + " " + Loc.pick("из", "of", "von") + " $total"
    }
    fun allRated(name: String) = Loc.pick("$name, всё оценено", "$name, you’ve rated everything", "$name, alles bewertet")
    fun allRatedHint(passPhone: Boolean): String {
        val ru = if (passPhone) " или передай телефон" else ""; val en = if (passPhone) " or pass the phone on" else ""; val de = if (passPhone) " oder gib das Handy weiter" else ""
        return Loc.pick("В этом разделе не осталось блюд без оценки. Выбери другой фильтр$ru — или собирай меню.",
            "No unrated dishes left here. Choose another filter$en — or build the menu.",
            "Hier gibt es keine unbewerteten Gerichte mehr. Wähle einen anderen Filter$de — oder erstelle das Menü.")
    }
    fun wants(name: String, yes: Boolean) =
        if (yes) Loc.pick("$name хочет ♥", "$name wants ♥", "$name will ♥") else Loc.pick("$name не хочет", "$name doesn’t want it", "$name will nicht")
    fun doesntEat(names: List<String>): String {
        val s = names.joinToString(", ")
        return if (names.size > 1) Loc.pick("$s не едят", "$s don’t eat it", "$s essen das nicht") else Loc.pick("$s не ест", "$s doesn’t eat it", "$s isst das nicht")
    }
    fun variantName(v: String) = Loc.pick("Вариант «$v».", "Option “$v”.", "Variante „$v“.")
    fun proteinPerDay(parts: String) = Loc.pick("белок в день: ", "protein per day: ", "Eiweiß pro Tag: ") + parts
    fun perWeek(money: String) = money + " " + t("за неделю")
    fun hoursAtStove(h: Double) = "≈ ${Loc.dec(h)} ${Loc.unit("ч")} " + t("у плиты за неделю")

    fun of(total: Int) = Loc.pick("из ${Loc.nf(total)} ккал", "of ${Loc.nf(total)} kcal", "von ${Loc.nf(total)} kcal")
    fun ofWithProtein(total: Int, prot: Int) =
        Loc.pick("из ${Loc.nf(total)} ккал · белок $prot г", "of ${Loc.nf(total)} kcal · protein $prot g", "von ${Loc.nf(total)} kcal · Eiweiß $prot g")
    fun ofKcal(total: Int) = Loc.pick("из ${Loc.nf(total)} ккал", "of ${Loc.nf(total)} kcal", "von ${Loc.nf(total)} kcal")
    fun dayTitle(d: LocalDate) = "${Loc.weekdayLong(d)}, ${Loc.dayMonth(d)}"
    fun cookedOn(d: LocalDate) =
        Loc.pick("Приготовлено в ${Loc.weekdayShort(d).lowercase()}", "Cooked on ${Loc.weekdayShort(d)}", "Gekocht am ${Loc.weekdayShort(d)}")
    fun cookOnceFor(n: Int) = Loc.pick("Готовим сразу на ${meals(n)}", "Cook once for $n meals", "Einmal kochen für $n Mahlzeiten")
    fun takeaway(price: String) = Loc.pick("Из заведения · ", "Takeaway · ", "Zum Mitnehmen · ") + price
    fun perServing(price: String) = price + Loc.pick(" за порцию", " per serving", " pro Portion")
    fun keeps(n: Int) = if (n >= 7) t("хранится в морозилке") else Loc.pick("хранится ${days(n)}", "keeps ${days(n)}", "hält ${days(n)}")
    fun missing(devs: String) = Loc.pick("Для этого рецепта не хватает: ", "This recipe needs: ", "Für dieses Rezept fehlt: ") + devs + "."
    fun perBase(weight: String?, notFor: List<String>): String {
        var s = Loc.pick("На 1 базовую порцию", "Per 1 base serving", "Für 1 Grundportion")
        if (weight != null) s += Loc.pick(" — примерно $weight готового блюда", " — about $weight of the finished dish", " — etwa $weight fertiges Gericht")
        s += "."
        if (notFor.isNotEmpty()) s += Loc.pick(" Не подходит: ", " Not suitable for: ", " Nicht geeignet für: ") + notFor.joinToString(", ") + "."
        return s
    }
    fun totalWeight(w: String, meals: Int) = Loc.pick("всего ≈ $w", "total ≈ $w", "insgesamt ≈ $w") +
        (if (meals > 1) Loc.pick(" на ${meals(meals)}", " for ${meals(meals)}", " für ${meals(meals)}") else "")
    fun weighHint(parts: String) = Loc.pick(
        "Граммы готового блюда примерные. Точнее — взвесить всё готовое блюдо и разделить: $parts.",
        "Grams of the finished dish are approximate. For accuracy, weigh the whole dish and split it: $parts.",
        "Die Grammangaben sind ungefähr. Genauer: das ganze fertige Gericht wiegen und aufteilen: $parts.")
    fun servings(n: Double, asInPlan: Boolean) =
        servingsWord(ceil(n).toInt()) + (if (asInPlan) Loc.pick(", как в плане", ", as in the plan", ", wie im Plan") else "")
    fun storeFridge(n: Int, reheat: String) = Loc.pick(
        "Храни в контейнере в холодильнике до $n ${Loc.plural(n, listOf("дня", "дней", "дней"), listOf("", ""), listOf("", ""))}. Перед едой $reheat.",
        "Keep in a container in the fridge for up to $n days. Before eating, $reheat.",
        "Im Behälter im Kühlschrank bis zu $n Tage aufbewahren. Vor dem Essen $reheat.")
    fun prepAdvice(reheat: String) = Loc.pick(
        "Начни с самого долгого блюда, пока оно готовится — режь и вари остальное. Разложи по контейнерам сразу после остывания, храни до 3 дней. Перед едой $reheat.",
        "Start with the longest dish; while it cooks, chop and cook the rest. Pack into containers as soon as it cools and keep for up to 3 days. Before eating, $reheat.",
        "Beginne mit dem Gericht, das am längsten dauert; währenddessen das Übrige schneiden und kochen. Nach dem Abkühlen gleich in Boxen füllen und bis zu 3 Tage aufbewahren. Vor dem Essen $reheat.")
    fun sessionTitle(d: LocalDate, prep: Boolean) =
        "${Loc.weekdayShort(d)}, ${Loc.dayMonth(d)}" + (if (prep) Loc.pick(" · мил-преп", " · meal prep", " · Meal Prep") else "")
    fun cookLine(servings: Double, forWho: String?, time: Int, `when`: String): String {
        val sv = Loc.dec(servings)
        return Loc.pick("$sv порц.${forWho?.let { " для: $it" } ?: ""} · готовка $time мин · на $`when`",
            "$sv serv.${forWho?.let { " for: $it" } ?: ""} · cooking $time min · for $`when`",
            "$sv Port.${forWho?.let { " für: $it" } ?: ""} · Kochen $time Min. · für $`when`")
    }
    fun swapNow(meals: Int, forWho: String?): String {
        var s = Loc.pick("Сейчас", "Now", "Jetzt")
        if (meals > 1) s += Loc.pick(" · на ${meals(meals)}", " · for ${meals(meals)}", " · für ${meals(meals)}")
        if (forWho != null) s += Loc.pick(" · для: ", " · for: ", " · für: ") + forWho
        return s
    }
    fun shopTotal(money: String, country: String) = Loc.pick(
        "В магазине примерно $money — цены ориентировочные ($country).",
        "In the shop about $money — prices are approximate ($country).",
        "Im Laden etwa $money — Preise sind ungefähr ($country).")
    fun bought(n: Int, total: Int) = Loc.pick("Куплено $n из $total", "Bought $n of $total", "Gekauft $n von $total")
    fun proteinGoal(g: Int) = Loc.pick("Белок: около $g г в день.", "Protein: about $g g per day.", "Eiweiß: etwa $g g pro Tag.")
    fun pace(kg: Double) = Loc.pick("Ожидаемый темп: примерно −${Loc.dec(kg)} кг в неделю.", "Expected pace: about −${Loc.dec(kg)} kg per week.", "Erwartetes Tempo: etwa −${Loc.dec(kg)} kg pro Woche.")
    fun startOption(which: Int, d: LocalDate): String {
        val w = listOf(Loc.pick("С понедельника", "From Monday", "Ab Montag"), Loc.pick("С завтра", "From tomorrow", "Ab morgen"), Loc.pick("С сегодня", "From today", "Ab heute"))[which]
        return "$w, ${Loc.dayMonth(d)}"
    }
    fun portion(m: Double) = "×" + Loc.dec(m, 2)
}
