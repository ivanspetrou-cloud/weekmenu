package ru.weekmenu.app.features.onboarding

import androidx.compose.material.icons.filled.Lock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Blender
import androidx.compose.material.icons.outlined.BreakfastDining
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Microwave
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.core.Activity
import ru.weekmenu.app.core.CookStyle
import ru.weekmenu.app.core.DateUtil
import ru.weekmenu.app.core.Device
import ru.weekmenu.app.core.Exclusion
import ru.weekmenu.app.core.Goal
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.MenuGenerator
import ru.weekmenu.app.core.MenuVariant
import ru.weekmenu.app.core.Person
import ru.weekmenu.app.core.Plan
import ru.weekmenu.app.core.PlanStats
import ru.weekmenu.app.core.Planner
import ru.weekmenu.app.core.Slot
import ru.weekmenu.app.core.Step
import ru.weekmenu.app.core.Txt
import ru.weekmenu.app.core.rnd
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.Avatar
import ru.weekmenu.app.ui.Chip
import ru.weekmenu.app.ui.DishImage
import ru.weekmenu.app.ui.Flow
import ru.weekmenu.app.ui.InkCard
import ru.weekmenu.app.ui.LinkButton
import ru.weekmenu.app.ui.Note
import ru.weekmenu.app.ui.OptionRow
import ru.weekmenu.app.ui.PrimaryButton
import ru.weekmenu.app.ui.ScreenTitle
import ru.weekmenu.app.ui.SecondaryButton
import ru.weekmenu.app.ui.Segmented
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.inkBackground
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.pressable
import java.time.LocalDate

// ───────── Приветствие ─────────

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    WizardScreen(header = { Box(Modifier.padding(top = 36.dp)) }, bottom = { PrimaryButton(t("Начать"), onClick = onStart) }) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth / 2.4f, 170.dp)
            val spread by animateFloatAsState(if (appeared) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 120f), label = "hero")
            HeroCard("teriyaki", w, Modifier.offset(x = -w * 0.72f * spread, y = 14.dp).rotate(-8f * spread))
            HeroCard("salmon-sweetpotato", w, Modifier.offset(x = w * 0.72f * spread, y = 14.dp).rotate(8f * spread))
            HeroCard("shakshuka", w * 1.08f, Modifier.offset(y = (10 - 14 * spread).dp))
        }
        Text(t("Меню на неделю"), style = Theme.display(34f))
        Text(t("Выберите, что хочется съесть, и получите готовый план: блюда на каждый день, порции под калораж каждого, список покупок и график готовки."),
            style = Theme.body(16f, color = Theme.inkSoft))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Bullet(1, "Рост, вес и активность — чтобы посчитать калории для каждого")
            Bullet(2, "Что есть на кухне — рецепты подстроятся под ваши приборы")
            Bullet(3, "Каждый отмечает, что ему нравится, — совпадения попадут в меню первыми")
        }
        Row(
            Modifier.fillMaxWidth().drawBehind {
                drawRoundRect(Theme.inkSoft.copy(alpha = 0.5f), cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
            }.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Lock, null, tint = Theme.inkSoft, modifier = Modifier.size(18.dp))
            Text(t("Без регистрации и интернета: всё хранится только на этом телефоне. Настройка займёт пару минут."), style = Theme.body(14f, color = Theme.inkSoft))
        }
    }
}

@Composable
private fun HeroCard(id: String, w: androidx.compose.ui.unit.Dp, modifier: Modifier) {
    Box(modifier.size(w).inkBackground(Theme.paper, 22.dp, 5.dp, 2.5.dp).padding(2.dp)) {
        DishImage(id, Modifier.fillMaxSize(), corner = 20.dp)
    }
}

@Composable
private fun Bullet(n: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(28.dp).inked(Theme.lemon, CircleShape, 2.dp), contentAlignment = Alignment.Center) {
            Text("$n", style = Theme.body(14f, FontWeight.ExtraBold))
        }
        Text(t(text), style = Theme.body(15.5f))
    }
}

// ───────── Люди ─────────

class PeopleVM(private val env: AppEnv) {
    val people get() = env.state.people
    val canAdd get() = people.size < 6
    val canRemove get() = people.size > 1

    fun edit(i: Int, change: (Person) -> Person) = env.update { s ->
        if (i !in s.people.indices) s else s.copy(people = s.people.toMutableList().also { it[i] = change(it[i]) })
    }
    fun add() = env.update { it.copy(people = it.people + Person.new()) }
    fun remove(i: Int) = env.update { s -> if (i in s.people.indices && s.people.size > 1) s.copy(people = s.people.filterIndexed { k, _ -> k != i }) else s }

    fun next() {
        env.update { s -> s.copy(people = s.people.map { it.copy(name = it.name.trim()) }) }
        val ppl = people
        when {
            ppl.any { it.name.isEmpty() } -> env.toast(t("Впиши имя каждому"))
            ppl.map { it.name.lowercase() }.toSet().size < ppl.size -> env.toast(t("Имена должны отличаться"))
            ppl.any { it.sex != "m" && it.sex != "f" } -> env.toast(t("Выбери пол у каждого — от него зависит расчёт калорий"))
            ppl.any { Planner.rangeIssue(it) != null } -> ppl.first { Planner.rangeIssue(it) != null }.let { env.toast(it.name + ": " + Planner.rangeIssue(it)) }
            !ppl.all { Planner.isComplete(it) } -> env.toast(ppl.first { !Planner.isComplete(it) }.name + ": " + t("Заполни возраст, рост и вес у всех"))
            else -> env.nav.next(Step.PEOPLE)
        }
    }
}

@Composable
fun PeopleScreen(env: AppEnv, header: @Composable () -> Unit) {
    val vm = remember { PeopleVM(env) }
    WizardScreen(header, bottom = { PrimaryButton(t("Дальше: цели"), onClick = vm::next) }) {
        ScreenTitle(t("Кто ест?"), t("Данные нужны только для расчёта калорий и остаются в этом плане."))
        vm.people.forEachIndexed { i, p ->
            androidx.compose.runtime.key(p.id) { PersonCard(vm, i, p) }
        }
        // в бесплатной версии — двое; третий и дальше — в Pro
        if (vm.canAdd) {
            val locked = !ru.weekmenu.app.core.Pro.active && vm.people.size >= ru.weekmenu.app.core.Pro.FREE_PEOPLE
            SecondaryButton(t("Добавить человека") + if (locked) " · Pro" else "", icon = if (locked) Icons.Filled.Lock else Icons.Filled.Add) { env.pro(vm::add) }
        }
    }
}

@Composable
private fun PersonCard(vm: PeopleVM, index: Int, person: Person) {
    InkCard(Modifier.animateContentSize(), spacing = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Avatar(person.name, index, 38.dp)
            Field(person.name, t("Имя"), Modifier.weight(1f), big = true, capitalize = true) { v -> vm.edit(index) { it.copy(name = v.take(24)) } }
            if (vm.canRemove) LinkButton(t("Убрать")) { vm.remove(index) }
        }
        Segmented(listOf("f" to t("Женщина"), "m" to t("Мужчина")), person.sex) { v -> vm.edit(index) { it.copy(sex = v) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(t("Возраст"), t("лет"), person.age?.toDouble(), false, Modifier.weight(1f), Planner.ageIssue(person.age) != null) { v -> vm.edit(index) { it.copy(age = v?.toInt()) } }
            NumberField(t("Рост, см"), t("см"), person.height, false, Modifier.weight(1f), Planner.heightIssue(person.height) != null) { v -> vm.edit(index) { it.copy(height = v) } }
            NumberField(t("Вес, кг"), t("кг"), person.weight, true, Modifier.weight(1f), Planner.weightIssue(person.weight) != null) { v -> vm.edit(index) { it.copy(weight = v) } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(t("Активность в среднем за день"), style = Theme.body(13.5f, FontWeight.SemiBold, Theme.inkSoft))
            var open by remember { mutableStateOf(false) }
            var fieldW by remember { mutableStateOf(0) }
            val dens = androidx.compose.ui.platform.LocalDensity.current
            Box {
                Row(
                    Modifier.fillMaxWidth().height(46.dp).onSizeChanged { fieldW = it.width }.inked(Theme.butter.copy(alpha = 0.6f), FieldShape, 1.5.dp)
                        .pressable { open = true }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(Activity.of(person.activity).title, style = Theme.body(16f, FontWeight.SemiBold), modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.UnfoldMore, null, tint = Theme.ink)
                }
                // список в стиле приложения: ширина поля, чернильная обводка, выбранный пункт подсвечен и с галочкой
                DropdownMenu(open, { open = false },
                    Modifier.width(with(dens) { fieldW.toDp() }).padding(horizontal = 6.dp),
                    offset = androidx.compose.ui.unit.DpOffset(0.dp, 6.dp),
                    shape = FieldShape, containerColor = Theme.paper,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Theme.edge),
                    shadowElevation = 6.dp, tonalElevation = 0.dp,
                ) {
                    Activity.all.forEach { a ->
                        val sel = a.factor == Activity.of(person.activity).factor
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (sel) Theme.selected else Color.Transparent)
                                .pressable { open = false; vm.edit(index) { it.copy(activity = a.factor) } }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) { Text(a.title, style = Theme.body(15f, FontWeight.SemiBold, Theme.fg(sel))); Text(a.hint, style = Theme.small.copy(color = Theme.fgSoft(sel))) }
                            if (sel) Icon(Icons.Filled.Check, null, tint = Theme.fg(sel), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            SmallText(Activity.of(person.activity).hint)
        }
        val c = Planner.calc(person)
        val issue = Planner.rangeIssue(person)
        if (issue != null) {
            Text(issue, style = Theme.body(14f, FontWeight.Bold, Theme.cherry))
        } else if (c != null) {
            Row(Modifier.fillMaxWidth().clip(FieldShape).background(Theme.lemon.copy(alpha = 0.5f)).padding(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(t("Расход в день"), style = Theme.small.copy(color = Theme.ink))
                    Text(Txt.kcal(c.tdee), style = Theme.body(18f, FontWeight.ExtraBold))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(t("Базовый обмен"), style = Theme.small.copy(color = Theme.ink))
                    Text(Txt.kcal(c.bmr), style = Theme.body(18f, FontWeight.ExtraBold))
                }
            }
        } else SmallText(t("Заполни возраст, рост и вес — посчитаю расход калорий."))
    }
}

@Composable
fun Field(
    value: String, placeholder: String, modifier: Modifier = Modifier, big: Boolean = false, capitalize: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text, invalid: Boolean = false, onChange: (String) -> Unit,
) {
    val style = if (big) Theme.body(18f, FontWeight.Bold) else Theme.body(16f, FontWeight.SemiBold)
    BasicTextField(
        value, onChange, singleLine = true, textStyle = style, cursorBrush = SolidColor(Theme.cherry),
        keyboardOptions = KeyboardOptions(capitalization = if (capitalize) KeyboardCapitalization.Words else KeyboardCapitalization.None, keyboardType = keyboard, autoCorrectEnabled = false),
        modifier = modifier.height(46.dp).inked(Theme.butter.copy(alpha = 0.6f), FieldShape, if (invalid) 2.5.dp else 1.5.dp, if (invalid) Theme.cherry else Theme.edge),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = Theme.inkSoft.copy(alpha = 0.55f)))
                inner()
            }
        },
    )
}

/** Поле для числа: хранит набранный текст, наружу отдаёт число (или null). */
@Composable
private fun NumberField(label: String, placeholder: String, value: Double?, decimal: Boolean, modifier: Modifier, invalid: Boolean = false, onChange: (Double?) -> Unit) {
    var text by rememberSaveable { mutableStateOf(value?.let { if (decimal) Loc.dec(it) else it.toInt().toString() } ?: "") }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = Theme.body(13f, FontWeight.SemiBold, Theme.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Field(text, placeholder, Modifier.fillMaxWidth(), big = true, keyboard = if (decimal) KeyboardType.Decimal else KeyboardType.Number, invalid = invalid) { s ->
            val clean = s.filter { it.isDigit() || it == ',' || it == '.' }.take(6)
            text = clean
            val v = clean.replace(',', '.').toDoubleOrNull()
            if (v != value) onChange(v)
        }
    }
}

// ───────── Цели ─────────

@Composable
fun GoalsScreen(env: AppEnv, header: @Composable () -> Unit) {
    val people = env.state.people
    WizardScreen(header, bottom = { PrimaryButton(t("Дальше: кухня")) { env.nav.next(Step.GOALS) } }) {
        ScreenTitle(t("Какая цель у каждого?"), t("От режима зависит калораж и то, какие блюда попадут в меню чаще."))
        people.forEachIndexed { i, p ->
            val c0 = Planner.calc(p)
            InkCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Avatar(p.name, i)
                    Text(p.name, style = Theme.title(19f))
                }
                Goal.all.forEach { g ->
                    val c = Planner.calc(p, g.id)
                    OptionRow(g.title, g.hint, selected = p.goal == g.id, disabled = (c0?.minor ?: false) && g.id != "balance",
                        onClick = { env.update { s -> s.copy(people = s.people.toMutableList().also { it[i] = it[i].copy(goal = g.id) }) } }) {
                        Column(horizontalAlignment = Alignment.End) {
                            val sel = p.goal == g.id
                            Text(c?.let { Loc.nf(it.kcal) } ?: "—", style = Theme.body(17f, FontWeight.ExtraBold, Theme.fg(sel)))
                            Text(Loc.pick("ккал", "kcal", "kcal"), style = Theme.small.copy(color = Theme.fgSoft(sel)))
                        }
                    }
                }
                if (c0 != null) {
                    var info = Txt.proteinGoal(c0.protein)
                    if (c0.perWeek > 0.05) info += " " + Txt.pace((c0.perWeek * 10).rnd() / 10)
                    SmallText(info)
                    val warn = when {
                        c0.minor -> t("До 18 лет — только «Баланс»: организм ещё растёт, дефицит калорий не нужен.")
                        c0.bmi < 18.5 && p.goal != "balance" -> t("Индекс массы тела ниже нормы, худеть не стоит. Лучше выбрать «Баланс».")
                        p.goal == "intense" -> t("Интенсивный режим лучше держать не дольше 4–6 недель, потом перейти на «Похудение».")
                        else -> null
                    }
                    if (warn != null) Note(warn)
                }
            }
        }
    }
}

// ───────── Кухня ─────────


@Composable
fun KitchenScreen(env: AppEnv, header: @Composable () -> Unit) {
    val pl = env.planner
    val available = pl.available().size
    val total = env.catalog.all.count { !it.isTakeaway }
    WizardScreen(header, bottom = {
        PrimaryButton(t("Дальше: предпочтения")) {
            if (available < 12) env.toast(t("С таким набором почти нечего готовить. Отметь хотя бы плиту.")) else env.nav.next(Step.KITCHEN)
        }
    }) {
        ScreenTitle(t("Что есть на кухне?"),
            t("Отметь приборы. Похожие подменяют друг друга: аэрогриль ⇄ духовка, пароварка ⇄ мультиварка ⇄ кастрюля с дуршлагом, блендер ⇄ погружной. Рецепты покажут время и температуру для того, что есть у вас."))
        Device.all.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { d ->
                    val on = env.state.has(d.id)
                    val fill = androidx.compose.animation.animateColorAsState(if (on) Theme.selected else Theme.paper, ru.weekmenu.app.ui.Motion.color, label = "dev").value
                    val fg = androidx.compose.animation.animateColorAsState(Theme.fg(on), ru.weekmenu.app.ui.Motion.color, label = "devFg").value
                    val soft = androidx.compose.animation.animateColorAsState(Theme.fgSoft(on), ru.weekmenu.app.ui.Motion.color, label = "devSoft").value
                    val sc by animateFloatAsState(if (on) 1f else 0.85f, spring(dampingRatio = 0.6f), label = "chk")
                    Column(
                        Modifier.weight(1f)
                            .pressable(haptic = false) { ru.weekmenu.app.ui.Haptics.play(if (on) ru.weekmenu.app.ui.Haptics.Kind.OFF else ru.weekmenu.app.ui.Haptics.Kind.ON); env.update { s -> s.copy(kitchen = s.kitchen + (d.id to !(s.kitchen[d.id] ?: false))) } }
                            .inkCard(fill, 18.dp, 12.dp, if (on) 4.dp else 2.dp)
                            .heightIn(min = 94.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ru.weekmenu.app.ui.DeviceIcon(d.id, 30.dp, fg)
                            Box(Modifier.weight(1f))
                            Box(Modifier.size(24.dp).scale(sc).inked(if (on) Theme.leaf else Theme.paper, CircleShape, 2.dp),
                                contentAlignment = Alignment.Center) {
                                if (on) Icon(Icons.Filled.Check, null, tint = Theme.onLeaf, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(d.title, style = Theme.body(15.5f, FontWeight.Bold, fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(d.subtitle, style = Theme.body(12.5f, color = soft), maxLines = 2)
                    }
                }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
        Text(Txt.recipesFit(available, total), style = Theme.body(14f, FontWeight.SemiBold, Theme.inkSoft))
    }
}

// ───────── Предпочтения ─────────

@Composable
fun PrefsScreen(env: AppEnv, header: @Composable () -> Unit) {
    val st = env.state
    val prefs = st.prefs
    val available = env.planner.available().size
    WizardScreen(header, spacing = 22.dp, bottom = {
        PrimaryButton(t("Дальше: выбрать блюда")) {
            if (available < 12) env.toast(t("Слишком строгие фильтры: подходит меньше 12 рецептов")) else env.nav.next(Step.PREFS)
        }
    }) {
        ScreenTitle(t("Как вы едите?"), t("Под это подстроится расписание готовки и порции."))
        Section(t("Приёмы пищи")) {
            Flow {
                Slot.entries.forEach { s ->
                    Chip(s.title, prefs.has(s)) {
                        env.update { x ->
                            var m = x.prefs.meals + (s.code to !x.prefs.has(s))
                            if (Slot.entries.none { m[it.code] == true }) m = m + (s.code to true)
                            x.copy(prefs = x.prefs.copy(meals = m))
                        }
                    }
                }
            }
        }
        Section(t("Как готовим")) {
            CookStyle.all.forEach { cs -> OptionRow(cs.title, cs.hint, selected = prefs.style == cs.id, onClick = { env.update { it.copy(prefs = it.prefs.copy(style = cs.id)) } }) }
        }
        Section(t("Кто что не ест")) {
            SmallText(t("Если блюдо не подходит одному, ему подберётся своё, а остальным оставим выбранное."))
            st.people.forEachIndexed { i, p ->
                InkCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar(p.name, i)
                        Text(Loc.pick("${p.name} не ест", "${p.name} doesn’t eat", "${p.name} isst nicht"), style = Theme.title(17f))
                    }
                    Flow {
                        Exclusion.all.forEach { x ->
                            Chip(x.title, x.id in p.exclude, negative = true) {
                                env.update { s -> s.copy(people = s.people.toMutableList().also { l ->
                                    val e = l[i].exclude
                                    l[i] = l[i].copy(exclude = if (x.id in e) e - x.id else e + x.id)
                                }) }
                            }
                        }
                    }
                }
            }
        }
        Section(t("Сколько времени готовить одно блюдо")) {
            Segmented(listOf(30 to t("до 30 мин"), 60 to t("до часа"), 999 to t("не важно")), prefs.maxTime) { v -> env.update { it.copy(prefs = it.prefs.copy(maxTime = v)) } }
        }
        Section(t("Фастфуд в варианте «Экономно»")) {
            Segmented((0..3).map { it to Txt.fastFoodTimes(it) }, prefs.fastFood) { v -> env.update { it.copy(prefs = it.prefs.copy(fastFood = v)) } }
            SmallText(t("В неделю: еда из заведения и домашний фастфуд. Калории остальных блюд подстроятся."))
        }
        Section(t("Начало недели")) {
            val now = LocalDate.now()
            val opts = listOf(DateUtil.nextMonday(), now.plusDays(1), now).mapIndexed { k, d -> DateUtil.iso(d) to Txt.startOption(k, d) }
            Flow { opts.forEach { (iso, title) -> Chip(title, prefs.start == iso) { env.update { it.copy(prefs = it.prefs.copy(start = iso)) } } } }
        }
        Text(Txt.recipesFit(available), style = Theme.body(14f, FontWeight.SemiBold, Theme.inkSoft))
    }
}

// ───────── Варианты меню ─────────

data class VariantItem(val variant: MenuVariant, val plan: Plan, val stats: PlanStats, val images: List<String>, val cost: String)

@Composable
fun VariantsScreen(env: AppEnv, header: @Composable () -> Unit) {
    var seed by rememberSaveable { mutableStateOf((env.state.plan?.seed ?: 0) + 1) }
    var items by remember { mutableStateOf<List<VariantItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(seed) {
        loading = true
        val pl = env.planner
        // генерация четырёх вариантов в фоне — на слабых телефонах она заметна
        items = withContext(Dispatchers.Default) {
            MenuVariant.all.map { v ->
                val plan = MenuGenerator.generate(pl, v.id, seed)
                val ids = plan.batches.filter { it.slot != Slot.S }.map { it.rid }.distinct().take(8)
                VariantItem(v, plan, pl.stats(plan), ids, Txt.perWeek(pl.money(pl.planCost(plan), approx = true)))
            }
        }
        loading = false
    }
    WizardScreen(header, spacing = 16.dp) {
        ScreenTitle(
            Loc.pick("Четыре варианта меню", "Four menu options", "Vier Menüvarianten"),
            Loc.pick("Все попадают в калораж каждого — отличаются акцентом. Выбери, какой ближе.",
                "All of them fit everyone’s calories — they differ in focus. Pick the one you like.",
                "Alle passen zu den Kalorien jedes Einzelnen — sie setzen nur andere Schwerpunkte. Wählt eure Variante."),
        )
        if (loading && items.isEmpty()) repeat(4) {
            Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(Theme.cardRadius)).background(Theme.paper.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = Theme.ink, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
            }
        }
        items.forEachIndexed { i, item ->
            val locked = !ru.weekmenu.app.core.Pro.active && item.variant.id in ru.weekmenu.app.core.Pro.proVariants
            AnimatedVisibility(true, enter = fadeIn() + scaleIn(initialScale = 0.95f)) {
                Column(
                    Modifier.pressable {
                        if (locked) { env.nav.open(ru.weekmenu.app.Sheet.Paywall); return@pressable }
                        env.update { s -> s.withPlan(item.plan).copy(checked = s.checked.filterKeys { it.startsWith("x:") }) }
                        env.nav.finish()
                    }.inkCard(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(item.variant.title, style = Theme.title(21f))
                                if (locked) ru.weekmenu.app.ui.Pill("Pro", Theme.lilac, Icons.Filled.Lock)
                            }
                            Text(item.variant.hint, style = Theme.body(13.5f, color = Theme.inkSoft))
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Theme.ink)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                        item.images.take(6).forEach { id ->
                            Box(Modifier.size(56.dp).inked(null, RoundedCornerShape(14.dp), 2.dp)) {
                                DishImage(id, Modifier.fillMaxSize(), 14.dp, small = true)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${Txt.dishes(item.stats.uniqueDishes)} · ${Txt.hoursAtStove(item.stats.hours)}", style = Theme.body(13.5f))
                        Text(Txt.proteinPerDay(env.state.people.mapIndexed { k, p -> "${p.name} ${item.stats.proteinPerPerson.getOrElse(k) { 0 }} " + Loc.unit("г") }.joinToString(", ")),
                            style = Theme.body(13.5f))
                        Text(item.cost, style = Theme.body(13.5f, FontWeight.Bold))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
            LinkButton(t("Показать другие варианты")) { seed++ }
        }
    }
}

