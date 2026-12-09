// Adapted from Equalizer314 (https://github.com/bearinmindcat/Equalizer314), GPL-3.0.
package com.budlink.app.eq

internal fun Float.saneOr(default: Float, lo: Float, hi: Float): Float =
    if (isNaN() || isInfinite()) default else coerceIn(lo, hi)
