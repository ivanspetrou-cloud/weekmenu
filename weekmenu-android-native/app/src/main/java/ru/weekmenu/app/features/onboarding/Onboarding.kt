package ru.weekmenu.app.features.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.weekmenu.app.ui.inked
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import ru.weekmenu.app.core.t
import ru.weekmenu.app.ui.BottomBar
import ru.weekmenu.app.ui.Theme
import ru.weekmenu.app.ui.pressable

/** Верх шагов настройки: «назад» и полоска прогресса. */
@Composable
fun WizardHeader(index: Int, total: Int, onBack: () -> Unit, endSpace: androidx.compose.ui.unit.Dp = 0.dp) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = Theme.gutter, end = Theme.gutter + endSpace, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(44.dp).pressable(onClick = onBack).inked(Theme.paper, CircleShape, 2.dp)
                .semantics { contentDescription = t("Назад") },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Theme.ink) }
        Row(Modifier.weight(1f).semantics { contentDescription = "${index + 1} / $total" }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (k in 0 until total) {
                val c = animateColorAsState(if (k <= index) Theme.cherry else Theme.ink.copy(alpha = 0.15f), ru.weekmenu.app.ui.Motion.color, label = "bar").value
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(c))
            }
        }
    }
}

/** Каркас шага настройки: шапка, прокручиваемое содержимое, нижняя кнопка. */
@Composable
fun WizardScreen(
    header: @Composable () -> Unit,
    bottom: (@Composable () -> Unit)? = null,
    spacing: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Theme.butter).imePadding()) {
        header()
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Theme.gutter, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
        if (bottom != null) BottomBar { bottom() }
    }
}

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ru.weekmenu.app.ui.SectionLabel(title)
        content()
    }
}

val FieldShape = RoundedCornerShape(14.dp)
val noPadding = PaddingValues(0.dp)

