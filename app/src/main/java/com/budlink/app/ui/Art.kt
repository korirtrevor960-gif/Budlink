package com.budlink.app.ui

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

/** Soft coloured circles behind a screen, for an organic, hand-cut look. */
fun Modifier.blobs(peach: Color, leaf: Color, orange: Color): Modifier = this.drawBehind {
    val w = size.width
    drawCircle(peach.copy(alpha = 0.55f), radius = w * 0.45f, center = Offset(w * 1.0f, -w * 0.05f))
    drawCircle(leaf.copy(alpha = 0.35f), radius = w * 0.22f, center = Offset(-w * 0.05f, w * 0.55f))
    drawCircle(orange.copy(alpha = 0.30f), radius = w * 0.10f, center = Offset(w * 0.78f, w * 0.62f))
}
