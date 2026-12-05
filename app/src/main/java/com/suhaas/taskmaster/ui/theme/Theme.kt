package com.suhaas.taskmaster.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Things3Blue,
    background = Things3Background,
    surface = Things3Surface,
    onPrimary = Things3Surface,        // white text/icons on blue
    onBackground = Things3TextPrimary, // near-black text on the bg
    onSurface = Things3TextPrimary,    // near-black text on cards
    secondary = Things3TextSecondary
)

private val DarkColorScheme = darkColorScheme(
    primary = Things3Blue
)

@Composable
fun TaskMasterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val targetScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = targetScheme.animated()

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
private fun ColorScheme.animated(): ColorScheme {
    val spec = TaskMasterMotion.emphasizedTween<Color>(TaskMasterMotion.DurationMedium)
    val primary by animateColorAsState(primary, spec, label = "themePrimary")
    val background by animateColorAsState(background, spec, label = "themeBackground")
    val surface by animateColorAsState(surface, spec, label = "themeSurface")
    val onPrimary by animateColorAsState(onPrimary, spec, label = "themeOnPrimary")
    val onBackground by animateColorAsState(onBackground, spec, label = "themeOnBackground")
    val onSurface by animateColorAsState(onSurface, spec, label = "themeOnSurface")
    val secondary by animateColorAsState(secondary, spec, label = "themeSecondary")

    return copy(
        primary = primary,
        background = background,
        surface = surface,
        onPrimary = onPrimary,
        onBackground = onBackground,
        onSurface = onSurface,
        secondary = secondary
    )
}