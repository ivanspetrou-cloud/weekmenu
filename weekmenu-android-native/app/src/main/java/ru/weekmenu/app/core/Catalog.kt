package ru.weekmenu.app.core

import android.content.Context
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

// ── Сырые данные из JSON ──

@Serializable
data class Ingredient(
    val key: String, val name: Tri, val kcal: Double, val p: Double, val f: Double, val c: Double,
    /** Категория для списка покупок: veg, fruit, meat, fish, dairy, grain, legume, sauce, pantry. */
    val cat: String,
    /** Вес одной штуки в граммах (0 — считаем только граммами). */
    val unitG: Double = 0.0,
    /** Как считать штуки: «шт», «зубч.», «банк.»… */
    val unit: String = "",
    val tags: List<String> = emptyList(),
)

@Serializable data class IngredientAmount(val k: String, val g: Double)
@Serializable data class RecipeSource(val title: String? = null, val url: String? = null, val license: String? = null)

@Serializable
private data class RawRecipe(
    val id: String, val meal: String, val cuisine: String, val time: Int, val keeps: Int, val art: String = "",
    val ingr: List<IngredientAmount>, val name: Tri, val desc: Tri, val steps: Steps, val src: RecipeSource? = null,
) {
    @Serializable data class Steps(val ru: List<String> = emptyList(), val en: List<String> = emptyList(), val de: List<String> = emptyList())
}

@Serializable
private data class RawTakeaway(
    val id: String, val meal: String, val cuisine: String, val name: Tri, val desc: Tri,
    val kcal: Int, val p: Int, val f: Int, val c: Int, val tags: List<String> = emptyList(),
    /** Цена порции: [de, ru, it]. */
    val price: List<Double> = emptyList(),
)

@Serializable data class Country(val cur: String, val name: Tri)
@Serializable private data class PriceTable(val countries: Map<String, Country>, val prices: Map<String, List<Double>>)

// ── Подготовленный рецепт ──

enum class Satiety(val code: String) {
    LIGHT("light"), MID("mid"), HEAVY("heavy");
    val title: String get() = t(mapOf("light" to "Лёгкое", "mid" to "Умеренное", "heavy" to "Сытное").getValue(code))
}

class Recipe(
    val id: String,
    /** Приёмы: b — завтрак, l — обед, d — ужин, s — перекус (строка вида "ld"). */
    val meal: String,
    val cuisine: String,
    val time: Int,
    val keeps: Int,
    val art: String,
    val ingredients: List<IngredientAmount>,
    val names: Tri,
    val descs: Tri,
    val stepsRu: List<String>,
    val stepsEn: List<String>,
    val stepsDe: List<String>,
    val source: RecipeSource?,
    /** Еда из заведения (вариант «Экономно»): порция фиксированная, продукты не покупаем. */
    val isTakeaway: Boolean,
    val takeawayPrice: List<Double>,
    val kcal: Int, val p: Int, val f: Int, val c: Int,
    /** Граммы овощей и фруктов в порции. */
    val veg: Double,
    val tags: List<String>,
    /** Операции с приборами из шагов: BAKE, BOIL… */
    val ops: List<String>,
    val satiety: Satiety,
    val isSoup: Boolean,
    /** Примерный вес готового блюда на 1 порцию, г. */
    val weight: Int,
) {
    val name: String get() = names.current
    val desc: String get() = descs.current
    val steps: List<String>
        get() = when (Loc.lang) {
            Lang.RU -> stepsRu
            Lang.EN -> if (stepsEn.size == stepsRu.size) stepsEn else stepsRu
            Lang.DE -> if (stepsDe.size == stepsRu.size) stepsDe else stepsRu
        }
    val isMain get() = 'l' in meal || 'd' in meal
    val isBreakfast get() = 'b' in meal
    val isSnack get() = 's' in meal

    override fun equals(other: Any?) = other is Recipe && other.id == id
    override fun hashCode() = id.hashCode()
}

/** Каталог: всё, что не меняется во время работы. */
class Catalog(read: (String) -> String) {
    constructor(context: Context) : this({ path -> readAsset(context, path) })

    val ingredients: Map<String, Ingredient>
    val categories: Map<String, Tri>
    val countries: Map<String, Country>
    val prices: Map<String, List<Double>>
    /** Рецепты бесплатной версии; остальные — в Pro. Пустой список — все бесплатные. */
    val free: Set<String>
    private val recipes = LinkedHashMap<String, Recipe>()

    companion object {
        val swell = mapOf(
            "rice" to 3.0, "arborio" to 2.5, "buckwheat" to 2.6, "bulgur" to 2.5, "quinoa" to 2.8, "couscous" to 2.4,
            "millet" to 3.0, "pasta" to 2.2, "spaghetti" to 2.2, "lasagna" to 2.0, "noodles" to 2.2, "ricenoodles" to 2.2,
            "barley" to 3.0, "cornmeal" to 3.0, "lentils" to 2.5, "greenlentils" to 2.5, "splitpeas" to 2.5,
        )
        private val waterRe = Regex("(\\d+)\\s*мл\\s+(?:кипящей\\s+|горячей\\s+|холодной\\s+)?(?:воды|бульона)")
    }

    init {
        fun <T> load(name: String, f: (String) -> T): T? = runCatching { f(read("data/$name.json")) }.getOrNull()
        ingredients = (load("ingredients") { json.decodeFromString<List<Ingredient>>(it) } ?: emptyList()).associateBy { it.key }
        categories = load("categories") { json.decodeFromString<Map<String, Tri>>(it) } ?: emptyMap()
        val table = load("prices") { json.decodeFromString<PriceTable>(it) }
        countries = table?.countries ?: emptyMap()
        prices = table?.prices ?: emptyMap()
        free = (load("free") { json.decodeFromString<List<String>>(it) } ?: emptyList()).toHashSet()
        (load("recipes") { json.decodeFromString<List<RawRecipe>>(it) } ?: emptyList()).forEach { add(prepare(it)) }
        (load("takeaway") { json.decodeFromString<List<RawTakeaway>>(it) } ?: emptyList()).forEach { add(prepare(it)) }
    }

    private fun add(r: Recipe) { recipes[r.id] = r }

    val all: List<Recipe> get() = recipes.values.toList()
    val takeaways: List<Recipe> get() = recipes.values.filter { it.isTakeaway }
    operator fun get(id: String): Recipe? = recipes[id]

    /** Рецепт есть в бесплатной версии (готовая еда из заведения — всегда). */
    fun isFree(r: Recipe) = free.isEmpty() || r.isTakeaway || r.id in free

    fun ingredientName(k: String) = ingredients[k]?.name?.current ?: k

    private fun prepare(r: RawRecipe): Recipe {
        val ingr = r.ingr.filter { ingredients.containsKey(it.k) }
        var kcal = 0.0; var p = 0.0; var fa = 0.0; var c = 0.0; var veg = 0.0
        val tags = mutableListOf<String>()
        for (a in ingr) {
            val d = ingredients.getValue(a.k)
            kcal += d.kcal * a.g / 100; p += d.p * a.g / 100; fa += d.f * a.g / 100; c += d.c * a.g / 100
            if (d.cat == "veg" || d.cat == "fruit") veg += a.g
            d.tags.forEach { if (it !in tags) tags += it }
        }
        val ops = mutableListOf<String>()
        r.steps.ru.forEach { s -> StepRenderer.tags(s).forEach { if (it.op !in ops) ops += it.op } }
        val isMain = 'l' in r.meal || 'd' in r.meal
        val th = if (isMain) 400.0 to 600.0 else if ('b' in r.meal) 300.0 to 450.0 else 150.0 to 250.0
        val sat = if (kcal < th.first) Satiety.LIGHT else if (kcal <= th.second) Satiety.MID else Satiety.HEAVY
        val soup = r.art.startsWith("soup")
        return Recipe(
            r.id, r.meal, r.cuisine, r.time, r.keeps, r.art, ingr, r.name, r.desc, r.steps.ru, r.steps.en, r.steps.de, r.src,
            false, emptyList(), kcal.roundToInt(), p.roundToInt(), fa.roundToInt(), c.roundToInt(), veg, tags, ops, sat, soup,
            cookedWeight(ingr, ops, soup, r.steps.ru),
        )
    }

    private fun prepare(o: RawTakeaway): Recipe {
        val sat = if (o.kcal < 400) Satiety.LIGHT else if (o.kcal <= 600) Satiety.MID else Satiety.HEAVY
        return Recipe(
            o.id, o.meal, o.cuisine, 0, 0, "", emptyList(), o.name, o.desc, emptyList(), emptyList(), emptyList(), null,
            true, o.price, o.kcal, o.p, o.f, o.c, 0.0, o.tags, emptyList(), sat, false, 0,
        )
    }

    /** Примерный вес готового блюда: крупы набухают, мясо и овощи ужариваются, в суп доливают воду. */
    private fun cookedWeight(ingr: List<IngredientAmount>, ops: List<String>, soup: Boolean, stepsRu: List<String>): Int {
        val heat = ops.any { it != "BLEND" && it != "PUREE" }
        val wet = ops.any { it == "BOIL" || it == "STEW" || it == "STEAM" }
        var w = 0.0
        for (a in ingr) {
            val cat = ingredients[a.k]?.cat ?: ""
            val k = when {
                wet && swell.containsKey(a.k) -> swell.getValue(a.k)
                heat && (cat == "meat" || cat == "fish") -> 0.75
                heat && cat == "veg" -> 0.85
                else -> 1.0
            }
            w += a.g * k
        }
        if (soup) stepsRu.forEach { st -> waterRe.findAll(st).forEach { w += it.groupValues[1].toDoubleOrNull() ?: 0.0 } }
        return w.roundToInt()
    }
}
