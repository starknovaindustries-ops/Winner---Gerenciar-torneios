package com.starknova.winner.ui.theme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WinnerColors = darkColorScheme(
    primary = Color(0xFF42D392),
    onPrimary = Color(0xFF003824),
    secondary = Color(0xFF8BD9B5),
    background = Color(0xFF101713),
    surface = Color(0xFF18221C),
    surfaceVariant = Color(0xFF26352C)
)
@Composable
fun WinnerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = WinnerColors, content = content)
}
