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
    val butter = Color(0xFFFFF0C4)
    val paper = Color(0xFFFFFBEF)
    val ink = Color(0xFF2B1B55)
    val inkSoft = Color(0xFF5C4F86)
    val line = Color(0x242B1B55)
    val cherry = Color(0xFFD91E46)
    val leaf = Color(0xFF137A55)
    val pink = Color(0xFFFFC6D5)
    val mint = Color(0xFFA6E6C8)
    val lemon = Color(0xFFFFE27A)
    val lilac = Color(0xFFDCD0FF)
    val peach = Color(0xFFFFCDA8)
    val sky = Color(0xFFC6E6FF)
    val money = Color(0xFFCFEBD6)

    /** Цвета аватаров людей по порядку. */
    private val personColors = listOf(peach, sky, mint, pink, lilac, lemon)
    fun personColor(i: Int) = personColors[((i % 6) + 6) % 6]
    fun satietyColor(s: Satiety) = when (s) { Satiety.LIGHT -> mint; Satiety.MID -> lemon; Satiety.HEAVY -> peach }

    // Шрифты: крупные заголовки — очень жирные, текст — системный
    fun display(size: Float) = TextStyle(fontSize = size.sp, fontWeight = FontWeight.Black, color = ink, lineHeight = (size * 1.12f).sp)
    fun title(size: Float = 20f) = TextStyle(fontSize = size.sp, fontWeight = FontWeight.ExtraBold, color = ink, lineHeight = (size * 1.2f).sp)
    fun body(size: Float = 16f, weight: FontWeight = FontWeight.Normal, color: Color = ink) =
        TextStyle(fontSize = size.sp, fontWeight = weight, color = color, lineHeight = (size * 1.35f).sp)
    val small = TextStyle(fontSize = 13.5.sp, color = inkSoft, lineHeight = 18.sp)

    val cardRadius: Dp = 22.dp
    val gutter: Dp = 18.dp
}

val Float.tu: TextUnit get() = this.sp
