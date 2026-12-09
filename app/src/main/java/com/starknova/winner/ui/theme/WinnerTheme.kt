package com.starknova.winner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WinnerColors = darkColorScheme(
    primary = Color(0xFF42D392),
    onPrimary = Color(0xFF062116),
    secondary = Color(0xFF9BE8C3),
    background = Color(0xFF0B1210),
    surface = Color(0xFF14211B),
    surfaceVariant = Color(0xFF1C2D24),
    onBackground = Color(0xFFF4F8F5),
    onSurface = Color(0xFFF4F8F5),
    onSurfaceVariant = Color(0xFF9AAFA4),
    outline = Color(0xFF385444)
)

@Composable
fun WinnerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = WinnerColors, content = content)
}
