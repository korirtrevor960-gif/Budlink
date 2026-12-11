package com.budlink.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Sky blue palette. Sage, Leaf, Orange and Tomato are also the battery colours. */
object Palette {
    val Sky = Color(0xFFBAE3F7)
    val SkyDeep = Color(0xFF7FCBEE)
    val Ink = Color(0xFF14283A)
    val Sage = Color(0xFF739664)
    val Leaf = Color(0xFFA5D08A)
    val Orange = Color(0xFFE08A3A)
    val Tomato = Color(0xFFD15040)
}

private val Light = lightColorScheme(
    primary = Color(0xFF14668F),
    onPrimary = Color.White,
    primaryContainer = Palette.SkyDeep,
    onPrimaryContainer = Palette.Ink,
    secondary = Color(0xFFC96F1F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3EEFB),
    onSecondaryContainer = Palette.Ink,
    tertiary = Palette.Tomato,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFBD3CB),
    onTertiaryContainer = Palette.Ink,
    background = Palette.Sky,
    onBackground = Palette.Ink,
    surface = Palette.Sky,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFCFE6F3),
    onSurfaceVariant = Color(0xFF34495A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5FBFF),
    surfaceContainer = Color(0xFFEEF8FE),
    surfaceContainerHigh = Color(0xFFEBF7FD),
    surfaceContainerHighest = Color(0xFFE3F4FC),
    outline = Color(0xFF5F7A8C),
    outlineVariant = Color(0xFFA9CFE3),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF87CEEB),
    onPrimary = Color(0xFF06324A),
    primaryContainer = Color(0xFF1D5675),
    onPrimaryContainer = Color(0xFFD3EEFB),
    secondary = Color(0xFFF0A862),
    onSecondary = Color(0xFF4A2A08),
    secondaryContainer = Color(0xFF1F4257),
    onSecondaryContainer = Color(0xFFD3EEFB),
    tertiary = Color(0xFFF08C7C),
    onTertiary = Color(0xFF4A150D),
    tertiaryContainer = Color(0xFF6B2A20),
    onTertiaryContainer = Color(0xFFFBD3CB),
    background = Color(0xFF0D2130),
    onBackground = Color(0xFFE3F2FB),
    surface = Color(0xFF0D2130),
    onSurface = Color(0xFFE3F2FB),
    surfaceVariant = Color(0xFF2E4B5F),
    onSurfaceVariant = Color(0xFFB4D0E0),
    surfaceContainerLowest = Color(0xFF081824),
    surfaceContainerLow = Color(0xFF122839),
    surfaceContainer = Color(0xFF162F41),
    surfaceContainerHigh = Color(0xFF1A364A),
    surfaceContainerHighest = Color(0xFF214258),
    outline = Color(0xFF7F9CAF),
    outlineVariant = Color(0xFF2E4B5F),
)

private val Serif = FontFamily.Serif

private val Type = Typography().let { base ->
    base.copy(
        displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1).sp),
        headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp),
        headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
        titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Cards have one soft corner and one tight corner, like torn paper. */
val CardShape = RoundedCornerShape(topStart = 36.dp, topEnd = 12.dp, bottomEnd = 36.dp, bottomStart = 12.dp)
val CardShapeAlt = RoundedCornerShape(topStart = 12.dp, topEnd = 36.dp, bottomEnd = 12.dp, bottomStart = 36.dp)

@Composable
fun BudLinkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = Type,
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(22.dp),
            large = RoundedCornerShape(32.dp),
        ),
        content = content,
    )
}
