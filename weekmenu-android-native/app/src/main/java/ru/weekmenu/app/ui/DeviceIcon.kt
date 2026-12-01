package ru.weekmenu.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Иконки приборов — те же рисунки, что в веб-версии (сетка 48×48, линии 2.6). */
sealed interface IconEl {
    data class Rect(val x: Float, val y: Float, val w: Float, val h: Float, val r: Float) : IconEl
    data class Circle(val cx: Float, val cy: Float, val r: Float) : IconEl
    data class Path(val d: String) : IconEl
}

object DeviceIcons {
    val icons: Map<String, List<IconEl>> = mapOf(
        "stove" to listOf(IconEl.Rect(6f, 8f, 36f, 32f, 5f), IconEl.Circle(16f, 18f, 4.5f), IconEl.Circle(32f, 18f, 4.5f), IconEl.Circle(16f, 30f, 4.5f), IconEl.Circle(32f, 30f, 4.5f)),
        "oven" to listOf(IconEl.Rect(6f, 6f, 36f, 36f, 5f), IconEl.Rect(12f, 18f, 24f, 17f, 3f), IconEl.Circle(14f, 12f, 1.8f), IconEl.Circle(21f, 12f, 1.8f), IconEl.Path("M30 12h6")),
        "airfryer" to listOf(IconEl.Path("M12 10c0-3 3-4 12-4s12 1 12 4v26c0 4-4 6-12 6s-12-2-12-6z"), IconEl.Path("M12 24h24"), IconEl.Path("M20 30h8"), IconEl.Circle(24f, 15f, 3f)),
        "microwave" to listOf(IconEl.Rect(4f, 10f, 40f, 28f, 4f), IconEl.Rect(9f, 15f, 22f, 18f, 2f), IconEl.Circle(38f, 19f, 2.2f), IconEl.Path("M36 28h4")),
        "multicooker" to listOf(IconEl.Path("M8 20h32v14c0 5-5 8-16 8s-16-3-16-8z"), IconEl.Path("M6 20c2-7 9-11 18-11s16 4 18 11z"), IconEl.Path("M20 9h8")),
        "steamer" to listOf(IconEl.Path("M10 16h28v8H10zM10 24h28v8H10z"), IconEl.Path("M8 32h32v4c0 3-3 5-16 5S8 39 8 36z"), IconEl.Path("M18 11c0-2 2-2 2-4M28 11c0-2 2-2 2-4")),
        "blender" to listOf(IconEl.Path("M14 6h20l-3 24H17z"), IconEl.Rect(13f, 30f, 22f, 12f, 3f), IconEl.Circle(24f, 36f, 2f), IconEl.Path("M19 14h10")),
        "handblender" to listOf(IconEl.Rect(19f, 4f, 10f, 20f, 4f), IconEl.Path("M22 24h4v12h-4z"), IconEl.Path("M16 36h16l-3 6h-10z")),
        "grillpan" to listOf(IconEl.Rect(5f, 12f, 28f, 24f, 5f), IconEl.Path("M33 24h11"), IconEl.Path("M11 18l16 12M11 26l10 8M17 14l12 9")),
        "toaster" to listOf(IconEl.Rect(6f, 18f, 36f, 22f, 6f), IconEl.Path("M15 18v-9h8v9M25 18v-9h8v9"), IconEl.Path("M40 26h4")),
    )
}

@Composable
fun DeviceIcon(id: String, size: Dp = 28.dp, color: Color = Theme.ink) {
    val els = DeviceIcons.icons[id] ?: emptyList()
    val paths = remember(id) { els.filterIsInstance<IconEl.Path>().map { PathParser().parsePathString(it.d).toPath() } }
    Canvas(Modifier.size(size)) {
        val k = this.size.minDimension / 48f
        val stroke = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(k, k, pivot = Offset.Zero) {
            var pi = 0
            for (e in els) when (e) {
                is IconEl.Rect -> drawRoundRect(color, Offset(e.x, e.y), Size(e.w, e.h), CornerRadius(e.r), style = stroke)
                is IconEl.Circle -> drawCircle(color, e.r, Offset(e.cx, e.cy), style = stroke)
                is IconEl.Path -> drawPath(paths[pi++], color, style = stroke)
            }
        }
    }
}
