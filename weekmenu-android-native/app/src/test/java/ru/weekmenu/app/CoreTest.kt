package ru.weekmenu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import ru.weekmenu.app.core.AppState
import ru.weekmenu.app.core.Catalog
import ru.weekmenu.app.core.DetailRenderer
import ru.weekmenu.app.core.Lang
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.MenuGenerator
import ru.weekmenu.app.core.MenuVariant
import ru.weekmenu.app.core.Migration
import ru.weekmenu.app.core.Person
import ru.weekmenu.app.core.Planner
import ru.weekmenu.app.core.RecipeDetails
import ru.weekmenu.app.core.Slot
import ru.weekmenu.app.core.StepRenderer
import ru.weekmenu.app.core.json
import java.io.File

class CoreTest {
    companion object {
        private val assets = File("src/main/assets")
        private fun read(p: String) = File(assets, p).readText(Charsets.UTF_8)
        lateinit var catalog: Catalog

        @BeforeClass @JvmStatic fun setup() {
            Loc.initForTest(read("data/strings.json"), Lang.RU)
            RecipeDetails.init(::read)
            catalog = Catalog(::read)
        }

        /** Каталог на момент снимка веб-версии: только исходные 440 рецептов. */
        val catalogV1: Catalog by lazy {
            val ids = File("src/test/resources/catalog_v1_ids.txt").readLines().filter { it.isNotBlank() }.toSet()
            Catalog { p ->
                if (p != "data/recipes.json") read(p)
                else kotlinx.serialization.json.JsonArray(json.parseToJsonElement(read(p)).let { it as kotlinx.serialization.json.JsonArray }
                    .filter { (it as kotlinx.serialization.json.JsonObject)["id"].toString().trim('"') in ids }).toString()
            }
        }

        val webState: String get() = File("src/test/resources/web_state.json").readText(Charsets.UTF_8)
    }

    @Test fun catalogLoads() {
        assertTrue(catalog.all.count { !it.isTakeaway } >= 440)
        assertTrue(catalog.takeaways.isNotEmpty())
        assertEquals(catalog.all.count { !it.isTakeaway }, RecipeDetails.count)
    }

    /** Перенос из веб-версии: люди, оценки, план, покупки. */
    @Test fun migrationFromWeb() {
        val s = Migration.convert(webState)
        assertNotNull(s); s!!
        assertEquals("Аня", s.people[0].name)
        assertEquals(30, s.people[0].age)            // в вебе возраст хранился строкой
        assertEquals(170.0, s.people[0].height!!, 0.0)
        assertEquals(1, s.votes["p1"]!!["oat-berry"])
        assertEquals(-1, s.votes["p1"]!!["shakshuka"])
        assertEquals(22, s.plan!!.batches.size)
        assertEquals(listOf(ru.weekmenu.app.core.Eat(0, Slot.D), ru.weekmenu.app.core.Eat(1, Slot.L)), s.plan!!.batches[1].eat)
        assertEquals("кофе", s.extra[0].text)
        assertEquals(true, s.checked["x:abc"])
        assertEquals(ru.weekmenu.app.core.Step.APP, s.step)
        // сохраняется и читается обратно в нативном формате
        val again = json.decodeFromString<AppState>(json.encodeToString(AppState.serializer(), s))
        assertEquals(s, again)
    }

    /** Нативный генератор при тех же входных данных собирает то же меню, что и веб-версия. */
    @Test fun generatorMatchesWeb() {
        val s = Migration.convert(webState)!!.copy(votes = emptyMap())
        val web = s.plan!!
        // веб-версия не помнила прошлые недели — сравниваем без истории
        val plan = MenuGenerator.generate(Planner(catalogV1, s.copy(plan = null), pro = true), web.key, web.seed)
        assertEquals(web.batches.map { it.rid }, plan.batches.map { it.rid })
        assertEquals(web.days, plan.days)
    }

    /** Новое меню почти не повторяет обеды и ужины текущего и прошлых недель. */
    @Test fun nextWeekAvoidsRecent() {
        var st = AppState()
        val mains = mutableListOf<Set<String>>()
        for (w in 1..4) {
            val plan = MenuGenerator.generate(Planner(catalog, st, pro = true), "variety", w)
            mains += plan.batches.filter { it.slot == Slot.L || it.slot == Slot.D }.map { it.rid }.toSet()
            st = st.withPlan(plan)
        }
        assertEquals(3, st.recent.size)
        for (w in 1 until mains.size) assertTrue(mains[w].count { it in mains[w - 1] } <= 1)
    }

    /** Все варианты меню на двоих, с ограничениями, всеми стилями — без падений и с полной неделей. */
    @Test fun allVariantsBuild() {
        val people = listOf(
            Person("a", "Аня", "f", 30, 170.0, 65.0, goal = "loss", exclude = listOf("pork")),
            Person("b", "Боря", "m", 35, 182.0, 85.0, goal = "balance", exclude = listOf("fish", "seafood")),
        )
        for (style in listOf("daily", "leftovers", "prep")) for (lang in Lang.entries) {
            Loc.initForTest(read("data/strings.json"), lang)
            val st = AppState(people = people).let { it.copy(prefs = it.prefs.copy(style = style)) }
            val pl = Planner(catalog, st, pro = true)
            for (v in MenuVariant.all) {
                val plan = MenuGenerator.generate(pl, v.id, 3)
                for (d in 0 until 7) for (slot in Slot.entries) {
                    val ids = plan.ids(d, slot)
                    assertTrue("$style/${v.id}: день $d ${slot.code} пуст", ids.isNotEmpty())
                    // каждый человек ест хотя бы одно блюдо в приём
                    for (p in people) assertTrue(ids.any { p.id in plan.batches[it].who })
                }
                val pl2 = Planner(catalog, st.copy(plan = plan), pro = true)
                pl2.stats(plan); pl2.shopping(plan); pl2.planCost(plan)
                // ограничения соблюдены
                for (b in plan.batches) for (p in pl2.peopleOf(b)) assertTrue(pl2.okFor(catalog[b.rid]!!, p))
            }
        }
        Loc.initForTest(read("data/strings.json"), Lang.RU)
    }

    /** Все подробные рецепты на трёх языках рендерятся, доли считаются. */
    @Test fun detailsRender() {
        val kitchens = listOf(
            mapOf("stove" to true, "airfryer" to true),
            mapOf("stove" to true, "oven" to true, "multicooker" to true, "steamer" to true, "blender" to true, "handblender" to true, "grillpan" to true, "toaster" to true),
        )
        val st = AppState()
        val pl = Planner(catalog, st, pro = true)
        for (lang in Lang.entries) {
            Loc.initForTest(read("data/strings.json"), lang)
            for (r in catalog.all.filter { !it.isTakeaway }) {
                val d = RecipeDetails.detail(r.id)
                assertNotNull("${r.id}: нет подробного рецепта", d)
                for (k in kitchens) {
                    fun amount(key: String, frac: Double) = r.ingredients.firstOrNull { it.k == key }?.let { pl.quantity(key, it.g * 2 * frac).main } ?: "?"
                    for (s in d!!.steps) {
                        val out = DetailRenderer.render(s.t, k, 2.0, true, ::amount)
                        assertTrue("${r.id}/${lang.code}: метка не раскрылась: ${out.plain}", !out.plain.contains("{"))
                        if (lang != Lang.RU) assertTrue("${r.id}/${lang.code}: кириллица", !Regex("[А-Яа-яЁё]").containsMatchIn(out.plain))
                    }
                    r.steps.forEach { StepRenderer.render(it, k) }
                }
            }
        }
        Loc.initForTest(read("data/strings.json"), Lang.RU)
        // {Q ключ 1/2} — половина
        val half = DetailRenderer.render("{Q oil 1/2}", emptyMap(), 1.0, false) { _, f -> "x$f" }
        assertEquals("x0.5", half.plain)
    }

    /** Состояние с готовым меню сохраняется и читается обратно без потерь. */
    @Test fun stateWithPlanRoundTrips() {
        val people = listOf(
            Person("a", "Миша", "m", 22, 182.0, 80.5, goal = "balance"),
            Person("b", "Вика", "f", 22, 165.0, 55.0, goal = "loss"),
        )
        for (style in listOf("daily", "leftovers", "prep")) {
            var st = AppState(people = people).let { it.copy(prefs = it.prefs.copy(style = style)) }
            val plan = MenuGenerator.generate(Planner(catalog, st, pro = true), "fast", 7)
            st = st.copy(step = ru.weekmenu.app.core.Step.APP, plan = plan, votes = mapOf("a" to mapOf("oat-berry" to 1)), checked = mapOf("x:1" to true))
            val text = json.encodeToString(AppState.serializer(), st)
            val back = json.decodeFromString<AppState>(text)
            assertEquals(st, back)
        }
    }

    /** Число и единица не разрываются переносом строки. */
    @Test fun nonBreakingUnits() {
        val n = " "
        assertEquals("разогрей при${n}160${n}°C 5–6${n}минут", ru.weekmenu.app.core.nb("разогрей при 160 °C 5–6 минут"))
        assertEquals("Timer 15${n}Min.", ru.weekmenu.app.core.nb("Timer 15 Min."))
        assertEquals("2 гостя", ru.weekmenu.app.core.nb("2 гостя"))
    }

    /** Действие, уже названное в шаге, фраза прибора не повторяет. */
    @Test fun noRepeatedAction() {
        val k = mapOf("stove" to true, "oven" to true)
        val a = StepRenderer.render("Обжарь лук на масле. {FRY 5}", k).text
        assertEquals("Обжарь лук на масле — 5 мин.", a)
        val b = StepRenderer.render("Запекай под фольгой. {BAKE 190 35}", k).text
        assertEquals("Запекай под фольгой — 190 °C, 35 мин.", b)
        // нет плиты — полная фраза про мультиварку остаётся
        val c = StepRenderer.render("Обжарь лук на масле. {FRY 5}", mapOf("multicooker" to true)).text
        assertTrue(c, c.contains("мультиварк"))
        val d = DetailRenderer.render("Обжарь лук ({Q onion}). {FRY 5}", k, 2.0, true) { _, _ -> "40 г" }.plain
        assertEquals("Обжарь лук (40 г) — 5 мин.", d)
        // после времени идёт новое предложение — между ними точка, но не две
        assertEquals("Обжарь лук — 8\u00A0мин. Переложи в миску.", StepRenderer.render("Обжарь лук. {FRY 8} Переложи в миску.", k).text)
        assertEquals("Обжарь лук (40\u00A0г) — 4\u00A0мин. Добавь перец.", DetailRenderer.render("Обжарь лук ({Q onion}). {FRY 4} Добавь перец.", k, 2.0, true) { _, _ -> "40\u00A0г" }.plain)
        assertEquals("Вари рис — 5\u00A0мин и остуди.", StepRenderer.render("Вари рис {BOIL 5} и остуди.", k).text)
        Loc.initForTest(read("data/strings.json"), Lang.DE)
        assertEquals("Zwiebel braten — 8\u00A0Min. Auf einen Teller geben.", StepRenderer.render("Zwiebel braten. {FRY 8} Auf einen Teller geben.", k).text)
        Loc.initForTest(read("data/strings.json"), Lang.RU)
        // шаг из одной метки — полная фраза
        assertTrue(StepRenderer.render("{BAKE 190 35}", k).text.contains("духовк"))
    }

    /** После времени и перед новым предложением точка есть во всех шагах, и она одна. */
    @Test fun noLostStops() {
        val k = mapOf("stove" to true, "oven" to true, "airfryer" to true, "blender" to true, "toaster" to true, "steamer" to true)
        val lost = Regex("\\d\u00A0(мин|min) \\p{Lu}|[^.]\\.\\.(?!\\.)")
        val bad = mutableListOf<String>()
        for (lang in Lang.entries) {
            Loc.initForTest(read("data/strings.json"), lang)
            for (r in catalog.all) for (st in r.steps) {
                val x = StepRenderer.render(st, k).text
                if (lost.containsMatchIn(x)) bad += "${r.id} ${lang.code}: $x"
            }
            for (r in catalog.all) for (st in RecipeDetails.detail(r.id)?.steps.orEmpty()) {
                val x = DetailRenderer.render(st.t, k, 2.0, true) { _, _ -> "1" }.plain
                if (lost.containsMatchIn(x)) bad += "${r.id} ${lang.code} подробно: $x"
            }
        }
        Loc.initForTest(read("data/strings.json"), Lang.RU)
        assertTrue(bad.take(20).joinToString("\n"), bad.isEmpty())
    }
}
