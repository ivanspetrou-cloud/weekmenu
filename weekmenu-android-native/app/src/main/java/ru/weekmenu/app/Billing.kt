package ru.weekmenu.app

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.weekmenu.app.core.Pro

/**
 * Покупки через Google Play: подписка на месяц или год (с пробной неделей) и покупка навсегда.
 * Pro открыт, пока у пользователя есть оплаченная покупка любого из трёх товаров.
 */
class Billing(context: Context, private val onMessage: (String) -> Unit) : PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val details = HashMap<String, ProductDetails>()
    private var connecting = false

    private val client = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Подключиться к магазину, загрузить цены и проверить покупки. После обрыва библиотека переподключается сама. */
    fun connect() {
        if (connecting) return
        if (client.isReady) { scope.launch { loadProducts(); refresh() }; return }
        connecting = true
        Pro.store = Pro.Store.LOADING
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(r: BillingResult) {
                scope.launch {
                    connecting = false
                    if (r.responseCode == BillingClient.BillingResponseCode.OK) { loadProducts(); refresh() }
                    else if (details.isEmpty()) Pro.store = Pro.Store.FAILED
                }
            }
            override fun onBillingServiceDisconnected() { connecting = false }
        })
    }

    private suspend fun loadProducts() {
        if (details.isEmpty()) Pro.store = Pro.Store.LOADING
        suspend fun query(type: String, ids: List<String>) {
            val params = QueryProductDetailsParams.newBuilder().setProductList(ids.map {
                QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(type).build()
            }).build()
            val res = client.queryProductDetails(params)
            res.productDetailsList?.forEach { d ->
                details[d.productId] = d
                if (type == BillingClient.ProductType.SUBS) {
                    val offers = d.subscriptionOfferDetails.orEmpty()
                    // цена — по базовому плану (без скидок), пробный период — если есть бесплатная фаза
                    offers.firstOrNull { it.offerId == null }?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice?.let { Pro.prices[d.productId] = it }
                    Pro.trials[d.productId] = offers.any { o -> o.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L } }
                } else {
                    d.oneTimePurchaseOfferDetails?.formattedPrice?.let { Pro.prices[d.productId] = it }
                    Pro.trials[d.productId] = false
                }
            }
        }
        query(BillingClient.ProductType.SUBS, Pro.subs)
        query(BillingClient.ProductType.INAPP, listOf(Pro.LIFETIME))
        Pro.store = if (Pro.prices.isNotEmpty()) Pro.Store.READY else Pro.Store.FAILED
    }

    /** Спросить у магазина, что куплено. Возвращает, есть ли Pro; null — магазин недоступен. */
    suspend fun refresh(): Boolean? {
        if (!client.isReady) return null
        val subs = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build())
        val inapp = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build())
        if (subs.billingResult.responseCode != BillingClient.BillingResponseCode.OK ||
            inapp.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return null
        val all = subs.purchasesList + inapp.purchasesList
        all.forEach { acknowledge(it) }
        val paid = all.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }.flatMap { it.productsList }
        val has = paid.any { it.productId in Pro.all }
        Pro.markOwned(has, paid.any { it.productId == Pro.LIFETIME }, paid.any { it.productId in Pro.subs && it.isAutoRenewing == true })
        return has
    }

    private suspend fun acknowledge(p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED || p.isAcknowledged) return
        client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
    }

    /** Открыть окно оплаты Google Play. false — товара нет (магазин не ответил или товар не заведён). */
    fun buy(activity: Activity, id: String): Boolean {
        val d = details[id] ?: return false
        val b = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        if (id in Pro.subs) {
            val offers = d.subscriptionOfferDetails.orEmpty()
            // с пробной неделей, если она положена этому покупателю; иначе базовый план
            val offer = offers.firstOrNull { o -> o.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L } } ?: offers.firstOrNull()
            b.setOfferToken(offer?.offerToken ?: return false)
        }
        val r = client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(b.build())).build())
        return r.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(r: BillingResult, purchases: MutableList<Purchase>?) {
        when (r.responseCode) {
            BillingClient.BillingResponseCode.OK -> scope.launch {
                purchases.orEmpty().forEach { acknowledge(it) }
                val bought = purchases.orEmpty().any { p -> p.purchaseState == Purchase.PurchaseState.PURCHASED && p.productsList.any { it.productId in Pro.all } }
                if (bought) { if (refresh() != true) Pro.markOwned(true); onMessage(ru.weekmenu.app.core.t("Pro открыт. Спасибо!")) }
                else if (purchases.orEmpty().any { it.purchaseState == Purchase.PurchaseState.PENDING })
                    onMessage(ru.weekmenu.app.core.t("Оплата ещё идёт — Pro откроется, как только она пройдёт."))
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { refresh() }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> onMessage(ru.weekmenu.app.core.t("Не получилось оплатить. Попробуй ещё раз."))
        }
    }
}
