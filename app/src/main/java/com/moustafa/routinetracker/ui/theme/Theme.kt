package com.moustafa.routinetracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Sand,
    primaryContainer = TealLight,
    onPrimaryContainer = Sand,
    secondary = Green,
    onSecondary = Sand,
    background = Sand,
    onBackground = Ink,
    surface = Sand,
    onSurface = Ink,
    error = Rose,
)

private val DarkColors = darkColorScheme(
    primary = TealDark,
    onPrimary = Ink,
    primaryContainer = Teal,
    onPrimaryContainer = Sand,
    secondary = GreenDark,
    onSecondary = Ink,
    background = Ink,
    onBackground = Sand,
    surface = Ink,
    onSurface = Sand,
    error = Rose,
)

@Composable
fun RoutineTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = RoutineTypography,
        content = content,
    )
}
