package com.nakibul.hassan.habitbuilder.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nakibul.hassan.habitbuilder.R

val Orange = Color(0xFFFD6E20)
val Ink = Color(0xFF010409)

/** Background and icon colour of a round badge. */
@Immutable
data class Tone(val background: Color, val content: Color)

@Immutable
data class HabitColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val soft: Color,
    val selected: Color,
    val onSelected: Color,
    val bar: Color,
    val barButton: Color,
    val onBarButton: Color,
    val switchOff: Color,
    val outline: Color,
    val lavender: Color,
    val accent: Color,
    val streakBand: Color,
    val option: Color,
    val streak: Color,
    val ringOuter: Color,
    val ringInner: Color,
    val toast: Color,
    val disabled: Color,
    val mint: Tone,
    val blue: Tone,
    val peach: Tone,
    val yellow: Tone,
    val violet: Tone,
    val red: Tone,
)

internal val Light = HabitColors(
    background = Color(0xFFFFEDE8), card = Color.White, text = Ink, muted = Color(0xFF736B6B),
    soft = Color(0xFFFDE3DB), selected = Ink, onSelected = Color.White, bar = Ink,
    barButton = Color.White, onBarButton = Ink, switchOff = Color(0xFFD9D2D0), outline = Color(0xFF8C8483),
    lavender = Color(0xFFC9BDFB), accent = Color(0xFFF9A77C), streakBand = Color(0xFFFFD9CB),
    option = Color(0xFFFFF6F3), streak = Color(0xFFB0451C), ringOuter = Color(0xFFFFDDD2),
    ringInner = Color(0xFFFFC7B1), toast = Ink, disabled = Color(0xFFB8B0AE),
    mint = Tone(Color(0xFFD3F2E6), Color(0xFF2E8F74)), blue = Tone(Color(0xFFDCE9FD), Color(0xFF3F70C4)),
    peach = Tone(Color(0xFFFDE3DB), Color(0xFFC4552D)), yellow = Tone(Color(0xFFFBF3B0), Color(0xFF85700D)),
    violet = Tone(Color(0xFFE6E0FD), Color(0xFF6450C4)), red = Tone(Color(0xFFFFE0E0), Color(0xFFC62F2F)),
)

internal val Dark = HabitColors(
    background = Color(0xFF14100F), card = Color(0xFF241E1C), text = Color(0xFFFFF4EF), muted = Color(0xFFB8ACA8),
    soft = Color(0xFF3B2C26), selected = Color(0xFFFFF4EF), onSelected = Ink, bar = Color(0xFF2E2623),
    barButton = Color(0xFF443935), onBarButton = Color(0xFFFFF4EF), switchOff = Color(0xFF544A47),
    outline = Color(0xFF978B87), lavender = Color(0xFF4B3F8C), accent = Color(0xFF7A3B1C),
    streakBand = Color(0xFF5B2F19), option = Color(0xFF322926), streak = Color(0xFFFF9A66),
    ringOuter = Color(0xFF2C1C15), ringInner = Color(0xFF4F2A18), toast = Color(0xFF3A302D), disabled = Color(0xFF6B605D),
    mint = Tone(Color(0xFF1D3F35), Color(0xFF7FDDBF)), blue = Tone(Color(0xFF20324F), Color(0xFF93BBFA)),
    peach = Tone(Color(0xFF4A2A1F), Color(0xFFFFA17C)), yellow = Tone(Color(0xFF433B12), Color(0xFFEBD75A)),
    violet = Tone(Color(0xFF342C5E), Color(0xFFB9ABFF)), red = Tone(Color(0xFF4B2020), Color(0xFFFF9292)),
)

private val LocalHabitColors = staticCompositionLocalOf { Light }

object HabitTheme {
    val colors: HabitColors
        @Composable @ReadOnlyComposable get() = LocalHabitColors.current
}

@OptIn(ExperimentalTextApi::class)
private fun figtree(weight: FontWeight) =
    Font(R.font.figtree, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

private val Figtree = FontFamily(figtree(FontWeight.Normal), figtree(FontWeight.Medium), figtree(FontWeight.SemiBold))

private fun style(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontFamily = Figtree, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val HabitTypography = Typography(
    displaySmall = style(40, 46, FontWeight.SemiBold),
    headlineLarge = style(28, 34, FontWeight.Medium),
    headlineMedium = style(24, 30, FontWeight.Medium),
    headlineSmall = style(22, 28, FontWeight.Medium),
    titleLarge = style(20, 26, FontWeight.SemiBold),
    titleMedium = style(18, 24, FontWeight.Medium),
    titleSmall = style(15, 20, FontWeight.Medium),
    bodyLarge = style(16, 22, FontWeight.Medium),
    bodyMedium = style(15, 21, FontWeight.Normal),
    bodySmall = style(13, 18, FontWeight.Normal),
    labelLarge = style(16, 20, FontWeight.SemiBold),
    labelMedium = style(14, 18, FontWeight.Medium),
    labelSmall = style(12, 16, FontWeight.Medium),
)

@Composable
fun HabitBuilderTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val fade = rememberThemeFade(darkTheme)
    val c = if (fade.dark) Dark else Light
    val base = if (fade.dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = Orange, onPrimary = Ink, background = c.background, onBackground = c.text,
        surface = c.card, onSurface = c.text, onSurfaceVariant = c.muted, surfaceContainerHigh = c.card,
        surfaceContainerLow = c.card, surfaceVariant = c.soft, outline = c.outline, error = c.red.content,
    )
    CompositionLocalProvider(LocalHabitColors provides c, LocalThemeFade provides fade) {
        MaterialTheme(colorScheme = scheme, typography = HabitTypography) { Box(Modifier.themeFade()) { content() } }
    }
}
