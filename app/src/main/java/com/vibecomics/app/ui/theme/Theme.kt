package com.vibecomics.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.vibecomics.app.R
import com.vibecomics.app.core.AccentTheme
import com.vibecomics.app.core.Lang

// VibeComics "Obsidian" palette: deep neutral blacks with one accent.
// The accent is switchable from Settings -> Personalization (AccentTheme or a custom color).
private val accentState = mutableStateOf(AccentTheme.INDIGO)
private val customAccentState = mutableStateOf(0L)
private val opacityState = mutableStateOf(0.70f)

/** 0..1 glow / glass intensity of the theme background. */
val ThemeGlow: Float get() = opacityState.value

private fun mixColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

private data class AccentPalette(val primary: Color, val soft: Color, val deep: Color, val secondary: Color)

private fun currentPalette(): AccentPalette {
    val custom = customAccentState.value
    if (custom != 0L) {
        val p = Color(custom)
        val soft = mixColor(p, Color.White, 0.48f)
        val deep = mixColor(p, Color.Black, 0.38f)
        val secondary = mixColor(mixColor(p, Color(0xFF8FB6FF), 0.45f), Color.White, 0.20f)
        return AccentPalette(p, soft, deep, secondary)
    }
    val theme = accentState.value
    return AccentPalette(Color(theme.primary), Color(theme.soft), Color(theme.deep), Color(theme.secondary))
}

val Accent: Color get() = currentPalette().primary
val AccentSoft: Color get() = currentPalette().soft
val AccentDeep: Color get() = currentPalette().deep
val Ice: Color get() = currentPalette().secondary
val Amber = Color(0xFFE2B36C)
val Mint = Color(0xFF4CD99A)
val Lavender = Color(0xFFC09CFF)
val Danger = Color(0xFFFF5C6C)

val Bg = Color(0xFF030309)
val Surface1 = Color(0xFF0C0C17)
val Surface2 = Color(0xFF141424)
val Surface3 = Color(0xFF1F1F33)
val Ink = Color(0xFFF7F7FC)
val InkSoft = Color(0xFFC3C4D6)
val Muted = Color(0xFF8C8DA6)
val Line = Color(0x1AFFFFFF)
val LineStrong = Color(0x33FFFFFF)
val LineAccent = Color(0x66FFFFFF)
val GlassHi = Color(0xFF171728)
val GlassLo = Color(0xFF090911)

// Legacy names kept as accent aliases so older call sites stay on-palette.
val Violet: Color get() = Accent
val VioletDeep: Color get() = AccentDeep
val Pink: Color get() = AccentSoft
val Peach: Color get() = Amber
val Cyan: Color get() = Ice
val GlowViolet: Color get() = Accent.copy(alpha = 0.25f)
val GlowPink: Color get() = Accent.copy(alpha = 0.15f)

val BrandGradient: List<Color> get() = listOf(AccentDeep, Accent, AccentSoft)
val CoolGradient: List<Color> get() = listOf(Accent, Ice)

val VazirFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

val OutfitFamily = FontFamily(
    Font(R.font.outfit_400, FontWeight.Normal),
    Font(R.font.outfit_500, FontWeight.Medium),
    Font(R.font.outfit_600, FontWeight.SemiBold),
    Font(R.font.outfit_700, FontWeight.Bold),
)

@Composable
fun vibeTypography(lang: Lang): Typography {
    val family = if (lang == Lang.FA) VazirFamily else OutfitFamily
    val base = Typography()
    fun TextStyle.vibe(weight: FontWeight = this.fontWeight ?: FontWeight.Normal, size: Int = this.fontSize.value.toInt(), spacing: Float = 0f) =
        copy(fontFamily = family, fontWeight = weight, fontSize = size.sp, letterSpacing = spacing.sp, lineHeight = (size * if (lang == Lang.FA) 1.6f else 1.3f).sp)
    return Typography(
        displayLarge = base.displayLarge.vibe(FontWeight.Bold, 46),
        displayMedium = base.displayMedium.vibe(FontWeight.Bold, 38),
        displaySmall = base.displaySmall.vibe(FontWeight.Bold, 32),
        headlineLarge = base.headlineLarge.vibe(FontWeight.Bold, 28),
        headlineMedium = base.headlineMedium.vibe(FontWeight.Bold, 24),
        headlineSmall = base.headlineSmall.vibe(FontWeight.SemiBold, 21),
        titleLarge = base.titleLarge.vibe(FontWeight.SemiBold, 19),
        titleMedium = base.titleMedium.vibe(FontWeight.SemiBold, 16),
        titleSmall = base.titleSmall.vibe(FontWeight.Medium, 14),
        bodyLarge = base.bodyLarge.vibe(FontWeight.Normal, 15),
        bodyMedium = base.bodyMedium.vibe(FontWeight.Normal, 13),
        bodySmall = base.bodySmall.vibe(FontWeight.Normal, 12),
        labelLarge = base.labelLarge.vibe(FontWeight.SemiBold, 14),
        labelMedium = base.labelMedium.vibe(FontWeight.Medium, 12),
        labelSmall = base.labelSmall.vibe(FontWeight.Medium, 11),
    )
}

private fun vibeColors(theme: AccentTheme) = darkColorScheme(
    primary = Color(theme.primary),
    onPrimary = Color.White,
    primaryContainer = Color(theme.deep),
    onPrimaryContainer = Color.White,
    secondary = Color(theme.soft),
    onSecondary = Color(0xFF0B0D24),
    secondaryContainer = Surface3,
    onSecondaryContainer = Color(theme.soft),
    tertiary = Color(theme.secondary),
    onTertiary = Color(0xFF07101F),
    background = Bg,
    onBackground = Ink,
    surface = Surface1,
    onSurface = Ink,
    surfaceVariant = Surface2,
    onSurfaceVariant = Muted,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Surface3,
    surfaceContainerLow = Surface1,
    surfaceContainerLowest = Bg,
    outline = LineStrong,
    outlineVariant = Line,
    error = Danger,
    onError = Color.White,
    scrim = Color(0xE6000000),
)

@Composable
fun VibeTheme(
    lang: Lang,
    accent: AccentTheme = AccentTheme.INDIGO,
    customAccent: Long = 0L,
    themeOpacity: Int = 70,
    content: @Composable () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val dark = isSystemInDarkTheme()
    SideEffect {
        if (accentState.value != accent) accentState.value = accent
        if (customAccentState.value != customAccent) customAccentState.value = customAccent
        val target = (themeOpacity.coerceIn(0, 100) / 100f)
        if (opacityState.value != target) opacityState.value = target
    }
    val palette = currentPalette()
    val colors = vibeColors(accent).copy(
        primary = palette.primary,
        primaryContainer = palette.deep,
        secondary = palette.soft,
        onSecondaryContainer = palette.soft,
        tertiary = palette.secondary,
    )
    MaterialTheme(
        colorScheme = colors,
        typography = vibeTypography(lang),
        content = content,
    )
}

val GradientBrush: Brush get() = Brush.linearGradient(BrandGradient)
val CoolBrush: Brush get() = Brush.linearGradient(CoolGradient)
