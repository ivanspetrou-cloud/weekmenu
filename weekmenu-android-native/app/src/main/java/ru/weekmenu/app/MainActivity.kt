package ru.weekmenu.app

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
        ru.weekmenu.app.ui.Haptics.init(this)
        RecipeDetails.init(this)
    }
}

class MainActivity : ComponentActivity() {
    private val env get() = (application as WeekMenuApp).env
    /** Идёт перенос данных из старой веб-версии. */
    private var migrating by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Theme.butter.toArgb(), Theme.butter.toArgb()),
        )
        // Не по savedInstanceState: если Андроид выгрузил процесс в фоне, активити восстанавливается
        // с сохранённым состоянием, а навигация в новом процессе пустая — без start() открылся бы приветственный экран.
        if (!env.nav.started && !migrating) startup()
        setContent {
            val look = ru.weekmenu.app.ui.Look
            look.systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val dark = look.dark
            // значки строки состояния и навигации — светлые на тёмной теме, тёмные на светлой
            androidx.compose.runtime.LaunchedEffect(dark) {
                val bar = Theme.butter.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(Color.Transparent.toArgb()) else SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(bar) else SystemBarStyle.light(bar, bar),
                )
            }
            MaterialTheme(colorScheme = lightColorScheme(primary = Theme.cherry, background = Theme.butter, surface = Theme.butter, onSurface = Theme.ink)) {
                if (migrating) Migrating() else AppRoot(env)
            }
        }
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
            AnimatedContent(nav.mode, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "mode") { mode ->
                if (mode == Nav.Mode.MAIN) MainHost(env) else OnboardingHost(env, pick)
            }
            // шторки
            nav.sheets.toList().forEach { sheet ->
                key(sheet) {
                    val full = sheet is Sheet.Recipe
                    // без «полуоткрытого» состояния: иначе низ короткой шторки (кнопка «Готово») уезжал под системную панель
                    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { nav.sheets.remove(sheet) } }
                    // у шторки своё окно, и значки его системных панелей Material берёт из системной темы, а не из нашей:
                    // подменяем ночной режим, чтобы в тёмной теме приложения не было светлой полосы снизу и тёмных значков сверху
                    val baseConf = androidx.compose.ui.platform.LocalConfiguration.current
                    val dark = ru.weekmenu.app.ui.Look.dark
                    val conf = remember(baseConf, dark) {
                        android.content.res.Configuration(baseConf).apply {
                            uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or
                                (if (dark) android.content.res.Configuration.UI_MODE_NIGHT_YES else android.content.res.Configuration.UI_MODE_NIGHT_NO)
                        }
                    }
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalConfiguration provides conf) {
                    ModalBottomSheet(
                        onDismissRequest = { nav.sheets.remove(sheet) }, sheetState = state, containerColor = Theme.butter,
                        // шторка не залезает под строку состояния и вырез камеры
                        modifier = Modifier.statusBarsPadding().padding(top = 12.dp),
                        dragHandle = if (full) null else ({ Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(36.dp, 5.dp).clip(CircleShape).background(Theme.ink.copy(alpha = 0.25f))) }),
                        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) },
                    ) {
                        when (sheet) {
                            is Sheet.Recipe -> RecipeSheet(env, sheet.id, sheet.batch, close)
                            is Sheet.Swap -> SwapSheet(env, sheet.batch, close)
                            Sheet.Settings -> SettingsSheet(env, close)
                            Sheet.Language -> LanguageSheet(env, close)
                            Sheet.Country -> CountrySheet(env, close)
                            Sheet.PickFilters -> PickFiltersSheet(pick, close)
                        }
                    }
                    }
                }
            }
            ToastOverlay(env.toasts)
            MatchBanner(env.toasts)
        }
        BackHandler(enabled = nav.mode == Nav.Mode.ONBOARDING && (nav.steps.size > 1 || nav.editing || (nav.steps.lastOrNull() ?: Step.WELCOME) != Step.WELCOME)) {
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
        val dir = if (forward) 1 else -1
        (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it * dir } + fadeIn(tween(200))) togetherWith
            (slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 3 * dir } + fadeOut(tween(200)))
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
            Text(tabs[nav.tab].first, style = Theme.title(20f), modifier = Modifier.weight(1f))
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { nav.open(Sheet.Settings) }
                .semantics { contentDescription = t("Настройки") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Tune, null, tint = Theme.ink)
            }
        }
        Box(Modifier.weight(1f)) {
            AnimatedContent(nav.tab, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "tab") { i ->
                when (i) {
                    0 -> MenuTab(env)
                    1 -> ShoppingTab(env)
                    2 -> CookingTab(env)
                    else -> RecipesTab(env)
                }
            }
        }
        // нижняя панель: выбранная вкладка — тёмная плашка вокруг иконки и подписи
        Column(Modifier.fillMaxWidth().background(Theme.paper).navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(Theme.ink.copy(alpha = 0.12f)))
            Row(Modifier.fillMaxWidth().height(72.dp).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, (_, label, icon) ->
                    val on = nav.tab == i
                    val bg by androidx.compose.animation.animateColorAsState(if (on) Theme.ink else Color.Transparent, tween(200), label = "tabBg")
                    val fg by androidx.compose.animation.animateColorAsState(if (on) Theme.onInk else Theme.inkSoft, tween(200), label = "tabFg")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(bg)
                            .clickable(role = androidx.compose.ui.semantics.Role.Tab) { if (nav.tab != i) ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.TICK); nav.tab = i }
                            .semantics { selected = on },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(icon, null, tint = fg, modifier = Modifier.size(24.dp))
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
        AnimatedVisibility(msg != null, enter = slideInVertically(spring(dampingRatio = 0.75f)) { it / 2 } + fadeIn(), exit = slideOutVertically { it / 2 } + fadeOut()) {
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
        AnimatedVisibility(m != null, enter = slideInVertically(spring(dampingRatio = 0.7f)) { -it * 2 } + fadeIn(), exit = slideOutVertically(tween(250)) { -it * 2 } + fadeOut(tween(250))) {
            val shape = RoundedCornerShape(50)
            Row(
                Modifier.fillMaxWidth().height(44.dp)
                    // без тени — как у круглых кнопок шапки рядом
                    .clip(shape).background(Theme.paper).border(2.dp, Theme.edge, shape).padding(horizontal = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Filled.Favorite, null, tint = Theme.cherry, modifier = Modifier.size(22.dp).scale(beat.value))
                Text(Loc.pick("Совпадение!", "It’s a match!", "Treffer!"), style = Theme.body(15f, FontWeight.ExtraBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
