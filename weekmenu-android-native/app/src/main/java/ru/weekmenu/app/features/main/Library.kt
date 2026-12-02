package ru.weekmenu.app.features.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.weekmenu.app.AppEnv
import ru.weekmenu.app.core.Folder
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.shopCategories
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.Chip
import ru.weekmenu.app.ui.Flow
import ru.weekmenu.app.ui.Haptics
import ru.weekmenu.app.ui.SectionLabel
import ru.weekmenu.app.ui.SmallText
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.inkCard
import ru.weekmenu.app.ui.pressable
import java.text.Collator

/** Поле ввода в стиле приложения с круглой кнопкой справа. */
@Composable
internal fun InputWithButton(value: String, onValue: (String) -> Unit, hint: String, buttonLabel: String, onSubmit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicTextField(value, onValue, singleLine = true, textStyle = Theme.body(15.5f), cursorBrush = SolidColor(Theme.cherry),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.weight(1f).height(44.dp).inked(Theme.butter.copy(alpha = 0.6f), RoundedCornerShape(12.dp), 1.5.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(hint, style = Theme.body(15.5f, color = Theme.inkSoft.copy(alpha = 0.6f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
            })
        Box(Modifier.size(44.dp).pressable { onSubmit() }.inked(Theme.cherry, CircleShape, 2.dp)
            .semantics { contentDescription = buttonLabel }, contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, null, tint = Color.White)
        }
    }
}

// ───────── Подборки ─────────

/** Шторка «В подборку»: отметить подборки для рецепта или создать новую. */
@Composable
fun CollectSheet(env: AppEnv, rid: String, onClose: () -> Unit) {
    val folders = env.state.folders
    var name by rememberSaveable { mutableStateOf("") }
    fun toggle(f: Folder) {
        val on = rid in f.rids
        Haptics.play(if (on) Haptics.Kind.OFF else Haptics.Kind.ON)
        env.update { s -> s.copy(folders = s.folders.map { if (it.id == f.id) it.copy(rids = if (on) it.rids - rid else it.rids + rid) else it }) }
    }
    fun create() {
        val n = name.trim().take(40)
        if (n.isEmpty()) return
        Haptics.play(Haptics.Kind.ON)
        env.update { s -> s.copy(folders = s.folders + Folder(System.currentTimeMillis().toString(36), n, listOf(rid))) }
        name = ""
    }
    SheetColumn {
        SheetHeader(t("Подборки"), onClose)
        SmallText(if (folders.isEmpty()) t("Собирай рецепты в свои подборки: «Быстрые ужины», «На праздник». Они появятся во вкладке «Рецепты».")
            else t("Отметь, в какие подборки положить рецепт."))
        folders.forEach { f ->
            val on = rid in f.rids
            Row(
                Modifier.pressable(haptic = false) { toggle(f) }
                    .inkCard(if (on) Theme.selected else Theme.paper, 18.dp, 14.dp, 3.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(f.name, style = Theme.body(16f, FontWeight.Bold, Theme.fg(on)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(recipesCount(f.rids.size), style = Theme.body(13.5f, color = Theme.fgSoft(on)))
                }
                if (on) Icon(Icons.Filled.Check, null, tint = Theme.fg(on), modifier = Modifier.size(22.dp))
            }
        }
        Text(t("Новая подборка"), style = Theme.body(15f, FontWeight.SemiBold), modifier = Modifier.padding(top = 6.dp))
        InputWithButton(name, { name = it }, t("Например, быстрые ужины"), t("Создать подборку"), ::create)
    }
}

fun recipesCount(n: Int): String = Loc.pick(
    "$n " + when { n % 10 == 1 && n % 100 != 11 -> "рецепт"; n % 10 in 2..4 && n % 100 !in 12..14 -> "рецепта"; else -> "рецептов" },
    "$n recipe" + if (n == 1) "" else "s", "$n " + if (n == 1) "Rezept" else "Rezepte")

// ───────── Что есть дома ─────────

/** Шторка «Что есть дома»: продукты по разделам, поиск. Отмеченное не попадает в список покупок. */
@Composable
fun HomeSheet(env: AppEnv, onClose: () -> Unit) {
    val home = env.state.home.toSet()
    var query by rememberSaveable { mutableStateOf("") }
    val coll = remember(Loc.lang) { Collator.getInstance(Loc.lang.locale) }
    val all = remember(Loc.lang) {
        env.catalog.ingredients.values.groupBy { it.cat }.mapValues { (_, l) -> l.sortedWith { a, b -> coll.compare(a.name.current, b.name.current) } }
    }
    fun toggle(k: String) {
        // вибро играет сам чип
        val on = k in home
        env.update { s -> s.copy(home = if (on) s.home - k else s.home + k) }
    }
    SheetColumn {
        SheetHeader(t("Что есть дома"), onClose)
        SmallText(t("Отметь продукты, которые уже лежат дома. Их не будет в списке покупок, а при следующей сборке меню блюда из них пойдут первыми."))
        Row(Modifier.fillMaxWidth().height(46.dp).inked(Theme.paper, RoundedCornerShape(14.dp), 2.dp)
            .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Search, null, tint = Theme.inkSoft)
            BasicTextField(query, { query = it }, singleLine = true, textStyle = Theme.body(16f), cursorBrush = SolidColor(Theme.cherry), modifier = Modifier.weight(1f),
                decorationBox = { inner -> Box { if (query.isEmpty()) Text(t("Найти продукт"), style = Theme.body(16f, color = Theme.inkSoft.copy(alpha = 0.6f))); inner() } })
        }
        val q = query.trim().lowercase()
        // сначала то, что уже отмечено, — чтобы было видно и легко снять
        if (q.isEmpty() && home.isNotEmpty()) {
            SectionLabel(t("Уже дома") + " · ${home.size}")
            Flow(6.dp) { home.sortedWith { a, b -> coll.compare(env.catalog.ingredientName(a), env.catalog.ingredientName(b)) }.forEach { k -> Chip(env.catalog.ingredientName(k), true) { toggle(k) } } }
        }
        for (cat in shopCategories) {
            val items = (all[cat] ?: continue).filter { q.isEmpty() || it.name.current.lowercase().contains(q) }
            if (items.isEmpty()) continue
            SectionLabel(if (cat == "pantry") t("Специи и прочее") else env.catalog.categories[cat]?.current ?: cat)
            Flow(6.dp) { items.forEach { ing -> Chip(ing.name.current, ing.key in home) { toggle(ing.key) } } }
        }
    }
}
