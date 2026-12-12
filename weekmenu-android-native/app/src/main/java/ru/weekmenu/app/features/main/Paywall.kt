package ru.weekmenu.app.features.main

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.BuildConfig
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.Pro
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.Haptics
import ru.weekmenu.app.ui.LinkButton
import ru.weekmenu.app.ui.PrimaryButton
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.inked
import ru.weekmenu.app.ui.pressable

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** Страницы на трёх языках; лежат в папке docs и публикуются через GitHub Pages. */
private fun legalUrl(page: String) = "https://ivanspetrou-cloud.github.io/weekmenu/$page-${Loc.lang.code}.html"

/** Экран Pro: что даёт, три тарифа (месяц, год, навсегда), пробная неделя, восстановление покупок. */
@Composable
fun PaywallSheet(env: AppEnv, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by rememberSaveable { mutableStateOf(Pro.YEARLY) }
    // показываем только тарифы, у которых есть настоящая цена
    val offered = Pro.all.filter { Pro.price(it) != null }
    val plan = if (picked in offered) picked else offered.firstOrNull() ?: picked
    val openUrl = { url: String -> runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }; Unit }
    val manage = { openUrl("https://play.google.com/store/account/subscriptions?package=${ctx.packageName}") }
    val buy = { id: String ->
        val act = ctx.activity()
        if (act == null || !env.billing.buy(act, id)) env.toast(t("Покупки пока недоступны. Проверь, что вошёл в Google Play, и попробуй позже."))
    }
    LaunchedEffect(Unit) { if (Pro.store == Pro.Store.FAILED) env.billing.connect() }
    // купили — закрываем сами: открытая функция уже доступна
    val wasActive = remember { Pro.active }
    LaunchedEffect(Pro.active) { if (Pro.active && !wasActive) { Haptics.play(Haptics.Kind.MATCH); onClose() } }

    SheetColumn {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).pressable(onClick = onClose).inked(Theme.paper, CircleShape, 2.dp)
                .semantics { contentDescription = t("Закрыть") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, null, tint = Theme.ink, modifier = Modifier.size(18.dp))
            }
            Box(Modifier.weight(1f))
            LinkButton(t("Восстановить покупки"), color = Theme.inkSoft) {
                scope.launch {
                    env.toast(when (env.billing.refresh()) {
                        true -> t("Pro восстановлен")
                        false -> t("Покупок на этом аккаунте Google Play не найдено")
                        null -> t("Google Play сейчас недоступен. Попробуй позже.")
                    })
                }
            }
        }
        Text(t("Готовь больше,\nдумай меньше"), style = Theme.display(30f), modifier = Modifier.padding(top = 6.dp))
        if (Pro.active) {
            SmallText(t("Pro уже открыт на этом телефоне. Спасибо, что поддерживаешь приложение!"))
        } else {
            SmallText(when {
                plan !in offered -> t("Подписка на месяц или год либо один платёж навсегда.")
                Pro.hasTrial(plan) -> t("Первые 7 дней бесплатно, потом — выбранный тариф.")
                plan in Pro.subs -> t("Подписка продлевается сама, отменить можно в любой момент.")
                else -> t("Один платёж — и всё открыто навсегда.")
            })
        }
        Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Feature(Icons.Outlined.RestaurantMenu, t("Все 500+ рецептов"), t("В бесплатной версии — 190"))
            Feature(Icons.Outlined.PhotoLibrary, t("Готовка по шагам с картинками"), t("Каждый шаг крупно, с рисунком — не собьёшься"))
            Feature(Icons.Outlined.Groups, t("Вся семья — до 6 человек"), t("В бесплатной версии — двое"))
            Feature(Icons.Outlined.Insights, t("Меню «Больше белка» и «Быстро и просто»"), t("И белки, жиры, углеводы за каждый день"))
            Feature(Icons.Outlined.Kitchen, t("Что есть дома и подборки"), t("Меню из запасов и свои списки рецептов"))
        }
        if (!Pro.active) {
            when {
                offered.isNotEmpty() -> {
                    PlanRows(offered, plan) { picked = it }
                    PrimaryButton(
                        when {
                            Pro.hasTrial(plan) -> t("Попробовать 7 дней бесплатно")
                            plan in Pro.subs -> t("Оформить подписку")
                            else -> t("Купить навсегда")
                        },
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                    ) { buy(plan) }
                    SmallText(finePrint(plan))
                }
                Pro.store == Pro.Store.LOADING -> SmallText(t("Загружаем цены из Google Play…"))
                else -> {
                    SmallText(t("Не получилось загрузить цены из Google Play. Проверь интернет и что вошёл в аккаунт Google."))
                    PrimaryButton(t("Попробовать ещё раз"), Modifier.fillMaxWidth().padding(top = 6.dp)) { env.billing.connect() }
                }
            }
        } else if (Pro.owned) {
            if (Pro.forever) {
                if (Pro.subRenews) Notice(t("У тебя уже есть Pro навсегда, а подписка всё ещё продлевается. Отмени её, чтобы не платить дважды."))
            } else if (Pro.price(Pro.LIFETIME) != null) {
                PlanRows(listOf(Pro.LIFETIME), Pro.LIFETIME) {}
                if (Pro.subRenews) Notice(t("Подписка сама не отменится. После покупки отмени её в Google Play, иначе будешь платить дважды."))
                PrimaryButton(t("Купить навсегда"), Modifier.fillMaxWidth().padding(top = 6.dp)) { buy(Pro.LIFETIME) }
            }
            // у купивших навсегда без подписки управлять нечем
            if (!Pro.forever || Pro.subRenews) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { LinkButton(t("Управлять подпиской в Google Play")) { manage() } }
        }
        Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LinkButton(t("Условия использования"), color = Theme.inkSoft) { openUrl(legalUrl("terms")) }
            LinkButton(t("Политика конфиденциальности"), color = Theme.inkSoft) { openUrl(legalUrl("privacy")) }
        }
        if (BuildConfig.PRO_TOGGLE) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            LinkButton(if (Pro.active) t("Отладка: выключить Pro") else t("Отладка: включить Pro"), color = Theme.inkSoft) {
                Pro.forceDebug(!Pro.active)
            }
        }
    }
}

/** Условия под кнопкой: цена, автопродление, отмена. */
private fun finePrint(plan: String): String {
    val price = Pro.price(plan).orEmpty()
    val trial = Pro.hasTrial(plan)
    val year = plan == Pro.YEARLY
    return when {
        plan !in Pro.subs -> t("Без подписки: платишь один раз, Pro остаётся с тобой и на новом телефоне с тем же аккаунтом Google.")
        trial -> Loc.pick(
            "Потом $price ${if (year) "в год" else "в месяц"}, подписка продлевается сама. Отменить можно когда угодно в Google Play — если успеть до конца пробной недели, ничего не спишется.",
            "Then $price a ${if (year) "year" else "month"}, renewing automatically. Cancel anytime in Google Play — you won’t be charged if you cancel before the free week ends.",
            "Danach $price im ${if (year) "Jahr" else "Monat"}, verlängert sich automatisch. Jederzeit in Google Play kündbar — wenn du vor Ende der Probewoche kündigst, wird nichts abgebucht.")
        else -> Loc.pick(
            "$price ${if (year) "в год" else "в месяц"}, подписка продлевается сама. Отменить можно когда угодно в Google Play.",
            "$price a ${if (year) "year" else "month"}, renewing automatically. Cancel anytime in Google Play.",
            "$price im ${if (year) "Jahr" else "Monat"}, verlängert sich automatisch. Jederzeit in Google Play kündbar.")
    }
}

@Composable
private fun PlanRows(ids: List<String>, selected: String, onPick: (String) -> Unit) {
    for (id in ids) {
        val price = Pro.price(id) ?: continue
        when (id) {
            Pro.MONTHLY -> PlanRow(t("На месяц"), price, t("в месяц"), null, selected == id) { onPick(id) }
            Pro.YEARLY -> PlanRow(t("На год"), price, t("в год"), t("Выгоднее всего"), selected == id) { onPick(id) }
            else -> PlanRow(t("Навсегда"), price, t("один платёж"), null, selected == id) { onPick(id) }
        }
    }
}

/** Предупреждение, которое нельзя пропустить. */
@Composable
private fun Notice(text: String) {
    Text(text, style = Theme.body(14.5f, FontWeight.SemiBold), modifier = Modifier.fillMaxWidth().inkCard(Theme.paper, 18.dp, 14.dp, 3.dp))
}

@Composable
private fun Feature(icon: ImageVector, title: String, hint: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).inked(Theme.lemon, RoundedCornerShape(12.dp), 2.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Theme.ink, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Theme.body(15.5f, FontWeight.Bold))
            Text(hint, style = Theme.small)
        }
    }
}

@Composable
private fun PlanRow(title: String, price: String, per: String, badge: String?, selected: Boolean, onClick: () -> Unit) {
    val fill by animateColorAsState(if (selected) Theme.selected else Theme.paper, ru.weekmenu.app.ui.Motion.color, label = "plan")
    Box(Modifier.padding(top = if (badge != null) 8.dp else 0.dp)) {
        Row(
            Modifier.fillMaxWidth().semantics { this.selected = selected }
                .pressable(role = Role.RadioButton, haptic = false) { if (!selected) Haptics.play(Haptics.Kind.TICK); onClick() }
                .inkCard(fill, 18.dp, 14.dp, if (selected) 4.dp else 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = Theme.body(16f, FontWeight.Bold, Theme.fg(selected)), modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(price, style = Theme.body(17f, FontWeight.ExtraBold, Theme.fg(selected)))
                Text(per, style = Theme.body(12.5f, color = Theme.fgSoft(selected)))
            }
        }
        if (badge != null) Text(
            badge, style = Theme.body(11.5f, FontWeight.Bold, Color.White),
            modifier = Modifier.offset(x = 14.dp, y = (-10).dp).inked(Theme.cherry, RoundedCornerShape(10.dp), 1.5.dp).padding(horizontal = 9.dp, vertical = 2.dp),
        )
    }
}
