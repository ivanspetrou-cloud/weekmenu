package ru.weekmenu.app.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.weekmenu.app.core.Txt

// ── Картинки блюд ──

/** Картинки блюд лежат в assets/dishes/<id>.webp — кешируем декодированные. */
object DishImages {
    // кеш по объёму памяти, а не по штукам: одна полная картинка 896 px — 3 МБ, уменьшенная — 0,8 МБ
    private val cache = object : LruCache<String, ImageBitmap>(64 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.asAndroidBitmap().byteCount
    }
    private val missing = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private fun key(id: String, small: Boolean) = if (small) "$id@s" else id

    /** Разжать картинку (долго — вызывать не на главном потоке). small — вдвое меньше, для карточек в списках. */
    fun load(ctx: android.content.Context, id: String, small: Boolean = false): ImageBitmap? {
        val k = key(id, small)
        cache.get(k)?.let { return it }
        if (id in missing) return null
        val opts = BitmapFactory.Options().apply { if (small) inSampleSize = 2 }
        val bmp = runCatching { ctx.assets.open("dishes/$id.webp").use { BitmapFactory.decodeStream(it, null, opts) } }.getOrNull()
        if (bmp == null) { missing += id; return null }
        // загрузить в видеопамять сразу, а не в первом кадре, где картинка появится
        bmp.prepareToDraw()
        return bmp.asImageBitmap().also { cache.put(k, it) }
    }
    fun cached(id: String, small: Boolean = false): ImageBitmap? = cache.get(key(id, small))
    fun isMissing(id: String) = id in missing
}

/** Заранее (в фоне) разжимает картинки, чтобы следующая карточка не тормозила кадр, в котором появляется. */
@Composable
fun PrefetchDishImages(ids: List<String>, small: Boolean = false) {
    val ctx = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(ids, small) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ids.forEach { DishImages.load(ctx, it, small) } }
    }
}

/**
 * Картинка блюда. Разжимается в фоне: в кадре перехода или прокрутки ничего не декодируется.
 * Если картинка уже в кеше — сразу на месте; если нет — проявляется за 150 мс поверх подложки.
 */
@Composable
fun DishImage(id: String, modifier: Modifier = Modifier, corner: Dp = 16.dp, small: Boolean = false) {
    val ctx = LocalContext.current
    // пока грузится большая — показываем уменьшенную, если она уже есть
    var img by androidx.compose.runtime.remember(id, small) { androidx.compose.runtime.mutableStateOf(DishImages.cached(id, small) ?: DishImages.cached(id, true)) }
    val ready = androidx.compose.runtime.remember(id, small) { mutableStateOf(DishImages.cached(id, small) != null) }
    val alpha = androidx.compose.runtime.remember(id, small) { Animatable(if (img != null) 1f else 0f) }
    LaunchedEffect(id, small) {
        if (ready.value) return@LaunchedEffect
        val full = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { DishImages.load(ctx, id, small) }
        ready.value = true
        if (full != null) { img = full; alpha.animateTo(1f, tween(Motion.SHORT, easing = Motion.EmphasizedDecelerate)) }
    }
    val shape = RoundedCornerShape(corner)
    Box(modifier.clip(shape).background(Theme.lemon), contentAlignment = Alignment.Center) {
        val bmp = img
        if (bmp != null) {
            // картинки 896 px ужимаются до ~200: без сглаживания при уменьшении по чёрным контурам шла «рябь»
            Image(bmp, contentDescription = null, contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                modifier = Modifier.matchParentSize().graphicsLayer { this.alpha = alpha.value })
        } else if (ready.value || DishImages.isMissing(id)) {
            Icon(Icons.Outlined.Restaurant, null, tint = Theme.ink)
        }
    }
}

// ── Карточка с чернильной обводкой и сдвинутой тенью ──

/** Фон «чернильной» карточки: заливка, обводка 2dp и сплошная тень, сдвинутая вниз. */
fun Modifier.inkBackground(fill: Color = Theme.paper, radius: Dp = Theme.cardRadius, shadow: Dp = 4.dp, stroke: Dp = 2.dp): Modifier =
    this
        .drawBehind {
            val r = CornerRadius(radius.toPx())
            val sh = shadow.toPx()
            if (sh > 0) drawRoundRect(Theme.edge, topLeft = Offset(0f, sh), size = size, cornerRadius = r)
            // полупрозрачная заливка не должна пропускать тень — смешиваем с фоном экрана
            // сначала сплошная форма цвета обводки, заливка — внутри: светлые пиксели заливки не выглядывают по краю
            val sw = stroke.toPx()
            drawRoundRect(Theme.edge, size = size, cornerRadius = r)
            drawRoundRect(if (fill.alpha < 1f) fill.compositeOver(Theme.butter) else fill, topLeft = Offset(sw, sw),
                size = Size(size.width - sw * 2, size.height - sw * 2), cornerRadius = CornerRadius(radius.toPx() - sw))
        }

fun Modifier.inkCard(fill: Color = Theme.paper, radius: Dp = Theme.cardRadius, padding: Dp = 16.dp, shadow: Dp = 4.dp): Modifier =
    this.padding(bottom = shadow).fillMaxWidth().inkBackground(fill, radius, shadow).padding(padding)

@Composable
fun InkCard(
    modifier: Modifier = Modifier, fill: Color = Theme.paper, radius: Dp = Theme.cardRadius, padding: Dp = 16.dp, shadow: Dp = 4.dp,
    spacing: Dp = 10.dp, content: @Composable () -> Unit,
) {
    Column(modifier.inkCard(fill, radius, padding, shadow), verticalArrangement = Arrangement.spacedBy(spacing)) { content() }
}

/** Нажатие с лёгким сжатием — для карточек-кнопок. */
@Composable
/**
 * Любая нажимаемая штука в приложении: чуть сжимается под пальцем и щёлкает вибро.
 * haptic = false — когда вызывающий играет свой отклик (отметить/снять, лайк).
 */
fun Modifier.pressable(enabled: Boolean = true, role: Role = Role.Button, haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) ru.weekmenu.app.ui.Motion.PRESS_SCALE else 1f, if (pressed) ru.weekmenu.app.ui.Motion.snappy() else ru.weekmenu.app.ui.Motion.release(), label = "press")
    this.scale(s).clickable(src, indication = null, enabled = enabled, role = role) { if (haptic) Haptics.play(Haptics.Kind.TICK); onClick() }
}

/** Круглая кнопка со значком: «назад», «закрыть», «настройки», «фильтры», «заменить» — везде одинаково. */
@Composable
fun CircleIconButton(icon: ImageVector, label: String, size: Dp = 44.dp, fill: Color = Theme.paper, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(size).pressable(onClick = onClick).inked(fill, CircleShape, 2.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Theme.ink, modifier = Modifier.size(if (size < 42.dp) 18.dp else 22.dp)) }
}

// ── Кнопки ──

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, color: Color = Theme.cherry, textColor: Color = Color.White, enabled: Boolean = true, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val dy by animateFloatAsState(if (pressed) 3f else 0f, if (pressed) ru.weekmenu.app.ui.Motion.snappy() else ru.weekmenu.app.ui.Motion.release(), label = "dy")
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .heightIn(min = 56.dp)
            .drawBehind {
                val r = CornerRadius(18.dp.toPx())
                drawRoundRect(Theme.edge, topLeft = Offset(0f, 4.dp.toPx()), size = size, cornerRadius = r)
            }
            .offset(y = dy.dp)
            .inked(if (enabled) color else color.copy(alpha = 0.5f), shape, 2.dp)
            .clickable(src, null, enabled = enabled, role = Role.Button) { Haptics.play(Haptics.Kind.TICK); onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        // подпись меняется плавно (например, счётчик «· 51 совпадение»), а не скачком
        androidx.compose.animation.AnimatedContent(text, transitionSpec = { ru.weekmenu.app.ui.Motion.fadeThrough() }, label = "label") { t ->
            Text(t, style = Theme.body(17f, FontWeight.Bold, textColor), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier
            .pressable(onClick = onClick)
            .inked(Theme.paper, CircleShape, 2.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = Theme.ink, modifier = Modifier.size(18.dp))
        Text(text, style = Theme.body(15f, FontWeight.SemiBold))
    }
}

@Composable
fun LinkButton(text: String, color: Color = Theme.cherry, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text, style = Theme.body(15f, FontWeight.SemiBold, color).copy(textDecoration = TextDecoration.Underline),
        modifier = modifier.clip(RoundedCornerShape(6.dp)).pressable(onClick = onClick).padding(2.dp),
    )
}

// ── Чипы, теги, сегменты ──

@Composable
fun Chip(text: String, selected: Boolean, negative: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) (if (negative) Theme.cherry else Theme.selected) else Theme.paper, ru.weekmenu.app.ui.Motion.color, label = "chip")
    val fg by animateColorAsState(if (selected && negative) Color.White else Theme.fg(selected), ru.weekmenu.app.ui.Motion.color, label = "chipFg")
    Row(
        Modifier
            .semantics { this.selected = selected }
            .pressable(haptic = false) { Haptics.play(if (selected) Haptics.Kind.OFF else Haptics.Kind.ON); onClick() }
            .inked(bg, CircleShape, 2.dp)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // значок отметки выезжает и раздвигает чип, а не появляется скачком
        androidx.compose.animation.AnimatedVisibility(selected,
            enter = androidx.compose.animation.expandHorizontally(ru.weekmenu.app.ui.Motion.smooth()) + androidx.compose.animation.scaleIn(ru.weekmenu.app.ui.Motion.bouncy(), initialScale = 0.4f) + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkHorizontally(tween(ru.weekmenu.app.ui.Motion.MEDIUM, easing = ru.weekmenu.app.ui.Motion.Emphasized)) + androidx.compose.animation.fadeOut(tween(ru.weekmenu.app.ui.Motion.SHORT))) {
            Icon(if (negative) Icons.Filled.Close else Icons.Filled.Check, null, tint = fg, modifier = Modifier.size(14.dp))
        }
        Text(text, style = Theme.body(14.5f, FontWeight.SemiBold, fg))
    }
}

@Composable
fun Pill(text: String, fill: Color = Theme.paper, icon: ImageVector? = null) {
    Row(
        Modifier.inked(fill, CircleShape, 1.5.dp).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = Theme.ink, modifier = Modifier.size(12.dp))
        Text(text, style = Theme.body(12f, FontWeight.SemiBold), maxLines = 1)
    }
}

/** Высота содержимого карточки блюда (меню и рецепты): все карточки в списках одной высоты. */
val DishCardContent = 96.dp
/** Размер картинки в карточке блюда. */
val DishCardImage = 74.dp

@Composable
fun TimeTag(minutes: Int) = Pill(Txt.minutes(minutes), icon = Icons.Outlined.Schedule)

/** Сегментированный выбор в стиле приложения: плашка выбранного пункта переезжает к новому, а не перекрашивается на месте. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selection: T, modifier: Modifier = Modifier, haptic: Boolean = true, compact: Boolean = false, onSelect: (T) -> Unit) {
    val n = options.size
    val sel = options.indexOfFirst { it.first == selection }
    // позиция плашки в «пунктах»: 0 — первый, n-1 — последний; дробная во время переезда
    val pos by animateFloatAsState(sel.coerceAtLeast(0).toFloat(), ru.weekmenu.app.ui.Motion.smooth(), label = "seg")
    val ink = Theme.ink; val onInk = Theme.onInk
    Row(
        modifier.fillMaxWidth().inked(Theme.paper, CircleShape, 2.dp)
            .drawBehind {
                if (sel < 0 || n == 0) return@drawBehind
                val pad = 2.dp.toPx(); val gap = 4.dp.toPx()
                val w = (size.width - pad * 2 - gap * (n - 1)) / n
                val h = size.height - pad * 2
                drawRoundRect(ink, topLeft = Offset(pad + pos * (w + gap), pad), size = Size(w, h), cornerRadius = CornerRadius(h / 2))
            }
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, (v, title) ->
            val on = v == selection
            // цвет подписи следует за плашкой: светлеет, когда плашка под ней
            val k = (1f - kotlin.math.abs(pos - i)).coerceIn(0f, 1f)
            Box(
                Modifier.weight(1f).heightIn(min = if (compact) 30.dp else 38.dp).clip(CircleShape)
                    .semantics { selected = on }
                    .clickable(role = Role.Tab) { if (v != selection && haptic) Haptics.play(Haptics.Kind.TICK); onSelect(v) },
                contentAlignment = Alignment.Center,
            ) {
                Text(title, style = Theme.body(if (compact) 13f else 14f, FontWeight.SemiBold, androidx.compose.ui.graphics.lerp(ink, onInk, if (sel < 0) 0f else k)),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp))
            }
        }
    }
}

/**
 * Строка с переключателем: заголовок, подсказка, справа тумблер в стиле приложения.
 * Нажимается вся строка, кружок переезжает, вибро — как у отметок (вкл/выкл).
 */
@Composable
fun ToggleRow(title: String, hint: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val pos by animateFloatAsState(if (checked) 1f else 0f, ru.weekmenu.app.ui.Motion.smooth(), label = "toggle")
    val track by animateColorAsState(if (checked) Theme.ink else Theme.paper, ru.weekmenu.app.ui.Motion.color, label = "track")
    val knob by animateColorAsState(if (checked) Theme.onInk else Theme.ink, ru.weekmenu.app.ui.Motion.color, label = "knob")
    Row(
        Modifier.fillMaxWidth().semantics { this.selected = checked }
            .pressable(role = Role.Switch, haptic = false) { Haptics.play(if (checked) Haptics.Kind.OFF else Haptics.Kind.ON); onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = Theme.body(15f, FontWeight.SemiBold))
            if (hint != null) Text(hint, style = Theme.small)
        }
        // рисуем целиком со сглаживанием: дорожка, обводка и кружок строго по центру с равными зазорами
        val edge = Theme.edge
        androidx.compose.foundation.Canvas(Modifier.size(52.dp, 32.dp)) {
            val sw = 2.dp.toPx()
            val r = size.height / 2
            // сначала тёмный «пятак» во весь размер, поверх — заливка внутри обводки:
            // так на внешнем краю сглаживаются только тёмные пиксели, без светлой каймы
            drawRoundRect(edge, cornerRadius = CornerRadius(r))
            drawRoundRect(track, topLeft = Offset(sw, sw), size = Size(size.width - sw * 2, size.height - sw * 2), cornerRadius = CornerRadius(r - sw))
            val gap = 4.dp.toPx()
            val kr = r - sw - gap
            val x0 = sw + gap + kr
            val x1 = size.width - sw - gap - kr
            drawCircle(knob, kr, Offset(x0 + (x1 - x0) * pos, size.height / 2))
        }
    }
}

/**
 * Заливка с чернильной обводкой без светлой каймы.
 * Обычные clip + background + border рисуют заливку до самого края, и её сглаженные пиксели
 * выглядывают из-под обводки. Здесь снаружи — сплошная форма цвета обводки, заливка — внутри с отступом
 * на толщину обводки, и содержимое обрезается по внутренней форме.
 * fill = null — только обводка (например, вокруг картинки).
 */
fun Modifier.inked(fill: Color?, shape: androidx.compose.ui.graphics.Shape, width: Dp, edge: Color = Theme.edge): Modifier =
    this.background(edge, shape).padding(width).clip(shape).let { if (fill != null) it.background(fill) else it }

/** Перенос чипов по строкам. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Flow(spacing: Dp = 8.dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(spacing), verticalArrangement = Arrangement.spacedBy(spacing)) { content() }
}

// ── Люди ──

@Composable
fun Avatar(name: String, index: Int, size: Dp = 34.dp) {
    val letter = name.trim().take(1).uppercase().ifEmpty { "?" }
    val fs = with(LocalDensity.current) { (size.toPx() * 0.45f).toSp() }
    Box(
        Modifier.size(size).inked(Theme.personColor(index), CircleShape, 2.dp),
        contentAlignment = Alignment.Center,
    ) { Text(letter, style = Theme.body(14f, FontWeight.ExtraBold).copy(fontSize = fs)) }
}

// ── Кольцо прогресса калорий ──

@Composable
fun Ring(fraction: Double, color: Color, size: Dp = 52.dp, content: @Composable () -> Unit = {}) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(fraction) { shown.animateTo(fraction.toFloat().coerceIn(0f, 1f), tween(700)) }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size - 8.dp)) {
            val sw = 7.dp.toPx()
            val inset = sw / 2
            val arc = Size(this.size.width - sw, this.size.height - sw)
            drawArc(Theme.ink.copy(alpha = 0.12f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(sw))
            drawArc(color, -90f, 360f * shown.value, false, Offset(inset, inset), arc, style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

// ── Заголовки, заметки ──

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = Theme.display(28f))
        if (subtitle != null) Text(subtitle, style = Theme.body(15.5f, color = Theme.inkSoft))
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text.uppercase(), style = Theme.body(12.5f, FontWeight.Bold, Theme.inkSoft).copy(letterSpacing = 0.6.sp), modifier = Modifier.fillMaxWidth())
}

@Composable
fun Note(text: String) {
    val shape = RoundedCornerShape(14.dp)
    Text(text, style = Theme.body(14f), modifier = Modifier.fillMaxWidth().inked(Theme.pink.copy(alpha = 0.6f), shape, 1.5.dp).padding(12.dp))
}

@Composable
fun SmallText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = Theme.small, modifier = modifier.fillMaxWidth())
}

/** Кнопка-вариант: заголовок, подсказка и необязательное значение справа. */
@Composable
fun OptionRow(
    title: String, subtitle: String? = null, selected: Boolean = false, disabled: Boolean = false,
    onClick: () -> Unit, trailing: @Composable RowScope.() -> Unit = {},
) {
    val fill by animateColorAsState(if (selected) Theme.selected else Theme.paper, ru.weekmenu.app.ui.Motion.color, label = "opt")
    val fg by animateColorAsState(Theme.fg(selected), ru.weekmenu.app.ui.Motion.color, label = "optFg")
    val soft by animateColorAsState(Theme.fgSoft(selected), ru.weekmenu.app.ui.Motion.color, label = "optSoft")
    Row(
        Modifier
            .semantics { this.selected = selected }
            .pressable(enabled = !disabled, onClick = onClick)
            .inkCard(fill, 18.dp, 14.dp, if (selected) 4.dp else 3.dp)
            .let { if (disabled) it.semantics { contentDescription = title } else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = Theme.body(16f, FontWeight.Bold, if (disabled) fg.copy(alpha = 0.45f) else fg))
            if (subtitle != null) Text(subtitle, style = Theme.body(13.5f, color = soft.copy(alpha = if (disabled) 0.45f else 1f)))
        }
        trailing()
    }
}

/** Нижняя закреплённая область с главной кнопкой. */
@Composable
fun BottomBar(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Theme.butter.copy(alpha = 0f), 0.35f to Theme.butter, 1f to Theme.butter))
            .navigationBarsPadding()
            .padding(start = Theme.gutter, end = Theme.gutter, top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.size(h))

@Composable
fun HGap(w: Dp) = Spacer(Modifier.width(w))

val RoundShape: Shape = RoundedCornerShape(14.dp)
val CardBorder get() = BorderStroke(1.5.dp, Theme.edge)
