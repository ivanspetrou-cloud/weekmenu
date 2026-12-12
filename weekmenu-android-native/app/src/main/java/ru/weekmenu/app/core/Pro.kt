package ru.weekmenu.app.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Платная версия. owned — куплено (подписка или навсегда), по данным магазина; запоминается,
 * чтобы без сети Pro не пропадал. debug — переключатель для проверки в отладочной сборке.
 */
object Pro {
    private const val PREFS = "pro"
    private var app: Context? = null

    /** Сколько людей в бесплатной версии. */
    const val FREE_PEOPLE = 2
    const val MAX_PEOPLE = 6
    /** Варианты меню, которые есть только в Pro. */
    val proVariants = setOf("protein", "fast")

    // товары в магазине
    const val MONTHLY = "pro_monthly"
    const val YEARLY = "pro_yearly"
    const val LIFETIME = "pro_lifetime"
    val subs = listOf(MONTHLY, YEARLY)
    val all = listOf(MONTHLY, YEARLY, LIFETIME)

    var owned by mutableStateOf(false)
        private set
    var debug by mutableStateOf<Boolean?>(null)
        private set
    val active: Boolean get() = debug ?: owned

    /** Куплено навсегда. */
    var forever by mutableStateOf(false)
        private set
    /** Есть подписка, которая продлится сама: вместе с покупкой навсегда это двойная оплата. */
    var subRenews by mutableStateOf(false)
        private set

    /** Загрузились ли товары из магазина. Без них цен не показываем. */
    enum class Store { LOADING, READY, FAILED }
    var store by mutableStateOf(Store.LOADING)

    /** Цены из магазина в валюте покупателя: товар → «2,99 €». Пусто, пока магазин не ответил. */
    val prices = mutableStateMapOf<String, String>()
    /** Товары с пробным периодом. */
    val trials = mutableStateMapOf<String, Boolean>()

    fun init(context: Context) {
        app = context.applicationContext
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        owned = p.getBoolean("owned", false)
        // в магазинной сборке отладочный переключатель не действует, даже если остался от тестовой
        debug = if (ru.weekmenu.app.BuildConfig.PRO_TOGGLE && p.contains("debug")) p.getBoolean("debug", false) else null
    }

    fun markOwned(v: Boolean, forever: Boolean = false, subRenews: Boolean = false) {
        owned = v
        this.forever = forever
        this.subRenews = subRenews
        app?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putBoolean("owned", v)?.apply()
    }

    fun forceDebug(v: Boolean?) {
        debug = v
        app?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.apply { if (v == null) remove("debug") else putBoolean("debug", v) }?.apply()
    }

    /** Цена из магазина; null — магазин её не дал, выдумывать нельзя. */
    fun price(id: String): String? = prices[id]
    /** Пробная неделя обещана, только если её подтвердил магазин. */
    fun hasTrial(id: String) = trials[id] == true
}
