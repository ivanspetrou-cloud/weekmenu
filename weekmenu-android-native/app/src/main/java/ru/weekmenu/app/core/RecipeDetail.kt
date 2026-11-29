package ru.weekmenu.app.core

import android.content.Context
import kotlinx.serialization.Serializable

/**
 * Подробный рецепт (режим «Подробно»). Хранится в data/details.json: id → язык → RecipeDetail.
 * В текстах — метки: {Q ключ [доля]} количество продукта, {ML n}/{G n} — мл/г на базовую порцию,
 * {BOIL 10} и др. — приборы (из них же таймер шага).
 */
@Serializable
data class RecipeDetail(
    /** Подготовка: [ключ продукта или "", как подготовить]. */
    val prep: List<List<String>> = emptyList(),
    val steps: List<DStep>,
    val fix: String? = null,
    val swap: String? = null,
) {
    @Serializable
    data class DStep(
        val t: String,
        val sub: List<String>? = null,
        /** Огонь: min, low, mid, midhigh, high. */
        val fire: String? = null,
        /** Признак готовности. */
        val ok: String? = null,
        /** Зачем так делать. */
        val why: String? = null,
        /** Что сделать параллельно. */
        val par: String? = null,
    )

    companion object {
        fun fireTitle(f: String) = when (f) {
            "min" -> Loc.pick("минимальный огонь", "lowest heat", "kleinste Stufe")
            "low" -> Loc.pick("слабый огонь", "low heat", "schwache Hitze")
            "mid" -> Loc.pick("средний огонь", "medium heat", "mittlere Hitze")
            "midhigh" -> Loc.pick("выше среднего", "medium-high heat", "mittlere bis starke Hitze")
            else -> Loc.pick("сильный огонь", "high heat", "starke Hitze")
        }
    }
}

/** Все подробные рецепты; грузятся при первом обращении. */
object RecipeDetails {
    private lateinit var read: (String) -> String
    private val all: Map<String, Map<String, RecipeDetail>> by lazy {
        runCatching { json.decodeFromString<Map<String, Map<String, RecipeDetail>>>(read("data/details.json")) }.getOrDefault(emptyMap())
    }

    fun init(c: Context) { val app = c.applicationContext; read = { readAsset(app, it) } }
    fun init(reader: (String) -> String) { read = reader }
    val count: Int get() = all.size

    fun detail(id: String): RecipeDetail? {
        val langs = all[id] ?: return null
        return langs[Loc.lang.code] ?: langs["ru"]
    }
}
