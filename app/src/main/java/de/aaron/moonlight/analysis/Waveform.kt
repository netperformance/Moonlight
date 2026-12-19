/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import kotlin.math.sqrt

/** Waveform bars for the UI, computed once from PCM and stored with the event. */
object Waveform {
    const val BARS = 36

    /** Normalised RMS per bar (0.08..1) for [startMs, endMs) of 16 kHz audio */
    fun peaks(x: FloatArray, startMs: Long, endMs: Long, bars: Int = BARS): List<Float> {
        val a = (startMs * 16).toInt().coerceIn(0, x.size)
        val b = (endMs * 16).toInt().coerceIn(a, x.size)
        val n = maxOf(1, (b - a) / bars)
        val r = FloatArray(bars) { i ->
            var s = 0.0
            var c = 0
            for (k in a + i * n until minOf(b, a + (i + 1) * n)) {
                s += x[k] * x[k]
                c++
            }
            if (c == 0) 0f else sqrt(s / c).toFloat()
        }
        val mx = r.maxOrNull()?.takeIf { it > 0 } ?: 1f
        return r.map { (it / mx).coerceIn(0.08f, 1f) }
    }
}
