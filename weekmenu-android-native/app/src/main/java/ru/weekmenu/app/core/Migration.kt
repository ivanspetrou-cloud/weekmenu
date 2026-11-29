package ru.weekmenu.app.core

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Перенос прогресса из старой веб-версии (Capacitor). Она хранила всё в localStorage WebView
 * по адресу https://localhost — у нового приложения тот же applicationId, поэтому эти данные
 * лежат в его же папке. Открываем невидимый WebView на том же адресе, читаем localStorage
 * и переводим веб-формат в нативный.
 */
object Migration {
    private const val ORIGIN = "https://localhost/"

    /** Есть ли следы старой веб-версии (папка данных WebView). */
    fun hasLegacyWebData(c: Context): Boolean = File(c.applicationInfo.dataDir, "app_webview").exists()

    @SuppressLint("SetJavaScriptEnabled")
    fun readLegacy(c: Context, done: (state: String?, lang: String?, detail: String?) -> Unit) {
        val wv = WebView(c)
        var finished = false
        fun finish(a: String?, b: String?, d: String?) {
            if (finished) return
            finished = true
            done(a, b, d)
            wv.destroy()
        }
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.webViewClient = object : WebViewClient() {
            // отвечаем пустой страницей на https://localhost — как это делал Capacitor, origin тот же
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                if (request.url.host == "localhost") WebResourceResponse("text/html", "utf-8", "<!doctype html><html><body></body></html>".byteInputStream()) else null

            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(
                    "(function(){try{return JSON.stringify([localStorage.getItem('weekmenu.v2'),localStorage.getItem('weekmenu.lang'),localStorage.getItem('weekmenu.detail')]);}catch(e){return null;}})()",
                ) { res ->
                    val arr = runCatching {
                        val inner = json.parseToJsonElement(res).jsonPrimitive.content   // строка JSON внутри строки
                        json.parseToJsonElement(inner).jsonArray
                    }.getOrNull()
                    fun at(i: Int) = arr?.getOrNull(i)?.let { if (it is JsonNull) null else it.jsonPrimitive.content }
                    finish(at(0), at(1), at(2))
                }
            }
        }
        wv.postDelayed({ finish(null, null, null) }, 8000)
        wv.loadUrl(ORIGIN)
    }

    // ── веб-формат → нативный ──

    private fun JsonElement?.str(): String? = (this as? JsonPrimitive)?.let { if (it is JsonNull) null else it.content }
    private fun JsonElement?.num(): Double? = (this as? JsonPrimitive)?.let { p -> p.doubleOrNull ?: p.content.replace(',', '.').trim().toDoubleOrNull() }
    private fun JsonElement?.int(): Int? = (this as? JsonPrimitive)?.let { p -> p.intOrNull ?: p.content.trim().toDoubleOrNull()?.toInt() }
    private fun JsonElement?.obj(): JsonObject? = this as? JsonObject
    private fun JsonElement?.arr(): JsonArray? = this as? JsonArray

    fun convert(raw: String): AppState? = runCatching {
        val o = json.parseToJsonElement(raw).jsonObject
        if (o["v"].int() != 2) return null
        val def = AppState()

        val people = o["people"].arr()?.mapNotNull { e ->
            val p = e.obj() ?: return@mapNotNull null
            Person(
                id = p["id"].str() ?: return@mapNotNull null,
                name = p["name"].str() ?: "",
                sex = p["sex"].str()?.takeIf { it == "m" || it == "f" } ?: "",
                age = p["age"].int(),
                height = p["h"].num(),
                weight = p["w"].num(),
                activity = p["act"].num() ?: 1.375,
                goal = p["goal"].str() ?: "gentle",
                exclude = p["exclude"].arr()?.mapNotNull { it.str() } ?: emptyList(),
            )
        }?.takeIf { it.isNotEmpty() } ?: def.people

        val kitchen = o["kitchen"].obj()?.mapValues { (it.value as? JsonPrimitive)?.booleanOrNull ?: false } ?: def.kitchen

        val pr = o["prefs"].obj()
        val prefs = Prefs(
            maxTime = pr?.get("maxTime").int() ?: 60,
            meals = pr?.get("meals").obj()?.mapValues { (it.value as? JsonPrimitive)?.booleanOrNull ?: false } ?: def.prefs.meals,
            style = pr?.get("style").str() ?: "leftovers",
            start = pr?.get("start").str() ?: def.prefs.start,
            fastFood = (pr?.get("ff").int() ?: 2).coerceIn(0, 3),
            country = pr?.get("country").str(),
        )

        val votes = o["votes"].obj()?.mapValues { (_, m) -> m.obj()?.mapNotNull { (rid, v) -> v.int()?.let { rid to it } }?.toMap() ?: emptyMap() } ?: emptyMap()

        val plan = o["plan"].obj()?.let { p ->
            val ids = people.map { it.id }
            val days = (p["days"].arr() ?: JsonArray(emptyList())).map { d ->
                d.obj()?.mapValues { (_, v) -> v.arr()?.mapNotNull { it.int() } ?: listOfNotNull(v.int()) } ?: emptyMap()
            }
            val batches = p["batches"].arr()?.mapNotNull { e ->
                val b = e.obj() ?: return@mapNotNull null
                Batch(
                    id = b["id"].int() ?: return@mapNotNull null,
                    rid = b["rid"].str() ?: return@mapNotNull null,
                    slot = Slot.of(b["slot"].str() ?: "") ?: return@mapNotNull null,
                    cookDay = b["cookDay"].int() ?: 0,
                    eat = b["eat"].arr()?.mapNotNull { x ->
                        val a = x.arr() ?: return@mapNotNull null
                        val d = a.getOrNull(0).int() ?: return@mapNotNull null
                        val s = Slot.of(a.getOrNull(1).str() ?: "") ?: return@mapNotNull null
                        Eat(d, s)
                    } ?: emptyList(),
                    who = b["who"].arr()?.mapNotNull { it.str() } ?: ids,
                )
            } ?: emptyList()
            if (days.size == 7) Plan(p["key"].str() ?: "variety", p["seed"].int() ?: 1, p["start"].str() ?: prefs.start, days, batches) else null
        }

        val stepName = o["step"].str()
        val step = Step.entries.firstOrNull { it.name.lowercase() == stepName } ?: Step.WELCOME
        AppState(
            step = if (step == Step.APP && plan == null) Step.VARIANTS else step,
            people = people,
            kitchen = def.kitchen + kitchen,
            prefs = prefs,
            votes = votes,
            plan = plan,
            checked = o["checked"].obj()?.mapValues { (it.value as? JsonPrimitive)?.booleanOrNull ?: false }?.filterValues { it } ?: emptyMap(),
            extra = o["extra"].arr()?.mapNotNull { e ->
                val x = e.obj() ?: return@mapNotNull null
                ExtraItem(x["id"].str() ?: return@mapNotNull null, x["t"].str() ?: x["text"].str() ?: return@mapNotNull null)
            } ?: emptyList(),
        )
    }.getOrNull()
}
