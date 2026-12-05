package ru.weekmenu.app.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Единая система движения приложения. Все анимации берут время, кривые и пружины отсюда —
 * так переходы ощущаются одинаково на любом экране.
 *
 * Правила:
 * - Перемещение и размер — пружины (их можно прервать на полпути, и движение продолжится без рывка).
 * - Цвет и прозрачность — короткие tween по «подчёркнутым» кривым Material 3.
 * - Новое появляется по замедляющей кривой (быстро стартует, мягко садится), уходящее — по ускоряющей и быстрее.
 * - Сдвиг при смене экрана — небольшой (общая ось): содержимое не «пролетает» через весь экран, а чуть смещается и проявляется.
 */
object Motion {
    // ── кривые (Material 3 emphasized / standard) ──
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // ── длительности, мс ──
    const val SHORT = 150
    const val MEDIUM = 250
    const val LONG = 350
    const val EXTRA_LONG = 450

    // ── пружины ──
    /** Мелкие элементы: нажатие, тумблер, галочка — быстро и почти без отскока. */
    fun <T> snappy(threshold: T? = null) = spring(dampingRatio = 0.85f, stiffness = 900f, visibilityThreshold = threshold)
    /** Перемещения и размеры: плашки вкладок, дней, сегментов, раскрытие блоков. Мягко, без отскока. */
    fun <T> smooth(threshold: T? = null) = spring(dampingRatio = 0.9f, stiffness = 420f, visibilityThreshold = threshold)
    /** Живые моменты: лайк, совпадение, иконка выбранной вкладки — с лёгким отскоком. */
    fun <T> bouncy(threshold: T? = null) = spring(dampingRatio = 0.55f, stiffness = 500f, visibilityThreshold = threshold)
    /** Возврат после нажатия — чуть пружинит, будто кнопка «отпускает». */
    fun <T> release(threshold: T? = null) = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium, visibilityThreshold = threshold)

    // ── цвет ──
    val color: FiniteAnimationSpec<Color> = tween(MEDIUM, easing = Standard)
    fun <T> fade(): FiniteAnimationSpec<T> = tween(MEDIUM, easing = Standard)

    // ── нажатие ──
    const val PRESS_SCALE = 0.96f

    // ── переходы ──

    /** Смена экрана по горизонтали (шаги настройки, вкладки, дни): общая ось X. dir: 1 — вперёд, -1 — назад. */
    fun sharedAxisX(dir: Int, distanceFraction: Float = 0.12f): ContentTransform {
        val enter = slideInHorizontally(tween(LONG, easing = EmphasizedDecelerate)) { (it * distanceFraction * dir).toInt() } +
            fadeIn(tween(MEDIUM, delayMillis = 90, easing = EmphasizedDecelerate))
        val exit = slideOutHorizontally(tween(MEDIUM, easing = EmphasizedAccelerate)) { (-it * distanceFraction * dir).toInt() } +
            fadeOut(tween(90, easing = EmphasizedAccelerate))
        return ContentTransform(enter, exit, sizeTransform = SizeTransform(clip = false))
    }

    /** Смена содержимого на месте (подпись, режим, блок): старое быстро гаснет, новое проявляется с лёгким увеличением. */
    fun fadeThrough(): ContentTransform =
        (fadeIn(tween(MEDIUM, delayMillis = 70, easing = EmphasizedDecelerate)) + scaleIn(tween(MEDIUM, delayMillis = 70, easing = EmphasizedDecelerate), initialScale = 0.96f)) togetherWith
            fadeOut(tween(90, easing = EmphasizedAccelerate))

    /** То же, но с плавной сменой высоты — для блоков разной высоты. */
    fun fadeThroughSized(): ContentTransform = fadeThrough().let { ContentTransform(it.targetContentEnter, it.initialContentExit, sizeTransform = SizeTransform(clip = false) { _, _ -> smooth(IntSize.VisibilityThreshold) }) }

    /** Появление элемента снизу (тост, кнопка внизу экрана). */
    val riseIn: EnterTransition = slideInVertically(smooth(IntOffset.VisibilityThreshold)) { it / 2 } + fadeIn(tween(MEDIUM, easing = EmphasizedDecelerate)) +
        scaleIn(smooth(), initialScale = 0.92f)
    val sinkOut: ExitTransition = slideOutVertically(tween(MEDIUM, easing = EmphasizedAccelerate)) { it / 2 } + fadeOut(tween(SHORT, easing = EmphasizedAccelerate)) +
        scaleOut(tween(MEDIUM, easing = EmphasizedAccelerate), targetScale = 0.94f)

    /** Появление сверху (плашка «Совпадение»). */
    val dropIn: EnterTransition = slideInVertically(bouncy(IntOffset.VisibilityThreshold)) { -it * 2 } + fadeIn(tween(MEDIUM, easing = EmphasizedDecelerate))
    val liftOut: ExitTransition = slideOutVertically(tween(MEDIUM, easing = EmphasizedAccelerate)) { -it * 2 } + fadeOut(tween(MEDIUM, easing = EmphasizedAccelerate))

    /** Раскрытие и сворачивание блока в списке. */
    val expand: EnterTransition = androidx.compose.animation.expandVertically(smooth(IntSize.VisibilityThreshold), expandFrom = androidx.compose.ui.Alignment.Top) +
        fadeIn(tween(MEDIUM, delayMillis = 50, easing = EmphasizedDecelerate))
    val collapse: ExitTransition = androidx.compose.animation.shrinkVertically(tween(MEDIUM, easing = Emphasized), shrinkTowards = androidx.compose.ui.Alignment.Top) +
        fadeOut(tween(SHORT, easing = EmphasizedAccelerate))

    /** Направление для AnimatedContent по индексу: вперёд, если новый индекс больше. */
    fun AnimatedContentTransitionScope<Int>.dir(): Int = if (targetState >= initialState) 1 else -1
}
