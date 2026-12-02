package ru.weekmenu.app.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Тактильный отклик по смыслу действия, а не «просто вибрация».
 *
 * На телефонах с хорошим линейным мотором (Android 11+, поддержка «примитивов») играем составные эффекты:
 * короткий щелчок, мягкий «тук», нарастание, глухой удар — их мотор отрабатывает чётко и без гула.
 * Где примитивов нет — встроенные эффекты системы (щелчок, двойной щелчок, сильный щелчок), их производитель
 * настраивает под свой мотор. На совсем старых — короткая вибрация по таймингам.
 * Сила из настроек: 0 — выкл, 1 — слабая, 2 — средняя, 3 — сильная.
 */
object Haptics {
    enum class Kind {
        /** Переключение: вкладка, день, пункт переключателя, чип. */
        TICK,
        /** Отметили (куплено, прибор есть). */
        ON,
        /** Сняли отметку. */
        OFF,
        /** Карточку дотянули до порога «хочу/нет» — отпускай. */
        THRESHOLD,
        /** Карточка улетела вправо. */
        LIKE,
        /** Карточка улетела влево. */
        NOPE,
        /** Совпадение. */
        MATCH,
        /** Готово: список скопирован. */
        SUCCESS,
    }

    private var app: Context? = null
    private val vibrator: Vibrator? by lazy {
        val c = app ?: return@lazy null
        runCatching {
            if (Build.VERSION.SDK_INT >= 31) c.getSystemService(VibratorManager::class.java).defaultVibrator
            else @Suppress("DEPRECATION") c.getSystemService(Vibrator::class.java)
        }.getOrNull()
    }

    fun init(context: Context) { app = context.applicationContext }

    /** Мотор умеет составные эффекты — тогда отклик «дорогой». */
    val rich: Boolean by lazy {
        val v = vibrator ?: return@lazy false
        Build.VERSION.SDK_INT >= 30 && runCatching {
            v.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            )
        }.getOrDefault(false)
    }

    fun play(kind: Kind) {
        val level = Look.haptics
        if (level == 0) return
        val v = vibrator ?: return
        if (!runCatching { v.hasVibrator() }.getOrDefault(false)) return
        runCatching {
            when {
                rich -> v.vibrate(composition(kind, level))
                Build.VERSION.SDK_INT >= 29 -> v.vibrate(predefined(kind, level))
                Build.VERSION.SDK_INT >= 26 -> v.vibrate(waveform(kind, level, v.hasAmplitudeControl()))
                else -> @Suppress("DEPRECATION") v.vibrate(timings(kind, level), -1)
            }
        }
    }

    // ── Android 11+: составные эффекты ──
    private fun composition(kind: Kind, level: Int): VibrationEffect {
        val k = when (level) { 1 -> 0.45f; 3 -> 1f; else -> 0.75f }
        val c = VibrationEffect.startComposition()
        fun add(p: Int, scale: Float, delay: Int = 0) = c.addPrimitive(p, (scale * k).coerceIn(0.05f, 1f), delay)
        val thud = if (Build.VERSION.SDK_INT >= 31 && runCatching { vibrator!!.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) }.getOrDefault(false))
            VibrationEffect.Composition.PRIMITIVE_THUD else VibrationEffect.Composition.PRIMITIVE_CLICK
        val lowTick = if (Build.VERSION.SDK_INT >= 31 && runCatching { vibrator!!.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) }.getOrDefault(false))
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK else VibrationEffect.Composition.PRIMITIVE_TICK
        when (kind) {
            Kind.TICK -> add(VibrationEffect.Composition.PRIMITIVE_TICK, 0.7f)
            Kind.ON -> add(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f)
            Kind.OFF -> add(lowTick, 0.8f)
            Kind.THRESHOLD -> add(VibrationEffect.Composition.PRIMITIVE_TICK, 1f)
            Kind.LIKE -> { add(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.6f); add(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 10) }
            Kind.NOPE -> add(thud, 0.9f)
            Kind.MATCH -> {
                add(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.7f)
                add(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 20)
                add(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f, 110)
            }
            Kind.SUCCESS -> { add(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f); add(VibrationEffect.Composition.PRIMITIVE_TICK, 0.8f, 70) }
        }
        return c.compose()
    }

    // ── Android 10: встроенные эффекты ──
    private fun predefined(kind: Kind, level: Int): VibrationEffect = VibrationEffect.createPredefined(
        when (kind) {
            Kind.TICK, Kind.OFF, Kind.THRESHOLD -> VibrationEffect.EFFECT_TICK
            Kind.ON -> if (level == 1) VibrationEffect.EFFECT_TICK else VibrationEffect.EFFECT_CLICK
            Kind.LIKE -> if (level == 3) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK
            Kind.NOPE -> VibrationEffect.EFFECT_CLICK
            Kind.MATCH, Kind.SUCCESS -> VibrationEffect.EFFECT_DOUBLE_CLICK
        }
    )

    // ── Старые телефоны: тайминги ──
    private fun timings(kind: Kind, level: Int): LongArray {
        val k = when (level) { 1 -> 0.7f; 3 -> 1.5f; else -> 1f }
        val base = when (kind) {
            Kind.TICK, Kind.OFF, Kind.THRESHOLD -> longArrayOf(0, 8)
            Kind.ON -> longArrayOf(0, 14)
            Kind.LIKE -> longArrayOf(0, 25)
            Kind.NOPE -> longArrayOf(0, 12)
            Kind.MATCH -> longArrayOf(0, 30, 60, 40)
            Kind.SUCCESS -> longArrayOf(0, 20, 40, 20)
        }
        return LongArray(base.size) { i -> if (i % 2 == 1) (base[i] * k).toLong().coerceAtLeast(5) else base[i] }
    }

    private fun waveform(kind: Kind, level: Int, amplitude: Boolean): VibrationEffect {
        val t = timings(kind, level)
        val amp = when (level) { 1 -> 70; 3 -> 255; else -> 160 }
        return if (amplitude) VibrationEffect.createWaveform(t, IntArray(t.size) { i -> if (i % 2 == 1) amp else 0 }, -1)
        else VibrationEffect.createWaveform(t, -1)
    }
}
