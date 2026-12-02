package ru.weekmenu.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Оформление устройства: тема и сила вибрации. Не часть плана — хранится отдельно и не пересобирает меню.
 * theme: system / light / dark; haptics: 0 — выкл, 1 — слабая, 2 — средняя, 3 — сильная.
 */
object Look {
    private const val PREFS = "look"
    private var app: Context? = null

    var theme by mutableStateOf("system")
        private set
    var haptics by mutableIntStateOf(2)
        private set
    /** Не гасить экран, пока открыт рецепт. */
    var keepAwake by mutableStateOf(true)
        private set
    /** Тёмная ли сейчас системная тема — обновляется из корня интерфейса. */
    var systemDark by mutableStateOf(false)

    val dark: Boolean get() = theme == "dark" || (theme == "system" && systemDark)

    fun init(context: Context) {
        app = context.applicationContext
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        theme = p.getString("theme", "system") ?: "system"
        haptics = p.getInt("haptics", 2).coerceIn(0, 3)
        keepAwake = p.getBoolean("keepAwake", true)
    }

    fun chooseTheme(v: String) { theme = v; save() }
    fun chooseHaptics(v: Int) { haptics = v.coerceIn(0, 3); save() }
    fun chooseKeepAwake(v: Boolean) { keepAwake = v; save() }

    private fun save() {
        app?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString("theme", theme)?.putInt("haptics", haptics)?.putBoolean("keepAwake", keepAwake)?.apply()
    }
}
