package com.budlink.app.ui

import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Sage, Leaf, Orange and Tomato are the battery colours. */
object Palette {
    val Sage = Color(0xFF739664)
    val Leaf = Color(0xFFA5D08A)
    val Orange = Color(0xFFE08A3A)
    val Tomato = Color(0xFFD15040)
    val Sky = Color(0xFFBAE3F7)
    val Ink = Color(0xFF14283A)
}

private val Light = lightColorScheme(
    primary = Color(0xFF0B5BD3),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF8DCBF5),
    onPrimaryContainer = Palette.Ink,
    secondary = Color(0xFF0B5BD3),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3EEFB),
    onSecondaryContainer = Palette.Ink,
    tertiary = Color(0xFF0077E6),
    onTertiary = Color.White,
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
    primary = Color(0xFF1F7BFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF14335F),
    onPrimaryContainer = Color(0xFFF1E6DA),
    secondary = Color(0xFF1F7BFF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF303033),
    onSecondaryContainer = Color(0xFFF1E6DA),
    tertiary = Color(0xFF3D9BFF),
    onTertiary = Color.White,
    background = Color(0xFF151516),
    onBackground = Color(0xFFF1E6DA),
    surface = Color(0xFF151516),
    onSurface = Color(0xFFF1E6DA),
    surfaceVariant = Color(0xFF3A3A3D),
    onSurfaceVariant = Color(0xFFD8CEC4),
    surfaceContainerLowest = Color(0xFF0F0F10),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF202022),
    surfaceContainerHigh = Color(0xFF222224),
    surfaceContainerHighest = Color(0xFF2A2A2D),
    outline = Color(0xFF8E8A86),
    outlineVariant = Color(0xFF3A3A3D),
)

private val Type = Typography().let { base ->
    base.copy(
        displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = (-1).sp),
        headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
        headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
        titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** The solid outline every button gets. */
@Composable
fun outline() = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)

/** Outline for buttons that are already filled blue, in a shade that stands out from the fill. */
@Composable
fun filledOutline() = BorderStroke(2.dp, lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onSurface, 0.6f))

/** Cards have one soft corner and one tight corner, like torn paper. */
val CardShape = RoundedCornerShape(topStart = 36.dp, topEnd = 12.dp, bottomEnd = 36.dp, bottomStart = 12.dp)
val CardShapeAlt = RoundedCornerShape(topStart = 12.dp, topEnd = 36.dp, bottomEnd = 12.dp, bottomStart = 36.dp)

@Composable
fun BudLinkTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = Type,
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(22.dp),
            large = RoundedCornerShape(32.dp),
        ),
        content = content,
    )
}
