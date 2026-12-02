package ru.weekmenu.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.weekmenu.app.core.Satiety

/** Цвета и шрифты из веб-версии: тёплый «масляный» фон, чернильные обводки, вишнёвая главная кнопка. */
object Theme {
    private val d get() = Look.dark
    // светлая тема — из веб-версии; тёмная — глубокий фиолетовый фон, кремовый текст, тёмные обводки
    val butter get() = if (d) Color(0xFF1A1330) else Color(0xFFFFF0C4)
    val paper get() = if (d) Color(0xFF2A2148) else Color(0xFFFFFBEF)
    /** Цвет текста и тёмных заливок. */
    val ink get() = if (d) Color(0xFFFFF0C4) else Color(0xFF2B1B55)
    /** Обводки и «тени» карточек — в тёмной теме остаются тёмными. */
    val edge get() = if (d) Color(0xFF0E0A1C) else Color(0xFF2B1B55)
    val inkSoft get() = if (d) Color(0xFFD2C9EE) else Color(0xFF5C4F86)
    /** Текст и значки поверх заливки ink (выбранная вкладка, номер шага, тост): в тёмной теме ink светлый — поверх него тёмное. */
    val onInk get() = if (d) Color(0xFF1A1330) else Color.White
    /** Текст и значки поверх заливки leaf (галочки «готово»/«куплено»): в тёмной теме leaf светло-зелёный — поверх него тёмное. */
    val onLeaf get() = if (d) Color(0xFF0E2A1E) else Color.White
    val line get() = if (d) Color(0x29FFF0C4) else Color(0x242B1B55)
    val cherry get() = if (d) Color(0xFFE8455F) else Color(0xFFD91E46)
    val leaf get() = if (d) Color(0xFF5ED3A0) else Color(0xFF137A55)
    val pink get() = if (d) Color(0xFF5A2638) else Color(0xFFFFC6D5)
    val mint get() = if (d) Color(0xFF1F4A3A) else Color(0xFFA6E6C8)
    val lemon get() = if (d) Color(0xFF5B48A8) else Color(0xFFFFE27A)
    val lilac get() = if (d) Color(0xFF3B2F68) else Color(0xFFDCD0FF)
    val peach get() = if (d) Color(0xFF6A2E45) else Color(0xFFFFCDA8)
    val sky get() = if (d) Color(0xFF1F3C5A) else Color(0xFFC6E6FF)
    val money get() = if (d) Color(0xFF1F4732) else Color(0xFFCFEBD6)

    /**
     * Выбранный вариант (карточка, чип, пункт списка). В светлой теме — мятный, в тёмной — та же кремовая
     * подсветка, что у переключателей, чтобы «выбрано» везде выглядело одинаково.
     */
    val selected get() = if (d) ink else mint
    /** Текст и значки на выбранном варианте. */
    fun fg(sel: Boolean) = if (sel && d) onInk else ink
    /** Второстепенный текст на выбранном варианте. */
    fun fgSoft(sel: Boolean) = if (sel && d) Color(0xFF5C4F86) else inkSoft

    /** Цвета аватаров людей по порядку. */
    private val personColors get() = listOf(peach, sky, mint, pink, lilac, lemon)
    fun personColor(i: Int) = personColors[((i % 6) + 6) % 6]
    fun satietyColor(s: Satiety) = when (s) { Satiety.LIGHT -> mint; Satiety.MID -> lemon; Satiety.HEAVY -> peach }

    // Шрифты: крупные заголовки — очень жирные, текст — системный
    fun display(size: Float) = TextStyle(fontSize = size.sp, fontWeight = FontWeight.Black, color = ink, lineHeight = (size * 1.12f).sp)
    fun title(size: Float = 20f) = TextStyle(fontSize = size.sp, fontWeight = FontWeight.ExtraBold, color = ink, lineHeight = (size * 1.2f).sp)
    fun body(size: Float = 16f, weight: FontWeight = FontWeight.Normal, color: Color = ink) =
        TextStyle(fontSize = size.sp, fontWeight = weight, color = color, lineHeight = (size * 1.35f).sp)
    val small get() = TextStyle(fontSize = 13.5.sp, color = inkSoft, lineHeight = 18.sp)

    val cardRadius: Dp = 22.dp
    val gutter: Dp = 18.dp
}

val Float.tu: TextUnit get() = this.sp
