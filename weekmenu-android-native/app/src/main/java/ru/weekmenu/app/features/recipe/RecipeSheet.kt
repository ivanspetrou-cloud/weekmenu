package ru.weekmenu.app.features.recipe

import androidx.compose.material.icons.filled.Lock
import androidx.compose.animation.core.VisibilityThreshold
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.material.icons.filled.PlayArrow
import ru.weekmenu.app.Sheet
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.core.Cuisine
import ru.weekmenu.app.core.DetailRenderer
import ru.weekmenu.app.core.Device
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.Planner
import ru.weekmenu.app.core.Recipe
import ru.weekmenu.app.core.RecipeDetail
import ru.weekmenu.app.core.RecipeDetails
import ru.weekmenu.app.core.Slot
import ru.weekmenu.app.core.StepRenderer
import ru.weekmenu.app.core.Txt
import ru.weekmenu.app.core.rnd
import ru.weekmenu.app.core.rndInt
import ru.weekmenu.app.core.t
import ru.weekmenu.app.features.shared.VoteButton
import ru.weekmenu.app.ui.Avatar
import ru.weekmenu.app.ui.DishImage
import ru.weekmenu.app.ui.Flow
import ru.weekmenu.app.ui.Note
import ru.weekmenu.app.ui.Pill
import ru.weekmenu.app.ui.SectionLabel
import ru.weekmenu.app.ui.Segmented
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.TimeTag
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.pressable
import kotlin.math.ceil

private const val PREFS = "weekmenu"
private const val DETAIL_KEY = "detailMode"

@Composable
fun RecipeSheet(env: AppEnv, recipeId: String, batchId: Int?, onClose: () -> Unit) {
    val r = env.catalog[recipeId] ?: return
    val ctx = LocalContext.current
    // пока рецепт открыт — экран не гаснет (если включено в настройках)
    val view = androidx.compose.ui.platform.LocalView.current
    val awake = ru.weekmenu.app.ui.Look.keepAwake
    androidx.compose.runtime.DisposableEffect(awake) {
        view.keepScreenOn = awake
        onDispose { view.keepScreenOn = false }
    }
    val st = env.state
    val pl = env.planner
    val batch = batchId?.let { id -> st.plan?.batches?.getOrNull(id) }
    var servings by rememberSaveable(recipeId, batchId) {
        mutableStateOf(if (batch != null) ceil(pl.servings(batch) * 2) / 2 else maxOf(1, st.people.size).toDouble())
    }
    var done by rememberSaveable(recipeId) { mutableStateOf(setOf<Int>()) }
    val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    var detailed by remember { mutableStateOf(prefs.getBoolean(DETAIL_KEY, true)) }
    val detail = remember(recipeId, Loc.lang) { RecipeDetails.detail(recipeId) }
    val timers = remember(recipeId) {
        StepTimers(ctx, r.name) { i -> env.vibrate(longArrayOf(0, 200, 120, 200)); env.toast(stepDone(i)) }
    }
    LaunchedEffect(timers) { while (true) { timers.tick(); delay(500) } }
    DisposableEffect(timers) { onDispose { timers.dispose() } }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(timers.askNotifications) {
        if (timers.askNotifications && android.os.Build.VERSION.SDK_INT >= 33) { timers.askNotifications = false; notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    fun amount(key: String, frac: Double): String {
        val a = r.ingredients.firstOrNull { it.k == key }
        return if (a == null || a.g <= 0) t("по вкусу") else pl.quantity(key, a.g * servings * frac).main
    }
    fun render(text: String, sentence: Boolean = true) = DetailRenderer.render(text, st.kitchen, servings, sentence, ::amount)
    fun toggleStep(i: Int) { done = if (i in done) done - i else done + i }

    // пошаговый режим заменяет содержимое шторки; отметки, таймеры и прокрутка рецепта сохраняются
    var cooking by rememberSaveable(recipeId) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    androidx.compose.animation.AnimatedContent(cooking, transitionSpec = { ru.weekmenu.app.ui.Motion.fadeThrough() }, label = "cook") { ck ->
    // готовка по шагам — всегда подробно и с картинками, что бы ни было выбрано для списка шагов
    if (ck) CookMode(env, r, detail, servings, done, timers, ::render, { i -> if (i !in done) done = done + i }) { cooking = false }
    else Column(Modifier.fillMaxSize().background(Theme.butter).verticalScroll(scroll)) {
        // квадрат, как сами рисунки, — блюдо целиком, без обрезанных краёв
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            DishImage(r.id, Modifier.fillMaxSize(), 0.dp)
            // полоска, за которую тянуть шторку, — прямо на картинке
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(42.dp, 5.dp).inked(Color.White.copy(alpha = 0.9f), CircleShape, 1.dp, Theme.edge.copy(alpha = 0.35f))
            )
            Box(
                Modifier.align(Alignment.TopEnd).padding(16.dp).size(40.dp).pressable(onClick = onClose).inked(Theme.paper, CircleShape, 2.dp).semantics { contentDescription = t("Закрыть") },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Close, null, tint = Theme.ink) }
        }
        Column(Modifier.padding(horizontal = Theme.gutter).padding(top = 16.dp, bottom = 30.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(r.name, style = Theme.display(26f))
            Text(r.desc, style = Theme.body(15.5f, color = Theme.inkSoft))
            Flow(6.dp) {
                Pill(r.satiety.title, Theme.satietyColor(r.satiety))
                if (!r.isTakeaway) TimeTag(r.time)
                Pill(Cuisine.title(r.cuisine))
                val m = pl.money(pl.costPortion(r), approx = true)
                Pill(if (r.isTakeaway) m else Txt.perServing(m), Theme.money)
                if (r.keeps > 0) Pill(Txt.keeps(r.keeps))
            }
            val missing = pl.missingDevices(r)
            if (missing.isNotEmpty()) Note(Txt.missing(missing.joinToString("; ") { op ->
                (StepRenderer.devices[op] ?: emptyList()).mapNotNull { Device.byId(it)?.nominative }.joinToString(Loc.pick(" или ", " or ", " oder "))
            }))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Macro(Loc.nf(r.kcal), t("ккал"), Theme.lemon, Modifier.weight(1f))
                Macro("${r.p}", t("белки, г"), Theme.sky, Modifier.weight(1f))
                Macro("${r.f}", t("жиры, г"), Theme.peach, Modifier.weight(1f))
                Macro("${r.c}", t("углев., г"), Theme.mint, Modifier.weight(1f))
            }
            // в подборку
            val inFolders = st.folders.filter { r.id in it.rids }
            ru.weekmenu.app.ui.SecondaryButton(
                if (inFolders.isEmpty()) t("В подборку") + (if (ru.weekmenu.app.core.Pro.active) "" else " · Pro") else t("В подборках") + ": " + inFolders.joinToString(", ") { it.name },
                icon = if (!ru.weekmenu.app.core.Pro.active) Icons.Filled.Lock else if (inFolders.isEmpty()) Icons.Outlined.BookmarkBorder else Icons.Filled.Bookmark,
            ) { env.pro { env.nav.open(Sheet.Collect(r.id)) } }
            if (!r.isTakeaway) SmallText(Txt.perBase(if (r.weight > 0) Planner.grams(r.weight.toDouble()) else null, pl.whoCant(r).map { it.name }))
            if (batch != null) Portions(env, r, batch)
            if (!ru.weekmenu.app.core.Pro.active && !env.catalog.isFree(r)) {
                LockedRecipe(env, batch?.id)
            } else if (r.isTakeaway) {
                Note(t("Это готовая еда из заведения — покупать продукты и готовить не нужно. Чтобы неделя осталась в норме по калориям, порции остальных блюд чуть меньше."))
            } else {
                Ingredients(env, r, servings, batch != null) { servings = (servings + it).coerceIn(0.5, 30.0) }
                // как готовить
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // переключатель компактный и с отступом от заголовка: длинные заголовки (Zubereitung) не прилипают к нему
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(t("Как готовить"), style = Theme.title(20f), modifier = Modifier.weight(1f), maxLines = 1)
                        if (detail != null) Segmented(
                            listOf(false to Loc.pick("Кратко", "Short", "Kurz"), true to Loc.pick("Подробно", "Detailed", "Ausführlich")), detailed,
                            Modifier.width(184.dp), compact = true,
                        ) { detailed = it; prefs.edit().putBoolean(DETAIL_KEY, it).apply() }
                    }
                    SmallText(t("Нажимай на шаг, когда он сделан, — так не собьёшься."))
                    ru.weekmenu.app.ui.SecondaryButton(t("Готовить по шагам") + if (ru.weekmenu.app.core.Pro.active) "" else " · Pro", icon = if (ru.weekmenu.app.core.Pro.active) Icons.Filled.PlayArrow else Icons.Filled.Lock) { env.pro { cooking = true } }
                    AnimatedContent(detailed && detail != null, transitionSpec = {
                        // старое гаснет быстро, новое проявляется чуть позже и подъезжает; высота меняется плавно
                        (fadeIn(tween(ru.weekmenu.app.ui.Motion.MEDIUM, delayMillis = 70, easing = ru.weekmenu.app.ui.Motion.EmphasizedDecelerate)) +
                            androidx.compose.animation.slideInVertically(tween(ru.weekmenu.app.ui.Motion.LONG, delayMillis = 70, easing = ru.weekmenu.app.ui.Motion.EmphasizedDecelerate)) { 40 }) togetherWith
                            fadeOut(tween(90, easing = ru.weekmenu.app.ui.Motion.EmphasizedAccelerate)) using androidx.compose.animation.SizeTransform(clip = false) { _, _ -> ru.weekmenu.app.ui.Motion.smooth(androidx.compose.ui.unit.IntSize.VisibilityThreshold) }
                    }, label = "mode") { det ->
                        if (det && detail != null) DetailedSteps(env, r, detail, servings, done, timers, ::render, ::toggleStep)
                        else ShortSteps(env, r, done, ::toggleStep)
                    }
                }
                val storage = when {
                    r.keeps >= 7 -> t("Храни в морозилке до месяца, вари сразу из замороженного.")
                    r.keeps > 0 -> Txt.storeFridge(r.keeps, StepRenderer.reheat(st.kitchen))
                    else -> null
                }
                if (storage != null) SmallText(storage)
            }
            val src = r.source
            if (src?.url != null && src.url.startsWith("https://")) {
                Text(buildAnnotatedString {
                    append(t("По мотивам рецепта") + " ")
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append(src.title ?: t("источник")) }
                    src.license?.let { append(" ($it)") }
                }, style = Theme.small, modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url))) }
                })
            }
            // оценки
            Column(Modifier.inkCard(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(if (st.people.size > 1) t("Кому нравится") else t("Оценка"))
                st.people.forEachIndexed { i, p ->
                    val v = st.vote(p.id, r.id)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar(p.name, i, 30.dp)
                        Text(p.name, style = Theme.body(15.5f, FontWeight.Bold), modifier = Modifier.weight(1f))
                        VoteButton(true, v == 1) { env.setVote(p.id, r.id, if (v == 1) 0 else 1) }
                        VoteButton(false, v == -1) { env.setVote(p.id, r.id, if (v == -1) 0 else -1) }
                    }
                }
            }
        }
    }
    }
}

private fun stepDone(i: Int) = Loc.pick("Шаг ${i + 1}: время вышло", "Step ${i + 1}: time’s up", "Schritt ${i + 1}: Zeit ist um")

@Composable
private fun Macro(v: String, label: String, c: Color, modifier: Modifier) {
    Column(modifier.inked(c, RoundedCornerShape(14.dp), 1.5.dp).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(v, style = Theme.body(20f, FontWeight.ExtraBold))
        Text(label, style = Theme.body(11.5f, FontWeight.SemiBold, Theme.inkSoft), maxLines = 1)
    }
}

/** «Кому сколько»: множитель, граммы готового и ккал каждому. */
@Composable
private fun Portions(env: AppEnv, r: Recipe, b: ru.weekmenu.app.core.Batch) {
    val st = env.state; val plan = st.plan ?: return; val pl = env.planner
    val ppl = pl.peopleOf(b)
    val slots = b.eat.map { it.s }.distinct()
    val tot = pl.servings(b)
    Column(Modifier.inkCard(Theme.lemon.copy(alpha = 0.35f)), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("Кому сколько"), style = Theme.title(17f), modifier = Modifier.weight(1f))
            if (r.weight > 0) Text(Txt.totalWeight(Planner.grams(r.weight * tot), b.eat.size), style = Theme.small)
        }
        ppl.forEach { p ->
            val seen = mutableListOf<Double>()
            var parts = mutableListOf<String>()
            for (s in slots) {
                val m = pl.mult(p, r, s, plan)
                if (m in seen) continue
                seen += m
                var txt = Txt.portion(m)
                if (r.weight > 0) txt += " · ≈ " + Planner.grams(r.weight * m)
                txt += " · " + Txt.kcal(r.kcal * m)
                parts += txt
            }
            if (parts.size > 1) parts = parts.mapIndexed { i, s -> s + " (${slots[minOf(i, slots.lastIndex)].lower})" }.toMutableList()
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Avatar(p.name, st.people.indexOf(p), 28.dp)
                Text(p.name, style = Theme.body(15f, FontWeight.Bold), modifier = Modifier.widthIn(min = 50.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { parts.forEach { Text(it, style = Theme.body(14f, FontWeight.SemiBold)) } }
            }
        }
        if (!r.isTakeaway) {
            val split = ppl.joinToString(", ") { p ->
                val share = b.eat.sumOf { pl.mult(p, r, it.s, plan) } / maxOf(0.01, tot) * 100
                "${p.name} ${share.rndInt()} %"
            }
            SmallText(Txt.weighHint(split))
        }
    }
}

@Composable
private fun Ingredients(env: AppEnv, r: Recipe, servings: Double, inPlan: Boolean, change: (Double) -> Unit) {
    val pl = env.planner
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t("Ингредиенты"), style = Theme.title(20f))
        Row(
            Modifier.fillMaxWidth().inked(Theme.paper, RoundedCornerShape(18.dp), 2.dp)
                .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(t("Сколько порций"), style = Theme.body(16f, FontWeight.Bold))
                Text(if (inPlan) t("как в плане — всем на все приёмы") else t("граммы ниже пересчитаются"), style = Theme.small)
            }
            Row(Modifier.inked(Theme.butter, CircleShape, 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp, 38.dp).clip(CircleShape).pressable { change(-0.5) }.semantics { contentDescription = t("Меньше порций") },
                    contentAlignment = Alignment.Center) { Icon(Icons.Filled.Remove, null, tint = Theme.ink) }
                AnimatedContent(servings, label = "sv") { Text(Loc.dec(it), style = Theme.body(17f, FontWeight.ExtraBold), modifier = Modifier.widthIn(min = 40.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                Box(Modifier.size(40.dp, 38.dp).clip(CircleShape).pressable { change(0.5) }.semantics { contentDescription = t("Больше порций") },
                    contentAlignment = Alignment.Center) { Icon(Icons.Filled.Add, null, tint = Theme.ink) }
            }
        }
        Column(Modifier.inkCard(radius = 18.dp, padding = 12.dp, shadow = 3.dp)) {
            r.ingredients.forEachIndexed { i, a ->
                val q = if (a.g > 0) pl.quantity(a.k, a.g * servings) else null
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(env.catalog.ingredientName(a.k), style = Theme.body(15f), modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(q?.main ?: t("по вкусу"), style = Theme.body(15f, FontWeight.Bold))
                        q?.extra?.let { Text(it, style = Theme.body(12f, color = Theme.inkSoft)) }
                    }
                }
                if (i < r.ingredients.lastIndex) HorizontalDivider(color = Theme.line)
            }
        }
    }
}

/** Номер шага в кружке; во время таймера вокруг него заполняется красное кольцо. */
@Composable
fun StepNumber(n: Int, done: Boolean, progress: Float) {
    val fill by animateColorAsState(if (done) Theme.leaf else Theme.ink, ru.weekmenu.app.ui.Motion.color, label = "num")
    val p by animateFloatAsState(progress, tween(500), label = "ring")
    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
        if (p > 0f && !done) Canvas(Modifier.size(34.dp)) {
            val sw = 3.dp.toPx()
            drawArc(Theme.ink.copy(alpha = 0.12f), 0f, 360f, false, style = Stroke(sw), topLeft = androidx.compose.ui.geometry.Offset(sw / 2, sw / 2),
                size = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw))
            drawArc(Theme.cherry, -90f, 360f * p, false, style = Stroke(sw, cap = StrokeCap.Round), topLeft = androidx.compose.ui.geometry.Offset(sw / 2, sw / 2),
                size = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw))
        }
        Box(Modifier.size(26.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
            if (done) Icon(Icons.Filled.Check, null, tint = Theme.onLeaf, modifier = Modifier.size(15.dp))
            else Text("$n", style = Theme.body(13f, FontWeight.ExtraBold, Theme.onInk))
        }
    }
}

/**
 * Значок слева от текста — по центру первой строки этого текста, а не «на глаз» отступом.
 * Высота блока равна высоте строки, значок крупнее строки выступает поровну вверх и вниз.
 */
@Composable
fun LineLead(textSize: Float, width: androidx.compose.ui.unit.Dp, top: androidx.compose.ui.unit.Dp = 0.dp, content: @Composable () -> Unit) {
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val line = with(dens) { (textSize * 1.35f).sp.toDp() }
    // у строки шрифта снизу запас больше, чем сверху: середина букв выше середины строки — поднимаем значок на эту разницу
    val optical = with(dens) { (textSize * 0.055f).sp.toDp() }
    Box(
        Modifier.padding(top = top).width(width).height(line).offset(y = -optical).wrapContentHeight(unbounded = true),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * Строка «значок + текст»: центр значка ставится на середину строчных букв первой строки
 * (базовая линия минус половина высоты строчных), а не на глаз отступом сверху.
 */
@Composable
fun LeadRow(textSize: Float, gap: androidx.compose.ui.unit.Dp, lead: @Composable () -> Unit, text: @Composable (Modifier) -> Unit) {
    val half = with(androidx.compose.ui.platform.LocalDensity.current) { (textSize * 0.265f).sp.roundToPx() }
    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        Box(Modifier.alignBy { it.measuredHeight / 2 + half }) { lead() }
        text(Modifier.weight(1f).alignByBaseline())
    }
}

/** Текст с выделенными количествами: «залей **200 мл** воды». */
@Composable
fun RichText(rendered: DetailRenderer.Rendered, size: Float = 15.5f, color: Color = Theme.ink, italic: Boolean = false, strike: Boolean = false, modifier: Modifier = Modifier) {
    Text(buildAnnotatedString {
        rendered.segments.forEach { s ->
            if (s.amount) withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Theme.cherry)) { append(s.text) } else append(s.text)
        }
    }, style = Theme.body(size, color = color).copy(fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        textDecoration = if (strike) TextDecoration.LineThrough else null), modifier = modifier)
}

@Composable
private fun ShortSteps(env: AppEnv, r: Recipe, done: Set<Int>, toggle: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        r.steps.forEachIndexed { i, s ->
            val st = StepRenderer.render(s, env.state.kitchen)
            val isDone = i in done
            Row(Modifier.fillMaxWidth().alpha(if (isDone) 0.5f else 1f).semantics { selected = isDone }.clip(RoundedCornerShape(12.dp)).clickable { ru.weekmenu.app.ui.Haptics.play(if (i in done) ru.weekmenu.app.ui.Haptics.Kind.OFF else ru.weekmenu.app.ui.Haptics.Kind.ON); toggle(i) }.padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LineLead(15.5f, 34.dp) { StepNumber(i + 1, isDone, 0f) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(st.text, style = Theme.body(15.5f).copy(textDecoration = if (isDone) TextDecoration.LineThrough else null))
                    if (st.substitutions.isNotEmpty()) Flow(5.dp) { st.substitutions.forEach { Pill(it, Theme.sky) } }
                }
            }
        }
    }
}

/** Режим «Подробно»: подготовка, шаги с подшагами, огнём, признаками готовности и таймерами. */
@Composable
private fun DetailedSteps(
    env: AppEnv, r: Recipe, d: RecipeDetail, servings: Double, done: Set<Int>, timers: StepTimers,
    render: (String, Boolean) -> DetailRenderer.Rendered, toggle: (Int) -> Unit,
) {
    val pl = env.planner
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (d.prep.isNotEmpty()) Column(Modifier.inkCard(radius = 18.dp, padding = 14.dp, shadow = 3.dp)) {
            Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Loc.pick("Перед началом", "Before you start", "Vorbereitung"), style = Theme.title(16f), modifier = Modifier.weight(1f))
                Text("≈ " + Txt.minutes(maxOf(5, (d.prep.size * 2 + 2) / 5 * 5)), style = Theme.small)
            }
            d.prep.forEachIndexed { i, row ->
                val key = row.getOrElse(0) { "" }; val how = render(row.getOrElse(1) { "" }, true)
                Column(Modifier.padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (key.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(env.catalog.ingredientName(key), style = Theme.body(14.5f, FontWeight.Bold), modifier = Modifier.weight(1f))
                        val g = r.ingredients.firstOrNull { it.k == key }?.g ?: 0.0
                        if (g > 0) Text(pl.quantityText(key, g * servings), style = Theme.body(13.5f, FontWeight.ExtraBold, Theme.cherry))
                    }
                    RichText(how, 14f, if (key.isEmpty()) Theme.ink else Theme.inkSoft)
                }
                if (i < d.prep.lastIndex) HorizontalDivider(color = Theme.line)
            }
        }
        d.steps.forEachIndexed { i, s ->
            val main = RecipeDetail.withFire(render(s.t, true), s.fire)
            val subs = (s.sub ?: emptyList()).map { render(it, true) }
            val minutes = main.minutes + subs.sumOf { it.minutes }
            val isDone = i in done
            Row(Modifier.fillMaxWidth().alpha(if (isDone) 0.55f else 1f).semantics(mergeDescendants = true) { selected = isDone }
                .clip(RoundedCornerShape(12.dp)).clickable { ru.weekmenu.app.ui.Haptics.play(if (i in done) ru.weekmenu.app.ui.Haptics.Kind.OFF else ru.weekmenu.app.ui.Haptics.Kind.ON); toggle(i) }.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // номер стоит напротив первой строки действия, а не строки с посудой над ним
                var toolH by remember(i) { androidx.compose.runtime.mutableIntStateOf(0) }
                val toolTop = with(androidx.compose.ui.platform.LocalDensity.current) { if (s.tool != null && toolH > 0) toolH.toDp() + 7.dp else 0.dp }
                LineLead(15.5f, 34.dp, toolTop) { StepNumber(i + 1, isDone, timers.progress(i)) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    s.tool?.let { tool ->
                        Row(Modifier.onSizeChanged { toolH = it.height }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.SoupKitchen, null, tint = Theme.inkSoft, modifier = Modifier.size(15.dp))
                            Text(tool, style = Theme.body(13f, FontWeight.SemiBold, Theme.inkSoft).copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                        }
                    }
                    RichText(main, strike = isDone)
                    if (subs.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        subs.forEach { sub ->
                            LeadRow(15f, 8.dp, { Box(Modifier.size(5.dp).clip(CircleShape).background(Theme.ink)) }) { RichText(sub, 15f, modifier = it) }
                        }
                    }
                    val chips = main.substitutions + subs.flatMap { it.substitutions }
                    if (s.fire != null || minutes > 0 || chips.isNotEmpty()) Flow(6.dp) {
                        s.fire?.let { Pill(RecipeDetail.fireTitle(it), Theme.peach, Icons.Outlined.LocalFireDepartment) }
                        if (minutes > 0) TimerButton(timers, i, minutes)
                        chips.forEach { Pill(it, Theme.sky) }
                    }
                    s.ok?.let { ok ->
                        LeadRow(13.5f, 6.dp, { Icon(Icons.Filled.CheckCircle, null, tint = Theme.leaf, modifier = Modifier.size(15.dp)) }) {
                            RichText(render(ok, true), 13.5f, Theme.leaf, modifier = it)
                        }
                    }
                    s.warn?.let { warn ->
                        LeadRow(13.5f, 6.dp, { Icon(Icons.Outlined.ReportProblem, null, tint = Theme.cherry, modifier = Modifier.size(15.dp)) }) {
                            RichText(render(warn, true), 13.5f, Theme.cherry, modifier = it)
                        }
                    }
                    s.why?.let { RichText(render(it, true), 13.5f, Theme.inkSoft, italic = true) }
                    s.par?.let { RichText(render(it, true), 13.5f, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Theme.lilac).padding(horizontal = 10.dp, vertical = 7.dp)) }
                }
            }
        }
        d.fix?.let { Boxed(Loc.pick("Если что-то пошло не так", "If something goes wrong", "Wenn etwas schiefgeht"), render(it, true)) }
        d.swap?.let { Boxed(Loc.pick("Чем заменить", "Substitutes", "Ersatz"), render(it, true)) }
    }
}

@Composable
internal fun TimerButton(timers: StepTimers, i: Int, minutes: Int) {
    val running = timers.isRunning(i)
    val label = timers.remaining(i) ?: Loc.pick("Таймер ${Txt.minutes(minutes)}", "Timer ${Txt.minutes(minutes)}", "Timer ${Txt.minutes(minutes)}")
    Row(
        Modifier.pressable { timers.toggle(i, minutes, stepDone(i)) }.inked(if (running) Theme.lemon else Theme.sky, CircleShape, 1.5.dp).padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics { contentDescription = if (running) Loc.pick("Остановить таймер", "Stop timer", "Timer stoppen") else Loc.pick("Запустить таймер", "Start timer", "Timer starten") },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(if (running) Icons.Filled.Stop else Icons.Outlined.Timer, null, tint = Theme.ink, modifier = Modifier.size(14.dp))
        Text(label, style = Theme.body(12.5f, FontWeight.Bold).copy(fontFeatureSettings = "tnum"))
    }
}

@Composable
private fun Boxed(title: String, text: DetailRenderer.Rendered) {
    Column(Modifier.fillMaxWidth().drawBehind {
        drawRoundRect(Theme.inkSoft, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
    }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = Theme.body(14.5f, FontWeight.Bold))
        RichText(text, 14f)
    }
}


/** Рецепт из Pro в бесплатной версии: продукты и шаги закрыты, можно открыть Pro или заменить блюдо. */
@Composable
private fun LockedRecipe(env: AppEnv, batchId: Int?) {
    Column(Modifier.fillMaxWidth().inkCard(Theme.lilac), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Lock, null, tint = Theme.ink, modifier = Modifier.size(22.dp))
            Text(t("Рецепт из Pro"), style = Theme.title(19f))
        }
        Text(t("Продукты и шаги этого блюда открываются в Pro. В бесплатной версии — 150 рецептов, и меню собирается из них."),
            style = Theme.body(14.5f, color = Theme.inkSoft))
        ru.weekmenu.app.ui.PrimaryButton(t("Открыть Pro"), Modifier.fillMaxWidth()) { env.nav.open(Sheet.Paywall) }
        if (batchId != null) ru.weekmenu.app.ui.SecondaryButton(t("Заменить блюдо"), Modifier.fillMaxWidth()) { env.nav.close(); env.nav.open(Sheet.Swap(batchId)) }
    }
}
