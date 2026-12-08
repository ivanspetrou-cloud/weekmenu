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

/** Экран Pro: что даёт, три тарифа (месяц, год, навсегда), пробная неделя, восстановление покупок. */
@Composable
fun PaywallSheet(env: AppEnv, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var plan by rememberSaveable { mutableStateOf(Pro.YEARLY) }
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
            SmallText(if (Pro.hasTrial(plan)) t("Первые 7 дней бесплатно, потом — выбранный тариф.") else t("Один платёж — и всё открыто навсегда."))
        }
        Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Feature(Icons.Outlined.RestaurantMenu, t("Все 500+ рецептов"), t("В бесплатной версии — 190"))
            Feature(Icons.Outlined.PhotoLibrary, t("Готовка по шагам с картинками"), t("Каждый шаг крупно, с рисунком — не собьёшься"))
            Feature(Icons.Outlined.Groups, t("Вся семья — до 6 человек"), t("В бесплатной версии — двое"))
            Feature(Icons.Outlined.Insights, t("Меню «Больше белка» и «Быстро и просто»"), t("И белки, жиры, углеводы за каждый день"))
            Feature(Icons.Outlined.Kitchen, t("Что есть дома и подборки"), t("Меню из запасов и свои списки рецептов"))
        }
        if (!Pro.active) {
            PlanRow(t("На месяц"), Pro.price(Pro.MONTHLY), t("в месяц"), null, plan == Pro.MONTHLY) { plan = Pro.MONTHLY }
            PlanRow(t("На год"), Pro.price(Pro.YEARLY), t("в год"), t("Выгоднее всего"), plan == Pro.YEARLY) { plan = Pro.YEARLY }
            PlanRow(t("Навсегда"), Pro.price(Pro.LIFETIME), t("один платёж"), null, plan == Pro.LIFETIME) { plan = Pro.LIFETIME }
            PrimaryButton(
                if (Pro.hasTrial(plan)) t("Попробовать 7 дней бесплатно") else t("Купить навсегда"),
                Modifier.fillMaxWidth().padding(top = 6.dp),
            ) {
                val act = ctx.activity()
                if (act == null || !env.billing.buy(act, plan)) {
                    if (BuildConfig.PRO_TOGGLE) { Pro.forceDebug(true); env.toast(t("Отладка: магазина нет, Pro включён")) }
                    else env.toast(t("Покупки пока недоступны. Проверь, что вошёл в Google Play, и попробуй позже."))
                }
            }
            SmallText(
                when (plan) {
                    Pro.MONTHLY -> Loc.pick("Потом ${Pro.price(plan)} в месяц. Отменить можно когда угодно в Google Play — до конца пробной недели ничего не спишется.",
                        "Then ${Pro.price(plan)} a month. Cancel anytime in Google Play — you won’t be charged during the free week.",
                        "Danach ${Pro.price(plan)} im Monat. Jederzeit in Google Play kündbar — in der Probewoche wird nichts abgebucht.")
                    Pro.YEARLY -> Loc.pick("Потом ${Pro.price(plan)} в год. Отменить можно когда угодно в Google Play — до конца пробной недели ничего не спишется.",
                        "Then ${Pro.price(plan)} a year. Cancel anytime in Google Play — you won’t be charged during the free week.",
                        "Danach ${Pro.price(plan)} im Jahr. Jederzeit in Google Play kündbar — in der Probewoche wird nichts abgebucht.")
                    else -> t("Без подписки: платишь один раз, Pro остаётся с тобой и на новом телефоне с тем же аккаунтом Google.")
                },
                Modifier.fillMaxWidth(),
            )
        } else if (Pro.owned) {
            LinkButton(t("Управлять подпиской в Google Play")) {
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions?package=${ctx.packageName}"))) }
            }
        }
        if (BuildConfig.PRO_TOGGLE) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            LinkButton(if (Pro.active) t("Отладка: выключить Pro") else t("Отладка: включить Pro"), color = Theme.inkSoft) {
                Pro.forceDebug(!Pro.active)
            }
        }
    }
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
