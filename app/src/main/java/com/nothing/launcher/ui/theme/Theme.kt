package com.nothing.launcher.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.nothing.launcher.data.ThemeMode

val NothingRed = Color(0xFFD71920)

@Immutable
data class NothingColorPalette(
    val background: Color,
    val backgroundSecondary: Color,
    val surface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentRed: Color,
    val drawerScrim: Color,
    val isDark: Boolean
)

val DarkNothingPalette = NothingColorPalette(
    background = Color(0xFF000000),
    backgroundSecondary = Color(0xFF111111),
    surface = Color(0xFF1A1A1A),
    border = Color(0xFF2C2C2C),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF888888),
    accentRed = NothingRed,
    drawerScrim = Color(0xE6000000),
    isDark = true
)

val LightNothingPalette = NothingColorPalette(
    background = Color(0xFFF5F5F5),
    backgroundSecondary = Color(0xFFEBEBEB),
    surface = Color(0xFFFFFFFF),
    border = Color(0xFFD4D4D4),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF666666),
    accentRed = NothingRed,
    drawerScrim = Color(0xEBFFFFFF),
    isDark = false
)

val LocalNothingColors = staticCompositionLocalOf { DarkNothingPalette }

@Composable
fun NothingLauncherTheme(
    themeMode: ThemeMode,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val target = if (useDark) DarkNothingPalette else LightNothingPalette
    val animDuration = if (animationsEnabled) 260 else 0
    val animSpec = tween<Color>(durationMillis = animDuration, easing = FastOutSlowInEasing)

    val bg by animateColorAsState(target.background, animSpec, label = "bg")
    val bgSec by animateColorAsState(target.backgroundSecondary, animSpec, label = "bgSec")
    val surface by animateColorAsState(target.surface, animSpec, label = "surface")
    val border by animateColorAsState(target.border, animSpec, label = "border")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textSecondary")
    val drawerScrim by animateColorAsState(target.drawerScrim, animSpec, label = "drawerScrim")

    val animatedPalette = NothingColorPalette(
        background = bg,
        backgroundSecondary = bgSec,
        surface = surface,
        border = border,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accentRed = NothingRed,
        drawerScrim = drawerScrim,
        isDark = useDark
    )

    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = NothingRed,
            background = bg,
            surface = surface,
            onBackground = textPrimary,
            onSurface = textPrimary,
            outline = border
        )
    } else {
        lightColorScheme(
            primary = NothingRed,
            background = bg,
            surface = surface,
            onBackground = textPrimary,
            onSurface = textPrimary,
            outline = border
        )
    }

    CompositionLocalProvider(LocalNothingColors provides animatedPalette) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
