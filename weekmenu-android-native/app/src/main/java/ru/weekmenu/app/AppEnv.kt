package ru.weekmenu.app

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ru.weekmenu.app.core.AppState
import ru.weekmenu.app.core.Catalog
import ru.weekmenu.app.core.Planner
import ru.weekmenu.app.core.StateStore
import ru.weekmenu.app.core.Step
import ru.weekmenu.app.core.t

/** Короткие уведомления сверху экрана и анимация «Совпадение». */
class Toasts {
    data class Msg(val id: Long, val text: String)
    var current by mutableStateOf<Msg?>(null)
        private set
    /** Совпадение: плашка сверху. Обнуляется после показа, иначе при пересоздании экрана (смена языка) показалась бы снова. */
    data class Match(val id: Long, val dish: String)
    var match by mutableStateOf<Match?>(null)
        private set

    fun show(text: String) { current = Msg(System.nanoTime(), text) }
    fun hide(id: Long) { if (current?.id == id) current = null }
    fun showMatch(dish: String) { match = Match(System.nanoTime(), dish) }
    fun matchShown(id: Long) { if (match?.id == id) match = null }
}

/** Зависимости приложения: каталог, хранилище, уведомления. Аналог AppEnvironment в iOS-версии. */
class AppEnv(val context: Context) {
    val catalog = Catalog(context)
    val store = StateStore(context)
    val toasts = Toasts()
    val nav = Nav(this)
    val billing = Billing(context) { toasts.show(it) }

    val state: AppState get() = store.state
    /** Снимок предметной логики на текущее состояние. */
    val planner: Planner get() = Planner(catalog, store.state)

    fun update(change: (AppState) -> AppState) = store.update(change)
    fun toast(text: String) = toasts.show(text)

    /** Функция из Pro: если открыт — выполнить, иначе показать экран оплаты. */
    fun pro(action: () -> Unit) { if (ru.weekmenu.app.core.Pro.active) action() else nav.open(Sheet.Paywall) }

    /** Поставить оценку; если вышло совпадение — показать сердечко. */
    fun setVote(pid: String, rid: String, value: Int) {
        update { s ->
            val m = (s.votes[pid] ?: emptyMap()).toMutableMap()
            if (value == 0) m.remove(rid) else m[rid] = value
            s.copy(votes = s.votes + (pid to m))
        }
        val r = catalog[rid]
        if (value == 1 && state.people.size > 1 && r != null && planner.isMatch(r)) {
            ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.MATCH)
            toasts.showMatch(r.name)
        }
    }

    fun vibrate(pattern: LongArray = longArrayOf(0, 15)) {
        // сила из настроек: 0 — выкл, 1 — слабая, 2 — средняя, 3 — сильная
        val level = ru.weekmenu.app.ui.Look.haptics
        if (level == 0) return
        val k = when (level) { 1 -> 0.7f; 3 -> 1.5f; else -> 1f }
        val timings = LongArray(pattern.size) { i -> if (i % 2 == 1) (pattern[i] * k).toLong().coerceAtLeast(5) else pattern[i] }
        val amp = when (level) { 1 -> 70; 3 -> 255; else -> 160 }
        runCatching {
            val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(VibratorManager::class.java)).defaultVibrator
            else @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= 26) {
                val effect = if (v.hasAmplitudeControl()) VibrationEffect.createWaveform(timings, IntArray(timings.size) { i -> if (i % 2 == 1) amp else 0 }, -1)
                else VibrationEffect.createWaveform(timings, -1)
                v.vibrate(effect)
            } else @Suppress("DEPRECATION") v.vibrate(timings, -1)
        }
    }
}

/** Шторки поверх экранов. */
sealed interface Sheet {
    data class Recipe(val id: String, val batch: Int? = null) : Sheet
    data class Swap(val batch: Int) : Sheet
    data object Settings : Sheet
    data object Language : Sheet
    data object Country : Sheet
    data object PickFilters : Sheet
    data class Collect(val rid: String) : Sheet
    data object Home : Sheet
    data object Paywall : Sheet
}

/**
 * Навигация — аналог координаторов iOS-версии: первичная настройка (стек шагов) или основное приложение
 * (вкладки), плюс стек шторок поверх.
 */
class Nav(private val env: AppEnv) {
    enum class Mode { ONBOARDING, MAIN }

    var mode by mutableStateOf(Mode.ONBOARDING)
        private set
    /** Стек шагов настройки. */
    val steps = mutableStateListOf<Step>()
    /** Правка одного шага из настроек: «Дальше» — сразу к вариантам, «Назад» — в приложение. */
    var editing by mutableStateOf(false)
        private set
    private var startStep = Step.WELCOME
    /** Свайпы открыты из «Рецептов»: «Готово» и «Назад» возвращают в приложение, меню не пересобирается. */
    var browsing by mutableStateOf(false)
        private set
    var tab by mutableIntStateOf(0)
    /** Выбранный день во вкладке «Меню» (ключ плана и даты → индекс дня). */
    var menuDay by mutableStateOf<Pair<String, Int>?>(null)
    val sheets = mutableStateListOf<Sheet>()
    /** Меняется при смене языка или сбросе — экраны пересоздаются. */
    var generation by mutableIntStateOf(0)
        private set

    /** Экран выбран по сохранённому состоянию (после запуска процесса это ещё не сделано). */
    var started = false
        private set

    fun start() {
        started = true
        sheets.clear()
        val s = env.state
        // приветствие при готовом меню — след старой ошибки «Назад»; показываем приложение
        if ((s.step == Step.APP || s.step == Step.WELCOME) && s.plan != null) { env.update { it.copy(step = Step.APP) }; showMain() }
        // меню уже есть — значит, шаг открыли из настроек для правки; после перезапуска процесса
        // остаёмся в режиме правки, иначе «Назад» уводил по всей настройке до приветствия
        else showOnboarding(if (s.step == Step.APP) Step.VARIANTS else s.step, editing = s.plan != null)
    }

    fun restart() { generation++; start() }

    fun showOnboarding(step: Step, editing: Boolean) {
        this.editing = editing
        browsing = false
        startStep = step
        steps.clear(); steps += step
        mode = Mode.ONBOARDING
    }

    // browsing не сбрасываем здесь: уходящий экран свайпов ещё доигрывает анимацию и иначе на миг показал бы полоски шагов настройки
    fun showMain() { editing = false; mode = Mode.MAIN }

    /** Листать карточки из «Рецептов». Шаг в сохранённом состоянии не меняем. */
    fun browse() {
        sheets.clear()
        showOnboarding(Step.PICK, editing = true)
        browsing = true
    }

    /** Открыть шаг настройки для правки. */
    fun edit(step: Step) {
        sheets.clear()
        env.update { it.copy(step = step) }
        showOnboarding(step, editing = true)
    }

    /** Пересобрать меню — к вариантам. */
    fun rebuild() = edit(Step.VARIANTS)

    fun next(from: Step) {
        if (editing) { go(Step.VARIANTS); return }
        val i = Step.wizard.indexOf(from)
        if (i >= 0 && i + 1 < Step.wizard.size) go(Step.wizard[i + 1])
    }

    fun go(step: Step) {
        env.update { it.copy(step = step) }
        steps += step
    }

    fun back() {
        val cur = steps.lastOrNull() ?: return
        if (browsing) { showMain(); return }
        if (editing && env.state.plan != null && (steps.size <= 1 || cur == startStep)) {
            env.update { it.copy(step = Step.APP) }
            showMain()
            return
        }
        if (steps.size > 1) {
            steps.removeAt(steps.lastIndex)
        } else {
            // экран открыт сразу (после перезапуска) — уходим на предыдущий шаг
            val i = Step.wizard.indexOf(cur)
            steps[0] = if (i > 0) Step.wizard[i - 1] else Step.WELCOME
        }
        env.update { it.copy(step = steps.last()) }
    }

    fun finish() {
        env.update { it.copy(step = Step.APP) }
        env.toast(t("Меню готово. Приятного аппетита!"))
        showMain()
        tab = 0
    }

    fun open(sheet: Sheet) { sheets += sheet }
    fun close() { if (sheets.isNotEmpty()) sheets.removeAt(sheets.lastIndex) }
    fun closeAll() = sheets.clear()
}
