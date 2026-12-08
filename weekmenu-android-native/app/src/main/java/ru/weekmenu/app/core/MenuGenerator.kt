package ru.weekmenu.app.core

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/** Детерминированный генератор случайных чисел (mulberry32, как в веб- и iOS-версии). */
class SeededRandom(seed: Int) {
    private var a: Int = seed
    fun next(): Double {
        a += 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
        return (t xor (t ushr 14)).toUInt().toDouble() / 4_294_967_296.0
    }
}

/** Собирает меню на неделю под выбранный акцент (protein, variety, fast, budget). */
class MenuGenerator private constructor(private val pl: Planner, private val key: String, private val seed: Int) {
    private val rnd = SeededRandom(seed * 7919 + key.length * 131)
    private val used = HashMap<String, Int>()
    private val cuisines = HashSet<String>()
    private var prevMain: Recipe? = null

    private val days: List<MutableMap<String, MutableList<Int>>> = List(7) { mutableMapOf() }
    private val batches = mutableListOf<Batch>()

    private val allIds = pl.people.map { it.id }
    private val n = max(1, pl.people.size).toDouble()
    private val gw = pl.people.sumOf { Goal.of(it.goal).weight } / n
    private val td = pl.people.sumOf { p -> Planner.calc(p)?.let { it.protein * 4.0 / it.kcal } ?: 0.25 } / n
    private val kAvg = pl.people.sumOf { (Planner.calc(it)?.kcal ?: 1800).toDouble() } / n
    private val sh = pl.shares()
    private val home = pl.state.home.toHashSet()
    /** Сколько недель назад блюдо было в меню: 1 — в текущем (его и заменяем). */
    private val ago: Map<String, Int> = HashMap<String, Int>().also { m ->
        // текущее меню — то, что сейчас заменяем, дальше — недели до него
        pl.state.plan?.batches?.forEach { m[it.rid] = 1 }
        pl.state.recent.forEachIndexed { i, ids -> ids.forEach { m.putIfAbsent(it, i + 2) } }
    }
    private val costRef: Double = pl.available().let { av -> av.sumOf { pl.costPortion(it) / max(60, it.kcal) } / max(1, av.size) }

    companion object {
        fun generate(planner: Planner, key: String, seed: Int): Plan = MenuGenerator(planner, key, seed).run()
    }

    private data class Ctx(val grp: List<String>? = null, val minKeeps: Int = 0, val avoid: List<String> = emptyList())

    private fun add(r: Recipe, slot: Slot, cookDay: Int, eat: List<Eat>, who: List<String>? = null) {
        val id = batches.size
        batches += Batch(id, r.id, slot, cookDay, eat, who ?: allIds)
        for (e in eat) days[e.d].getOrPut(e.s.code) { mutableListOf() } += id
    }

    private fun score(x: Recipe, slot: Slot, ctx: Ctx): Double {
        var s = rnd.next() * 1.6
        val n = (used[x.id] ?: 0).toDouble()
        val grp = ctx.grp ?: allIds
        val lk = grp.count { pl.vote(it, x.id) == 1 }
        if (lk > 0 && lk == grp.size) s += if (n > 0) 0.5 else 9.0      // нравится всем, для кого готовим: хотя бы раз в меню
        else if (lk > 0) s += if (n > 0) 0.0 else 2.5                     // нравится кому-то одному
        s -= n * (if (key == "variety") 7.0 else if (key == "fast") 2.5 else 4.5)
        val pr = x.p * 4.0 / max(1, x.kcal)
        val cap = td + (if (key == "protein") 0.04 else 0.015)
        s += min(pr, cap) * 4 * gw + min(x.veg, 350.0) / 100 * 0.35 * gw
        if (pr > cap) s -= (pr - cap) * (if (slot == Slot.B || slot == Slot.S) 12 else 30)
        if (gw >= 2 && x.satiety == Satiety.HEAVY) s -= 1.6
        if (key == "protein") s += min(pr, cap) * 16
        if (key == "variety") {
            if (x.cuisine !in cuisines) s += 2.5
            if (prevMain?.cuisine == x.cuisine) s -= 2
        }
        if (key == "fast") { s -= x.time / 12.0; if (x.keeps >= 3) s += 1 }
        if (key == "budget") {
            s -= pl.costPortion(x) / max(60, x.kcal) / max(1e-6, costRef) * 2.2
            if (x.id in homeFastFood) s -= 1.5
        }
        if (slot == Slot.B || slot == Slot.S) s -= x.time / (if (key == "fast") 8.0 else 18.0)
        val share = sh[slot] ?: 0.0
        if (share > 0) s -= abs(ln(kAvg * share / max(60, x.kcal))) * 3.5
        if (prevMain?.id == x.id) s -= 9
        // недавние недели: чем ближе, тем реже повторяем (любимое всеми всё равно пробьётся)
        ago[x.id]?.let { s -= when (it) { 1 -> 7.0; 2 -> 4.5; else -> 2.5 } }
        if (slot == Slot.L && x.isSoup) s += 0.8
        if (slot == Slot.D && x.isSoup) s -= 0.6
        if (ctx.minKeeps > 0 && x.keeps < ctx.minKeeps) s -= 60
        if (x.id in ctx.avoid) s -= 25
        if (ctx.grp != null && ctx.grp.all { pl.okId(x, it) }) s += 0.5
        // продукты, которые уже лежат дома, — в дело (за каждый до трёх)
        if (home.isNotEmpty()) s += min(3, x.ingredients.count { it.g > 0 && it.k in home }) * 1.4
        return s
    }

    private fun choose(list: List<Recipe>, slot: Slot, ctx: Ctx): Recipe? {
        var best: Recipe? = null; var bs = -1e9
        for (x in list) { val s = score(x, slot, ctx); if (s > bs) { bs = s; best = x } }
        best?.let { b ->
            used[b.id] = (used[b.id] ?: 0) + 1
            cuisines += b.cuisine
            if (slot == Slot.L || slot == Slot.D) prevMain = b
        }
        return best
    }

    /** Подбирает блюдо на приём; если оно подходит не всем, остальным — своё. */
    private fun pickSlot(list: List<Recipe>, slot: Slot, ctx: Ctx = Ctx()): List<Pair<Recipe, List<String>>> {
        var rest = allIds
        val out = mutableListOf<Pair<Recipe, List<String>>>()
        while (rest.isNotEmpty()) {
            val grp = rest
            var cand = list.filter { x -> grp.any { pl.okId(x, it) } }
            if (cand.isEmpty()) cand = list.filter { x -> grp.any { pl.okIdBase(x, it) } }   // всё «не нравится» — берём хоть что-то
            val rec = choose(cand, slot, ctx.copy(grp = grp)) ?: break
            var who = grp.filter { pl.okId(rec, it) }
            if (who.isEmpty()) who = grp.filter { pl.okIdBase(rec, it) }
            if (who.isEmpty()) break
            out += rec to who
            rest = rest.filter { it !in who }
        }
        return out
    }

    private fun addSlot(list: List<Recipe>, slot: Slot, cookDay: Int, eat: List<Eat>, ctx: Ctx = Ctx()) {
        for ((r, who) in pickSlot(list, slot, ctx)) add(r, slot, cookDay, eat, who)
    }

    private fun run(): Plan {
        val av = pl.available()
        val prefs = pl.state.prefs
        val mains = av.filter { it.isMain }; val bf = av.filter { it.isBreakfast }; val sn = av.filter { it.isSnack }
        val style = prefs.style
        val hasL = prefs.has(Slot.L); val hasD = prefs.has(Slot.D)
        val single: Slot? = if (hasL) Slot.L else if (hasD) Slot.D else null

        // обеды и ужины
        when (style) {
            "daily" -> for (d in 0 until 7) for (s in listOf(Slot.L, Slot.D)) if (prefs.has(s)) addSlot(mains, s, d, listOf(Eat(d, s)))
            "leftovers" -> if (hasL && hasD) {
                addSlot(mains, Slot.L, 0, listOf(Eat(0, Slot.L)))
                for (d in 0 until 7) {
                    addSlot(mains, Slot.D, d, if (d < 6) listOf(Eat(d, Slot.D), Eat(d + 1, Slot.L)) else listOf(Eat(d, Slot.D)), Ctx(minKeeps = if (d < 6) 1 else 0))
                }
            } else if (single != null) {
                for (d in 0 until 7 step 2) {
                    addSlot(mains, single, d, if (d < 6) listOf(Eat(d, single), Eat(d + 1, single)) else listOf(Eat(d, single)), Ctx(minKeeps = 1))
                }
            }
            else -> for (bl in listOf(listOf(0, 1, 2), listOf(3, 4), listOf(5, 6))) for (s in listOf(Slot.L, Slot.D)) if (prefs.has(s)) {
                addSlot(mains, s, bl[0], bl.map { Eat(it, s) }, Ctx(minKeeps = bl.size))
            }
        }

        // завтраки и перекусы
        if (prefs.has(Slot.B)) rotate(bf, Slot.B, if (style == "daily") 4 else 3, style)
        if (prefs.has(Slot.S)) rotate(sn, Slot.S, 3, style)

        // «Экономно»: пара приёмов — фастфуд (из заведения и домашний), остальные порции компенсируют калории
        if (key == "budget") addFastFood(av)
        return Plan(key, seed, prefs.start, days.map { m -> m.mapValues { it.value.toList() } }, batches.toList())
    }

    private fun rotate(list: List<Recipe>, slot: Slot, k: Int, style: String) {
        if (list.isEmpty()) return
        if (style == "prep") {
            for (bl in listOf(listOf(0, 1, 2), listOf(3, 4), listOf(5, 6))) {
                val a = pickSlot(list, slot)
                if (a.isNotEmpty() && a.all { it.first.keeps >= bl.size && it.first.time > 5 }) {
                    for ((r, w) in a) add(r, slot, bl[0], bl.map { Eat(it, slot) }, w)
                } else {
                    val b = pickSlot(list, slot, Ctx(avoid = a.map { it.first.id }))
                    bl.forEachIndexed { i, d -> for ((r, w) in (if (i % 2 == 1 && b.isNotEmpty()) b else a)) add(r, slot, d, listOf(Eat(d, slot)), w) }
                }
            }
            return
        }
        val picks = mutableListOf<List<Pair<Recipe, List<String>>>>()
        repeat(k) {
            val x = pickSlot(list, slot, Ctx(avoid = picks.flatMap { p -> p.map { it.first.id } }))
            if (x.isNotEmpty()) picks += x
        }
        if (picks.isEmpty()) return
        for (d in 0 until 7) for ((r, w) in picks[d % picks.size]) add(r, slot, d, listOf(Eat(d, slot)), w)
    }

    private fun addFastFood(av: List<Recipe>) {
        val prefs = pl.state.prefs
        val n = max(0, min(3, prefs.fastFood))
        val main: Slot? = if (prefs.has(Slot.D)) Slot.D else if (prefs.has(Slot.L)) Slot.L else null
        val lunchOrMain: Slot? = if (prefs.has(Slot.L)) Slot.L else main
        val spots = listOf(Triple(4, main, "out"), Triple(1, main, "home"), Triple(6, lunchOrMain, "out")).take(n)
        val outs = pl.catalog.takeaways.sortedByDescending { pl.likers(it).size }
        var oi = (rnd.next() * 2).toInt()
        for ((d, slotOpt, kind) in spots) {
            val s = slotOpt ?: continue
            val rec: Recipe = if (kind == "out") {
                val ok = outs.filter { x -> allIds.all { pl.okId(x, it) } }
                if (ok.isEmpty()) continue
                ok[oi % ok.size].also { oi++ }
            } else {
                val cand = av.filter { x -> x.id in homeFastFood && allIds.all { pl.okId(x, it) } }
                if (cand.isEmpty()) continue
                choose(cand, s, Ctx(grp = allIds)) ?: continue
            }
            for (id in days[d][s.code] ?: emptyList<Int>()) {
                batches[id] = batches[id].copy(eat = batches[id].eat.filterNot { it.d == d && it.s == s })
            }
            days[d][s.code] = mutableListOf()
            add(rec, s, d, listOf(Eat(d, s)))
        }
    }
}
