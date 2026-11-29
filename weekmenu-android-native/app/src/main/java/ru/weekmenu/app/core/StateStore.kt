package ru.weekmenu.app.core

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * Единственный источник правды о состоянии: люди, кухня, оценки, план, покупки.
 * Хранится JSON-файлом во внутренней памяти приложения (формат как у iOS-версии), сохраняется с небольшой задержкой.
 */
class StateStore(context: Context) {
    private val file = File(context.filesDir, "state.json")
    private val handler = Handler(Looper.getMainLooper())
    private val saveTask = Runnable { write() }

    /** Наблюдаемое состояние — экраны перерисовываются при изменении. */
    var state by mutableStateOf(load())
        private set

    /** Был ли файл состояния на диске до запуска (для переноса из старой версии). */
    val hadSavedState: Boolean = file.exists()

    private fun load(): AppState =
        runCatching { json.decodeFromString<AppState>(file.readText()) }.getOrDefault(AppState())

    /** Изменить состояние и сохранить. */
    fun update(change: (AppState) -> AppState) {
        val s = change(state)
        if (s == state) return
        state = s
        scheduleSave()
    }

    fun replace(s: AppState) { state = s; flush() }

    fun reset() { state = AppState(); scheduleSave() }

    /** Сразу записать на диск (при уходе приложения в фон). */
    fun flush() { handler.removeCallbacks(saveTask); write() }

    private fun scheduleSave() { handler.removeCallbacks(saveTask); handler.postDelayed(saveTask, 400) }

    private fun write() {
        runCatching {
            val tmp = File(file.parentFile, "state.json.tmp")
            tmp.writeText(json.encodeToString(AppState.serializer(), state))
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
    }
}
