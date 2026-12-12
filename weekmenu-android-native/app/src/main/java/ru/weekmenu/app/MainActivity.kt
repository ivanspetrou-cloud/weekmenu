package ru.weekmenu.app

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.weekmenu.app.core.Lang
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.Migration
import ru.weekmenu.app.core.RecipeDetails
import ru.weekmenu.app.core.Step
import ru.weekmenu.app.core.t
import ru.weekmenu.app.features.main.CookingTab
import ru.weekmenu.app.features.main.CountrySheet
import ru.weekmenu.app.features.main.LanguageSheet
import ru.weekmenu.app.features.main.MenuTab
import ru.weekmenu.app.features.main.RecipesTab
import ru.weekmenu.app.features.main.SettingsSheet
import ru.weekmenu.app.features.main.ShoppingTab
import ru.weekmenu.app.features.main.SwapSheet
import ru.weekmenu.app.features.onboarding.GoalsScreen
import ru.weekmenu.app.features.onboarding.KitchenScreen
import ru.weekmenu.app.features.onboarding.PeopleScreen
import ru.weekmenu.app.features.onboarding.PickFiltersSheet
import ru.weekmenu.app.features.onboarding.PickScreen
import ru.weekmenu.app.features.onboarding.PickState
import ru.weekmenu.app.features.onboarding.PrefsScreen
import ru.weekmenu.app.features.onboarding.VariantsScreen
import ru.weekmenu.app.features.onboarding.WelcomeScreen
import ru.weekmenu.app.features.onboarding.WizardHeader
import ru.weekmenu.app.features.recipe.RecipeSheet
import ru.weekmenu.app.ui.Theme

class WeekMenuApp : Application() {
    val env: AppEnv by lazy { AppEnv(this) }

    override fun onCreate() {
        super.onCreate()
        Loc.init(this)
        ru.weekmenu.app.ui.Look.init(this)
        ru.weekmenu.app.core.Pro.init(this)
        ru.weekmenu.app.ui.Haptics.init(this)
        RecipeDetails.init(this)
    }
}

class MainActivity : ComponentActivity() {
    private val env get() = (application as WeekMenuApp).env
    /** Идёт перенос данных из старой веб-версии. */
    private var migrating by mutableStateOf(false)

    /**
     * Самая высокая частота экрана (90/120 Гц) при том же разрешении. Без этого некоторые оболочки
     * (Honor, Huawei, Xiaomi) держат приложения не из своего списка на 60 Гц.
     */
    private fun preferHighRefreshRate() {
        if (android.os.Build.VERSION.SDK_INT < 23) return
        @Suppress("DEPRECATION")
        val d = (if (android.os.Build.VERSION.SDK_INT >= 30) this.display else windowManager.defaultDisplay) ?: return
        val cur = d.mode
        val best = d.supportedModes
            .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        if (best.refreshRate <= cur.refreshRate + 1f && best.modeId == cur.modeId) return
        window.attributes = window.attributes.also { it.preferredDisplayModeId = best.modeId }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
        )
        // Не по savedInstanceState: если Андроид выгрузил процесс в фоне, активити восстанавливается
        // с сохранённым состоянием, а навигация в новом процессе пустая — без start() открылся бы приветственный экран.
        if (!env.nav.started && !migrating) startup()
        env.billing.connect()
        if (BuildConfig.DEBUG) showPaywallForShots()
        preferHighRefreshRate()
        setContent {
            val look = ru.weekmenu.app.ui.Look
            look.systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val dark = look.dark
            // значки строки состояния и навигации — светлые на тёмной теме, тёмные на светлой
            androidx.compose.runtime.LaunchedEffect(dark) {
                val bar = Theme.butter.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(Color.Transparent.toArgb()) else SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
                    navigationBarStyle = // прозрачная: под полоской жестов видна наша нижняя панель, а не другой цвет
                    if (dark) SystemBarStyle.dark(Color.Transparent.toArgb()) else SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
                )
            }
            MaterialTheme(colorScheme = lightColorScheme(primary = Theme.cherry, background = Theme.butter, surface = Theme.butter, onSurface = Theme.ink)) {
                if (migrating) Migrating() else AppRoot(env)
            }
        }
    }

    /** Для проверки без магазина: adb shell am start … --es paywall ready|owned|failed. Только в отладочной сборке. */
    private fun showPaywallForShots() {
        val mode = intent.getStringExtra("paywall") ?: return
        val pro = ru.weekmenu.app.core.Pro
        lifecycleScope.launch {
            kotlinx.coroutines.delay(4000)
            if (mode != "failed") {
                pro.prices.putAll(mapOf(pro.MONTHLY to "€2.99", pro.YEARLY to "€19.99", pro.LIFETIME to "€39.99"))
                pro.subs.forEach { pro.trials[it] = mode != "notrial" }
                pro.store = ru.weekmenu.app.core.Pro.Store.READY
            }
            if (mode == "owned") pro.markOwned(true, forever = false, subRenews = true)
            if (mode == "double") pro.markOwned(true, forever = true, subRenews = true)
            env.nav.open(Sheet.Paywall)
        }
    }

    // покупка могла пройти или закончиться, пока приложение было в фоне
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { env.billing.refresh() }
    }

    /** Первый запуск после обновления со старой веб-версии — забираем её данные. */
    private fun startup() {
        val prefs = getSharedPreferences("weekmenu", Context.MODE_PRIVATE)
        if (!env.store.hadSavedState && !prefs.getBoolean("migrated", false) && Migration.hasLegacyWebData(this)) {
            migrating = true
            Migration.readLegacy(this) { raw, lang, detail ->
                raw?.let { Migration.convert(it) }?.let { env.store.replace(it) }
                Lang.of(lang)?.let { Loc.set(it) }
                if (detail == "short" || detail == "0" || detail == "false") prefs.edit().putBoolean("detailMode", false).apply()
                prefs.edit().putBoolean("migrated", true).apply()
                env.nav.start()
                if (raw != null) env.toast(Loc.pick("Данные перенесены из прошлой версии", "Your data was moved from the previous version", "Deine Daten wurden aus der vorigen Version übernommen"))
                migrating = false
            }
        } else {
            if (env.store.hadSavedState) prefs.edit().putBoolean("migrated", true).apply()
            env.nav.start()
        }
    }

    override fun onStop() {
        super.onStop()
        env.store.flush()
    }
}

@Composable
private fun Migrating() {
    Column(Modifier.fillMaxSize().background(Theme.butter), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Theme.cherry)
        Text(Loc.pick("Переносим ваши данные…", "Moving your data…", "Daten werden übernommen…"), style = Theme.body(16f, FontWeight.SemiBold), modifier = Modifier.padding(top = 16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(env: AppEnv) {
    val nav = env.nav
    key(nav.generation, Loc.lang) {
        val pick = remember { PickState(env) }
        val focus = androidx.compose.ui.platform.LocalFocusManager.current
        // тап по пустому месту — убрать клавиатуру
        Box(Modifier.fillMaxSize().background(Theme.butter).pointerInput(Unit) { detectTapGestures { focus.clearFocus() } }) {
            AnimatedContent(nav.mode, transitionSpec = { ru.weekmenu.app.ui.Motion.fadeThrough() }, label = "mode") { mode ->
                if (mode == Nav.Mode.MAIN) MainHost(env) else OnboardingHost(env, pick)
            }
            // шторки
            nav.sheets.toList().forEach { sheet ->
                key(sheet) {
                    ru.weekmenu.app.ui.AppSheet(handle = sheet !is Sheet.Recipe, onClosed = { nav.sheets.remove(sheet) }) { close ->
                        when (sheet) {
                            is Sheet.Recipe -> RecipeSheet(env, sheet.id, sheet.batch, close)
                            is Sheet.Swap -> SwapSheet(env, sheet.batch, close)
                            Sheet.Settings -> SettingsSheet(env, close)
                            Sheet.Language -> LanguageSheet(env, close)
                            Sheet.Country -> CountrySheet(env, close)
                            Sheet.PickFilters -> PickFiltersSheet(pick, close)
                            is Sheet.Collect -> ru.weekmenu.app.features.main.CollectSheet(env, sheet.rid, close)
                            Sheet.Home -> ru.weekmenu.app.features.main.HomeSheet(env, close)
                            Sheet.Paywall -> ru.weekmenu.app.features.main.PaywallSheet(env, close)
                        }
                    }
                }
            }
            ToastOverlay(env.toasts)
            MatchBanner(env.toasts)
        }
        BackHandler(enabled = nav.sheets.isEmpty() && nav.mode == Nav.Mode.ONBOARDING && (nav.steps.size > 1 || nav.editing || (nav.steps.lastOrNull() ?: Step.WELCOME) != Step.WELCOME)) {
            nav.back()
        }
    }
}

@Composable
private fun OnboardingHost(env: AppEnv, pick: PickState) {
    val nav = env.nav
    val step = nav.steps.lastOrNull() ?: Step.WELCOME
    var prevDepth by remember { mutableStateOf(nav.steps.size) }
    val forward = nav.steps.size >= prevDepth
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(nav.steps.size) { prevDepth = nav.steps.size; focus.clearFocus() }
    AnimatedContent(step, transitionSpec = {
        // шаги настройки — общая ось X: вперёд — новый шаг въезжает справа, назад — слева
        ru.weekmenu.app.ui.Motion.sharedAxisX(if (forward) 1 else -1, 0.18f)
    }, label = "step") { s ->
        val header: @Composable () -> Unit = { WizardHeader(Step.wizard.indexOf(s).coerceAtLeast(0), if (nav.browsing) 0 else Step.wizard.size, nav::back,
            // на экране выбора справа стоит кнопка фильтров — полоса шагов заканчивается перед ней
            endSpace = if (s == Step.PICK) 44.dp + 14.dp else 0.dp) }
        when (s) {
            Step.WELCOME, Step.APP -> WelcomeScreen { nav.go(Step.PEOPLE) }
            Step.PEOPLE -> PeopleScreen(env, header)
            Step.GOALS -> GoalsScreen(env, header)
            Step.KITCHEN -> KitchenScreen(env, header)
            Step.PREFS -> PrefsScreen(env, header)
            Step.PICK -> PickScreen(env, pick, header)
            Step.VARIANTS -> VariantsScreen(env, header)
        }
    }
}

@Composable
private fun MainHost(env: AppEnv) {
    val nav = env.nav
    val tabs = listOf(
        Triple(t("Меню на неделю"), t("Меню"), Icons.AutoMirrored.Outlined.ListAlt),
        Triple(t("Список покупок"), t("Покупки"), Icons.Outlined.ShoppingBasket),
        Triple(t("План готовки"), t("Готовка"), Icons.Outlined.SoupKitchen),
        Triple(t("Рецепты"), t("Рецепты"), Icons.AutoMirrored.Outlined.MenuBook),
    )
    Column(Modifier.fillMaxSize().background(Theme.butter)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = Theme.gutter, end = 10.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            // заголовок вкладки сменяется вместе с ней: старый гаснет, новый проявляется
            AnimatedContent(nav.tab, Modifier.weight(1f), transitionSpec = { ru.weekmenu.app.ui.Motion.fadeThrough() }, contentAlignment = Alignment.CenterStart, label = "tabTitle") { i ->
                Text(tabs[i].first, style = Theme.title(20f))
            }
            ru.weekmenu.app.ui.CircleIconButton(Icons.Outlined.Tune, t("Настройки")) { nav.open(Sheet.Settings) }
        }
        Box(Modifier.weight(1f)) {
            // вкладки — общая ось: новая чуть въезжает со стороны своей кнопки
            AnimatedContent(nav.tab, transitionSpec = { with(ru.weekmenu.app.ui.Motion) { sharedAxisX(dir(), 0.08f) } }, label = "tab") { i ->
                when (i) {
                    0 -> MenuTab(env)
                    1 -> ShoppingTab(env)
                    2 -> CookingTab(env)
                    else -> RecipesTab(env)
                }
            }
        }
        // нижняя панель: выбранная вкладка — тёмная плашка вокруг иконки и подписи
        // при жестовой навигации полоска жестов прозрачная и панель видна до самого низа экрана —
        // тогда плашку центрируем по всей видимой высоте, иначе снизу отступ выглядел вдвое больше, чем сверху.
        // С кнопками навигации панель кнопок своя, непрозрачная — центрируем над ней.
        val navInset = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val gestures = navInset < 32.dp
        val half = if (gestures) navInset / 2 else 0.dp
        Column(Modifier.fillMaxWidth().background(Theme.paper).then(if (gestures) Modifier else Modifier.navigationBarsPadding())) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(Theme.ink.copy(alpha = 0.12f)))
            // плашка выбранной вкладки — одна на всю панель и переезжает к нажатой. Передний край едет быстрее
            // заднего, поэтому в пути плашка вытягивается, а на месте снова собирается — как капля.
            val lead by androidx.compose.animation.core.animateFloatAsState(nav.tab.toFloat(),
                androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 700f), label = "tabLead")
            val trail by androidx.compose.animation.core.animateFloatAsState(nav.tab.toFloat(),
                androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 260f), label = "tabTrail")
            val left = minOf(lead, trail); val right = maxOf(lead, trail) + 1f
                val ink = Theme.ink; val onInk = Theme.onInk; val soft = Theme.inkSoft
            val n = tabs.size
            Row(Modifier.fillMaxWidth().height(72.dp + if (gestures) navInset else 0.dp)
                .padding(start = 16.dp, end = 16.dp, top = 9.dp + half, bottom = 9.dp + half)
                .drawBehind {
                    val gap = 6.dp.toPx()
                    val w = (size.width - gap * (n - 1)) / n
                    val x0 = left * (w + gap); val x1 = right * (w + gap) - gap
                    drawRoundRect(ink, topLeft = Offset(x0, 0f), size = Size(x1 - x0, size.height), cornerRadius = CornerRadius(16.dp.toPx()))
                },
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, (_, label, icon) ->
                    val on = nav.tab == i
                    // цвет значка и подписи следует за плашкой: светлеет, когда она под ними
                    val k = (minOf(right, i + 1f) - maxOf(left, i.toFloat())).coerceIn(0f, 1f)  // какая доля пункта под плашкой
                    val fg = androidx.compose.ui.graphics.lerp(soft, onInk, k)
                    // значок выбранной вкладки чуть «подпрыгивает»
                    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
                    var seen by remember { mutableStateOf(false) }
                    LaunchedEffect(on) {
                        if (on && seen) { pop.snapTo(0.78f); pop.animateTo(1f, ru.weekmenu.app.ui.Motion.bouncy()) }
                        seen = true
                    }
                    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val pressed by src.collectIsPressedAsState()
                    val press by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.92f else 1f,
                        if (pressed) ru.weekmenu.app.ui.Motion.snappy() else ru.weekmenu.app.ui.Motion.release(), label = "tabPress")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().graphicsLayer { scaleX = press; scaleY = press }
                            .clickable(src, indication = null, role = androidx.compose.ui.semantics.Role.Tab) {
                                if (nav.tab != i) ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.TICK); nav.tab = i
                            }
                            .semantics { selected = on },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(icon, null, tint = fg, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                        Text(label, style = Theme.body(12f, FontWeight.Bold, fg), maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Короткие уведомления сверху экрана. */
@Composable
private fun ToastOverlay(toasts: Toasts) {
    val msg = toasts.current
    LaunchedEffect(msg?.id) { if (msg != null) { delay(2600); toasts.hide(msg.id) } }
    // снизу, над нижней панелью и главной кнопкой — сверху тост закрывал заголовок и кнопки шапки
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 96.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(msg != null, enter = ru.weekmenu.app.ui.Motion.riseIn, exit = ru.weekmenu.app.ui.Motion.sinkOut) {
            var last by remember { mutableStateOf("") }
            if (msg != null) last = msg.text
            Text(last, style = Theme.body(15f, FontWeight.SemiBold, Theme.onInk), textAlign = TextAlign.Center,
                modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Theme.ink).padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

/** «Совпадение» — сердечко выскакивает по центру, пульсирует и улетает вверх. */
@Composable
private fun MatchBanner(toasts: Toasts) {
    // маленькая плашка сверху, где свободно: сердце «бьётся», через пару секунд плашка уезжает
    val m = toasts.match
    var last by remember { mutableStateOf<Toasts.Match?>(null) }
    if (m != null) last = m
    val beat = remember { Animatable(1f) }
    LaunchedEffect(m?.id) {
        if (m == null) return@LaunchedEffect
        beat.snapTo(0.6f)
        beat.animateTo(1.25f, spring(dampingRatio = 0.4f, stiffness = 500f))
        beat.animateTo(1f, tween(160)); beat.animateTo(1.15f, tween(140)); beat.animateTo(1f, tween(140))
        delay(1400)
        toasts.matchShown(m.id)
    }
    // высота и верх — как у круглых кнопок шапки (44 dp, отступ 6 dp), по бокам — ровно до этих кнопок, не заходя на них
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 6.dp, start = Theme.gutter + 44.dp + 10.dp, end = Theme.gutter + 44.dp + 10.dp),
        contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(m != null, enter = ru.weekmenu.app.ui.Motion.dropIn, exit = ru.weekmenu.app.ui.Motion.liftOut) {
            val shape = RoundedCornerShape(50)
            Row(
                Modifier.fillMaxWidth().height(44.dp)
                    // без тени — как у круглых кнопок шапки рядом
                    .inked(Theme.paper, shape, 2.dp).padding(horizontal = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Filled.Favorite, null, tint = Theme.cherry, modifier = Modifier.size(22.dp).scale(beat.value))
                Text(Loc.pick("Совпадение!", "It’s a match!", "Treffer!"), style = Theme.body(15f, FontWeight.ExtraBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
