package com.regain.personal.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RegainColors {
    val Bg = Color(0xFF0D1110)
    val Surface = Color(0xFF161D1B)
    val SurfaceElevated = Color(0xFF1E2825)
    val Border = Color(0xFF283631)
    val Mint = Color(0xFFCAEDC2)
    val MintStrong = Color(0xFF7CE08A)
    val Sky = Color(0xFF80D8FF)
    val Amber = Color(0xFFFFD54F)
    val Coral = Color(0xFFFF8A80)
    val TextPrimary = Color(0xFFF2F7F4)
    val TextSecondary = Color(0xFF9AA9A3)
}

private val RegainDarkScheme = darkColorScheme(
    primary = RegainColors.Mint,
    onPrimary = RegainColors.Bg,
    secondary = RegainColors.Sky,
    onSecondary = RegainColors.Bg,
    tertiary = RegainColors.Amber,
    background = RegainColors.Bg,
    onBackground = RegainColors.TextPrimary,
    surface = RegainColors.Surface,
    onSurface = RegainColors.TextPrimary,
    surfaceVariant = RegainColors.SurfaceElevated,
    onSurfaceVariant = RegainColors.TextSecondary,
    error = RegainColors.Coral
)

@Composable
fun RegainTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RegainDarkScheme,
        content = content
    )
}
