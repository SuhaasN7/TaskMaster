package com.suhaas.taskmaster.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}