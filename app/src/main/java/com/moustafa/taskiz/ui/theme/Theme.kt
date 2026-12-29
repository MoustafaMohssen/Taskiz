package com.moustafa.taskiz.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = AccentDeep,
    secondary = Success,
    onSecondary = Color.White,
    background = SurfaceLight,
    onBackground = InkLight,
    surface = CardLight,
    onSurface = InkLight,
    surfaceVariant = AccentSoft,
    onSurfaceVariant = InkSoftLight,
    outline = LineLight,
    outlineVariant = LineLight,
    error = Rose,
)

private val DarkColors = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF06222A),
    primaryContainer = Color(0x2E7FC7D6),
    onPrimaryContainer = Color(0xFFD6EEF4),
    secondary = Color(0xFF7FD1A8),
    onSecondary = Color(0xFF06222A),
    background = SurfaceDark,
    onBackground = InkDark,
    surface = CardDark,
    onSurface = InkDark,
    surfaceVariant = Color(0xFF1F2226),
    onSurfaceVariant = InkSoftDark,
    outline = LineDark,
    outlineVariant = LineDark,
    error = Color(0xFFE39C98),
)

private val TaskizShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun TaskizTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = TaskizTypography,
        shapes = TaskizShapes,
        content = content,
    )
}
