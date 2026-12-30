package com.nakibul.hassan.habitbuilder.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Orange

private val Button = 48.dp

/** A screen's top row. Its search button opens into a text field that takes the place of the title. */
@Composable
fun SearchBar(
    title: String, placeholder: String, open: Boolean, query: String, onQuery: (String) -> Unit, onOpen: (Boolean) -> Unit,
    onBack: () -> Unit, modifier: Modifier = Modifier,
) {
    val c = HabitTheme.colors
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    val wide by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = .82f, stiffness = 420f), label = "search")
    BoxWithConstraints(modifier.fillMaxWidth().heightIn(min = Button)) {
        CircleButton(AppIcons.ChevronLeft, "Back", onBack)
        if (wide < 1f) SectionTitle(
            title, Modifier.align(Alignment.Center).padding(horizontal = Button + 8.dp).graphicsLayer { alpha = (1 - wide * 2).coerceAtLeast(0f) },
            MaterialTheme.typography.headlineSmall,
        )
        Row(
            Modifier.align(Alignment.CenterEnd).width(lerp(Button, maxWidth - Button - 8.dp, wide.coerceIn(0f, 1f))).heightIn(min = Button)
                .clip(RoundedCornerShape(24.dp)).background(c.card)
                .then(if (open) Modifier else Modifier.clickable(role = Role.Button) { onOpen(true) }.semantics { contentDescription = placeholder }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(Button), contentAlignment = Alignment.Center) { Icon(AppIcons.Search, null, Modifier.size(20.dp), tint = c.text) }
            if (open) {
                LaunchedEffect(Unit) { focus.requestFocus() }
                BasicTextField(
                    query, onQuery, Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = placeholder },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text), singleLine = true,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions { focusManager.clearFocus() },
                    cursorBrush = SolidColor(Orange),
                    decorationBox = { field ->
                        if (query.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.muted, maxLines = 1, softWrap = false)
                        field()
                    },
                )
                CircleButton(AppIcons.Close, "Close search", { onOpen(false) }, size = Button, iconSize = 16.dp)
            }
        }
    }
}
