package com.freebuff.trafficflow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF06070F)
val InkSoft = Color(0xFF0B1020)
val Surface1 = Color(0xFF11162A)
val Cyan = Color(0xFF4EF2E2)
val Sky = Color(0xFF4C8DFF)
val Violet = Color(0xFF9B6BFF)
val Amber = Color(0xFFFFC46B)
val Hot = Color(0xFFFF5C8A)
val TextMain = Color(0xFFEAF0FF)
val TextMuted = Color(0xFF8A94B3)

private val Scheme = darkColorScheme(
    primary = Cyan,
    secondary = Violet,
    tertiary = Amber,
    background = Ink,
    surface = Surface1,
    onBackground = TextMain,
    onSurface = TextMain,
    onPrimary = Ink
)

val NumberStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-1).sp
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        letterSpacing = (-1.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp
    )
)

@Composable
fun TrafficFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        typography = AppTypography,
        content = content
    )
}
