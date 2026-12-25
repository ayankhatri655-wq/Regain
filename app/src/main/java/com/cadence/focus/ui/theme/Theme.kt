package com.cadence.focus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CadenceBg = Color(0xFF0B1020)
val CadenceSurface = Color(0xFF131A2E)
val CadenceCard = Color(0xFF1C2541)
val CadenceBorder = Color(0xFF283457)
val CadenceTeal = Color(0xFF2DD4BF)
val CadenceAmber = Color(0xFFF59E0B)
val CadenceCoral = Color(0xFFFB7185)
val CadenceBlue = Color(0xFF60A5FA)
val CadenceViolet = Color(0xFFA78BFA)
val CadenceTextPrimary = Color(0xFFF8FAFC)
val CadenceTextSecondary = Color(0xFF94A3B8)

private val CadenceColorScheme = darkColorScheme(
    primary = CadenceTeal,
    onPrimary = CadenceBg,
    secondary = CadenceAmber,
    onSecondary = CadenceBg,
    tertiary = CadenceViolet,
    background = CadenceBg,
    onBackground = CadenceTextPrimary,
    surface = CadenceSurface,
    onSurface = CadenceTextPrimary,
    surfaceVariant = CadenceCard,
    onSurfaceVariant = CadenceTextSecondary,
    error = CadenceCoral,
    outline = CadenceBorder
)

private val CadenceTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun CadenceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CadenceColorScheme,
        typography = CadenceTypography,
        content = content
    )
}
