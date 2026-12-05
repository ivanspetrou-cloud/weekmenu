package ru.weekmenu.app.core

import java.text.Collator
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Округление «половина — от нуля», как .rounded() в Swift и Math.round в JS для положительных. */
fun Double.rnd(): Double = if (this >= 0) floor(this + 0.5) else -floor(-this + 0.5)
fun Double.rndInt(): Int = rnd().toInt()

/** Расчёт калорий человека. */
data class Calories(val bmr: Int, val tdee: Int, val kcal: Int, val protein: Int, val bmi: Double, val perWeek: Double, val minor: Boolean)

/** Строка списка покупок. */
data class ShopItem(val key: String, val grams: Double)

/** Итог дня для одного человека. */
data class DayTotal(val person: Person, val kcal: Int, val protein: Int, val target: Int, val fat: Int = 0, val carbs: Int = 0)

data class PlanStats(val kcal: Int, val protein: Int, val proteinPerPerson: List<Int>, val cookDays: Int, val uniqueDishes: Int, val hours: Double)

data class Qty(val main: String, val extra: String?)

/**
 * Предметная логика поверх снимка состояния: кто что ест, порции, калории, цены, покупки.
 * Лёгкий объект — создаётся заново на каждый расчёт.
 */
class Planner(val catalog: Catalog, val state: AppState, /** Pro открыт: доступны все рецепты. */ val pro: Boolean = Pro.active) {
    val people get() = state.people
    val kitchen get() = state.kitchen

    // ── приборы и доступность ──

    fun missingDevices(r: Recipe) = r.ops.filter { StepRenderer.device(it, kitchen) == null }

    fun okFor(r: Recipe, p: Person) = r.tags.none { it in p.exclude }
    fun vote(pid: String, rid: String) = state.vote(pid, rid)
    fun okEat(r: Recipe, p: Person) = okFor(r, p) && vote(p.id, r.id) != -1
    fun likers(r: Recipe) = people.filter { vote(it.id, r.id) == 1 }
    fun person(id: String) = people.firstOrNull { it.id == id }
    fun okId(r: Recipe, id: String) = person(id)?.let { okEat(r, it) } ?: true
    fun okIdBase(r: Recipe, id: String) = person(id)?.let { okFor(r, it) } ?: true
    fun whoCant(r: Recipe) = people.filter { !okFor(r, it) }
    fun peopleOf(b: Batch) = people.filter { it.id in b.who }

    /** Совпадение — блюдо нравится всем, кто его ест, и таких хотя бы двое. */
    fun isMatch(r: Recipe): Boolean {
        val e = people.filter { okFor(r, it) }
        return e.size >= min(2, people.size) && e.all { vote(it.id, r.id) == 1 }
    }

    /** Рецепты, которые можно приготовить на этой кухне за отведённое время и которые кто-то ест. */
    fun available(ignoreVotes: Boolean = false) = catalog.all.filter { r ->
        !r.isTakeaway && (pro || catalog.isFree(r)) && missingDevices(r).isEmpty() && r.time <= state.prefs.maxTime &&
            people.any { if (ignoreVotes) okFor(r, it) else okEat(r, it) }
    }

    // ── калории ──

    companion object {
        fun ageIssue(a: Int?): String? = if (a == null || a in 10..100) null else Loc.pick("Возраст — от 10 до 100 лет", "Age must be 10–100", "Alter: 10 bis 100 Jahre")
        fun heightIssue(h: Double?): String? = if (h == null || h in 120.0..230.0) null else Loc.pick("Рост — от 120 до 230 см", "Height must be 120–230 cm", "Größe: 120 bis 230 cm")
        fun weightIssue(w: Double?): String? = if (w == null || w in 30.0..300.0) null else Loc.pick("Вес — от 30 до 300 кг", "Weight must be 30–300 kg", "Gewicht: 30 bis 300 kg")
        /** Что не так с введёнными числами (пустые поля не считаются ошибкой). */
        fun rangeIssue(p: Person): String? = ageIssue(p.age) ?: heightIssue(p.height) ?: weightIssue(p.weight)

        fun isComplete(p: Person): Boolean {
            if (p.sex != "m" && p.sex != "f") return false
            val a = p.age ?: return false; val h = p.height ?: return false; val w = p.weight ?: return false
            return a in 10..100 && h in 120.0..230.0 && w in 30.0..300.0
        }

        fun calc(p: Person, goal: String? = null): Calories? {
            if (!isComplete(p)) return null
            val age = p.age!!; val h = p.height!!; val w = p.weight!!
            val bmr = 10 * w + 6.25 * h - 5 * age + (if (p.sex == "m") 5 else -161)
            val tdee = bmr * p.activity
            val g = Goal.of(goal ?: p.goal)
            val minor = age < 18
            val factor = if (minor) 1.0 else g.factor
            val floorK = if (p.sex == "m") 1500.0 else 1200.0
            var kcal = max(tdee * factor, if (factor < 1) max(floorK, tdee - 1000) else 0.0)
            kcal = (kcal / 10).rnd() * 10
            val m = h / 100
            val bmi = w / (m * m)
            val refW = min(w, 27 * m * m)
            val prot = (refW * g.proteinPerKg).rndInt()
            return Calories(bmr.rndInt(), tdee.rndInt(), kcal.toInt(), prot, bmi, (tdee - kcal) * 7 / 7700, minor)
        }

        fun round05(v: Double) = (v * 20).rnd() / 20
        fun clamp(v: Double, a: Double, b: Double) = max(a, min(b, v))

        val countryIndex = mapOf("de" to 0, "ru" to 1, "it" to 2)
        val liquids = setOf("milk", "kefir", "cream", "coconutmilk", "soy", "oil")

        /** Вес готового: «350 г» / «1,2 кг». */
        fun grams(g: Double) = if (g >= 1000) Loc.dec(g / 1000) + " " + Loc.unit("кг") else "${((g / 10).rnd() * 10).toInt()} " + Loc.unit("г")
    }

    /** Доля дневных калорий на каждый включённый приём. */
    fun shares(): Map<Slot, Double> {
        val sum = Slot.entries.filter { state.prefs.has(it) }.sumOf { it.baseShare }
        return Slot.entries.associateWith { if (state.prefs.has(it) && sum > 0) it.baseShare / sum else 0.0 }
    }

    fun multBase(p: Person, r: Recipe, slot: Slot): Double {
        val c = calc(p) ?: return 1.0
        if (r.isTakeaway) return 1.0
        return clamp(round05(c.kcal * (shares()[slot] ?: 0.0) / max(60, r.kcal)), 0.5, 2.5)
    }

    /** Еда из заведения — фиксированная порция; чтобы неделя осталась в норме, остальные порции человека чуть меняются. */
    fun weekFactor(p: Person, plan: Plan?): Double {
        if (plan == null || plan.batches.none { catalog[it.rid]?.isTakeaway == true && it.eat.isNotEmpty() }) return 1.0
        val c = calc(p) ?: return 1.0
        var out = 0.0; var rest = 0.0
        for (b in plan.batches) {
            val r = catalog[b.rid] ?: continue
            if (p.id !in b.who) continue
            for (e in b.eat) if (r.isTakeaway) out += r.kcal else rest += r.kcal * multBase(p, r, e.s)
        }
        return if (rest > 0) clamp((c.kcal * 7.0 - out) / rest, 0.75, 1.1) else 1.0
    }

    /** Порция человека: множитель к базовой порции. */
    fun mult(p: Person, r: Recipe, slot: Slot, plan: Plan? = null): Double {
        val b = multBase(p, r, slot)
        if (r.isTakeaway) return b
        val f = weekFactor(p, plan ?: state.plan)
        return if (f == 1.0) b else clamp(round05(b * f), 0.5, 2.5)
    }

    fun servings(b: Batch, plan: Plan? = null): Double {
        val r = catalog[b.rid] ?: return 0.0
        val ppl = peopleOf(b)
        return b.eat.sumOf { e -> ppl.sumOf { mult(it, r, e.s, plan) } }
    }

    fun dayTotals(plan: Plan, d: Int): List<DayTotal> = people.map { p ->
        var k = 0.0; var pr = 0.0; var fa = 0.0; var ca = 0.0
        for (s in Slot.entries) {
            val b = plan.ids(d, s).map { plan.batches[it] }.firstOrNull { p.id in it.who } ?: continue
            val r = catalog[b.rid] ?: continue
            val m = mult(p, r, s, plan)
            k += r.kcal * m; pr += r.p * m; fa += r.f * m; ca += r.c * m
        }
        DayTotal(p, k.rndInt(), pr.rndInt(), calc(p)?.kcal ?: 0, fa.rndInt(), ca.rndInt())
    }

    fun stats(plan: Plan): PlanStats {
        var kc = 0; var pr = 0; var n = 0
        val per = DoubleArray(people.size)
        for (d in 0 until 7) dayTotals(plan, d).forEachIndexed { i, tot ->
            kc += tot.kcal; pr += tot.protein; n++
            per[i] += tot.protein / 7.0
        }
        val cookDays = plan.batches.filter { (catalog[it.rid]?.time ?: 0) > 6 }.map { it.cookDay }.toSet().size
        val uniq = plan.batches.map { it.rid }.toSet().size
        val mins = plan.batches.sumOf { catalog[it.rid]?.time ?: 0 }
        return PlanStats(kc / max(1, n), pr / max(1, n), per.map { it.rndInt() }, cookDays, uniq, (mins / 6.0).rnd() / 10)
    }

    // ── цены ──

    val country: String
        get() {
            val c = state.prefs.country
            if (c != null && countryIndex.containsKey(c)) return c
            return if (Loc.lang == Lang.RU) "ru" else "de"
        }
    val countryName get() = catalog.countries[country]?.name?.current ?: ""
    val currency get() = if (country == "ru") "₽" else "€"

    fun pricePerKg(k: String): Double {
        val p = catalog.prices[k] ?: return 0.0
        val i = countryIndex[country] ?: return 0.0
        return p.getOrElse(i) { 0.0 }
    }

    fun costPortion(r: Recipe): Double {
        if (r.isTakeaway) return r.takeawayPrice.getOrElse(countryIndex.getValue(country)) { 0.0 }
        return r.ingredients.sumOf { it.g / 1000 * pricePerKg(it.k) }
    }

    fun money(v: Double, approx: Boolean = false): String {
        val s = when {
            country == "ru" -> Loc.nf(if (v >= 1000) (v / 50).rnd() * 50 else (v / 10).rnd() * 10) + " ₽"
            v >= 20 || abs(v - v.rnd()) < 0.05 -> Loc.nf(v) + " €"
            else -> String.format(java.util.Locale.US, "%.2f", (v * 10).rnd() / 10).replace(".", Loc.lang.decimal) + " €"
        }
        return (if (approx) "≈ " else "") + s
    }

    /** Стоимость недели; shopOnly — только то, что покупаем в магазине. */
    fun planCost(plan: Plan, shopOnly: Boolean = false): Double = plan.batches.fold(0.0) { a, b ->
        val r = catalog[b.rid]
        if (r == null || b.eat.isEmpty()) a
        else if (r.isTakeaway) (if (shopOnly) a else a + costPortion(r) * b.eat.size * peopleOf(b).size)
        else a + costPortion(r) * servings(b, plan)
    }

    // ── покупки ──

    /** Продукты на неделю по категориям; pantry — специи «проверь, есть ли дома». */
    fun shopping(plan: Plan): List<Pair<String, List<ShopItem>>> {
        val q = LinkedHashMap<String, Double>()
        val pantry = mutableListOf<String>()
        for (b in plan.batches) {
            val r = catalog[b.rid] ?: continue
            if (r.isTakeaway || b.eat.isEmpty()) continue
            val sv = servings(b, plan)
            for (a in r.ingredients) {
                if (a.g > 0) q[a.k] = (q[a.k] ?: 0.0) + a.g * sv else if (a.k !in pantry) pantry += a.k
            }
        }
        val groups = HashMap<String, MutableList<ShopItem>>()
        for ((k, g) in q) groups.getOrPut(catalog.ingredients[k]?.cat ?: "pantry") { mutableListOf() } += ShopItem(k, g)
        for (k in pantry) if (!q.containsKey(k)) groups.getOrPut("pantry") { mutableListOf() } += ShopItem(k, 0.0)
        val coll = Collator.getInstance(Loc.lang.locale)
        return shopCategories.mapNotNull { c ->
            groups[c]?.let { list -> c to list.sortedWith { a, b -> coll.compare(catalog.ingredientName(a.key), catalog.ingredientName(b.key)) } }
        }
    }

    /** «2 шт (240 г)», «350 г», «1,2 кг», «по вкусу». */
    fun quantity(k: String, g: Double): Qty {
        if (g <= 0) return Qty(t("по вкусу"), null)
        val liquid = k in liquids
        val unit = if (liquid) "мл" else "г"
        val w = if (g < 50) ceil(g / 5) * 5 else if (g < 1000) ceil(g / 10) * 10 else ceil(g / 50) * 50
        val ws = if (w >= 1000) Loc.dec(w / 1000) + " " + Loc.unit(if (liquid) "л" else "кг") else "${w.toInt()} " + Loc.unit(unit)
        val d = catalog.ingredients[k]
        if (d != null && d.unitG > 0 && d.unit.isNotEmpty()) {
            var n = g / d.unitG
            n = if (k == "egg" || d.unit == "банк." || (d.unit == "шт" && d.unitG <= 60)) ceil(n) else ceil(n * 2) / 2
            return Qty("${Loc.dec(n)} ${Loc.unit(d.unit)}", ws)
        }
        return Qty(ws, null)
    }

    fun quantityText(k: String, g: Double): String {
        val q = quantity(k, g)
        return q.extra?.let { "${q.main} ($it)" } ?: q.main
    }
}
