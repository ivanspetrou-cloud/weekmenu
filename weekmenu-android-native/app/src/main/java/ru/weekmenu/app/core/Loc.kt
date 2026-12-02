package ru.weekmenu.app.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/** Язык интерфейса. Русский — исходный: строки в коде написаны по-русски и переводятся по словарю strings.json. */
enum class Lang(val code: String, val title: String) {
    RU("ru", "Русский"), EN("en", "English"), DE("de", "Deutsch");

    val locale: Locale get() = when (this) { RU -> Locale("ru", "RU"); EN -> Locale.US; DE -> Locale.GERMANY }
    val decimal: String get() = if (this == EN) "." else ","

    companion object { fun of(code: String?) = entries.firstOrNull { it.code == code } }
}

/** Строка на трёх языках (названия продуктов, рецептов, стран). */
@Serializable
data class Tri(val ru: String = "", val en: String = "", val de: String = "") {
    operator fun get(l: Lang): String = when (l) {
        Lang.RU -> ru
        Lang.EN -> en.ifEmpty { ru }
        Lang.DE -> de.ifEmpty { ru }
    }
    val current: String get() = this[Loc.lang]
}

val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false; encodeDefaults = true }

/** Текущий язык, словарь и форматирование чисел и дат. */
object Loc {
    private const val PREFS = "weekmenu"
    private const val KEY = "lang"

    /** Наблюдаемое состояние: при смене языка интерфейс перерисовывается. */
    var lang by mutableStateOf(Lang.RU)
        private set

    private var dict: Map<String, Map<String, String>> = emptyMap()
    private lateinit var app: Context

    fun init(context: Context) {
        app = context.applicationContext
        dict = runCatching { json.decodeFromString<Map<String, Map<String, String>>>(readAsset(app, "data/strings.json")) }.getOrDefault(emptyMap())
        val saved = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        lang = Lang.of(saved) ?: when (Locale.getDefault().language) { "de" -> Lang.DE; "en" -> Lang.EN; else -> Lang.RU }
    }

    /** Для тестов: словарь из файла, без Android. */
    fun initForTest(strings: String, l: Lang) { dict = json.decodeFromString(strings); lang = l }

    fun set(l: Lang) {
        lang = l
        if (!::app.isInitialized) return
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, l.code).apply()
    }

    /** Перевод статичной строки: ключ — русский текст. */
    fun t(ru: String): String {
        if (lang == Lang.RU) return ru
        return dict[ru]?.get(lang.code) ?: ru
    }

    /** Выбор варианта по языку для строк с параметрами. */
    fun pick(ru: String, en: String, de: String) = when (lang) { Lang.RU -> ru; Lang.EN -> en; Lang.DE -> de }

    // числа
    /** Целое с разделителем тысяч. */
    fun nf(v: Double): String = NumberFormat.getIntegerInstance(lang.locale).apply { isGroupingUsed = true }.format(v.roundToInt())
    fun nf(v: Int): String = nf(v.toDouble())

    /** Дробное число с десятичным разделителем языка, без лишних нулей. */
    fun dec(v: Double, digits: Int = 1): String {
        val p = 10.0.pow(digits)
        val r = Math.round(v * p) / p
        var s = if (r == Math.rint(r)) r.toLong().toString() else r.toString()
        if (s.endsWith(".0")) s = s.dropLast(2)
        return s.replace(".", lang.decimal)
    }

    /** Русское склонение по числу; для en/de — единственное/множественное. */
    fun plural(n: Int, ru: List<String>, en: List<String>, de: List<String>): String = when (lang) {
        Lang.RU -> {
            val a = n % 10; val b = n % 100
            when {
                a == 1 && b != 11 -> ru[0]
                a in 2..4 && (b < 10 || b >= 20) -> ru[1]
                else -> ru[2]
            }
        }
        Lang.EN -> if (n == 1) en[0] else en[1]
        Lang.DE -> if (n == 1) de[0] else de[1]
    }

    // даты
    private val wdShort = mapOf(
        Lang.RU to listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"),
        Lang.EN to listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"),
        Lang.DE to listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"),
    )
    private val wdLong = mapOf(
        Lang.RU to listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"),
        Lang.EN to listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
        Lang.DE to listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag"),
    )
    private val months = mapOf(
        Lang.RU to listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек"),
        Lang.EN to listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
        Lang.DE to listOf("Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sep.", "Okt.", "Nov.", "Dez."),
    )
    fun weekdayShort(d: LocalDate) = wdShort.getValue(lang)[d.dayOfWeek.value - 1]
    fun weekdayLong(d: LocalDate) = wdLong.getValue(lang)[d.dayOfWeek.value - 1]
    /** «5 мая» / «May 5» / «5. Mai» */
    fun dayMonth(d: LocalDate): String {
        val m = months.getValue(lang)[d.monthValue - 1]
        return when (lang) { Lang.RU -> "${d.dayOfMonth} $m"; Lang.EN -> "$m ${d.dayOfMonth}"; Lang.DE -> "${d.dayOfMonth}. $m" }
    }

    // единицы
    private val units = mapOf(
        "г" to ("g" to "g"), "мл" to ("ml" to "ml"), "кг" to ("kg" to "kg"), "л" to ("l" to "l"), "мин" to ("min" to "Min."),
        "ч" to ("h" to "Std."), "шт" to ("pcs" to "Stk."), "пуч." to ("bunch" to "Bund"), "банк." to ("can" to "Dose"),
        "стеб." to ("stalk" to "Stange"), "лист" to ("leaf" to "Blatt"), "зубч." to ("clove" to "Zehe"), "ломт." to ("slice" to "Scheibe"),
    )
    fun unit(ru: String): String {
        if (lang == Lang.RU) return ru
        val u = units[ru] ?: return ru
        return if (lang == Lang.EN) u.first else u.second
    }
}

/** Короткая запись для перевода статичной строки. */
fun t(ru: String) = Loc.t(ru)

/**
 * Неразрывные пробелы там, где перенос строки выглядит ошибкой: между числом и единицей
 * («160 °C», «15 мин», «200 г»), а также «при 160», «at 160», «bei 160».
 */
private val nbUnit = Regex("""(\d) (?=(°C|°|ккал|kcal|мин\p{L}*|min\p{L}*|Min\p{L}*|ч|час\p{L}*|h|hour\p{L}*|Std\p{L}*|Stunde\p{L}*|г|g|мл|ml|кг|kg|л|l|шт|Stk|pcs|EL|TL|ст|tbsp|tsp|%|×)(?!\p{L}))""")
private val nbBefore = Regex("""(?<!\p{L})(при|до|at|bei|auf|ca\.|≈|~) (?=\d)""")
private const val NBSP = " "
fun nb(s: String): String = nbBefore.replace(nbUnit.replace(s, "$1$NBSP"), "$1$NBSP")

fun readAsset(c: Context, path: String): String = c.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

/** Даты плана: yyyy-MM-dd, по местному времени. */
object DateUtil {
    fun iso(d: LocalDate): String = d.toString()
    fun parse(s: String): LocalDate = runCatching { LocalDate.parse(s) }.getOrElse { LocalDate.now() }
    fun nextMonday(from: LocalDate = LocalDate.now()): LocalDate =
        if (from.dayOfWeek == DayOfWeek.MONDAY) from else from.plusDays(((8 - from.dayOfWeek.value) % 7).toLong().let { if (it == 0L) 7 else it })
    fun date(start: String, plus: Int): LocalDate = parse(start).plusDays(plus.toLong())
    val todayISO: String get() = iso(LocalDate.now())
    /** Номер сегодняшнего дня в плане: 0…6 — неделя идёт, <0 — ещё не началась, >6 — закончилась. */
    fun todayIndex(start: String): Int = ChronoUnit.DAYS.between(parse(start), LocalDate.now()).toInt()
}

fun approxEq(a: Double, b: Double) = abs(a - b) < 0.001
