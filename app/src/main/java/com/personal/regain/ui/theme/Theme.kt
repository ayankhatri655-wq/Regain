package com.personal.regain.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF80CBC4),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFFA7F3EB),
    secondary = Color(0xFF9FA8DA),
    onSecondary = Color(0xFF1A237E),
    background = Color(0xFF0F1419),
    surface = Color(0xFF182026),
    surfaceVariant = Color(0xFF222C34),
    onBackground = Color(0xFFE6EEF4),
    onSurface = Color(0xFFE6EEF4),
    error = Color(0xFFCF6679)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2DFDB),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF3949AB),
    onSecondary = Color.White,
    background = Color(0xFFF6F9FB),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EEF2),
    onBackground = Color(0xFF131A20),
    onSurface = Color(0xFF131A20),
    error = Color(0xFFB00020)
)

@Composable
fun RegainTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
