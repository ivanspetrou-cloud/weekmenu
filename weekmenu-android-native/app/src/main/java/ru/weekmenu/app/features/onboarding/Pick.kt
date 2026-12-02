package ru.weekmenu.app.features.onboarding

import ru.weekmenu.app.core.Loc
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.Job
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.Sheet
import ru.weekmenu.app.core.Recipe
import ru.weekmenu.app.core.Satiety
import ru.weekmenu.app.core.Step
import ru.weekmenu.app.core.Txt
import ru.weekmenu.app.core.t
import ru.weekmenu.app.features.shared.RecipeFilter
import ru.weekmenu.app.features.shared.RecipeRow
import ru.weekmenu.app.features.shared.VoterBar
import ru.weekmenu.app.ui.BottomBar
import ru.weekmenu.app.ui.Chip
import ru.weekmenu.app.ui.DishImage
import ru.weekmenu.app.ui.Flow
import ru.weekmenu.app.ui.Pill
import ru.weekmenu.app.ui.PrimaryButton
import ru.weekmenu.app.ui.SectionLabel
import ru.weekmenu.app.ui.Segmented
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.TimeTag
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.pressable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Выбор блюд: каждый по очереди отмечает, что хочет (свайп вправо) и что нет (влево). */
class PickState(private val env: AppEnv) {
    enum class Mode { DECK, LIST }

    // кто сейчас оценивает; если этого человека удалили — первый из оставшихся
    // (иначе колода показывалась одному, а оценки писались удалённому, и карточка «возвращалась»)
    private var picked by mutableStateOf(env.state.people.firstOrNull()?.id ?: "")
    var voter: String
        get() = env.state.people.firstOrNull { it.id == picked }?.id ?: env.state.people.firstOrNull()?.id ?: ""
        set(v) { picked = v }
    var filter by mutableStateOf(RecipeFilter.ALL)
    var satiety by mutableStateOf<Satiety?>(null)
    var mode by mutableStateOf(Mode.DECK)

    private data class Undo(val pid: String, val rid: String, val prev: Int)
    private val undoStack = ArrayDeque<Undo>()
    var canUndo by mutableStateOf(false)
        private set

    val people get() = env.state.people
    val twoOrMore get() = people.size > 1
    val currentVoter get() = people.firstOrNull { it.id == voter } ?: people.firstOrNull()
    val hasFilters get() = filter != RecipeFilter.ALL || satiety != null
    private val base get() = env.planner.available(ignoreVotes = true)

    fun likeCount(pid: String) = (env.state.votes[pid] ?: emptyMap()).values.count { it == 1 }

    /** Колода: ещё не оценённое этим человеком и то, что он вообще ест; сначала — что понравилось другим. */
    fun deck(): List<Recipe> {
        val me = currentVoter ?: return emptyList()
        val pl = env.planner
        val others = people.filter { it.id != me.id }.map { it.id }
        val list = RecipeFilter.apply(base, filter, satiety, "", me.id, pl).filter { pl.vote(me.id, it.id) == 0 && pl.okFor(it, me) }
        fun liked(r: Recipe) = if (others.any { pl.vote(it, r.id) == 1 }) 1 else 0
        fun hash(s: String): UInt {
            var x = 2_166_136_261u
            for (ch in s) { x = x xor (ch.code.toUInt() and 0xFFFFu); x *= 16_777_619u }
            return x
        }
        return list.sortedWith(compareByDescending<Recipe> { liked(it) }.thenBy { hash(it.id + me.id) })
    }

    fun list() = RecipeFilter.apply(base, filter, satiety, "", voter, env.planner)

    /** Счётчик на кнопке «Собрать меню». */
    fun counter(): String {
        val pl = env.planner
        val av = base
        if (twoOrMore) { val n = av.count { pl.isMatch(it) }; return if (n > 0) Txt.matches(n) else "" }
        val n = av.count { pl.vote(voter, it.id) == 1 }
        return if (n > 0) Txt.dishes(n) else ""
    }

    /** Оценка из колоды — с возможностью вернуть. */
    fun swipe(rid: String, like: Boolean) {
        undoStack.addLast(Undo(voter, rid, env.state.vote(voter, rid)))
        if (undoStack.size > 30) undoStack.removeFirst()
        canUndo = true
        env.setVote(voter, rid, if (like) 1 else -1)
    }

    /** Возвращает id карточки, которую вернули (чтобы колода показала, как она прилетает обратно). */
    fun undo(): String? {
        val u = undoStack.removeLastOrNull() ?: return null
        canUndo = undoStack.isNotEmpty()
        voter = u.pid
        env.setVote(u.pid, u.rid, u.prev)
        return u.rid
    }

    fun vote(rid: String, v: Int) = env.setVote(voter, rid, v)

    /** Какую карточку вернёт «вернуть». */
    fun undoTarget(): String? = undoStack.lastOrNull()?.rid
}

@Composable
fun PickScreen(env: AppEnv, pick: PickState, header: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Theme.butter)) {
        Box {
            header()
            Box(Modifier.align(Alignment.BottomEnd).padding(end = Theme.gutter, bottom = 4.dp)) {
                Box(
                    Modifier.size(44.dp).pressable { env.nav.open(Sheet.PickFilters) }.clip(CircleShape)
                        .background(if (pick.hasFilters) Theme.lemon else Theme.paper).border(2.dp, Theme.edge, CircleShape)
                        .semantics { contentDescription = t("Фильтры") },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.FilterList, null, tint = Theme.ink) }
            }
        }
        Column(Modifier.padding(horizontal = Theme.gutter).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(t("Что хочется?"), style = Theme.display(26f))
            if (pick.twoOrMore) VoterBar(pick.people, pick.voter, pick::likeCount) { ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.TICK); pick.voter = it }
        }
        Box(Modifier.weight(1f)) {
            if (pick.mode == PickState.Mode.DECK) Deck(env, pick) else {
                val items = pick.list()
                LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Theme.gutter, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (items.isEmpty()) item { SmallText(t("Здесь пусто. Попробуй другой фильтр."), Modifier.padding(top = 30.dp)) }
                    items(items, key = { it.id }) { r ->
                        RecipeRow(r, env.planner, pick.voter, onOpen = { env.nav.open(Sheet.Recipe(r.id)) }, onVote = { pick.vote(r.id, it) })
                    }
                }
            }
        }
        BottomBar {
            val c = pick.counter()
            if (env.nav.browsing) PrimaryButton(if (c.isEmpty()) Loc.pick("Готово", "Done", "Fertig") else Loc.pick("Готово", "Done", "Fertig") + "  ·  " + c) { env.nav.showMain() }
            else PrimaryButton(if (c.isEmpty()) t("Собрать меню") else t("Собрать меню") + "  ·  " + c) { env.nav.go(Step.VARIANTS) }
        }
    }
}

/** Карточка, которую уже бросили: летит отдельным слоем, и пересчёт колоды её больше не касается. */
private class Flyer(val recipe: Recipe, val like: Boolean, x: Float, y: Float) {
    val x = Animatable(x)
    val y = Animatable(y)
}

/** Глубина карточки в стопке (0 — верхняя). Меняется плавно и с того места, где карточка сейчас нарисована. */
private class Depth(v: Float) {
    var v by mutableFloatStateOf(v)
}

/**
 * Колода карточек: свайп вправо — хочу, влево — нет.
 *
 * Как устроено (чтобы ничего не прыгало):
 *  - брошенная карточка сразу уходит из стопки в отдельный слой «улетающих» и летит до конца сама;
 *  - стопка сдвигается на ступень в момент броска, плавно, от того положения, где была во время свайпа;
 *  - оценка записывается, когда карточка уже за экраном, — на картинку это не влияет:
 *    улетевшая карточка к этому времени уже исключена из стопки.
 * Все смещения читаются только при отрисовке (graphicsLayer), поэтому кадр свайпа ничего не пересобирает.
 */
@Composable
private fun Deck(env: AppEnv, pick: PickState) {
    val deck by remember(pick) { derivedStateOf { pick.deck() } }
    val flyers = remember { mutableStateListOf<Flyer>() }
    val shown by remember(pick) {
        derivedStateOf {
            val away = flyers.mapTo(HashSet()) { it.recipe.id }
            deck.asSequence().filter { it.id !in away }.take(3).toList()
        }
    }
    // картинки следующих карточек разжимаем заранее в фоне
    ru.weekmenu.app.ui.PrefetchDishImages(deck.take(8).map { it.id })

    val scope = rememberCoroutineScope()
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val back = remember { arrayOfNulls<Job>(1) }
    val depths = remember { HashMap<String, Depth>() }
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val density = LocalDensity.current
    val threshold = with(density) { 100.dp.toPx() }
    val tiltPx = with(density) { 16.dp.toPx() }
    val maxTilt = 14f
    val area = remember { floatArrayOf(1080f, 1600f) }
    // куда улетала карточка — оттуда она и прилетит обратно по «вернуть»
    val wentRight = remember { HashMap<String, Boolean>() }
    val enterX = remember { HashMap<String, Animatable<Float, androidx.compose.animation.core.AnimationVector1D>>() }
    fun edge() = area[0] * 1.05f + area[1] * kotlin.math.sin(Math.toRadians(maxTilt.toDouble())).toFloat()

    fun tilt(x: Float) = (x / tiltPx).coerceIn(-maxTilt, maxTilt)

    fun fly(r: Recipe, like: Boolean, velocity: Float = 0f) {
        if (flyers.any { it.recipe.id == r.id }) return
        back[0]?.cancel()
        ru.weekmenu.app.ui.Haptics.play(if (like) ru.weekmenu.app.ui.Haptics.Kind.LIKE else ru.weekmenu.app.ui.Haptics.Kind.NOPE)
        // нижние карточки начинают подъём с того места, где они нарисованы сейчас (во время свайпа они уже приподнялись)
        val np = min(1f, abs(dragX) / threshold)
        shown.drop(1).forEach { s -> depths[s.id]?.let { it.v = max(0f, it.v - np) } }
        val f = Flyer(r, like, dragX, dragY)
        wentRight[r.id] = like
        flyers.add(f)
        dragX = 0f; dragY = 0f
        val dir = if (like) 1f else -1f
        // за край целиком: ширина плюс то, на что выступает верхний угол при наклоне
        val edge = edge()
        val speed = max(abs(velocity), 2400f)
        val ms = (abs(dir * edge - f.x.value) / speed * 1000f).toInt().coerceIn(170, 280)
        scope.launch {
            launch { f.y.animateTo(f.y.value + 60f, tween(ms)) }
            f.x.animateTo(dir * edge, tween(ms, easing = LinearEasing))
            // карточка за экраном: записываем оценку и убираем слой — в одном кадре, стопку это не трогает
            pick.swipe(r.id, like)
            flyers.remove(f)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = Theme.gutter), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            area[0] = constraints.maxWidth.toFloat(); area[1] = constraints.maxHeight.toFloat()
            val cards = shown
            if (cards.isEmpty() && flyers.isEmpty()) {
                Column(Modifier.align(Alignment.Center).inkCard().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🎉", style = Theme.body(44f))
                    Text(Txt.allRated(pick.currentVoter?.name ?: ""), style = Theme.title(20f), textAlign = TextAlign.Center)
                    Text(Txt.allRatedHint(pick.twoOrMore), style = Theme.body(14.5f, color = Theme.inkSoft), textAlign = TextAlign.Center)
                }
            }
            // забываем глубины карточек, которых больше нет
            SideEffect { depths.keys.retainAll(cards.mapTo(HashSet()) { it.id }) }
            cards.withIndex().reversed().forEach { (i, r) ->
                key(r.id) {
                    // новая карточка выезжает из-под стопки (с глубины на ступень больше) и проявляется
                    val dep = remember { depths[r.id] ?: Depth(if (started) i + 1f else i.toFloat()) }
                    depths[r.id] = dep
                    LaunchedEffect(i) {
                        animate(dep.v, i.toFloat(), animationSpec = tween(240, easing = FastOutSlowInEasing)) { v, _ -> dep.v = v }
                    }
                    val isTop = i == 0
                    Box(
                        Modifier
                            .fillMaxSize()
                            // нижние карточки выглядывают на 14/28 dp — оставляем им место, чтобы колода не наезжала на кнопки
                            .padding(bottom = 34.dp)
                            .graphicsLayer {
                                // во время свайпа нижние карточки приподнимаются навстречу
                                val d = if (isTop) dep.v else max(0f, dep.v - min(1f, abs(dragX) / threshold))
                                val ex = enterX[r.id]?.value ?: 0f
                                translationX = if (isTop) dragX + ex else ex
                                translationY = 14.dp.toPx() * d + if (isTop) dragY * 0.25f else 0f
                                rotationZ = if (isTop) tilt(dragX + ex) else 0f
                                val sc = 1f - 0.05f * d
                                scaleX = sc; scaleY = sc
                                alpha = (3f - d).coerceIn(0f, 1f)
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                            .then(if (isTop) Modifier.pointerInput(r.id) {
                                val tracker = VelocityTracker()
                                detectDragGestures(
                                    onDragStart = { tracker.resetTracking(); back[0]?.cancel() },
                                    onDragEnd = {
                                        val vx = tracker.calculateVelocity().x
                                        val predicted = dragX + vx * 0.25f
                                        when {
                                            abs(dragX) > threshold -> fly(r, dragX > 0, vx)
                                            abs(predicted) > threshold * 2.6f -> fly(r, predicted > 0, vx)
                                            else -> back[0] = scope.launch {
                                                launch { animate(dragY, 0f, animationSpec = spring(dampingRatio = 0.7f)) { v, _ -> dragY = v } }
                                                animate(dragX, 0f, animationSpec = spring(dampingRatio = 0.7f)) { v, _ -> dragX = v }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        back[0] = scope.launch {
                                            launch { animate(dragY, 0f) { v, _ -> dragY = v } }
                                            animate(dragX, 0f) { v, _ -> dragX = v }
                                        }
                                    },
                                ) { change, amount ->
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    val was = abs(dragX) > threshold
                                    dragX += amount.x; dragY += amount.y
                                    // дотянули до порога (или вернули назад) — лёгкий щелчок: «отпускай, засчитается»
                                    if (was != abs(dragX) > threshold) ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.THRESHOLD)
                                }
                            }.clickable { env.nav.open(Sheet.Recipe(r.id)) }
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction(t("Нравится")) { fly(r, true); true },
                                        CustomAccessibilityAction(t("Не нравится")) { fly(r, false); true },
                                    )
                                } else Modifier),
                    ) {
                        // штамп «ХОЧУ»/«НЕТ»: знак — направление, модуль — насколько дотянули; читается в отрисовке
                        DeckCard(env, r, pick.voter) { if (isTop) (dragX / threshold).coerceIn(-1f, 1f) else 0f }
                    }
                }
            }
            // улетающие — поверх стопки, каждая со своей анимацией
            flyers.forEach { f ->
                key("fly", f.recipe.id) {
                    Box(
                        Modifier.fillMaxSize().padding(bottom = 34.dp).graphicsLayer {
                            translationX = f.x.value
                            translationY = f.y.value * 0.25f
                            rotationZ = tilt(f.x.value)
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        },
                    ) { DeckCard(env, f.recipe, pick.voter) { (f.x.value / threshold).coerceIn(-1f, 1f) } }
                }
            }
        }
        // кнопки под колодой
        val topCard = shown.firstOrNull()
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            RoundButton(Icons.Filled.Close, Theme.paper, Theme.ink, t("Не нравится"), enabled = topCard != null) { topCard?.let { fly(it, false) } }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t("← не хочу · хочу →"), style = Theme.body(13f, FontWeight.SemiBold, Theme.inkSoft))
                // место под «вернуть» есть всегда — появляется только прозрачностью;
                // иначе при первой оценке блок становился выше и подпись над ним подпрыгивала
                val undoAlpha by animateFloatAsState(if (pick.canUndo) 1f else 0f, tween(180), label = "undo")
                run {
                    Row(Modifier.graphicsLayer { alpha = undoAlpha }.clip(CircleShape).clickable(enabled = pick.canUndo && flyers.isEmpty()) {
                        // вернувшаяся карточка прилетает с той стороны, куда улетела, сразу наверх стопки
                        val dir = if (pick.undoTarget()?.let { wentRight[it] } == false) -1f else 1f
                        val rid = pick.undo() ?: return@clickable
                        depths[rid] = Depth(0f)
                        val a = Animatable(dir * edge())
                        enterX[rid] = a
                        scope.launch { a.animateTo(0f, tween(280, easing = FastOutSlowInEasing)); enterX.remove(rid) }
                    }.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Undo, null, tint = Theme.cherry, modifier = Modifier.size(16.dp))
                        Text(t("↶ вернуть").removePrefix("↶ "), style = Theme.body(13.5f, FontWeight.Bold, Theme.cherry))
                    }
                }
            }
            RoundButton(Icons.Filled.Favorite, Theme.cherry, Color.White, t("Нравится"), enabled = topCard != null) { topCard?.let { fly(it, true) } }
        }
    }
}

@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, fg: Color, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(58.dp).alpha(if (enabled) 1f else 0.5f)
            .pressable(enabled = enabled, onClick = onClick)
            .drawBehind { drawCircle(Theme.edge, center = Offset(size.width / 2, size.height / 2 + 3.dp.toPx())) }
            .clip(CircleShape).background(color).border(2.dp, Theme.edge, CircleShape)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = fg, modifier = Modifier.size(26.dp)) }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun DeckCard(env: AppEnv, recipe: Recipe, voter: String, swipe: () -> Float) {
    val st = env.state
    // кто как оценил — пересчитываем только при смене оценок, а не на каждом кадре
    val others = remember(recipe.id, voter, st.votes, st.people) {
        st.people.filter { it.id != voter && (st.votes[it.id]?.get(recipe.id) ?: 0) != 0 }.map { it.name to (st.votes[it.id]?.get(recipe.id) == 1) }
    }
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier.fillMaxSize()
            .drawBehind { drawRoundRect(Theme.edge, topLeft = Offset(0f, 5.dp.toPx()), size = size, cornerRadius = CornerRadius(26.dp.toPx())) }
            .clip(shape).background(Theme.paper).border(2.5.dp, Theme.edge, shape),
    ) {
        DishImage(recipe.id, Modifier.fillMaxSize(), 26.dp)
        Column(
            Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth()
                .clip(RoundedCornerShape(18.dp)).background(Theme.paper).border(2.dp, Theme.edge, RoundedCornerShape(18.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(recipe.name, style = Theme.title(20f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(recipe.desc, style = Theme.body(13.5f, color = Theme.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis)
            // метки переносятся на вторую строку, а не обрезаются
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(if (recipe.isSoup) t("Суп") else if (recipe.isMain) t("Обед и ужин") else if (recipe.isBreakfast) t("Завтрак") else t("Перекус"))
                TimeTag(recipe.time)
                Pill(Txt.kcal(recipe.kcal), Theme.satietyColor(recipe.satiety))
            }
        }
        // как оценили другие; при свайпе плашки уступают место штампу
        if (others.isNotEmpty()) Column(Modifier.padding(14.dp).graphicsLayer { alpha = 1f - abs(swipe()) }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            others.forEach { (name, yes) ->
                Text(Txt.wants(name, yes), style = Theme.body(13f, FontWeight.Bold),
                    modifier = Modifier.clip(CircleShape).background(if (yes) Theme.pink else Theme.paper).border(1.5.dp, Theme.edge, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
        Stamp(t("ХОЧУ"), Theme.leaf, -14f, { swipe().coerceAtLeast(0f) }, Modifier.align(Alignment.TopStart).padding(22.dp))
        Stamp(t("НЕТ"), Theme.cherry, 14f, { (-swipe()).coerceAtLeast(0f) }, Modifier.align(Alignment.TopEnd).padding(22.dp))
    }
}

@Composable
private fun Stamp(text: String, c: Color, angle: Float, alpha: () -> Float, modifier: Modifier) {
    // у шрифта заголовков буквы выше строки: даём строке запас и не обрезаем её, иначе рамка режет буквы
    Text(text, style = Theme.display(28f).copy(color = c, lineHeight = 40.sp,
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None),
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = true)),
        // без clip: у шрифта высокие буквы, обрезка по рамке срезала их сверху
        // поворот и прозрачность — в одном слое: если прозрачность снаружи, а поворот внутри,
        // повёрнутый штамп рисуется в неповёрнутый прямоугольник и обрезается по углам
        modifier = modifier.graphicsLayer { rotationZ = angle; this.alpha = alpha() }.background(Theme.paper.copy(alpha = 0.85f), RoundedCornerShape(10.dp)).border(4.dp, c, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 2.dp))
}

/** Шторка фильтров выбора блюд. */
@Composable
fun PickFiltersSheet(pick: PickState, onDone: () -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Theme.gutter).padding(bottom = 20.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(t("Фильтры"), style = Theme.display(24f))
        SectionLabel(t("Что показывать"))
        Flow { RecipeFilter.entries.filter { pick.twoOrMore || it != RecipeFilter.MATCH }.forEach { f -> Chip(f.title, pick.filter == f) { pick.filter = f } } }
        SectionLabel(t("Сытность"))
        Flow { listOf(Satiety.LIGHT, Satiety.MID, Satiety.HEAVY).forEach { s -> Chip(s.title, pick.satiety == s) { pick.satiety = if (pick.satiety == s) null else s } } }
        SectionLabel(t("Вид"))
        Segmented(listOf(PickState.Mode.DECK to t("Карточками"), PickState.Mode.LIST to t("Списком")), pick.mode) { pick.mode = it }
        PrimaryButton(t("Готово"), onClick = onDone)
    }
}

