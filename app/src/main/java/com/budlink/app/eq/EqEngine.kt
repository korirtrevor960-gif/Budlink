package com.budlink.app.eq

import kotlin.math.log10
import kotlin.math.pow

/** BudLink's 10-band equalizer, running on the Equalizer314 audio engine (system-wide DynamicsProcessing). */
object EqEngine {
    val FREQS = floatArrayOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
    const val MAX_DB = 12f
    private const val CURVE_POINTS = 96

    private val eq = ParametricEqualizer(48000).apply {
        clearBands()
        FREQS.forEach { addBand(it, 0f, BiquadFilter.FilterType.BELL, 1.41) }
        isEnabled = true
    }
    private val dpm = DynamicsProcessingManager()

    val running: Boolean get() = dpm.isActive

    private fun setGains(gains: FloatArray) {
        gains.forEachIndexed { i, g ->
            eq.updateBand(i, FREQS[i], g.saneOr(0f, -MAX_DB, MAX_DB), BiquadFilter.FilterType.BELL, 1.41)
        }
        // Lower the overall level by the biggest boost so loud music does not clip.
        dpm.preampGainDb = -(gains.maxOrNull() ?: 0f).coerceAtLeast(0f)
    }

    fun start(gains: FloatArray): Boolean {
        setGains(gains)
        dpm.start(eq)
        return dpm.isActive
    }

    fun update(gains: FloatArray) {
        setGains(gains)
        if (!dpm.isActive) return
        dpm.updateFromEqualizer(eq)
        dpm.applyInputGain()
    }

    fun stop() = dpm.stop()

    /** Response curve in dB for drawing, from 20 Hz to 20 kHz (log spaced). */
    fun curveDb(gains: FloatArray): FloatArray {
        gains.forEachIndexed { i, g ->
            eq.updateBand(i, FREQS[i], g.saneOr(0f, -MAX_DB, MAX_DB), BiquadFilter.FilterType.BELL, 1.41)
        }
        return FloatArray(CURVE_POINTS) { i ->
            val f = 20f * 10f.pow(3f * i / (CURVE_POINTS - 1))
            eq.getFrequencyResponse(f)
        }
    }

    fun freqToFraction(f: Float): Float = ((log10(f) - log10(20f)) / 3f).coerceIn(0f, 1f)
}

object EqPresets {
    val all: Map<String, FloatArray> = linkedMapOf(
        "Flat" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass boost" to floatArrayOf(6f, 5f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Treble boost" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 1f, 2f, 4f, 5f, 6f),
        "Vocal" to floatArrayOf(-2f, -2f, -1f, 1f, 3f, 4f, 3f, 1f, 0f, -1f),
        "Rock" to floatArrayOf(5f, 4f, 2f, -1f, -2f, -1f, 2f, 4f, 5f, 5f),
        "Pop" to floatArrayOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, -1f, 1f, 2f),
        "Electronic" to floatArrayOf(5f, 4f, 1f, 0f, -2f, 2f, 1f, 2f, 4f, 5f),
        "Acoustic" to floatArrayOf(4f, 4f, 3f, 1f, 1f, 1f, 3f, 3f, 3f, 2f),
    )
}
