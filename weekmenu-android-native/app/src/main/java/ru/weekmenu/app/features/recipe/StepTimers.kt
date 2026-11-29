package ru.weekmenu.app.features.recipe

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ru.weekmenu.app.MainActivity
import ru.weekmenu.app.R
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Таймеры шагов рецепта. Один таймер на шаг; по окончании — звук, вибрация, сообщение на экране
 * и уведомление, если приложение свёрнуто или телефон заблокирован.
 */
class StepTimers(private val ctx: Context, private val recipeName: String, private val onFinish: (Int) -> Unit) {
    data class Running(val start: Long, val end: Long) { val total get() = end - start }

    val running = mutableStateMapOf<Int, Running>()
    private val finished = mutableStateMapOf<Int, Boolean>()
    var now by mutableLongStateOf(SystemClock.elapsedRealtime())
        private set
    /** Есть ли разрешение на уведомления (Android 13+ спрашивает отдельно). */
    var askNotifications by mutableStateOf(false)

    fun isRunning(step: Int) = running.containsKey(step)

    /** Доля прошедшего времени (для кольца вокруг номера шага). */
    fun progress(step: Int): Float {
        if (finished[step] == true) return 1f
        val r = running[step] ?: return 0f
        if (r.total <= 0) return 0f
        return min(1f, max(0f, (now - r.start).toFloat() / r.total))
    }

    /** «5:42» — сколько осталось. */
    fun remaining(step: Int): String? {
        val r = running[step] ?: return null
        val s = max(0, ceil((r.end - now) / 1000.0).toInt())
        return "%d:%02d".format(s / 60, s % 60)
    }

    fun toggle(step: Int, minutes: Int, title: String) {
        if (running.containsKey(step)) { running.remove(step); cancelAlarm(step); return }
        finished.remove(step)
        val start = SystemClock.elapsedRealtime()
        running[step] = Running(start, start + minutes * 60_000L)
        scheduleAlarm(step, minutes, title)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) askNotifications = true
    }

    /** Вызывается раз в полсекунды, пока экран рецепта открыт. */
    fun tick() {
        if (running.isEmpty()) return
        now = SystemClock.elapsedRealtime()
        for ((step, r) in running.toMap()) if (r.end <= now) {
            running.remove(step)
            finished[step] = true
            cancelAlarm(step)
            runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90).startTone(ToneGenerator.TONE_PROP_BEEP2, 600) }
            onFinish(step)
        }
    }

    fun dispose() { running.keys.toList().forEach { cancelAlarm(it) } }

    // ── уведомление на случай, если телефон заблокирован или приложение свёрнуто ──

    private fun intent(step: Int, title: String = "") = Intent(ctx, TimerReceiver::class.java)
        .putExtra("title", recipeName).putExtra("text", title).putExtra("id", step + recipeName.hashCode())

    private fun pending(step: Int, title: String = ""): PendingIntent =
        PendingIntent.getBroadcast(ctx, step + recipeName.hashCode(), intent(step, title), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun scheduleAlarm(step: Int, minutes: Int, title: String) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val at = SystemClock.elapsedRealtime() + minutes * 60_000L
        runCatching {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending(step, title))
            else am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending(step, title))
        }
    }

    private fun cancelAlarm(step: Int) {
        runCatching { ctx.getSystemService(AlarmManager::class.java)?.cancel(pending(step)) }
    }
}

/** Показывает уведомление «Шаг N: время вышло». */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("timers", "Таймеры · Timer", NotificationManager.IMPORTANCE_HIGH))
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, "timers")
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(i.getStringExtra("title"))
            .setContentText(i.getStringExtra("text"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        nm.notify(i.getIntExtra("id", 1), n)
    }
}
