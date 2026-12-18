package com.suhaas.taskmaster.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.suhaas.taskmaster.domain.model.AppPreferences
import com.suhaas.taskmaster.domain.model.AppThemeMode

val LocalIsEInkTheme = staticCompositionLocalOf { false }
val LocalAppPreferences = staticCompositionLocalOf { AppPreferences() }

private val LightColorScheme = lightColorScheme(
    primary = Things3Blue,
    onPrimary = Things3Surface,
    primaryContainer = Things3Blue.copy(alpha = 0.14f),
    onPrimaryContainer = Things3Blue,
    secondary = Things3TextSecondary,
    onSecondary = Things3Surface,
    secondaryContainer = Things3Blue.copy(alpha = 0.12f),
    onSecondaryContainer = Things3TextPrimary,
    background = Things3Background,
    onBackground = Things3TextPrimary,
    surface = Things3Surface,
    onSurface = Things3TextPrimary,
    surfaceVariant = Things3SurfaceVariant,
    onSurfaceVariant = Things3TextSecondary,
    surfaceContainerLow = Things3Background,
    surfaceContainer = Things3SurfaceVariant,
    surfaceContainerHigh = Color(0xFFE7EAF0),
    outline = Things3Outline,
    outlineVariant = Color(0xFFE6E9EF),
    inversePrimary = Things3DarkBlue,
    error = PriorityHighColor,
    onError = Things3Surface
)

private val DarkColorScheme = darkColorScheme(
    primary = Things3DarkBlue,
    onPrimary = Color(0xFF0A1426),
    primaryContainer = Things3DarkBlue.copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Things3DarkTextSecondary,
    onSecondary = Things3DarkBackground,
    secondaryContainer = Things3DarkBlue.copy(alpha = 0.20f),
    onSecondaryContainer = Things3DarkTextPrimary,
    background = Things3DarkBackground,
    onBackground = Things3DarkTextPrimary,
    surface = Things3DarkSurface,
    onSurface = Things3DarkTextPrimary,
    surfaceVariant = Things3DarkSurfaceVariant,
    onSurfaceVariant = Things3DarkTextSecondary,
    surfaceContainerLow = Things3DarkBackground,
    surfaceContainer = Things3DarkSurfaceVariant,
    surfaceContainerHigh = Things3DarkSurfaceHigh,
    outline = Things3DarkOutline,
    outlineVariant = Color(0xFF2B303A),
    inversePrimary = Things3Blue,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2B0B0B)
)

private val EInkColorScheme = lightColorScheme(
    primary = EInkInkPrimary,
    onPrimary = EInkBackground,
    primaryContainer = Color(0xFFE6E6E6),
    onPrimaryContainer = EInkInkPrimary,
    secondary = EInkInkSecondary,
    onSecondary = EInkBackground,
    secondaryContainer = Color(0xFFEBEBEB),
    onSecondaryContainer = EInkInkPrimary,
    background = EInkBackground,
    onBackground = EInkInkPrimary,
    surface = EInkSurface,
    onSurface = EInkInkPrimary,
    surfaceVariant = EInkSurfaceVariant,
    onSurfaceVariant = EInkInkSecondary,
    surfaceContainerLow = EInkBackground,
    surfaceContainer = EInkSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE6E6E6),
    outline = EInkOutline,
    outlineVariant = EInkOutlineVariant,
    inversePrimary = EInkBackground,
    error = EInkInkPrimary,
    onError = EInkBackground
)

@Composable
fun TaskMasterTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    preferences: AppPreferences = AppPreferences(themeMode = themeMode),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isEInk = themeMode == AppThemeMode.E_INK
    val targetScheme = when (themeMode) {
        AppThemeMode.SYSTEM -> if (systemDark) DarkColorScheme else LightColorScheme
        AppThemeMode.LIGHT -> LightColorScheme
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.E_INK -> EInkColorScheme
    }
    // Skip slow color cross-fade on E-Ink to avoid panel ghosting
    val colorScheme = if (isEInk) targetScheme else targetScheme.animated()

    CompositionLocalProvider(
        LocalIsEInkTheme provides isEInk,
        LocalAppPreferences provides preferences
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
private fun ColorScheme.animated(): ColorScheme {
    val spec = TaskMasterMotion.emphasizedTween<Color>(TaskMasterMotion.DurationMedium)
    val primary by animateColorAsState(primary, spec, label = "themePrimary")
    val onPrimary by animateColorAsState(onPrimary, spec, label = "themeOnPrimary")
    val secondary by animateColorAsState(secondary, spec, label = "themeSecondary")
    val background by animateColorAsState(background, spec, label = "themeBackground")
    val onBackground by animateColorAsState(onBackground, spec, label = "themeOnBackground")
    val surface by animateColorAsState(surface, spec, label = "themeSurface")
    val onSurface by animateColorAsState(onSurface, spec, label = "themeOnSurface")
    val surfaceVariant by animateColorAsState(surfaceVariant, spec, label = "themeSurfaceVariant")
    val onSurfaceVariant by animateColorAsState(onSurfaceVariant, spec, label = "themeOnSurfaceVariant")
    val outline by animateColorAsState(outline, spec, label = "themeOutline")
    val outlineVariant by animateColorAsState(outlineVariant, spec, label = "themeOutlineVariant")

    return copy(
        primary = primary,
        onPrimary = onPrimary,
        secondary = secondary,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant
    )
}
