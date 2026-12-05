package ru.weekmenu.app.features.recipe

import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.core.DetailRenderer
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.Recipe
import ru.weekmenu.app.core.RecipeDetail
import ru.weekmenu.app.core.StepRenderer
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.CircleIconButton
import ru.weekmenu.app.ui.Flow
import ru.weekmenu.app.ui.Haptics
import ru.weekmenu.app.ui.Pill
import ru.weekmenu.app.ui.PrimaryButton
import ru.weekmenu.app.ui.Theme

/**
 * Готовка по шагам: один шаг на экран крупным шрифтом, листается свайпом или кнопками.
 * «Готово, дальше» отмечает шаг сделанным (как нажатие на шаг в рецепте) и открывает следующий.
 * Таймеры и отметки — общие с обычным видом рецепта.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CookMode(
    env: AppEnv, r: Recipe, d: RecipeDetail?, servings: Double, done: Set<Int>, timers: StepTimers,
    render: (String, Boolean) -> DetailRenderer.Rendered, markDone: (Int) -> Unit, onExit: () -> Unit,
) {
    val kitchen = env.state.kitchen
    val hasPrep = d != null && d.prep.isNotEmpty()
    val stepCount = d?.steps?.size ?: r.steps.size
    val pages = stepCount + if (hasPrep) 1 else 0
    // открываемся на первом несделанном шаге
    val firstUndone = (0 until stepCount).firstOrNull { it !in done }
    val first = if (done.isEmpty() || firstUndone == null) 0 else firstUndone + if (hasPrep) 1 else 0
    val pager = rememberPagerState(initialPage = first.coerceIn(0, maxOf(0, pages - 1))) { pages }
    val scope = rememberCoroutineScope()
    BackHandler { onExit() }

    fun stepOf(page: Int) = page - if (hasPrep) 1 else 0

    Column(Modifier.fillMaxWidth().fillMaxHeight().background(Theme.butter).navigationBarsPadding()) {
        // шапка: выйти, название, номер шага
        Row(Modifier.fillMaxWidth().padding(start = Theme.gutter, end = Theme.gutter, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(Icons.Filled.Close, t("Выйти из пошагового режима"), 40.dp) { onExit() }
            Text(r.name, style = Theme.body(15f, FontWeight.Bold, Theme.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            val s = stepOf(pager.currentPage)
            // номер шага прокручивается, как на табло: вперёд — снизу вверх, назад — сверху вниз
            androidx.compose.animation.AnimatedContent(s, transitionSpec = {
                val up = targetState > initialState
                (androidx.compose.animation.slideInVertically(tween(ru.weekmenu.app.ui.Motion.MEDIUM, easing = ru.weekmenu.app.ui.Motion.EmphasizedDecelerate)) { if (up) it else -it } + androidx.compose.animation.fadeIn(tween(ru.weekmenu.app.ui.Motion.MEDIUM))) togetherWith
                    (androidx.compose.animation.slideOutVertically(tween(ru.weekmenu.app.ui.Motion.SHORT, easing = ru.weekmenu.app.ui.Motion.EmphasizedAccelerate)) { if (up) -it else it } + androidx.compose.animation.fadeOut(tween(ru.weekmenu.app.ui.Motion.SHORT)))
            }, label = "stepNo") { v ->
                Text(if (v < 0) t("Подготовка") else "${v + 1} / $stepCount", style = Theme.body(14f, FontWeight.Bold, Theme.inkSoft).copy(fontFeatureSettings = "tnum"))
            }
        }
        // прогресс — где ты сейчас: до текущего шага включительно; назад — полоска укорачивается
        Row(Modifier.fillMaxWidth().padding(horizontal = Theme.gutter, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (i in 0 until stepCount) {
                val on = i <= stepOf(pager.currentPage)
                val c by animateColorAsState(if (on) Theme.cherry else Theme.ink.copy(alpha = 0.15f), ru.weekmenu.app.ui.Motion.color, label = "seg")
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(c))
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { page ->
            // уходящий шаг чуть уменьшается и бледнеет, приходящий — наоборот: листание ощущается объёмным
            val off = kotlin.math.abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
            Column(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - off * 0.45f; scaleX = 1f - off * 0.06f; scaleY = 1f - off * 0.06f }
                .verticalScroll(rememberScrollState()).padding(horizontal = Theme.gutter, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val i = stepOf(page)
                // картинки нарисованы по подробным шагам — в кратком режиме номера шагов другие
                if (i >= 0 && d != null) StepPicture(r.id, i)
                if (i < 0 && d != null) PrepPage(env, r, d, servings, render)
                else if (d != null) DetailedPage(d.steps[i], i, timers, render)
                else {
                    val st = StepRenderer.render(r.steps[i], kitchen)
                    Text(st.text, style = Theme.body(21f))
                    if (st.substitutions.isNotEmpty()) Flow(6.dp) { st.substitutions.forEach { Pill(it, Theme.sky) } }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        // кнопки
        val i = stepOf(pager.currentPage)
        val last = pager.currentPage == pages - 1
        Row(Modifier.fillMaxWidth().padding(start = Theme.gutter, end = Theme.gutter, top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // на первом экране «Назад» некуда — кнопка заметно приглушена
            PrimaryButton("← " + t("Назад"), Modifier.weight(0.38f).alpha(if (pager.currentPage > 0) 1f else 0.35f), color = Theme.paper, textColor = Theme.ink, enabled = pager.currentPage > 0) {
                scope.launch { pager.animateScrollToPage(pager.currentPage - 1, animationSpec = androidx.compose.animation.core.tween(ru.weekmenu.app.ui.Motion.LONG, easing = ru.weekmenu.app.ui.Motion.Emphasized)) }
            }
            val label = when {
                i < 0 -> t("Начать") + " →"
                last -> t("Готово")
                else -> t("Готово, дальше") + " →"
            }
            PrimaryButton(label, Modifier.weight(0.62f)) {
                if (i >= 0 && i !in done) { Haptics.play(Haptics.Kind.ON); markDone(i) }
                if (last) onExit() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1, animationSpec = androidx.compose.animation.core.tween(ru.weekmenu.app.ui.Motion.LONG, easing = ru.weekmenu.app.ui.Motion.Emphasized)) }
            }
        }
    }
}

@Composable
private fun PrepPage(env: AppEnv, r: Recipe, d: RecipeDetail, servings: Double, render: (String, Boolean) -> DetailRenderer.Rendered) {
    val pl = env.planner
    Text(Loc.pick("Перед началом", "Before you start", "Vorbereitung"), style = Theme.display(26f))
    d.prep.forEachIndexed { n, row ->
        val key = row.getOrElse(0) { "" }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (key.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(env.catalog.ingredientName(key), style = Theme.body(18f, FontWeight.Bold), modifier = Modifier.weight(1f))
                val g = r.ingredients.firstOrNull { it.k == key }?.g ?: 0.0
                if (g > 0) Text(pl.quantityText(key, g * servings), style = Theme.body(16f, FontWeight.ExtraBold, Theme.cherry))
            }
            RichText(render(row.getOrElse(1) { "" }, true), 17f, if (key.isEmpty()) Theme.ink else Theme.inkSoft)
        }
        if (n < d.prep.lastIndex) HorizontalDivider(color = Theme.line)
    }
}

@Composable
private fun DetailedPage(s: RecipeDetail.DStep, i: Int, timers: StepTimers, render: (String, Boolean) -> DetailRenderer.Rendered) {
    val main = RecipeDetail.withFire(render(s.t, true), s.fire)
    val subs = (s.sub ?: emptyList()).map { render(it, true) }
    val minutes = main.minutes + subs.sumOf { it.minutes }
    s.tool?.let { tool ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.SoupKitchen, null, tint = Theme.inkSoft, modifier = Modifier.size(18.dp))
            Text(tool, style = Theme.body(15f, FontWeight.SemiBold, Theme.inkSoft).copy(fontStyle = FontStyle.Italic))
        }
    }
    RichText(main, 22f)
    subs.forEach { sub -> LeadRow(19f, 10.dp, { Box(Modifier.size(6.dp).clip(CircleShape).background(Theme.ink)) }) { RichText(sub, 19f, modifier = it) } }
    val chips = main.substitutions + subs.flatMap { it.substitutions }
    if (s.fire != null || minutes > 0 || chips.isNotEmpty()) Flow(8.dp) {
        s.fire?.let { Pill(RecipeDetail.fireTitle(it), Theme.peach, Icons.Outlined.LocalFireDepartment) }
        if (minutes > 0) TimerButton(timers, i, minutes)
        chips.forEach { Pill(it, Theme.sky) }
    }
    s.ok?.let { ok -> LeadRow(17f, 8.dp, { Icon(Icons.Filled.CheckCircle, null, tint = Theme.leaf, modifier = Modifier.size(19.dp)) }) { RichText(render(ok, true), 17f, Theme.leaf, modifier = it) } }
    s.warn?.let { w -> LeadRow(17f, 8.dp, { Icon(Icons.Outlined.ReportProblem, null, tint = Theme.cherry, modifier = Modifier.size(19.dp)) }) { RichText(render(w, true), 17f, Theme.cherry, modifier = it) } }
    s.why?.let { RichText(render(it, true), 16f, Theme.inkSoft, italic = true) }
    s.par?.let { RichText(render(it, true), 16f, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Theme.lilac).padding(horizontal = 12.dp, vertical = 9.dp)) }
}

/** Картинка шага (assets/steps/<рецепт>-<номер>.webp), если она есть. */
@Composable
private fun StepPicture(rid: String, i: Int) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val img = androidx.compose.runtime.remember(rid, i) {
        runCatching { ctx.assets.open("steps/$rid-${i + 1}.webp").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap() }.getOrNull()
    } ?: return
    val shape = RoundedCornerShape(22.dp)
    androidx.compose.foundation.Image(img, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).inked(null, shape, 2.dp))
}
