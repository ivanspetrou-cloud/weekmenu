package ru.weekmenu.app.features.main

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.Sheet
import ru.weekmenu.app.core.DateUtil
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.MenuVariant
import ru.weekmenu.app.core.Slot
import ru.weekmenu.app.core.Txt
import ru.weekmenu.app.core.rndInt
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.Avatar
import ru.weekmenu.app.ui.DishImage
import ru.weekmenu.app.ui.Flow
import ru.weekmenu.app.ui.LinkButton
import ru.weekmenu.app.ui.Ring
import ru.weekmenu.app.ui.SectionLabel
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.TimeTag
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.pressable
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun MenuTab(env: AppEnv) {
    val plan = env.state.plan ?: return
    val pl = env.planner
    var today by remember { mutableStateOf(DateUtil.todayISO) }
    val todayIndex = DateUtil.todayIndex(plan.start).let { if (today.isNotEmpty()) it else it }
    // выбранный день хранится в навигации, а не в экране: вкладка при переключении пересоздаётся,
    // и раньше на кадр показывался понедельник, потом прыгало на сегодня. Новый план или новая дата — снова сегодня.
    val dayKey = "${plan.key}|${plan.start}|$today"
    val day = env.nav.menuDay?.takeIf { it.first == dayKey }?.second ?: (if (todayIndex in 0..6) todayIndex else 0)
    // жест листания живёт дольше одного кадра — берём текущие значения, а не те, что были при его создании
    val curDay = androidx.compose.runtime.rememberUpdatedState(day)
    val curKey = androidx.compose.runtime.rememberUpdatedState(dayKey)

    // дни — страницы: свайп ведёт содержимое за пальцем, нажатие на день пролистывает к нему
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = day) { 7 }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // остановились на странице — это и есть выбранный день
    LaunchedEffect(pager) {
        androidx.compose.runtime.snapshotFlow { pager.settledPage }.collect { if (it != curDay.value) env.nav.menuDay = curKey.value to it }
    }
    // день сменился не листанием (новый план, наступило завтра) — встать на него без анимации
    LaunchedEffect(day) { if (!pager.isScrollInProgress && pager.settledPage != day) pager.scrollToPage(day) }
    // куда едет плашка: целевая страница во время пролистывания
    val sel = pager.targetPage

    // при возврате в приложение проверяем дату снова
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { today = DateUtil.todayISO } }

    val cookDays = plan.batches.filter { (env.catalog[it.rid]?.time ?: 0) > 6 && env.catalog[it.rid]?.isTakeaway != true }.map { it.cookDay }.toSet()
    fun date(i: Int): LocalDate = DateUtil.date(plan.start, i)
    // картинки всей недели — заранее, в фоне: при смене дня ничего не разжимается в кадре перехода
    ru.weekmenu.app.ui.PrefetchDishImages(remember(plan) { plan.batches.map { it.rid }.distinct() }, small = true)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // всё, кроме страниц дней, — с полями по краям; страницы — во всю ширину, чтобы уезжать за край экрана
      Column(Modifier.padding(horizontal = Theme.gutter), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MenuVariant.of(plan.key)?.let { v ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(Txt.variantName(v.title), style = Theme.small)
                LinkButton(t("Пересобрать")) { env.nav.rebuild() }
            }
        }
        // неделя закончилась или ещё не началась
        if (todayIndex > 6) {
            Column(Modifier.inkCard(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(Loc.pick("Неделя этого меню закончилась. Соберём новое?", "This menu’s week is over. Build a new one?", "Die Woche dieses Menüs ist vorbei. Ein neues erstellen?"),
                    style = Theme.body(15f, FontWeight.Bold))
                val now = LocalDate.now(); val mon = DateUtil.nextMonday()
                val opts = buildList {
                    add(DateUtil.iso(now) to Txt.startOption(2, now))
                    if (mon != now) add(DateUtil.iso(mon) to Txt.startOption(0, mon))
                }
                Flow {
                    opts.forEach { (iso, title) ->
                        Text(title, style = Theme.body(14f, FontWeight.SemiBold),
                            modifier = Modifier.pressable {
                                env.nav.menuDay = null
                                env.update { it.copy(prefs = it.prefs.copy(start = iso)) }
                                env.nav.rebuild()
                            }.inked(Theme.lemon, CircleShape, 1.5.dp).padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
        } else if (todayIndex < 0) {
            SmallText(Loc.pick("Меню ещё не началось — первый день впереди.", "This menu hasn’t started yet — day one is ahead.", "Dieses Menü hat noch nicht begonnen — der erste Tag liegt noch vor dir."))
        }
        // дни недели: плашка выбранного дня одна и переезжает к нажатому, вытягиваясь в пути, как на нижней панели
        // положение плашки — непрерывное положение листания: при свайпе она едет вместе с пальцем
        val pos = pager.currentPage + pager.currentPageOffsetFraction
        val lead by androidx.compose.animation.core.animateFloatAsState(pos,
            androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 700f), label = "dayLead")
        val trail by androidx.compose.animation.core.animateFloatAsState(pos,
            androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 260f), label = "dayTrail")
        val left = minOf(lead, trail); val right = maxOf(lead, trail) + 1f
        val pillColor by animateColorAsState(if (sel == todayIndex) Theme.cherry else Theme.ink, ru.weekmenu.app.ui.Motion.color, label = "dayPill")
        val paper = Theme.paper; val edge = Theme.edge; val cherry = Theme.cherry
        // карточки дней и плашка рисуются одним слоем: обводка — сплошная форма, заливка — внутри с отступом на толщину обводки
        Row(Modifier.drawBehind {
            val gap = 6.dp.toPx(); val n = 7
            val w = (size.width - gap * (n - 1)) / n
            val rr = 14.dp.toPx()
            fun card(x: Float, width: Float, stroke: Float, line: Color, fill: Color) {
                drawRoundRect(line, topLeft = androidx.compose.ui.geometry.Offset(x, 0f), size = androidx.compose.ui.geometry.Size(width, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(rr))
                drawRoundRect(fill, topLeft = androidx.compose.ui.geometry.Offset(x + stroke, stroke), size = androidx.compose.ui.geometry.Size(width - stroke * 2, size.height - stroke * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(rr - stroke))
            }
            for (k in 0 until n) {
                val today = k == todayIndex
                card(k * (w + gap), w, (if (today) 2.5.dp else 1.5.dp).toPx(), if (today) cherry else edge, paper)
            }
            val x0 = left * (w + gap); val x1 = right * (w + gap) - gap
            card(x0, x1 - x0, 1.5.dp.toPx(), edge, pillColor)
        }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until 7) {
                val d = date(i); val on = sel == i; val isToday = todayIndex == i
                // насколько плашка сейчас под этим днём: 1 — целиком, 0 — нет
                val k = (minOf(right, i + 1f) - maxOf(left, i.toFloat())).coerceIn(0f, 1f)  // какая доля пункта под плашкой
                val shape = RoundedCornerShape(14.dp)
                val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val pressed by src.collectIsPressedAsState()
                val press by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.92f else 1f,
                    if (pressed) ru.weekmenu.app.ui.Motion.snappy() else ru.weekmenu.app.ui.Motion.release(), label = "dayPress")
                val weekday = androidx.compose.ui.graphics.lerp(Theme.ink, Theme.onInk, k)
                val num = androidx.compose.ui.graphics.lerp(if (isToday) Theme.cherry else Theme.ink, Theme.onInk, k)
                Column(
                    Modifier.weight(1f).graphicsLayer { scaleX = press; scaleY = press }
                        .semantics { selected = on; contentDescription = Txt.dayTitle(d) + if (isToday) ", " + Loc.pick("сегодня", "today", "heute") else "" }
                        .clickable(src, indication = null, role = Role.Tab) {
                            if (!on) ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.TICK)
                            scope.launch { pager.animateScrollToPage(i, animationSpec = androidx.compose.animation.core.tween(ru.weekmenu.app.ui.Motion.LONG, easing = ru.weekmenu.app.ui.Motion.Emphasized)) }
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(Loc.weekdayShort(d), style = Theme.body(12.5f, FontWeight.Bold, weekday))
                    Text("${d.dayOfMonth}", style = Theme.body(17f, FontWeight.ExtraBold, num))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(if (i in cookDays) androidx.compose.ui.graphics.lerp(Theme.cherry, Theme.lemon, k) else Color.Transparent))
                }
            }
        }
      }
        // соседние дни собраны заранее — при листании ничего не строится в кадре
        androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, beyondViewportPageCount = 1) { d ->
            Column(Modifier.padding(horizontal = Theme.gutter), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(Txt.dayTitle(date(d)), style = Theme.title(22f))
                // итоги дня: по двое в ряд, между колонками и рядами — тонкие линии;
                // один человек — во всю ширину, нечётный последний — в левой колонке
                val totals = pl.dayTotals(plan, d)
                Column(Modifier.inkCard(padding = 0.dp)) {
                    totals.chunked(2).forEachIndexed { ri, pair ->
                        if (ri > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.5.dp).background(Theme.line))
                        Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                            pair.forEachIndexed { ci, tot ->
                                if (ci > 0) Box(Modifier.padding(vertical = 14.dp).width(1.5.dp).fillMaxHeight().background(Theme.line))
                                DayPerson(tot, env.state.people.indexOf(tot.person), Modifier.weight(1f)) { env.nav.open(ru.weekmenu.app.Sheet.Paywall) }
                            }
                            if (pair.size == 1 && totals.size > 1) Box(Modifier.weight(1f))
                        }
                    }
                }
                Slot.entries.forEach { s ->
                    val ids = plan.ids(d, s)
                    val rows = ids.mapNotNull { id -> plan.batches.getOrNull(id)?.let { b -> env.catalog[b.rid]?.let { b to it } } }
                    if (rows.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(s.title)
                        rows.forEach { (b, r) ->
                            val note = when {
                                r.isTakeaway -> Txt.takeaway(pl.money(pl.costPortion(r), approx = true))
                                b.cookDay < d -> Txt.cookedOn(date(b.cookDay))
                                b.eat.size > 1 -> Txt.cookOnceFor(b.eat.size)
                                else -> null
                            }
                            MealCard(env, b.id, r, note, pl.peopleOf(b).map { p ->
                                Triple(p, env.state.people.indexOf(p), (r.kcal * pl.mult(p, r, s, plan)).rndInt())
                            })
                        }
                    }
                }
                SmallText(t("Калории в кружках — сколько съест каждый за день с учётом своей порции."))
            }
        }
    }
}

@Composable
private fun MealCard(env: AppEnv, batchId: Int, r: ru.weekmenu.app.core.Recipe, note: String?, portions: List<Triple<ru.weekmenu.app.core.Person, Int, Int>>) {
    Row(
        Modifier.pressable { env.nav.open(Sheet.Recipe(r.id, batchId)) }.inkCard(radius = 18.dp, padding = 10.dp, shadow = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(ru.weekmenu.app.ui.DishCardImage).inked(null, RoundedCornerShape(14.dp), 1.5.dp)) { DishImage(r.id, Modifier.size(ru.weekmenu.app.ui.DishCardImage), 14.dp, small = true) }
        // та же высота, что у карточек в «Рецептах»: название, порции по людям, строка «время · пометка»
        Column(Modifier.weight(1f).heightIn(min = ru.weekmenu.app.ui.DishCardContent), verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            Text(r.name, style = Theme.body(15.5f, FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            // двоим — «477 ккал», троим и больше — только числа, чтобы влезало в строку
            val compact = portions.size > 2
            Flow(5.dp) {
                portions.forEach { (p, i, kcal) ->
                    Row(Modifier.inked(Theme.butter, CircleShape, 1.dp).padding(start = 2.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Avatar(p.name, i, 18.dp)
                        Text(if (compact) Loc.nf(kcal) else Txt.kcal(kcal), style = Theme.body(12f, FontWeight.SemiBold))
                    }
                }
            }
            val time = if (r.isTakeaway) null else Txt.minutes(r.time)
            val line = listOfNotNull(time, note).joinToString(" · ")
            if (line.isNotEmpty()) Text(buildAnnotatedString {
                if (time != null) append(time)
                if (note != null) {
                    if (time != null) append(" · ")
                    withStyle(SpanStyle(color = Theme.leaf)) { append(note) }
                }
            }, style = Theme.body(12.5f, FontWeight.SemiBold, Theme.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ru.weekmenu.app.ui.CircleIconButton(Icons.AutoMirrored.Filled.CompareArrows, t("Заменить блюдо"), 40.dp, Theme.lemon) { env.nav.open(Sheet.Swap(batchId)) }
    }
}

/** Итог дня одного человека: имя, калории крупно, норма, БЖУ. Если день далеко от нормы — норма красным. */
@Composable
private fun DayPerson(tot: ru.weekmenu.app.core.DayTotal, idx: Int, modifier: Modifier, onLocked: () -> Unit) {
    val fr = tot.kcal.toDouble() / maxOf(1, tot.target)
    val ok = abs(1 - fr) <= 0.08
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Avatar(tot.person.name, idx, 26.dp)
            Text(tot.person.name, style = Theme.body(14.5f, FontWeight.SemiBold), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        Text(Loc.nf(tot.kcal), style = Theme.body(28f, FontWeight.ExtraBold), modifier = Modifier.padding(top = 6.dp))
        Text(Txt.ofKcal(tot.target), style = Theme.small.copy(color = if (ok) Theme.inkSoft else Theme.cherry))
        // белки, жиры, углеводы за день — в Pro; в бесплатной версии — подсказка с замочком
        if (ru.weekmenu.app.core.Pro.active) Text("${t("Б")} ${tot.protein} · ${t("Ж")} ${tot.fat} · ${t("У")} ${tot.carbs}",
            style = Theme.body(13.5f, FontWeight.SemiBold, Theme.inkSoft), modifier = Modifier.padding(top = 6.dp), maxLines = 1)
        else Row(Modifier.padding(top = 6.dp).then(Modifier.pressable(onClick = onLocked)), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Lock, null, tint = Theme.inkSoft, modifier = Modifier.size(14.dp))
            Text("${t("Б")} · ${t("Ж")} · ${t("У")} · Pro", style = Theme.body(13.5f, FontWeight.SemiBold, Theme.inkSoft), maxLines = 1)
        }
    }
}
