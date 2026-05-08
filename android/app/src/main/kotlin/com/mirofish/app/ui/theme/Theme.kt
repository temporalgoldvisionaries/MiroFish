package com.mirofish.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary          = Indigo600,
    onPrimary        = White,
    primaryContainer = Indigo100,
    onPrimaryContainer = Slate900,
    secondary        = Sky500,
    onSecondary      = White,
    background       = Slate100,
    onBackground     = Slate900,
    surface          = White,
    onSurface        = Slate800,
    surfaceVariant   = Slate200,
    onSurfaceVariant = Slate700,
    error            = Rose500,
    onError          = White,
)

private val DarkColorScheme = darkColorScheme(
    primary          = Indigo500,
    onPrimary        = White,
    primaryContainer = Slate800,
    onPrimaryContainer = Indigo100,
    secondary        = Sky500,
    onSecondary      = Slate900,
    background       = Slate900,
    onBackground     = Slate100,
    surface          = Slate800,
    onSurface        = Slate200,
    surfaceVariant   = Slate700,
    onSurfaceVariant = Slate200,
    error            = Rose500,
    onError          = White,
)

@Composable
fun MiroFishTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography  = AppTypography,
        content     = content,
    )
}
