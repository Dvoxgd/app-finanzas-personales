package org.finanzaspersonales.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D6E6E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2DFDB),
    onPrimaryContainer = Color(0xFF002020),
    secondary = Color(0xFF1E88E5),
    onSecondary = Color.White,
    error = Color(0xFFC62828),
    background = Color(0xFFF7F9FA),
    surface = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DB6AC),
    onPrimary = Color(0xFF003737),
    primaryContainer = Color(0xFF004D4D),
    onPrimaryContainer = Color(0xFFB2DFDB),
    secondary = Color(0xFF64B5F6),
    onSecondary = Color(0xFF003258),
    error = Color(0xFFEF5350),
    background = Color(0xFF101415),
    surface = Color(0xFF181D1E),
)

@Composable
fun FinanzasTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
