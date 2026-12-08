package ru.weekmenu.app

import org.junit.Test
import ru.weekmenu.app.core.AppState
import ru.weekmenu.app.core.Catalog
import ru.weekmenu.app.core.Lang
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.MenuGenerator
import ru.weekmenu.app.core.Person
import ru.weekmenu.app.core.Planner
import ru.weekmenu.app.core.Prefs
import ru.weekmenu.app.core.RecipeDetails
import ru.weekmenu.app.core.Slot
import java.io.File

/** Временная симуляция: как быстро меню начинает повторяться при разных настройках. */
class VarietySim {
    @Test fun simulate() {
        val assets = File("src/main/assets")
        fun read(p: String) = File(assets, p).readText(Charsets.UTF_8)
        Loc.initForTest(read("data/strings.json"), Lang.EN)
        RecipeDetails.init(::read)
        val cat = Catalog(::read)
        val out = StringBuilder()

        val kitchen = mapOf("stove" to true, "oven" to true, "airfryer" to false, "microwave" to true, "multicooker" to false,
            "steamer" to false, "blender" to true, "handblender" to false, "grillpan" to false, "toaster" to false)
        val veg = listOf("meat", "poultry", "beef", "pork", "fish", "seafood")
        fun ppl(ex: List<String>) = listOf(
            Person("p1", "A", "f", 32, 168.0, 62.0, exclude = ex),
            Person("p2", "B", "m", 35, 182.0, 80.0, exclude = ex))

        data class Sc(val name: String, val ex: List<String>, val time: Int, val style: String)
        val scs = listOf(
            Sc("обычный, до часа, ужин+обед", emptyList(), 60, "leftovers"),
            Sc("обычный, до 30 мин, каждый день", emptyList(), 30, "daily"),
            Sc("вегетарианец, до часа", veg, 60, "leftovers"),
            Sc("вегетарианец, до 30 мин, каждый день", veg, 30, "daily"),
            Sc("без глютена и молочного", listOf("gluten", "dairy"), 60, "leftovers"),
            Sc("без рыбы и морепродуктов, до 30 мин", listOf("fish", "seafood"), 30, "leftovers"),
        )
        for (sc in scs) for (pro in listOf(false, true)) {
            var st = AppState(people = ppl(sc.ex), kitchen = kitchen, prefs = Prefs(maxTime = sc.time, style = sc.style))
            val av = Planner(cat, st, pro).available()
            val pm = av.count { it.isMain }; val pb = av.count { it.isBreakfast }; val ps = av.count { it.isSnack }
            val seen = HashMap<Slot, HashSet<String>>()
            var prev = HashMap<Slot, Set<String>>()
            val overlaps = HashMap<Slot, MutableList<Int>>()
            var firstRepeat = -1
            var perWeekMain = 0
            for (w in 1..8) {
                val plan = MenuGenerator.generate(Planner(cat, st, pro), "variety", w)
                st = st.withPlan(plan)
                val by = plan.batches.groupBy({ if (it.slot == Slot.L || it.slot == Slot.D) Slot.D else it.slot }, { it.rid }).mapValues { it.value.toSet() }
                if (w == 1) perWeekMain = by[Slot.D]?.size ?: 0
                for ((s, ids) in by) {
                    val p = prev[s] ?: emptySet()
                    overlaps.getOrPut(s) { mutableListOf() } += ids.count { it in p } * 100 / maxOf(1, ids.size)
                    if (s == Slot.D && firstRepeat < 0 && ids.any { it in (seen[s] ?: emptySet<String>()) }) firstRepeat = w
                    seen.getOrPut(s) { HashSet() } += ids
                }
                prev = HashMap(by)
            }
            out.append("${sc.name} | ${if (pro) "Pro" else "free"}\n")
            out.append("  доступно: обед/ужин $pm, завтрак $pb, перекус $ps; блюд обеда/ужина в неделю $perWeekMain\n")
            out.append("  за 8 недель разных: обед/ужин ${seen[Slot.D]?.size}, завтрак ${seen[Slot.B]?.size}, перекус ${seen[Slot.S]?.size}\n")
            out.append("  первый повтор обеда/ужина на неделе ${if (firstRepeat < 0) "—" else firstRepeat}\n")
            out.append("  % повтора с прошлой неделей (нед.2–8): обед/ужин ${overlaps[Slot.D]?.drop(1)}, завтрак ${overlaps[Slot.B]?.drop(1)}\n")
        }
        File("build/variety.txt").writeText(out.toString(), Charsets.UTF_8)
    }
}
