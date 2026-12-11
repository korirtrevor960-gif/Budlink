package com.budlink.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budlink.app.eq.EqEngine
import com.budlink.app.eq.EqPresets
import com.budlink.app.eq.EqUi
import kotlin.math.abs
import kotlin.math.roundToInt

private val LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqScreen(
    state: EqUi,
    onToggle: (Boolean) -> Unit,
    onGain: (Int, Float) -> Unit,
    onPreset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Equalizer", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 24.dp))

        Card(
            Modifier.fillMaxWidth(),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (state.enabled) "On" else "Off", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (state.supported) {
                            "Settings for: ${state.deviceName ?: "all headphones"}"
                        } else {
                            "Needs Android 9 or newer"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(checked = state.enabled, onCheckedChange = onToggle, enabled = state.supported)
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            shape = CardShapeAlt,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            EqCurve(
                gains = state.gains,
                active = state.enabled,
                onGain = onGain,
                modifier = Modifier.fillMaxWidth().height(260.dp).padding(12.dp),
            )
        }
        Text(
            "Drag a dot up or down to change that frequency.",
            style = MaterialTheme.typography.bodySmall,
        )

        Text("Presets", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EqPresets.all.keys.toList()) { name ->
                FilterChip(
                    selected = state.preset == name,
                    onClick = { onPreset(name) },
                    label = { Text(name) },
                    border = outline(),
                )
            }
        }
        OutlinedButton(onClick = { onPreset("Flat") }, border = outline()) { Text("Reset to flat") }
        Spacer(Modifier.height(100.dp))

        Text(
            "The equalizer changes all sound on your phone. Some apps block it, and it keeps a small notification while on.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun EqCurve(
    gains: List<Float>,
    active: Boolean,
    onGain: (Int, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val line = if (active) scheme.secondary else scheme.outline
    val brush: Brush = if (active) {
        Brush.horizontalGradient(listOf(scheme.primary, scheme.secondary, scheme.tertiary))
    } else {
        SolidColor(scheme.outline)
    }
    val hole = scheme.surfaceContainerHigh
    val grid = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val curve = remember(gains) { EqEngine.curveDb(gains.toFloatArray()) }
    val currentOnGain by rememberUpdatedState(onGain)
    val labelStyle = TextStyle(color = labelColor, fontSize = 11.sp)

    fun nearest(x: Float, width: Float): Int {
        var best = 0
        var bestDist = Float.MAX_VALUE
        EqEngine.FREQS.forEachIndexed { i, f ->
            val d = abs(EqEngine.freqToFraction(f) * width - x)
            if (d < bestDist) { bestDist = d; best = i }
        }
        return best
    }

    fun yToDb(y: Float, plotHeight: Float): Float {
        val raw = EqEngine.MAX_DB - (y / plotHeight) * 2f * EqEngine.MAX_DB
        return ((raw.coerceIn(-EqEngine.MAX_DB, EqEngine.MAX_DB)) * 2f).roundToInt() / 2f
    }

    Canvas(
        modifier
            .pointerInput(Unit) {
                val plot = size.height - 20.dp.toPx()
                detectTapGestures { o ->
                    currentOnGain(nearest(o.x, size.width.toFloat()), yToDb(o.y, plot))
                }
            }
            .pointerInput(Unit) {
                val plot = size.height - 20.dp.toPx()
                var selected = 0
                detectDragGestures(
                    onDragStart = { o ->
                        selected = nearest(o.x, size.width.toFloat())
                        currentOnGain(selected, yToDb(o.y, plot))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        currentOnGain(selected, yToDb(change.position.y, plot))
                    },
                )
            }
    ) {
        val w = size.width
        val plotH = size.height - 20.dp.toPx()
        fun dbToY(db: Float) = plotH * (EqEngine.MAX_DB - db) / (2f * EqEngine.MAX_DB)

        for (db in listOf(-12, -6, 0, 6, 12)) {
            val y = dbToY(db.toFloat())
            drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = if (db == 0) 2.dp.toPx() else 1.dp.toPx())
        }

        val path = Path()
        curve.forEachIndexed { i, d ->
            val x = w * i / (curve.size - 1)
            val y = dbToY(d.coerceIn(-EqEngine.MAX_DB, EqEngine.MAX_DB))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, brush, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        gains.forEachIndexed { i, g ->
            val x = EqEngine.freqToFraction(EqEngine.FREQS[i]) * w
            drawCircle(line, 9.dp.toPx(), Offset(x, dbToY(g)))
            drawCircle(hole, 3.5.dp.toPx(), Offset(x, dbToY(g)))
            val label = textMeasurer.measure(LABELS[i], labelStyle)
            drawText(label, topLeft = Offset((x - label.size.width / 2f).coerceIn(0f, w - label.size.width), plotH + 4.dp.toPx()))
            if (g != 0f) {
                val value = textMeasurer.measure(if (g > 0) "+${g.toInt()}" else "${g.toInt()}", labelStyle)
                val above = g >= 0f
                val vy = if (above) dbToY(g) - 12.dp.toPx() - value.size.height else dbToY(g) + 12.dp.toPx()
                drawText(value, topLeft = Offset((x - value.size.width / 2f).coerceIn(0f, w - value.size.width), vy.coerceIn(0f, plotH - value.size.height)))
            }
        }
    }
}
