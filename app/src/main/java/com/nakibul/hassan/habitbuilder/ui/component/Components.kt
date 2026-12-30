package com.nakibul.hassan.habitbuilder.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import com.nakibul.hassan.habitbuilder.ui.theme.THEME_FADE_MILLIS
import com.nakibul.hassan.habitbuilder.ui.theme.Tone
import com.nakibul.hassan.habitbuilder.ui.theme.themeFade
import kotlinx.coroutines.delay

val ScreenPadding = 17.dp
val CardShape = RoundedCornerShape(12.dp)

private const val LAVENDER = "M0 0H190V98C176 92 172 70 140 62C110 54 80 58 45 49C15 41 4 22 0 0Z"
private const val ACCENT = "M0 20C14 4 34 0 56 0H96L74 48C64 62 44 58 24 66L0 100Z"

/** Page background with the lavender corner and, optionally, the orange accent on the left. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    accentTop: Dp? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = HabitTheme.colors
    val corner = remember { PathParser().parsePathString(LAVENDER).toPath() }
    val accent = remember { PathParser().parsePathString(ACCENT).toPath() }
    Box(
        modifier
            .fillMaxSize()
            .background(c.background)
            .drawBehind {
                translate(left = size.width - 190.dp.toPx()) {
                    scale(density, density, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(corner, c.lavender) }
                }
                if (accentTop != null) translate(top = accentTop.toPx()) {
                    scale(density, density, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(accent, c.accent) }
                }
            },
        content = content,
    )
}

@Composable
fun ScreenTitle(caption: String, title: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(caption, style = MaterialTheme.typography.bodySmall, color = HabitTheme.colors.muted)
        Text(
            title, style = MaterialTheme.typography.headlineLarge, color = HabitTheme.colors.text,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium) {
    Text(text, modifier.semantics { heading() }, style = style, color = HabitTheme.colors.text)
}

@Composable
fun CircleButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    iconSize: Dp = 22.dp,
    container: Color = HabitTheme.colors.card,
    content: Color = HabitTheme.colors.text,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(iconSize), tint = if (enabled) content else HabitTheme.colors.disabled)
    }
}

@Composable
fun Badge(icon: ImageVector, tone: Tone, modifier: Modifier = Modifier, size: Dp = 46.dp) {
    Box(modifier.size(size).background(tone.background, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size * 0.46f), tint = tone.content)
    }
}

enum class ButtonKind { Primary, Soft, Danger }

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    enabled: Boolean = true,
    work: Work = Work.IDLE,
) {
    val c = HabitTheme.colors
    val (bg, fg) = when (kind) {
        ButtonKind.Primary -> Orange to Ink
        ButtonKind.Soft -> c.soft to c.text
        ButtonKind.Danger -> c.red.background to c.red.content
    }
    // While it works, the button shrinks to a circle with a spinner, and then a tick.
    val round by animateFloatAsState(if (work == Work.IDLE) 0f else 1f, tween(240), label = "round")
    val fill = if (enabled) bg else c.switchOff
    Box(
        modifier
            .magnetic(enabled && work == Work.IDLE && kind == ButtonKind.Primary)
            .heightIn(min = 56.dp)
            .graphicsLayer { shape = ShrinkingPill(round); clip = true }
            .background(fill)
            .clickable(enabled = enabled && work == Work.IDLE, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, Modifier.graphicsLayer { alpha = (1 - round * 2).coerceAtLeast(0f) },
            style = MaterialTheme.typography.labelLarge, color = if (enabled) fg else c.muted, textAlign = TextAlign.Center,
        )
        // The mark comes in only after the text has gone.
        val mark = Modifier.graphicsLayer { alpha = (round * 2 - 1).coerceAtLeast(0f) }
        if (work == Work.BUSY) Spinner(fg, 24.dp, mark)
        AnimatedVisibility(work == Work.DONE, mark, enter = scaleIn(spring(dampingRatio = .5f, stiffness = 500f)) + fadeIn()) {
            Icon(AppIcons.Check, "Saved", Modifier.size(24.dp), tint = fg)
        }
    }
}

/** Purely visual switch. Put the click handling on the row that contains it. */
@Composable
fun SwitchMark(on: Boolean, modifier: Modifier = Modifier) {
    val track by animateColorAsState(if (on) Orange else HabitTheme.colors.switchOff, label = "track")
    Box(modifier.size(50.dp, 30.dp).background(track, RoundedCornerShape(15.dp)).squashKnob(on))
}

@Composable
private fun RowBody(
    icon: ImageVector, tone: Tone, title: String, subtitle: String?, titleColor: Color,
    trailing: @Composable RowScope.() -> Unit, modifier: Modifier,
) {
    Row(
        modifier.padding(start = 14.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Badge(icon, tone)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HabitTheme.colors.muted)
        }
        trailing()
    }
}

/** Card row with an icon, a title and something at the end. */
@Composable
fun CardRow(
    icon: ImageVector,
    tone: Tone,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    titleColor: Color = HabitTheme.colors.text,
    container: Color = HabitTheme.colors.card,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {
        Icon(AppIcons.ChevronRight, null, Modifier.size(20.dp), tint = HabitTheme.colors.text)
    },
) {
    val base = modifier.fillMaxWidth().clip(CardShape).background(container)
    RowBody(
        icon, tone, title, subtitle, titleColor, trailing,
        if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base,
    )
}

@Composable
fun SwitchRow(
    icon: ImageVector, tone: Tone, title: String, subtitle: String?, checked: Boolean,
    onChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
) {
    RowBody(
        icon, tone, title, subtitle, HabitTheme.colors.text, { SwitchMark(checked) },
        modifier.fillMaxWidth().clip(CardShape).background(HabitTheme.colors.card)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
    )
}

/** One choice of a group. The row around it draws the pills with glideTrack, so the highlight can move between them. */
@Composable
fun ChoicePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
) {
    val c = HabitTheme.colors
    val color by animateColorAsState(if (selected) c.onSelected else c.text, label = "choice")
    Box(
        modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(24.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = HabitTheme.colors
    val container by animateColorAsState(c.card, tween(THEME_FADE_MILLIS), label = "sheet")
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = container,
        contentColor = c.text,
        dragHandle = { BottomSheetDefaults.DragHandle(color = c.switchOff) },
    ) {
        Column(
            Modifier.fillMaxWidth().themeFade().verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding).padding(bottom = 16.dp),
            content = content,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String, message: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, danger: Boolean = true,
    /** For what can't be undone. */
    hold: Boolean = danger,
) {
    val c = HabitTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall, color = c.text) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = c.muted) },
        confirmButton = {
            if (hold) HoldButton("Hold to ${confirm.lowercase()}", onConfirm) else TextButton(onConfirm) {
                Text(confirm, style = MaterialTheme.typography.labelLarge, color = if (danger) c.red.content else c.text)
            }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", style = MaterialTheme.typography.labelLarge, color = c.text) } },
    )
}

/** Dark message bar with an optional action such as Undo. */
@Composable
fun Toast(message: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}, error: Boolean = false) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).background(HabitTheme.colors.toast, RoundedCornerShape(26.dp))
            .padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (error) Icon(AppIcons.Close, null, Modifier.size(18.dp), tint = Color(0xFFFF9292))
        else Icon(AppIcons.Check, null, Modifier.size(18.dp), tint = Color(0xFF8FE3C6))
        Text(
            message, Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp), color = Color.White,
            style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (action != null) TextButton(onAction) {
            Text(action, style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFA070))
        }
    }
}

/** Weekday name that shrinks instead of being cut off when the phone uses very large text. */
@Composable
fun DayName(text: String, color: Color, style: TextStyle, modifier: Modifier = Modifier) = Text(
    text, modifier, color = color, style = style, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
    autoSize = TextAutoSize.StepBased(8.sp, style.fontSize, 0.5.sp),
)

data class TabItem(val label: String, val icon: ImageVector)

@Composable
fun TabBar(tabs: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    // The bar has a fixed width, so very large text is limited here.
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.4f))) {
        TabBarContent(tabs, selected, onSelect, onAdd, modifier)
    }
}

@Composable
private fun TabBarContent(tabs: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit, modifier: Modifier) {
    val c = HabitTheme.colors
    val glide = rememberGlide(selected)
    Row(
        modifier.navigationBarsPadding().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.background(c.bar, RoundedCornerShape(32.dp)).padding(8.dp).glideTrack(glide, Orange, c.barButton),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEachIndexed { i, tab ->
                val on = i == selected
                val tint by animateColorAsState(if (on) Ink else c.onBarButton, label = "tab")
                Row(
                    Modifier
                        .glideItem(glide, i)
                        .heightIn(min = 48.dp).widthIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .selectable(on, role = Role.Tab) { onSelect(i) }
                        .then(if (on) Modifier else Modifier.semantics { contentDescription = tab.label })
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(tab.icon, null, Modifier.size(20.dp), tint = tint)
                    AnimatedVisibility(on, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
                        Text(
                            tab.label, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium, color = Ink,
                            maxLines = 1, softWrap = false,
                        )
                    }
                }
            }
        }
        CircleButton(AppIcons.Plus, "Add habit", onAdd, Modifier.magnetic(), size = 64.dp, iconSize = 26.dp, container = Orange, content = Ink)
    }
}

@Composable
fun RadioMark(on: Boolean) {
    if (on) Box(Modifier.size(26.dp).background(Orange, CircleShape), contentAlignment = Alignment.Center) {
        Icon(AppIcons.Check, null, Modifier.size(15.dp), tint = Ink)
    } else Surface(Modifier.size(24.dp), shape = CircleShape, color = Color.Transparent, border = BorderStroke(2.dp, HabitTheme.colors.outline)) {}
}

/** Shows [message] above the tab bar. It hides itself, but stays longer when a screen reader is on. */
@Composable
fun BoxScope.UndoToast(
    message: String?, key: Any?, onUndo: (() -> Unit)?, onDismiss: () -> Unit, padding: PaddingValues, error: Boolean = false,
) {
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(key) {
        if (key != null) {
            delay(accessibility?.calculateRecommendedTimeoutMillis(5_000, containsText = true, containsControls = true) ?: 5_000)
            onDismiss()
        }
    }
    if (message != null) Toast(
        message,
        Modifier.align(Alignment.BottomCenter).widthIn(max = 480.dp)
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = padding.calculateBottomPadding() - 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        action = if (onUndo != null) "Undo" else null, onAction = { onUndo?.invoke() }, error = error,
    )
}
