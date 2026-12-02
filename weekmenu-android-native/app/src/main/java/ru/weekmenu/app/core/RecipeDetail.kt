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
        /** Посуда для шага. */
        val tool: String? = null,
        /** Частая ошибка и как её исправить прямо сейчас. */
        val warn: String? = null,
    )

    companion object {
        /** «на сильном огне» — для подстановки во фразу сковороды вместо «на среднем огне». */
        fun fireInPhrase(f: String) = when (f) {
            "min" -> Loc.pick("на минимальном огне", "over the lowest heat", "bei kleinster Hitze")
            "low" -> Loc.pick("на слабом огне", "over low heat", "bei schwacher Hitze")
            "mid" -> Loc.pick("на среднем огне", "over medium heat", "bei mittlerer Hitze")
            "midhigh" -> Loc.pick("на огне выше среднего", "over medium-high heat", "bei mittlerer bis starker Hitze")
            else -> Loc.pick("на сильном огне", "over high heat", "bei starker Hitze")
        }

        /** Фраза прибора говорит «на среднем огне», а у шага свой огонь — берём огонь шага, чтобы не было противоречия. */
        fun withFire(r: DetailRenderer.Rendered, fire: String?): DetailRenderer.Rendered {
            if (fire == null) return r
            val mid = fireInPhrase("mid")
            val want = fireInPhrase(fire)
            if (mid == want) return r
            return r.copy(segments = r.segments.map { if (it.amount) it else it.copy(text = it.text.replace(mid, want)) })
        }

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
