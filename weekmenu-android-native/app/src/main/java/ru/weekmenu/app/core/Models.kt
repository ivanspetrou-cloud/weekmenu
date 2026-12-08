package ru.weekmenu.app.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Приём пищи. */
@Serializable
enum class Slot(val code: String) {
    @SerialName("b") B("b"), @SerialName("l") L("l"), @SerialName("d") D("d"), @SerialName("s") S("s");

    val title: String get() = t(mapOf("b" to "Завтрак", "l" to "Обед", "d" to "Ужин", "s" to "Перекус").getValue(code))
    val lower: String get() = t(mapOf("b" to "завтрак", "l" to "обед", "d" to "ужин", "s" to "перекус").getValue(code))
    /** Доля дневных калорий, если включены все приёмы. */
    val baseShare: Double get() = mapOf("b" to 0.25, "l" to 0.35, "d" to 0.3, "s" to 0.1).getValue(code)

    companion object { fun of(c: String) = entries.firstOrNull { it.code == c } }
}

/** Шаги первичной настройки (и экраны редактирования из настроек). */
@Serializable
enum class Step {
    @SerialName("welcome") WELCOME, @SerialName("people") PEOPLE, @SerialName("goals") GOALS, @SerialName("kitchen") KITCHEN,
    @SerialName("prefs") PREFS, @SerialName("pick") PICK, @SerialName("variants") VARIANTS, @SerialName("app") APP;

    companion object { val wizard = listOf(PEOPLE, GOALS, KITCHEN, PREFS, PICK, VARIANTS) }
}

@Serializable
data class Person(
    val id: String,
    val name: String = "",
    /** "m", "f" или "" (не выбран). */
    val sex: String = "",
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val activity: Double = 1.375,
    val goal: String = "gentle",
    /** Что этот человек не ест: теги из Exclusion. */
    val exclude: List<String> = emptyList(),
) {
    companion object { fun new() = Person("p" + System.currentTimeMillis()) }
}

@Serializable
data class Prefs(
    val maxTime: Int = 60,
    val meals: Map<String, Boolean> = mapOf("b" to true, "l" to true, "d" to true, "s" to true),
    /** daily — каждый день свежее, leftovers — ужин с запасом на обед, prep — мил-преп. */
    val style: String = "leftovers",
    /** Дата начала недели, yyyy-MM-dd. */
    val start: String = DateUtil.iso(DateUtil.nextMonday()),
    /** Сколько раз в неделю фастфуд в варианте «Экономно» (0–3). */
    val fastFood: Int = 2,
    /** Страна для цен: de, ru, it (null — по языку). */
    val country: String? = null,
) {
    fun has(s: Slot) = meals[s.code] ?: false
}

/** Когда съедаем партию: день недели (0–6) и приём. */
@Serializable
data class Eat(val d: Int, val s: Slot)

/** Одна готовка: что, когда готовим, когда и кто ест. */
@Serializable
data class Batch(val id: Int, val rid: String, val slot: Slot, val cookDay: Int, val eat: List<Eat>, val who: List<String>)

@Serializable
data class Plan(
    /** Вариант: protein, variety, fast, budget. */
    val key: String,
    val seed: Int,
    val start: String,
    /** По дням: приём → id партий. */
    val days: List<Map<String, List<Int>>>,
    val batches: List<Batch>,
) {
    fun ids(day: Int, slot: Slot): List<Int> = days.getOrNull(day)?.get(slot.code) ?: emptyList()
}

@Serializable
data class ExtraItem(val id: String, val text: String)

/** Своя подборка рецептов: «Быстрые ужины», «На праздник». */
@Serializable
data class Folder(val id: String, val name: String, val rids: List<String> = emptyList())

@Serializable
data class AppState(
    val version: Int = 2,
    val step: Step = Step.WELCOME,
    val people: List<Person> = listOf(Person("p1"), Person("p2")),
    val kitchen: Map<String, Boolean> = mapOf(
        "stove" to true, "oven" to false, "airfryer" to true, "microwave" to false, "multicooker" to false,
        "steamer" to false, "blender" to false, "handblender" to false, "grillpan" to false, "toaster" to false,
    ),
    val prefs: Prefs = Prefs(),
    /** Оценки: человек → рецепт → 1 (нравится) или -1 (не нравится). */
    val votes: Map<String, Map<String, Int>> = emptyMap(),
    val plan: Plan? = null,
    /** Отмеченное в списке покупок: ключ продукта или "x:<id>" для своих пунктов. */
    val checked: Map<String, Boolean> = emptyMap(),
    val extra: List<ExtraItem> = emptyList(),
    /** Подборки рецептов. */
    val folders: List<Folder> = emptyList(),
    /** Что уже есть дома: ключи продуктов. Не попадают в список покупок, блюда из них идут в меню первыми. */
    val home: List<String> = emptyList(),
    /** Блюда прошлых недель, новые сначала: генератор реже их повторяет. */
    val recent: List<List<String>> = emptyList(),
) {
    /** Запомнить текущее меню перед заменой новым (храним три недели). */
    fun withPlan(p: Plan): AppState {
        val old = plan?.batches?.map { it.rid }?.distinct()
        val hist = if (old.isNullOrEmpty() || plan == p) recent else (listOf(old) + recent).take(3)
        return copy(plan = p, recent = hist)
    }

    fun vote(pid: String, rid: String): Int = votes[pid]?.get(rid) ?: 0
    fun has(device: String) = kitchen[device] ?: false
}
