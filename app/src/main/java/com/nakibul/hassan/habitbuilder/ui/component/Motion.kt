package com.nakibul.hassan.habitbuilder.ui.component

import android.animation.ValueAnimator
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.exp

/** False when the user turned animations off on the phone. */
fun motionOn(): Boolean = ValueAnimator.areAnimatorsEnabled()

private fun <T> soft() = spring<T>(dampingRatio = .72f, stiffness = 420f)

// ---- Pill glide ----

/** Moves one highlight between the choices of a group, instead of one going out and another coming on. */
@Stable
class Glide {
    internal val bounds = mutableStateMapOf<Any, Rect>()
    private var selected by mutableStateOf<Any?>(null)
    private var from by mutableStateOf<Rect?>(null)
    private val way = Animatable(1f)

    /** The place of the highlight now. It follows its choice when that moves or grows. */
    internal fun place(): Rect? {
        val to = bounds[selected ?: return null] ?: return null
        return from?.let { lerp(it, to, way.value) } ?: to
    }

    internal fun isSelected(key: Any) = key == selected

    internal suspend fun select(key: Any?) {
        if (key == selected) return
        from = place()
        way.snapTo(0f)
        selected = key
        way.animateTo(1f, soft())
        from = null
    }
}

@Composable
fun rememberGlide(selected: Any?): Glide {
    val glide = remember { Glide() }
    LaunchedEffect(selected) { glide.select(selected) }
    return glide
}

/** Draws the group's choices and the highlight. It must be the last modifier of the row that holds them. */
fun Modifier.glideTrack(glide: Glide, highlight: Color, choice: Color = Color.Transparent, radius: Dp = 24.dp) = drawBehind {
    fun pill(r: Rect, color: Color) = CornerRadius(minOf(radius.toPx(), r.height / 2, r.width / 2)).let { drawRoundRect(color, r.topLeft, r.size, it) }
    val place = glide.place()
    glide.bounds.forEach { (key, r) -> if (r != place || !glide.isSelected(key)) pill(r, choice) }
    place?.let { pill(it, highlight) }
}

@Composable
fun Modifier.glideItem(glide: Glide, key: Any): Modifier {
    DisposableEffect(glide, key) { onDispose { glide.bounds.remove(key) } }
    return onPlaced { glide.bounds[key] = it.boundsInParent() }
}

// ---- Toggle squash ----

/** The knob of a switch stretches while it moves, and is round again when it rests. */
@Composable
internal fun Modifier.squashKnob(on: Boolean): Modifier {
    val x = remember { Animatable(if (on) 1f else 0f) }
    LaunchedEffect(on) { x.animateTo(if (on) 1f else 0f, spring(dampingRatio = .62f, stiffness = 380f)) }
    return drawBehind {
        val stretch = (abs(x.velocity) * 1.6f).coerceAtMost(11f)
        val w = (24f + stretch).dp.toPx()
        val h = (24f - stretch * .35f).dp.toPx()
        val edge = 3.dp.toPx()
        val middle = 15.dp.toPx() + x.value * 20.dp.toPx()
        val left = (middle - w / 2).coerceIn(edge - 1.dp.toPx(), size.width - edge + 1.dp.toPx() - w)
        drawRoundRect(Color.White, Offset(left, (size.height - h) / 2), Size(w, h), CornerRadius(h / 2))
    }
}

// ---- Hold to confirm ----

const val HOLD_MILLIS = 900L

/**
 * A button for things that can't be undone. It works only when held until it is full. Screen readers use a normal
 * double tap. The time is real time, so turning animations off never turns it into a one-tap button.
 */
@Composable
fun HoldButton(text: String, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    val c = HabitTheme.colors
    val haptic = LocalHapticFeedback.current
    val confirm by rememberUpdatedState(onConfirm)
    var held by remember { mutableStateOf(false) }
    var used by remember { mutableStateOf(false) }
    var full by remember { mutableFloatStateOf(0f) }
    fun finish() {
        if (used) return
        used = true
        confirm()
    }
    LaunchedEffect(held) {
        var last = withFrameNanos { it }
        while (if (held) full < 1f else full > 0f) withFrameNanos { now ->
            val step = (now - last) / 1_000_000f / HOLD_MILLIS
            full = (if (held) full + step else full - step * 3).coerceIn(0f, 1f)
            last = now
        }
        if (held && full >= 1f) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            finish()
        }
    }
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(c.red.background)
            .drawBehind { drawRect(c.red.content.copy(alpha = .35f), size = Size(size.width * full, size.height)) }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    held = true
                    tryAwaitRelease()
                    held = false
                })
            }
            .onKeyEvent {
                if (it.key != Key.Enter && it.key != Key.NumPadEnter && it.key != Key.DirectionCenter && it.key != Key.Spacebar) return@onKeyEvent false
                held = it.type == KeyEventType.KeyDown
                true
            }
            .focusable()
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = text
                onClick(null) { finish(); true }
            }
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Both texts are always there, so the button keeps its width.
        listOf(text to !held, "Keep holding…" to held).forEach { (label, shown) ->
            Text(
                label, Modifier.graphicsLayer { alpha = if (shown) 1f else 0f }, style = MaterialTheme.typography.labelLarge,
                color = c.red.content, textAlign = TextAlign.Center,
            )
        }
    }
}

// ---- Magnetic button ----

/** The button leans towards the finger that holds it, or the mouse over it, and springs back. */
@Composable
fun Modifier.magnetic(enabled: Boolean = true, reach: Dp = 9.dp): Modifier {
    if (!enabled) return this
    val pull = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var to by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(to == Offset.Zero) {
        if (to == Offset.Zero) {
            pull.animateTo(Offset.Zero, spring(dampingRatio = .45f, stiffness = Spring.StiffnessMediumLow))
            return@LaunchedEffect
        }
        var last = withFrameNanos { it }
        while (true) {
            val aim = to
            if ((aim - pull.value).getDistance() < .5f) snapshotFlow { to }.first { it != aim }.also { last = withFrameNanos { it } }
            val now = withFrameNanos { it }
            pull.snapTo(pull.value + (to - pull.value) * follow((now - last) / 1_000_000f, 60f))
            last = now
        }
    }
    // The finger is measured outside the moving layer, or the button would chase itself.
    return pointerInput(Unit) {
        if (!motionOn()) return@pointerInput
        val max = reach.toPx()
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val finger = event.changes.first()
                val near = if (event.type == PointerEventType.Release || event.type == PointerEventType.Exit) finger.pressed else true
                val away = finger.position - Offset(size.width / 2f, size.height / 2f)
                to = if (!near) Offset.Zero else Offset((away.x * .22f).coerceIn(-max, max), (away.y * .22f).coerceIn(-max, max))
            }
        }
    }.graphicsLayer { translationX = pull.value.x; translationY = pull.value.y }
}

// ---- Velocity tilt ----

/** How far the cards of a list lean back. It grows with the scrolling speed, and is small so text stays readable. */
@Stable
class Tilt(private val density: Float) {
    internal var degrees by mutableFloatStateOf(0f)
        private set
    private var moved = 0f
    private val wake = Channel<Unit>(Channel.CONFLATED)

    /** Give this to the list with nestedScroll. */
    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (consumed.y != 0f) {
                moved += consumed.y / density
                wake.trySend(Unit)
            }
            return Offset.Zero
        }
    }

    /** Follows the speed frame by frame. An animation would be started anew by every movement and never get anywhere. */
    internal suspend fun follow() {
        while (true) {
            wake.receive()
            var last = withFrameNanos { it }
            do withFrameNanos { now ->
                degrees = tiltStep(degrees, moved, (now - last) / 1_000_000f)
                moved = 0f
                last = now
            } while (abs(degrees) > .05f)
            degrees = 0f
        }
    }
}

/** The next angle after [millis] in which the list moved [dp]. */
internal fun tiltStep(degrees: Float, dp: Float, millis: Float): Float {
    if (millis <= 0f) return degrees
    val to = (dp / millis / 2.4f).coerceIn(-1f, 1f) * MAX_TILT
    return degrees + (to - degrees) * follow(millis, 90f)
}

private const val MAX_TILT = 10f

/** The part of the way to go in one frame, the same speed on a 60 and a 120 Hz screen. */
private fun follow(millis: Float, slowness: Float) = 1 - exp(-millis / slowness)

@Composable
fun rememberTilt(): Tilt {
    val density = LocalDensity.current.density
    val tilt = remember(density) { Tilt(density) }
    LaunchedEffect(tilt) { if (motionOn()) tilt.follow() }
    return tilt
}

fun Modifier.tilted(tilt: Tilt) = graphicsLayer {
    rotationX = tilt.degrees
    cameraDistance = 9f * density
}

// ---- Button to progress ----

enum class Work { IDLE, BUSY, DONE }

/** A wide button at 0, and a circle in its middle at 1. */
internal class ShrinkingPill(private val round: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width + (size.height - size.width) * round
        val radius = minOf(with(density) { 28.dp.toPx() }, size.height / 2)
        return Outline.Rounded(RoundRect(Rect(Offset((size.width - w) / 2, 0f), Size(w, size.height)), CornerRadius(radius)))
    }
}

/** How long a finished button shows its tick before the screen moves on. */
const val DONE_MILLIS = 420L

@Composable
internal fun Spinner(color: Color, size: Dp, modifier: Modifier = Modifier) {
    val turn by rememberInfiniteTransition(label = "busy").animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = { it })), "turn")
    Box(modifier.size(size).graphicsLayer { rotationZ = turn }.drawBehind { arc(color, 270f) })
}

private fun DrawScope.arc(color: Color, sweep: Float) {
    val w = 2.5.dp.toPx()
    drawArc(color, -90f, sweep, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
}

/** The end of a row whose work takes a moment: its icon, then a spinner, then a tick. */
@Composable
fun WorkMark(work: Work, icon: ImageVector = AppIcons.ChevronRight) {
    val c = HabitTheme.colors
    Crossfade(work, label = "work") { now ->
        when (now) {
            Work.IDLE -> Icon(icon, null, Modifier.size(20.dp), tint = c.text)
            Work.BUSY -> Spinner(Orange, 20.dp)
            Work.DONE -> Icon(AppIcons.Check, "Done", Modifier.size(20.dp), tint = c.mint.content)
        }
    }
}

// ---- Origin-aware menu ----

/** A menu that grows out of the thing that opened it. Put it in the same Box as that thing. */
@Composable
fun OriginMenu(open: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val shown = remember { MutableTransitionState(false) }
    shown.targetState = open
    if (!shown.currentState && !shown.targetState) return
    val c = HabitTheme.colors
    val margin = with(LocalDensity.current) { MenuMargin.roundToPx() }
    var origin by remember { mutableStateOf(TransformOrigin(1f, 0f)) }
    val position = remember(margin) { MenuPosition(margin) { origin = it } }
    Popup(position, onDismiss, PopupProperties(focusable = true)) {
        val change = rememberTransition(shown, "menu")
        val scale by change.animateFloat({ if (targetState) spring(.74f, 480f) else tween(140) }, "scale") { if (it) 1f else .25f }
        val alpha by change.animateFloat({ tween(if (targetState) 120 else 140) }, "alpha") { if (it) 1f else 0f }
        Column(
            // The room around the menu keeps its shadow from being cut off.
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha; transformOrigin = origin }
                .padding(MenuMargin).width(312.dp).shadow(14.dp, RoundedCornerShape(24.dp))
                .background(c.card, RoundedCornerShape(24.dp)).border(1.dp, c.soft, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState()).padding(12.dp),
            content = content,
        )
    }
}

private val MenuMargin = 12.dp

/** Under the anchor when there is room, over it when there isn't. [margin] is the empty room around the menu. */
internal class MenuPosition(private val margin: Int, private val onOrigin: (TransformOrigin) -> Unit) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.right + margin - popupContentSize.width).coerceIn(0, maxOf(0, windowSize.width - popupContentSize.width))
        val under = anchorBounds.bottom - margin / 2
        val over = anchorBounds.top + margin / 2 - popupContentSize.height
        val y = when {
            under + popupContentSize.height <= windowSize.height -> under
            over >= 0 -> over
            else -> maxOf(0, windowSize.height - popupContentSize.height)
        }
        val size = popupContentSize
        if (size.width > 0 && size.height > 0) onOrigin(
            TransformOrigin(
                ((anchorBounds.center.x - x) / size.width.toFloat()).coerceIn(0f, 1f),
                ((anchorBounds.center.y - y) / size.height.toFloat()).coerceIn(0f, 1f),
            ),
        )
        return IntOffset(x, y)
    }
}

// ---- Skeleton handoff ----

private const val PATIENCE_MILLIS = 120L

/**
 * Shows [content] as soon as there is a [value]. Only when that takes a while does the [skeleton] show, and it then
 * fades into the content. A quick load must not flash grey shapes.
 */
@Composable
fun <T : Any> Handoff(value: T?, skeleton: @Composable () -> Unit, content: @Composable (T) -> Unit) {
    var waiting by remember { mutableStateOf(false) }
    val cover = remember { Animatable(0f) }
    LaunchedEffect(value == null) {
        if (value == null) {
            delay(PATIENCE_MILLIS)
            cover.snapTo(1f)
            waiting = true
        } else if (waiting) {
            cover.animateTo(0f, tween(260))
            waiting = false
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (value != null) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - cover.value }) { content(value) }
        if (waiting) Box(Modifier.fillMaxSize().graphicsLayer { alpha = cover.value }.clearAndSetSemantics { contentDescription = "Loading" }) { skeleton() }
    }
}

/** Grey shapes where a title, an optional strip of days and rows of cards will be. */
@Composable
fun ScreenSkeleton(padding: PaddingValues, strip: Boolean, rowHeight: Dp = 68.dp, rows: Int = 5) {
    val c = HabitTheme.colors
    val pulse by rememberInfiniteTransition(label = "waiting").animateFloat(.55f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), "pulse")
    @Composable fun shape(modifier: Modifier, radius: Dp, color: Color = c.card) = Box(modifier.background(color, RoundedCornerShape(radius)))
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(padding).graphicsLayer { alpha = pulse },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shape(Modifier.size(90.dp, 14.dp), 7.dp, c.soft)
        shape(Modifier.size(150.dp, 28.dp), 10.dp, c.soft)
        if (strip) Row(Modifier.padding(top = 8.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            repeat(7) { shape(Modifier.weight(1f).height(74.dp), 23.dp) }
        }
        repeat(rows) { shape(Modifier.fillMaxWidth().height(rowHeight), if (strip) 22.dp else 12.dp) }
    }
}
