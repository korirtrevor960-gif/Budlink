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

/** Warm "paper and fruit" palette, taken from the battery picture. */
object Palette {
    val Cream = Color(0xFFFFF6EC)
    val Peach = Color(0xFFFDD9B5)
    val PeachSoft = Color(0xFFFEE9D6)
    val Ink = Color(0xFF2A2623)
    val Sage = Color(0xFF739664)
    val Leaf = Color(0xFFA5D08A)
    val Orange = Color(0xFFE08A3A)
    val Tomato = Color(0xFFD15040)
    val EmptySegment = Color(0xFFFFEFE0)
}

private val Light = lightColorScheme(
    primary = Color(0xFF5F8556),
    onPrimary = Color.White,
    primaryContainer = Palette.Leaf,
    onPrimaryContainer = Palette.Ink,
    secondary = Color(0xFFC96F1F),
    onSecondary = Color.White,
    secondaryContainer = Palette.Peach,
    onSecondaryContainer = Palette.Ink,
    tertiary = Palette.Tomato,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFBD3CB),
    onTertiaryContainer = Palette.Ink,
    background = Palette.Cream,
    onBackground = Palette.Ink,
    surface = Palette.Cream,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFF3DFCB),
    onSurfaceVariant = Color(0xFF5A4E45),
    surfaceContainerLowest = Color(0xFFFFFBF6),
    surfaceContainerLow = Color(0xFFFFF0E1),
    surfaceContainer = Color(0xFFFEE9D6),
    surfaceContainerHigh = Color(0xFFFDE2C9),
    surfaceContainerHighest = Palette.Peach,
    outline = Color(0xFF9B8B7E),
    outlineVariant = Color(0xFFE6CDB4),
)

private val Dark = darkColorScheme(
    primary = Palette.Leaf,
    onPrimary = Color(0xFF1E3A12),
    primaryContainer = Color(0xFF3F5A33),
    onPrimaryContainer = Color(0xFFD8F0C6),
    secondary = Color(0xFFF0A862),
    onSecondary = Color(0xFF4A2A08),
    secondaryContainer = Color(0xFF5A3E22),
    onSecondaryContainer = Color(0xFFFDE2C9),
    tertiary = Color(0xFFF08C7C),
    onTertiary = Color(0xFF4A150D),
    tertiaryContainer = Color(0xFF6B2A20),
    onTertiaryContainer = Color(0xFFFBD3CB),
    background = Color(0xFF1E1916),
    onBackground = Color(0xFFF6E9DC),
    surface = Color(0xFF1E1916),
    onSurface = Color(0xFFF6E9DC),
    surfaceVariant = Color(0xFF4F433A),
    onSurfaceVariant = Color(0xFFD9C5B3),
    surfaceContainerLowest = Color(0xFF17120F),
    surfaceContainerLow = Color(0xFF241E1A),
    surfaceContainer = Color(0xFF2A231F),
    surfaceContainerHigh = Color(0xFF342B26),
    surfaceContainerHighest = Color(0xFF3E342D),
    outline = Color(0xFFA08F80),
    outlineVariant = Color(0xFF4F433A),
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
