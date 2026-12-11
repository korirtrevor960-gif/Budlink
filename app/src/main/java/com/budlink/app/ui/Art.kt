package com.budlink.app.ui

import com.budlink.app.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

/** Headphones with a waveform between the cups. The wave moves while [playing]. */
@Composable
fun HeadphoneArt(playing: Boolean, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val wave = MaterialTheme.colorScheme.tertiary
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    Canvas(modifier) {
        val cx = size.width / 2f
        val r = size.width * 0.30f
        val cy = size.height * 0.52f
        val band = size.width * 0.035f
        val cupW = r * 0.46f
        val cupH = r * 1.0f

        // Headband
        drawArc(
            color = ink,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(2 * r, 2 * r),
            style = Stroke(width = band, cap = StrokeCap.Round),
        )
        // Cups
        for (side in listOf(-1f, 1f)) {
            drawRoundRect(
                color = ink,
                topLeft = Offset(cx + side * r - cupW / 2f, cy - cupH * 0.12f),
                size = Size(cupW, cupH),
                cornerRadius = CornerRadius(cupW / 2f),
            )
        }
        // Waveform
        val left = cx - r + cupW / 2f + size.width * 0.04f
        val right = cx + r - cupW / 2f - size.width * 0.04f
        val midY = cy + cupH * 0.38f
        val n = 28
        val path = Path()
        for (i in 0..n) {
            val t = i / n.toFloat()
            val x = left + (right - left) * t
            val envelope = sin(PI * t).toFloat()
            val amp = if (playing) cupH * 0.42f * envelope else cupH * 0.03f
            val y = midY + amp * sin(2.0 * PI * (t * 3.2 + phase * if (playing) 1.0 else 0.0)).toFloat() *
                (if (i % 2 == 0) 1f else -0.7f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            wave,
            style = Stroke(width = size.width * 0.018f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Four-segment battery, coloured like the picture: green, light green, orange, red. */
@Composable
fun BatteryMeter(percent: Int?, modifier: Modifier = Modifier, width: Dp = 64.dp) {
    val body = MaterialTheme.colorScheme.secondaryContainer
    val empty = MaterialTheme.colorScheme.surface
    val segments = when {
        percent == null -> 0
        percent <= 0 -> 0
        else -> ceil(percent / 25f).toInt().coerceIn(1, 4)
    }
    val fill = when (segments) {
        4 -> Palette.Sage
        3 -> Palette.Leaf
        2 -> Palette.Orange
        else -> Palette.Tomato
    }
    Canvas(modifier.size(width, width * 0.5f)) {
        val bodyW = size.width * 0.92f
        val h = size.height
        drawRoundRect(body, Offset.Zero, Size(bodyW, h), CornerRadius(h * 0.28f))
        // Nub
        drawRoundRect(
            body,
            Offset(bodyW - h * 0.1f, h * 0.28f),
            Size(size.width - bodyW + h * 0.1f, h * 0.44f),
            CornerRadius(h * 0.14f),
        )
        val pad = h * 0.14f
        val segW = (bodyW - pad * 5f) / 4f
        for (i in 0 until 4) {
            drawRoundRect(
                color = if (i < segments) fill else empty,
                topLeft = Offset(pad + i * (segW + pad), pad),
                size = Size(segW, h - pad * 2f),
                cornerRadius = CornerRadius(h * 0.14f),
            )
        }
    }
}

@Composable
fun BatteryRow(percent: Int?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        BatteryMeter(percent)
        Spacer(Modifier.width(10.dp))
        Text(
            percent?.let { "$it%" } ?: "Battery not reported",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Faint headphone pattern with two glowing blue curves, behind every screen. */
fun Modifier.backdrop(ink: Color, glow: Color): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    val step = 92.dp.toPx()
    val r = 8.dp.toPx()
    val faint = ink.copy(alpha = 0.05f)
    var row = 0
    var y = step * 0.4f
    while (y < h) {
        var x = if (row % 2 == 0) step * 0.2f else step * 0.7f
        while (x < w) {
            drawArc(faint, 180f, 180f, false, Offset(x - r, y - r), Size(2 * r, 2 * r), style = Stroke(2.dp.toPx()))
            for (side in listOf(-1f, 1f)) {
                drawRoundRect(faint, Offset(x + side * r - r * 0.3f, y - r * 0.1f), Size(r * 0.6f, r), CornerRadius(r * 0.3f))
            }
            x += step
        }
        y += step * 0.75f
        row++
    }
    val top = Path().apply {
        moveTo(w * 0.66f, 0f)
        cubicTo(w * 0.52f, h * 0.11f, w * 0.74f, h * 0.12f, w, h * 0.16f)
    }
    val bottom = Path().apply {
        moveTo(0f, h * 0.91f)
        cubicTo(w * 0.12f, h * 0.855f, w * 0.30f, h * 0.875f, w * 0.40f, h * 0.91f)
    }
    for (path in listOf(top, bottom)) {
        drawPath(path, glow.copy(alpha = 0.07f), style = Stroke(22.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, glow.copy(alpha = 0.18f), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, glow.copy(alpha = 0.9f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** The big headphones, with a sound wave between the cups that moves while [playing]. */
@Composable
fun HeroArt(playing: Boolean, modifier: Modifier = Modifier) {
    val wave = MaterialTheme.colorScheme.tertiary
    val phase by rememberInfiniteTransition(label = "hero").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "heroPhase",
    )
    Box(modifier.aspectRatio(484f / 363f)) {
        Image(painterResource(R.drawable.hero_headphones), null, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val heights = floatArrayOf(.12f, .2f, .14f, .32f, .5f, .42f, .65f, 1f, .55f, .72f, .4f, .52f, .24f, .14f, .18f)
            val left = size.width * 0.29f
            val gap = size.width * 0.42f / (heights.size - 1)
            val mid = size.height * 0.70f
            heights.forEachIndexed { i, base ->
                val beat = if (playing) 0.65f + 0.35f * sin(2.0 * PI * (phase + i * 0.17)).toFloat() else 1f
                val half = size.height * 0.23f * base * beat
                val x = left + gap * i
                drawLine(wave.copy(alpha = 0.25f), Offset(x, mid - half), Offset(x, mid + half), gap * 0.9f, StrokeCap.Round)
                drawLine(wave, Offset(x, mid - half), Offset(x, mid + half), gap * 0.42f, StrokeCap.Round)
            }
        }
    }
}
