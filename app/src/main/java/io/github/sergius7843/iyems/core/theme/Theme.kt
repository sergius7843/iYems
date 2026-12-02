package io.github.sergius7843.iyems.core.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class IYemsColors(
    val background: Color = ObsidianPalette.ObsidianBg,
    val surfaceElevated: Color = ObsidianPalette.SurfaceElevated,
    val surfaceHighlight: Color = ObsidianPalette.SurfaceHighlight,
    val hairlineBorder: Color = ObsidianPalette.HairlineBorder,
    val textPrimary: Color = ObsidianPalette.TextPrimary,
    val textSecondary: Color = ObsidianPalette.TextSecondary,
    val textMuted: Color = ObsidianPalette.TextMuted,
    val accent: Color = ObsidianPalette.AccentFallback,
    val accentFallback: Color = ObsidianPalette.AccentFallback,
    val dangerSoft: Color = ObsidianPalette.DangerSoft,
    val onAccent: Color = ObsidianPalette.OnAccentDark
)

val LocalIYemsColors = staticCompositionLocalOf { IYemsColors() }

object IYemsTheme {
    val colors: IYemsColors
        @Composable
        @ReadOnlyComposable
        get() = LocalIYemsColors.current
}

@Composable
fun IYemsTheme(
    trueBlackOled: Boolean = false,
    auraColor: Color = ObsidianPalette.AccentFallback,
    content: @Composable () -> Unit
) {
    val animatedBackground by animateColorAsState(
        targetValue = if (trueBlackOled) ObsidianPalette.TrueBlackBg else ObsidianPalette.ObsidianBg,
        animationSpec = tween(durationMillis = 350),
        label = "oled_bg_transition"
    )
    val animatedAccent by animateColorAsState(
        targetValue = auraColor,
        animationSpec = tween(durationMillis = 600),
        label = "dynamic_aura_transition"
    )

    val customColors = IYemsColors(
        background = animatedBackground,
        surfaceElevated = ObsidianPalette.SurfaceElevated,
        surfaceHighlight = ObsidianPalette.SurfaceHighlight,
        hairlineBorder = ObsidianPalette.HairlineBorder,
        textPrimary = ObsidianPalette.TextPrimary,
        textSecondary = ObsidianPalette.TextSecondary,
        textMuted = ObsidianPalette.TextMuted,
        accent = animatedAccent,
        accentFallback = ObsidianPalette.AccentFallback,
        dangerSoft = ObsidianPalette.DangerSoft,
        onAccent = ObsidianPalette.OnAccentDark
    )

    val materialColorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = ObsidianPalette.OnAccentDark,
        primaryContainer = ObsidianPalette.SurfaceHighlight,
        onPrimaryContainer = ObsidianPalette.TextPrimary,
        secondary = ObsidianPalette.TextSecondary,
        onSecondary = ObsidianPalette.ObsidianBg,
        secondaryContainer = ObsidianPalette.SurfaceHighlight,
        onSecondaryContainer = ObsidianPalette.TextPrimary,
        tertiary = animatedAccent,
        onTertiary = ObsidianPalette.OnAccentDark,
        background = animatedBackground,
        onBackground = ObsidianPalette.TextPrimary,
        surface = ObsidianPalette.SurfaceElevated,
        onSurface = ObsidianPalette.TextPrimary,
        surfaceVariant = ObsidianPalette.SurfaceHighlight,
        onSurfaceVariant = ObsidianPalette.TextSecondary,
        surfaceContainerLowest = animatedBackground,
        surfaceContainerLow = ObsidianPalette.SurfaceElevated,
        surfaceContainer = ObsidianPalette.SurfaceElevated,
        surfaceContainerHigh = ObsidianPalette.SurfaceHighlight,
        surfaceContainerHighest = ObsidianPalette.SurfaceHighlight,
        outline = ObsidianPalette.HairlineBorder,
        outlineVariant = ObsidianPalette.HairlineBorder,
        error = ObsidianPalette.DangerSoft,
        onError = ObsidianPalette.ObsidianBg
    )

    CompositionLocalProvider(LocalIYemsColors provides customColors) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = IYemsTypography,
            content = content
        )
    }
}
