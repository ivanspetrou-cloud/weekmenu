package ru.weekmenu.app.features.main

import ru.weekmenu.app.ui.OptionRow
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import ru.weekmenu.app.ui.Flow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.Sheet
import ru.weekmenu.app.core.DateUtil
import ru.weekmenu.app.core.ExtraItem
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.Slot
import ru.weekmenu.app.core.StepRenderer
import ru.weekmenu.app.core.Txt
import ru.weekmenu.app.core.rndInt
import ru.weekmenu.app.core.shopCategoryIcon
import ru.weekmenu.app.core.t
import ru.weekmenu.app.features.shared.RecipeFilter
import ru.weekmenu.app.features.shared.RecipeRow
import ru.weekmenu.app.features.shared.VoterBar
import ru.weekmenu.app.ui.Chip
import ru.weekmenu.app.ui.DishImage
import ru.weekmenu.app.ui.SecondaryButton
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.pressable
import java.text.Collator

// ───────── Покупки ─────────

@Composable
fun ShoppingTab(env: AppEnv) {
    val plan = env.state.plan ?: return
    val pl = env.planner
    val st = env.state
    var collapsed by rememberSaveable { mutableStateOf(setOf<String>()) }
    var newItem by rememberSaveable { mutableStateOf("") }
    val ctx = LocalContext.current

    data class Group(val cat: String, val title: String, val icon: String, val items: List<ru.weekmenu.app.core.ShopItem>)
    val homeSet = st.home.toHashSet()
    val shop = pl.shopping(plan)
    val groups = shop.map { (cat, items) ->
        Group(cat, if (cat == "pantry") t("Проверь, есть ли дома") else env.catalog.categories[cat]?.current ?: cat, shopCategoryIcon[cat] ?: "", items.filter { it.key !in homeSet })
    }.filter { it.items.isNotEmpty() }
    // уже есть дома — покупать не нужно; нажатие возвращает продукт в список
    val atHome = shop.flatMap { it.second }.filter { it.key in homeSet }
    fun checked(k: String) = st.checked[k] == true
    // порядок строк обновляется не сразу: сначала видно, что пункт зачёркнут, потом он плавно уезжает вниз
    var sortChecked by remember { mutableStateOf(st.checked) }
    LaunchedEffect(st.checked) { kotlinx.coroutines.delay(320); sortChecked = st.checked }
    val allKeys = groups.flatMap { g -> g.items.filter { it.grams > 0 }.map { it.key } } + st.extra.map { "x:" + it.id }
    val done = allKeys.count { checked(it) }
    fun toggle(k: String) { ru.weekmenu.app.ui.Haptics.play(if (st.checked[k] == true) ru.weekmenu.app.ui.Haptics.Kind.OFF else ru.weekmenu.app.ui.Haptics.Kind.ON); env.update { s -> s.copy(checked = if (s.checked[k] == true) s.checked - k else s.checked + (k to true)) } }
    fun toggleGroup(c: String) { collapsed = if (c in collapsed) collapsed - c else collapsed + c }
    fun addExtra() {
        val text = newItem.trim()
        if (text.isEmpty()) return
        env.update { it.copy(extra = it.extra + ExtraItem(System.currentTimeMillis().toString(36), text.take(60))) }
        newItem = ""
        collapsed = collapsed - "mine"
    }
    fun listText(): String {
        val parts = mutableListOf<String>()
        val own = st.extra.filter { !checked("x:" + it.id) }
        if (own.isNotEmpty()) parts += t("Своё") + ":\n" + own.joinToString("\n") { "— " + it.text }
        for (g in groups) {
            val lines = g.items.filter { !checked(it.key) }.map { "— ${env.catalog.ingredientName(it.key)}: ${pl.quantityText(it.key, it.grams)}" }
            if (lines.isNotEmpty()) parts += (if (g.cat == "pantry") t("Проверить дома") else g.title) + ":\n" + lines.joinToString("\n")
        }
        return parts.joinToString("\n\n")
    }
    fun shareList() {
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_SUBJECT, t("Список покупок"))
            putExtra(android.content.Intent.EXTRA_TEXT, listText())
        }
        runCatching { ctx.startActivity(android.content.Intent.createChooser(send, t("Отправить список покупок"))) }
    }
    fun copyList() {
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(t("Список покупок"), listText()))
        ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.SUCCESS)
        env.toast(t("Список скопирован — вставь его в заметки или мессенджер"))
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Theme.gutter, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.inkCard(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Txt.bought(done, allKeys.size), style = Theme.body(16f, FontWeight.Bold), modifier = Modifier.weight(1f))
                    ru.weekmenu.app.ui.CircleIconButton(Icons.Outlined.ContentCopy, t("Скопировать"), 40.dp, modifier = Modifier.padding(end = 8.dp), onClick = ::copyList)
                    SecondaryButton(t("Поделиться"), icon = Icons.Outlined.Share, onClick = ::shareList)
                }
                val frac by animateFloatAsState(done.toFloat() / maxOf(1, allKeys.size), label = "bought")
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Theme.ink.copy(alpha = 0.1f))) {
                    Box(Modifier.fillMaxWidth(frac).height(10.dp).clip(CircleShape).background(Theme.leaf))
                }
                SmallText(t("На всю неделю, с учётом порций каждого."))
                SmallText(Txt.shopTotal(pl.money(pl.planCost(plan, shopOnly = true)), pl.countryName))
            }
        }
        // что есть дома
        item {
            ru.weekmenu.app.ui.OptionRow(t("Что есть дома") + if (ru.weekmenu.app.core.Pro.active) "" else " · Pro",
                if (st.home.isEmpty()) t("Отметь продукты из холодильника — их не будет в списке, а меню соберётся с ними")
                else Loc.pick("Отмечено: ${st.home.size}", "Marked: ${st.home.size}", "Markiert: ${st.home.size}") + (if (atHome.isNotEmpty()) " · " + Loc.pick("из списка убрано: ${atHome.size}", "removed from list: ${atHome.size}", "aus der Liste: ${atHome.size}") else ""),
                onClick = { env.pro { env.nav.open(Sheet.Home) } })
        }
        // своё
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupHeader("📝", t("Своё"), st.extra.count { checked("x:" + it.id) }, st.extra.size, "mine" in collapsed) { toggleGroup("mine") }
                AnimatedVisibility("mine" !in collapsed, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(Modifier.inkCard(radius = 18.dp, padding = 12.dp, shadow = 3.dp)) {
                        st.extra.forEach { x ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { ShopRow(x.text, null, null, checked("x:" + x.id)) { toggle("x:" + x.id) } }
                                Box(Modifier.size(40.dp).clip(CircleShape).pressable {
                                    env.update { s -> s.copy(extra = s.extra.filter { it.id != x.id }, checked = s.checked - ("x:" + x.id)) }
                                }.semantics { contentDescription = t("Удалить") }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Close, null, tint = Theme.inkSoft, modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider(color = Theme.line)
                        }
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BasicTextField(newItem, { newItem = it }, singleLine = true, textStyle = Theme.body(15.5f), cursorBrush = SolidColor(Theme.cherry),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { addExtra() }),
                                modifier = Modifier.weight(1f).height(44.dp).inked(Theme.butter.copy(alpha = 0.6f), RoundedCornerShape(12.dp), 1.5.dp),
                                decorationBox = { inner ->
                                    Box(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                                        if (newItem.isEmpty()) Text(t("Например, кофе"), style = Theme.body(15.5f, color = Theme.inkSoft.copy(alpha = 0.6f)), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                        inner()
                                    }
                                })
                            Box(Modifier.size(44.dp).pressable { addExtra() }.inked(Theme.cherry, CircleShape, 2.dp)
                                .semantics { contentDescription = t("Добавить") }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Add, null, tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
        items(groups, key = { it.cat }) { g ->
            val real = g.items.filter { it.grams > 0 || g.cat == "pantry" }
            val doneG = real.count { checked(it.key) }
            val sorted = g.items.withIndex().sortedWith(compareBy({ sortChecked[it.value.key] == true }, { it.index })).map { it.value }
            Column(Modifier.animateItem(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupHeader(g.icon, g.title, doneG, real.size, g.cat in collapsed) { toggleGroup(g.cat) }
                AnimatedVisibility(g.cat !in collapsed, enter = ru.weekmenu.app.ui.Motion.expand, exit = ru.weekmenu.app.ui.Motion.collapse) {
                    Column(Modifier.inkCard(radius = 18.dp, padding = 12.dp, shadow = 3.dp)) {
                        sorted.forEachIndexed { i, item ->
                            key(item.key) {
                                val q = pl.quantity(item.key, item.grams)
                                // разделитель — часть строки (сверху), чтобы ехал вместе с ней
                                val line = Theme.line
                                // фон как у карточки: проезжающая строка закрывает те, над которыми едет, а не просвечивает
                                Box(Modifier.animatePlacement().background(Theme.paper).drawBehind { if (i > 0) drawRect(line, size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }) {
                                    ShopRow(env.catalog.ingredientName(item.key), q.main, q.extra, checked(item.key)) { toggle(item.key) }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (atHome.isNotEmpty()) item(key = "home") {
            Column(Modifier.animateItem(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupHeader("🏠", t("Уже есть дома"), 0, atHome.size, "home" !in collapsed, count = "${atHome.size}") { toggleGroup("home") }
                AnimatedVisibility("home" in collapsed, enter = ru.weekmenu.app.ui.Motion.expand, exit = ru.weekmenu.app.ui.Motion.collapse) {
                    Column(Modifier.inkCard(radius = 18.dp, padding = 12.dp, shadow = 3.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallText(t("Нажми, чтобы вернуть продукт в список покупок."))
                        Flow(6.dp) { atHome.forEach { item -> Chip(env.catalog.ingredientName(item.key), true) { env.update { s -> s.copy(home = s.home - item.key) } } } }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(icon: String, title: String, done: Int, total: Int, collapsed: Boolean, count: String? = null, onClick: () -> Unit) {
    val rot by animateFloatAsState(if (collapsed) -90f else 0f, ru.weekmenu.app.ui.Motion.smooth(), label = "chev")
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.TICK); onClick() }.semantics { heading() }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(icon, style = Theme.body(20f))
        Text(title, style = Theme.body(16f, FontWeight.Bold), modifier = Modifier.weight(1f))
        Text(count ?: "$done/$total", style = Theme.body(13.5f, FontWeight.SemiBold, Theme.inkSoft))
        Icon(Icons.Filled.KeyboardArrowDown, null, tint = Theme.ink, modifier = Modifier.rotate(rot))
    }
}

@Composable
private fun ShopRow(title: String, qty: String?, extra: String?, on: Boolean, onClick: () -> Unit) {
    val box by animateColorAsState(if (on) Theme.leaf else Theme.paper, ru.weekmenu.app.ui.Motion.color, label = "box")
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).semantics { selected = on }.clickable(onClick = onClick).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // галочка выскакивает с лёгким отскоком, текст плавно бледнеет
        val dim by animateFloatAsState(if (on) 0.5f else 1f, androidx.compose.animation.core.tween(ru.weekmenu.app.ui.Motion.MEDIUM, easing = ru.weekmenu.app.ui.Motion.Standard), label = "dim")
        Box(Modifier.size(24.dp).inked(box, RoundedCornerShape(7.dp), 2.dp), contentAlignment = Alignment.Center) {
            androidx.compose.animation.AnimatedVisibility(on, enter = androidx.compose.animation.scaleIn(ru.weekmenu.app.ui.Motion.bouncy(), initialScale = 0.3f) + fadeIn(androidx.compose.animation.core.tween(ru.weekmenu.app.ui.Motion.SHORT)),
                exit = androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(ru.weekmenu.app.ui.Motion.SHORT, easing = ru.weekmenu.app.ui.Motion.EmphasizedAccelerate), targetScale = 0.5f) + fadeOut(androidx.compose.animation.core.tween(ru.weekmenu.app.ui.Motion.SHORT))) {
                Icon(Icons.Filled.Check, null, tint = Theme.onLeaf, modifier = Modifier.size(15.dp))
            }
        }
        Text(title, style = Theme.body(15.5f, FontWeight.Medium).copy(textDecoration = if (on) TextDecoration.LineThrough else null),
            modifier = Modifier.weight(1f).alpha(dim))
        if (qty != null) Column(Modifier.alpha(dim), horizontalAlignment = Alignment.End) {
            Text(qty, style = Theme.body(14.5f, FontWeight.Bold))
            if (extra != null) Text(extra, style = Theme.body(12f, color = Theme.inkSoft))
        }
    }
}

// ───────── Готовка ─────────

@Composable
fun CookingTab(env: AppEnv) {
    val plan = env.state.plan ?: return
    val pl = env.planner
    val st = env.state
    val byDay = plan.batches.filter { b -> b.eat.isNotEmpty() && env.catalog[b.rid]?.isTakeaway == false }.groupBy { it.cookDay }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Theme.gutter, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { SmallText(t("Когда и что готовить, на сколько порций. Нажми на блюдо — откроется рецепт с уже пересчитанными граммами.")) }
        items(byDay.keys.sorted()) { d ->
            val list = byDay.getValue(d).sortedBy { Slot.entries.indexOf(it.slot) }
            val times = list.map { env.catalog[it.rid]?.time ?: 0 }.sortedDescending()
            val est = ((times.firstOrNull() ?: 0) + times.drop(1).sumOf { it * 0.45 }).rndInt()
            val big = list.any { it.eat.size > 2 }
            val date = DateUtil.date(plan.start, d)
            Column(Modifier.inkCard(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Txt.sessionTitle(date, big), style = Theme.title(18f), modifier = Modifier.weight(1f))
                    Text("≈ " + Txt.hoursMinutes(est), style = Theme.body(13.5f, FontWeight.SemiBold, Theme.inkSoft))
                }
                list.forEach { b ->
                    val r = env.catalog[b.rid] ?: return@forEach
                    val ppl = pl.peopleOf(b)
                    val whenTxt = b.eat.joinToString(", ") { "${it.s.lower} ${Loc.weekdayShort(DateUtil.date(plan.start, it.d)).lowercase()}" }
                    val forWho = if (ppl.size < st.people.size) ppl.joinToString(", ") { it.name } else null
                    Row(Modifier.pressable { env.nav.open(Sheet.Recipe(r.id, b.id)) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(56.dp).inked(null, RoundedCornerShape(12.dp), 1.5.dp)) { DishImage(r.id, Modifier.size(56.dp), 12.dp, small = true) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(r.name, style = Theme.body(15f, FontWeight.Bold))
                            Text(Txt.cookLine(pl.servings(b), forWho, r.time, whenTxt), style = Theme.body(12.5f, color = Theme.inkSoft))
                        }
                    }
                }
                if (big) SmallText(Txt.prepAdvice(StepRenderer.reheat(st.kitchen)))
            }
        }
    }
}

// ───────── Рецепты ─────────

@Composable
fun RecipesTab(env: AppEnv) {
    val st = env.state
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(RecipeFilter.ALL) }
    var voter by rememberSaveable { mutableStateOf(st.people.firstOrNull()?.id ?: "") }
    // выбранная подборка (id) — список показывает только её рецепты
    var folderId by rememberSaveable { mutableStateOf<String?>(null) }
    val folder = st.folders.firstOrNull { it.id == folderId }
    val pl = env.planner
    val coll = remember(Loc.lang) { Collator.getInstance(Loc.lang.locale) }
    // сначала то, что можно приготовить на этой кухне, дальше по алфавиту
    val list = RecipeFilter.apply(env.catalog.all.filter { !it.isTakeaway && (folder == null || it.id in folder.rids) }, filter, null, query, voter, pl)
        .map { it to pl.missingDevices(it).size }
        .sortedWith { a, b -> if (a.second != b.second) a.second - b.second else coll.compare(a.first.name, b.first.name) }
        .map { it.first }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Theme.gutter, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OptionRow(
                Loc.pick("Листать карточки", "Swipe through dishes", "Gerichte durchwischen"),
                Loc.pick("Вправо — хочу, влево — нет. Меню не изменится, оценки учтутся при следующей сборке.",
                    "Right — want it, left — no. The menu stays as is; ratings count next time you build one.",
                    "Rechts — will ich, links — nein. Das Menü bleibt, die Bewertungen zählen beim nächsten Mal."),
                onClick = { env.nav.browse() },
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Theme.ink) }
        }
        if (st.people.size > 1) item {
            VoterBar(st.people, voter, { pid -> (st.votes[pid] ?: emptyMap()).values.count { it == 1 } }) { voter = it }
        }
        item {
            Row(Modifier.fillMaxWidth().height(46.dp).inked(Theme.paper, RoundedCornerShape(14.dp), 2.dp)
                .padding(horizontal = 12.dp).semantics { contentDescription = t("Поиск рецепта") },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Search, null, tint = Theme.inkSoft)
                BasicTextField(query, { query = it }, singleLine = true, textStyle = Theme.body(16f), cursorBrush = SolidColor(Theme.cherry), modifier = Modifier.weight(1f),
                    decorationBox = { inner -> Box { if (query.isEmpty()) Text(t("Найти рецепт"), style = Theme.body(16f, color = Theme.inkSoft.copy(alpha = 0.6f))); inner() } })
                if (query.isNotEmpty()) Icon(Icons.Filled.Cancel, t("Очистить"), tint = Theme.inkSoft, modifier = Modifier.clip(CircleShape).clickable { query = "" })
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                items(RecipeFilter.entries.filter { st.people.size > 1 || it != RecipeFilter.MATCH }) { f -> Chip(f.title, filter == f) { filter = f } }
            }
        }
        // свои подборки: нажатие показывает только её рецепты, повторное — снимает
        if (st.folders.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ru.weekmenu.app.ui.SectionLabel(t("Подборки"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                    items(st.folders, key = { it.id }) { f ->
                        Chip("${f.name} · ${f.rids.size}", folderId == f.id) { folderId = if (folderId == f.id) null else f.id }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Txt.recipes(list.size), style = Theme.small, modifier = Modifier.weight(1f))
                if (folder != null) ru.weekmenu.app.ui.LinkButton(t("Удалить подборку")) {
                    env.update { s -> s.copy(folders = s.folders.filter { it.id != folder.id }) }
                    folderId = null
                }
            }
        }
        if (list.isEmpty()) item { SmallText(t("Ничего не нашлось."), Modifier.padding(top = 20.dp)) }
        // при поиске и смене фильтра карточки съезжаются и проявляются, а не перескакивают
        items(list, key = { it.id }) { r ->
            Box(Modifier.animateItem()) { RecipeRow(r, pl, voter, onOpen = { env.nav.open(Sheet.Recipe(r.id)) }, onVote = { env.setVote(voter, r.id, it) }) }
        }
    }
}

/** Строка плавно переезжает на новое место, когда список пересортировался (вместо мгновенного прыжка). */
private fun Modifier.animatePlacement(): Modifier = composed {
    val scope = rememberCoroutineScope()
    var target by remember { mutableStateOf(androidx.compose.ui.unit.IntOffset.Zero) }
    var anim by remember { mutableStateOf<Animatable<androidx.compose.ui.unit.IntOffset, androidx.compose.animation.core.AnimationVector2D>?>(null) }
    this
        .onPlaced { target = it.positionInParent().let { o -> androidx.compose.ui.unit.IntOffset(o.x.toInt(), o.y.toInt()) } }
        .offset {
            val a = anim ?: Animatable(target, androidx.compose.ui.unit.IntOffset.VectorConverter).also { anim = it }
            if (a.targetValue != target) {
                // далёкий переезд (в конец длинной группы) — дольше, чтобы строка была видна в пути, а не исчезала
                val dist = kotlin.math.abs(target.y - a.value.y)
                val ms = (280 + dist / 5).coerceAtMost(620)
                scope.launch { a.animateTo(target, androidx.compose.animation.core.tween(ms, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
            }
            a.value - target
        }
}
