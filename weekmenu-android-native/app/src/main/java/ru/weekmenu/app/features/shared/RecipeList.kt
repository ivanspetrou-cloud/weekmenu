package ru.weekmenu.app.features.shared

import androidx.compose.material.icons.filled.Lock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.weekmenu.app.core.Loc
import ru.weekmenu.app.core.Person
import ru.weekmenu.app.core.Planner
import ru.weekmenu.app.core.Recipe
import ru.weekmenu.app.core.Satiety
import ru.weekmenu.app.core.Txt
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.pressable
import ru.weekmenu.app.ui.Avatar
import ru.weekmenu.app.ui.DishImage
import ru.weekmenu.app.ui.Flow
import ru.weekmenu.app.ui.Pill
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.TimeTag
import ru.weekmenu.app.ui.inkCard

/** Фильтры списка рецептов (общие для выбора блюд и вкладки «Рецепты»). */
enum class RecipeFilter(val code: String) {
    ALL("all"), B("b"), MAIN("main"), SOUP("soup"), S("s"), MATCH("match"), MINE("mine");

    val title: String
        get() = t(mapOf("all" to "Все", "b" to "Завтраки", "main" to "Обеды и ужины", "soup" to "Супы", "s" to "Перекусы", "match" to "Совпадения", "mine" to "Мои ♥").getValue(code))

    companion object {
        fun apply(list: List<Recipe>, f: RecipeFilter, satiety: Satiety?, query: String, voter: String?, pl: Planner): List<Recipe> {
            val q = query.trim().lowercase()
            return list.filter { r ->
                val byKind = when (f) {
                    ALL -> true
                    B -> r.isBreakfast
                    MAIN -> r.isMain && !r.isSoup
                    SOUP -> r.isSoup
                    S -> r.isSnack
                    MATCH -> pl.isMatch(r)
                    MINE -> voter?.let { pl.vote(it, r.id) == 1 } ?: false
                }
                byKind && (satiety == null || r.satiety == satiety) && (q.isEmpty() || r.name.lowercase().contains(q))
            }
        }
    }
}

/** Кто сейчас ставит оценки (для двоих и больше). */
@Composable
fun VoterBar(people: List<Person>, selected: String, likes: (String) -> Int, onSelect: (String) -> Unit) {
    // как у сегментов: плашка выбранного переезжает к новому человеку, цвет подписи следует за ней
    val n = people.size
    val sel = people.indexOfFirst { it.id == selected }
    val pos by androidx.compose.animation.core.animateFloatAsState(sel.coerceAtLeast(0).toFloat(),
        spring(dampingRatio = 0.82f, stiffness = 520f), label = "voter")
    val ink = Theme.ink; val onInk = Theme.onInk
    Row(
        Modifier.fillMaxWidth().inked(Theme.paper, CircleShape, 2.dp)
            .drawBehind {
                if (sel < 0 || n == 0) return@drawBehind
                val pad = 2.dp.toPx(); val gap = 4.dp.toPx()
                val w = (size.width - pad * 2 - gap * (n - 1)) / n; val h = size.height - pad * 2
                drawRoundRect(ink, topLeft = androidx.compose.ui.geometry.Offset(pad + pos * (w + gap), pad),
                    size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2))
            }
            .padding(2.dp)
            .semantics { contentDescription = t("Кто сейчас выбирает") },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        people.forEachIndexed { i, p ->
            val on = p.id == selected
            val fg = androidx.compose.ui.graphics.lerp(ink, onInk, (1f - kotlin.math.abs(pos - i)).coerceIn(0f, 1f))
            Row(
                Modifier.weight(1f).clip(CircleShape).semantics { this.selected = on }
                    .clickable(role = Role.Tab) { if (!on) ru.weekmenu.app.ui.Haptics.play(ru.weekmenu.app.ui.Haptics.Kind.TICK); onSelect(p.id) }.padding(vertical = 6.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Avatar(p.name, i, 26.dp)
                Text(p.name, style = Theme.body(14.5f, FontWeight.Bold, fg), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text("♥ ${likes(p.id)}", style = Theme.body(12f, FontWeight.SemiBold, fg.copy(alpha = 0.75f)), maxLines = 1)
            }
        }
    }
}

/** Строка рецепта с оценкой текущего человека. */
@Composable
fun RecipeRow(recipe: Recipe, pl: Planner, voter: String?, showVotes: Boolean = true, onOpen: () -> Unit, onVote: (Int) -> Unit) {
    val v = voter?.let { pl.vote(it, recipe.id) } ?: 0
    Row(
        Modifier.alpha(if (v == -1) 0.6f else 1f).pressable(onClick = onOpen).inkCard(radius = 18.dp, padding = 10.dp, shadow = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(ru.weekmenu.app.ui.DishCardImage).inked(null, RoundedCornerShape(14.dp), 1.5.dp)) {
            DishImage(recipe.id, Modifier.size(ru.weekmenu.app.ui.DishCardImage), 14.dp, small = true)
        }
        // одна высота у всех карточек: название до 2 строк, строка с калориями и временем, строка пометок
        Column(Modifier.weight(1f).heightIn(min = ru.weekmenu.app.ui.DishCardContent), verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            Text(recipe.name, style = Theme.body(15.5f, FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Pill(Txt.kcal(recipe.kcal), Theme.satietyColor(recipe.satiety))
                TimeTag(recipe.time)
                // рецепт из Pro в бесплатной версии
                if (!pl.pro && !pl.catalog.isFree(recipe)) Pill("Pro", Theme.lilac, androidx.compose.material.icons.Icons.Filled.Lock)
            }
            val match = pl.people.size > 1 && pl.isMatch(recipe)
            val cant = pl.whoCant(recipe).takeIf { it.isNotEmpty() && it.size < pl.people.size }
            val others = pl.people.withIndex().filter { it.value.id != voter && pl.vote(it.value.id, recipe.id) != 0 }
            if (match || cant != null || others.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (match) Text("♥ " + Loc.pick("совпадение", "match", "Treffer"), style = Theme.body(12.5f, FontWeight.Bold, Theme.cherry), maxLines = 1)
                else if (cant != null) Text(Txt.doesntEat(cant.map { it.name }), style = Theme.body(12.5f, FontWeight.Bold, Theme.cherry), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!match) others.forEach { (i, p) ->
                    val yes = pl.vote(p.id, recipe.id) == 1
                    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = Txt.wants(p.name, yes) },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Avatar(p.name, i, 18.dp)
                        Text(if (yes) "♥" else Loc.pick("нет", "no", "nein"), style = Theme.body(12f, FontWeight.Bold, if (yes) Theme.cherry else Theme.inkSoft))
                    }
                }
            }
        }
        if (showVotes && voter != null) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VoteButton(like = true, on = v == 1) { onVote(if (v == 1) 0 else 1) }
            VoteButton(like = false, on = v == -1) { onVote(if (v == -1) 0 else -1) }
        }
    }
}

@Composable
fun VoteButton(like: Boolean, on: Boolean, onClick: () -> Unit) {
    val bump = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val bg = if (on) (if (like) Theme.cherry else Theme.edge) else Theme.paper
    val fg = if (on) Color.White else if (like) Theme.cherry else Theme.ink
    Box(
        Modifier.size(38.dp).scale(bump.value).inked(bg, CircleShape, 2.dp)
            .semantics { contentDescription = if (like) t("Нравится") else t("Не нравится"); selected = on }
            .clickable(role = Role.Button) {
                ru.weekmenu.app.ui.Haptics.play(if (on) ru.weekmenu.app.ui.Haptics.Kind.OFF else if (like) ru.weekmenu.app.ui.Haptics.Kind.LIKE else ru.weekmenu.app.ui.Haptics.Kind.NOPE)
                scope.launch {
                    bump.animateTo(1.25f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh))
                    bump.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                }
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (like) (if (on) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder) else Icons.Filled.Close, null, tint = fg, modifier = Modifier.size(18.dp))
    }
}

