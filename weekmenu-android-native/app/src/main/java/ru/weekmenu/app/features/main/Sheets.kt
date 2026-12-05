package ru.weekmenu.app.features.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.Sheet
import ru.weekmenu.app.core.CookStyle
import ru.weekmenu.app.core.Device
import ru.weekmenu.app.core.Lang
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.Planner
import ru.weekmenu.app.core.Recipe
import ru.weekmenu.app.core.Slot
import ru.weekmenu.app.core.Step
import ru.weekmenu.app.core.Txt
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.DishImage
import ru.weekmenu.app.ui.LinkButton
import ru.weekmenu.app.ui.Note
import ru.weekmenu.app.ui.OptionRow
import ru.weekmenu.app.ui.Pill
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.TimeTag
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.pressable
import kotlin.math.abs
import kotlin.math.max

@Composable
internal fun SheetHeader(title: String, onClose: () -> Unit, big: Float = 24f) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = Theme.display(big), modifier = Modifier.weight(1f))
        Box(Modifier.size(38.dp).pressable(onClick = onClose).inked(Theme.paper, CircleShape, 2.dp)
            .semantics { contentDescription = t("Закрыть") }, contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Close, null, tint = Theme.ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun SheetColumn(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Theme.gutter).padding(bottom = 24.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}

// ───────── Замена блюда ─────────

@Composable
fun SwapSheet(env: AppEnv, batchId: Int, onClose: () -> Unit) {
    val st = env.state
    val plan = st.plan ?: return
    val b = plan.batches.getOrNull(batchId) ?: return
    val cur = env.catalog[b.rid] ?: return
    val pl = env.planner
    val ppl = pl.peopleOf(b)
    val now = Txt.swapNow(b.eat.size, if (ppl.size < st.people.size) ppl.joinToString(", ") { it.name } else null)
    // ближе всего по калориям и БЖУ; совпадения и то, что нравится, — чуть выше; повторы в плане — ниже
    val minKeeps = b.eat.size - (if (st.prefs.style == "leftovers") 1 else 0)
    fun d(a: Int, c: Int, floor: Double) = abs((a - c).toDouble()) / max(floor, c.toDouble())
    val alts = pl.available().filter { r ->
        r.id != b.rid && (if (b.slot == Slot.B) r.isBreakfast else if (b.slot == Slot.S) r.isSnack else r.isMain) &&
            (b.eat.size < 2 || r.keeps >= minKeeps) && ppl.all { pl.okEat(r, it) }
    }.map { r ->
        r to (d(r.kcal, cur.kcal, 150.0) * 3 + d(r.p, cur.p, 10.0) + d(r.f, cur.f, 8.0) * 0.6 + d(r.c, cur.c, 15.0) * 0.6 -
            (if (pl.isMatch(r)) 0.35 else if (pl.likers(r).isEmpty()) 0.0 else 0.15) + plan.batches.count { it.rid == r.id } * 0.3)
    }.sortedBy { it.second }.take(12).map { it.first }

    SheetColumn {
        SheetHeader(t("Чем заменить?"), onClose)
        SmallText(t("Похожие по калориям и БЖУ — сверху. Цифры на 1 базовую порцию, порции каждому пересчитаются сами."))
        // в тёмной теме полупрозрачная подсветка сливалась с карточками — там она сплошная
        Box(Modifier.inkCard(Theme.lemon.copy(alpha = if (ru.weekmenu.app.ui.Look.dark) 1f else 0.45f), 18.dp, 10.dp, 3.dp)) { SwapRow(cur, cur, now, false) }
        if (alts.isEmpty()) Note(t("Подходящих замен нет — попробуй ослабить фильтры в настройках."))
        alts.forEach { r ->
            Box(Modifier.pressable {
                env.update { s ->
                    val p = s.plan ?: return@update s
                    s.copy(plan = p.copy(batches = p.batches.toMutableList().also { it[batchId] = it[batchId].copy(rid = r.id) }),
                        checked = s.checked.filterKeys { it.startsWith("x:") })
                }
                onClose()
                env.toast(t("Заменено. Список покупок обновлён."))
            }.inkCard(radius = 18.dp, padding = 10.dp, shadow = 3.dp)) { SwapRow(r, cur, null, st.people.size > 1 && pl.isMatch(r)) }
        }
    }
}

@Composable
private fun SwapRow(r: Recipe, cur: Recipe, header: String?, match: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(64.dp).inked(null, RoundedCornerShape(12.dp), 1.5.dp)) { DishImage(r.id, Modifier.size(64.dp), 12.dp, small = true) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (header != null) Text(header, style = Theme.body(12f, FontWeight.Bold, Theme.inkSoft))
            Text(r.name, style = Theme.body(15f, FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Value(Txt.kcal(r.kcal), r.kcal - cur.kcal, header == null)
                Value(t("Б") + " ${r.p}", r.p - cur.p, header == null)
                Value(t("Ж") + " ${r.f}", r.f - cur.f, header == null)
                Value(t("У") + " ${r.c}", r.c - cur.c, header == null)
            }
            if (header == null) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                TimeTag(r.time)
                if (match) Pill("♥ " + Loc.pick("совпадение", "match", "Treffer"), Theme.pink)
            }
        }
    }
}

@Composable
private fun Value(text: String, delta: Int, show: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = Theme.body(12.5f, FontWeight.SemiBold))
        if (show && delta != 0) Text((if (delta > 0) "+" else "−") + abs(delta), style = Theme.body(11f, FontWeight.Bold, if (delta > 0) Theme.cherry else Theme.leaf))
    }
}

// ───────── Настройки ─────────

@Composable
fun SettingsSheet(env: AppEnv, onClose: () -> Unit) {
    val st = env.state
    val pl = env.planner
    var armed by remember { mutableStateOf(false) }
    SheetColumn {
        SheetHeader(t("Настройки"), onClose)
        OptionRow("Pro", if (ru.weekmenu.app.core.Pro.active) t("Открыт — спасибо!") else t("Все рецепты, готовка по шагам, вся семья"),
            selected = ru.weekmenu.app.core.Pro.active, onClick = { env.nav.open(Sheet.Paywall) })
        SmallText(t("После изменений меню соберётся заново."), Modifier.padding(top = 6.dp, bottom = 6.dp))
        OptionRow(t("Люди"), st.people.joinToString(", ") { it.name }, onClick = { env.nav.edit(Step.PEOPLE) })
        OptionRow(t("Цели и калораж"), st.people.joinToString(" · ") { "${it.name}: ${Txt.kcal(Planner.calc(it)?.kcal ?: 0)}" }, onClick = { env.nav.edit(Step.GOALS) })
        OptionRow(t("Кухня"), Device.all.filter { st.has(it.id) }.joinToString(", ") { it.title }, onClick = { env.nav.edit(Step.KITCHEN) })
        OptionRow(t("Предпочтения"), CookStyle.of(st.prefs.style).title, onClick = { env.nav.edit(Step.PREFS) })
        OptionRow(t("Оценить блюда"), Txt.matchCount(pl.available(ignoreVotes = true).count { pl.isMatch(it) }), onClick = { env.nav.edit(Step.PICK) })
        OptionRow("Язык · Language · Sprache", Loc.lang.title, onClick = { env.nav.close(); env.nav.open(Sheet.Language) })
        OptionRow(t("Страна для цен"), "${pl.countryName}, ${pl.currency}", onClick = { env.nav.close(); env.nav.open(Sheet.Country) })
        // оформление — только для этого устройства, меню не пересобирает
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ru.weekmenu.app.ui.SectionLabel(t("Оформление"))
            Text(t("Тема"), style = ru.weekmenu.app.ui.Theme.body(15f, FontWeight.SemiBold))
            ru.weekmenu.app.ui.Segmented(listOf("system" to t("Система"), "light" to t("Светлая"), "dark" to t("Тёмная")), ru.weekmenu.app.ui.Look.theme) {
                ru.weekmenu.app.ui.Look.chooseTheme(it)
            }
            Text(t("Вибрация"), style = ru.weekmenu.app.ui.Theme.body(15f, FontWeight.SemiBold), modifier = Modifier.padding(top = 6.dp))
            ru.weekmenu.app.ui.Segmented(listOf(0 to t("Выкл"), 1 to t("Слабая"), 2 to t("Средняя"), 3 to t("Сильная")), ru.weekmenu.app.ui.Look.haptics, haptic = false) {
                // показываем выбранную силу «вкусным» откликом — как будет при лайке
                ru.weekmenu.app.ui.Look.chooseHaptics(it)
                ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.LIKE)
            }
            SmallText(t("При выборе телефон коротко вибрирует — так сразу понятна сила."))
            ru.weekmenu.app.ui.ToggleRow(t("Не гасить экран при готовке"),
                t("Пока открыт рецепт, экран не выключается — не нужно трогать телефон грязными руками."),
                ru.weekmenu.app.ui.Look.keepAwake) { ru.weekmenu.app.ui.Look.chooseKeepAwake(it) }
        }
        Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
            AnimatedContent(armed, label = "reset") { a ->
                LinkButton(if (a) t("Точно? Нажми ещё раз — всё сотрётся") else t("Начать всё с нуля")) {
                    if (!armed) armed = true else { env.store.reset(); env.nav.restart() }
                }
            }
        }
    }
}

@Composable
fun LanguageSheet(env: AppEnv, onClose: () -> Unit) {
    SheetColumn {
        SheetHeader("Язык · Language · Sprache", onClose, 22f)
        Lang.entries.forEach { l ->
            OptionRow(l.title, null, selected = l == Loc.lang, onClick = {
                onClose()
                if (l != Loc.lang) { Loc.set(l); env.nav.restart() }
            })
        }
    }
}

@Composable
fun CountrySheet(env: AppEnv, onClose: () -> Unit) {
    val pl = env.planner
    SheetColumn {
        SheetHeader(t("Страна для цен"), onClose, 22f)
        SmallText(t("Цены продуктов примерные — чтобы сравнивать блюда и прикидывать бюджет недели."), Modifier.padding(bottom = 6.dp))
        listOf("de", "ru", "it").forEach { k ->
            val c = env.catalog.countries[k] ?: return@forEach
            // валюта — справа в той же строке, а не отдельной строкой под названием
            val on = k == pl.country
            OptionRow(c.name.current, null, selected = on, onClick = {
                env.update { it.copy(prefs = it.prefs.copy(country = k)) }
                onClose()
            }) { Text(c.cur, style = ru.weekmenu.app.ui.Theme.body(18f, FontWeight.Bold, ru.weekmenu.app.ui.Theme.fg(on))) }
        }
    }
}

