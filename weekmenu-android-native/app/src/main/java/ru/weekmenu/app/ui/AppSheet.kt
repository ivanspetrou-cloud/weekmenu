package ru.weekmenu.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Шторка снизу — своя, внутри экрана приложения, а не в отдельном системном окне, как у Material.
 * У системного окна при закрытии мигала полоса навигации и ступенькой пропадало затемнение под строкой состояния.
 * Здесь затемнение, шторка и системные полосы рисуются одним деревом, кадр в кадр.
 *
 * Закрывается: крестиком/кнопкой (передаётся в content как close), тапом по затемнению, «Назад»,
 * смахиванием вниз — за пустое место или когда список внутри уже прокручен до верха.
 */
@Composable
fun AppSheet(handle: Boolean, onClosed: () -> Unit, content: @Composable (close: () -> Unit) -> Unit) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenH = constraints.maxHeight.toFloat()
        // смещение шторки вниз от открытого положения, px; в начале — за нижним краем
        var y by remember { mutableFloatStateOf(screenH) }
        var sheetH by remember { mutableIntStateOf(0) }
        var closing by remember { mutableStateOf(false) }
        val anim = remember { arrayOfNulls<Job>(1) }

        fun animateTo(target: Float, velocity: Float = 0f, then: () -> Unit = {}) {
            anim[0]?.cancel()
            anim[0] = scope.launch {
                animate(y, target, velocity, spring(dampingRatio = 0.92f, stiffness = 380f, visibilityThreshold = 1f)) { v, _ -> y = v }
                then()
            }
        }
        fun close(velocity: Float = 0f) {
            if (closing) return
            closing = true
            anim[0]?.cancel()
            anim[0] = scope.launch {
                // уезжает ровно за край; время — от оставшегося пути, без пружинного хвоста
                val to = max(sheetH, 1).toFloat()
                val ms = (180 + (to - y) / max(1f, to) * 140).toInt()
                if (velocity > 1200f) animate(y, to, velocity, spring(dampingRatio = 1f, stiffness = 600f, visibilityThreshold = 2f)) { v, _ -> y = v }
                else animate(y, to, animationSpec = tween(ms, easing = ru.weekmenu.app.ui.Motion.EmphasizedAccelerate)) { v, _ -> y = v }
                onClosed()
            }
        }
        fun settle(velocity: Float) {
            if (closing) return
            if (y > sheetH * 0.3f || velocity > 1400f) close(velocity) else animateTo(0f, velocity)
        }
        fun dragBy(d: Float) { if (!closing) { anim[0]?.cancel(); y = max(0f, y + d) } }

        // открытие: как только известна высота — выезжает снизу
        LaunchedEffect(sheetH > 0) {
            if (sheetH > 0 && !closing) { y = sheetH.toFloat(); animateTo(0f) }
        }
        BackHandler(enabled = !closing) { close() }

        val nested = remember {
            object : NestedScrollConnection {
                // тянут вверх, а шторка приспущена — сначала поднимаем шторку
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y < 0 && y > 0f && source == NestedScrollSource.UserInput) {
                        val c = max(available.y, -y); dragBy(c); return Offset(0f, c)
                    }
                    return Offset.Zero
                }
                // список упёрся в верх, а палец идёт вниз — тянем шторку
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y > 0 && source == NestedScrollSource.UserInput) { dragBy(available.y); return Offset(0f, available.y) }
                    return Offset.Zero
                }
                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (y > 0f) { settle(available.y); return available }
                    return Velocity.Zero
                }
                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (y > 0f) { settle(available.y); return available }
                    return Velocity.Zero
                }
            }
        }

        // затемнение — прозрачность от того, насколько шторка выехала
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = if (sheetH > 0) (1f - y / sheetH).coerceIn(0f, 1f) else 0f }
                .background(Color.Black.copy(alpha = 0.45f))
                .pointerInput(Unit) { detectTapGestures { close() } }
        )
        val top = with(density) { WindowInsets.statusBars.getTop(this).toDp() } + 12.dp
        Column(
            // над клавиатурой: поле ввода в шторке не прячется под ней
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .imePadding()
                .heightIn(max = maxHeight - top)
                .onSizeChanged { sheetH = it.height }
                .graphicsLayer { translationY = if (sheetH > 0) y else screenH }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Theme.butter)
                .nestedScroll(nested)
                .draggable(rememberDraggableState { dragBy(it) }, Orientation.Vertical, onDragStopped = { v -> settle(v) })
        ) {
            if (handle) Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp, bottom = 6.dp).size(36.dp, 5.dp).clip(CircleShape).background(Theme.ink.copy(alpha = 0.25f)))
            content { close() }
        }
    }
}
