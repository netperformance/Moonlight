/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import kotlin.math.*

/** DSP-Hilfen – identisch zu tools/eval/dsp.py */
object Dsp {
    /** Halbband-FIR (Kaiser-gefenstertes sinc, 63 Taps, beta 8) für 16 -> 32 kHz */
    private val HB: FloatArray = run {
        val taps = 63
        val beta = 8.0
        val h = DoubleArray(taps) { i ->
            val n = i - (taps - 1) / 2.0
            val sinc = if (n == 0.0) 1.0 else sin(PI * n / 2) / (PI * n / 2)
            val k = besselI0(beta * sqrt(1 - (2.0 * i / (taps - 1) - 1).pow(2))) / besselI0(beta)
            sinc * k
        }
        val s = h.sum()
        FloatArray(taps) { (h[it] / s * 2).toFloat() }
    }

    private fun besselI0(x: Double): Double {
        var sum = 1.0
        var term = 1.0
        var k = 1
        while (term > 1e-12 * sum) {
            term *= (x / (2 * k)).pow(2)
            sum += term
            k++
        }
        return sum
    }

    /** wie np.convolve(zero-stuffed, HB, mode="same") */
    fun up2(x: FloatArray): FloatArray {
        val n = 2 * x.size
        val out = FloatArray(n)
        val half = (HB.size - 1) / 2
        for (o in 0 until n) {
            var acc = 0f
            // y[j] = x[j/2] für gerade j; out[o] = sum_k HB[k] * y[o + half - k]
            var k = (o + half) % 2 // nur gerade Indizes j = o + half - k beitragen
            while (k < HB.size) {
                val j = o + half - k
                if (j in 0 until n) acc += HB[k] * x[j / 2]
                k += 2
            }
            out[o] = acc
        }
        return out
    }

    /** np.percentile / np.quantile mit linearer Interpolation */
    fun quantile(v: FloatArray, q: Double): Double {
        if (v.isEmpty()) return 0.0
        val s = v.sortedArray()
        val pos = q * (s.size - 1)
        val lo = floor(pos).toInt()
        val hi = ceil(pos).toInt()
        return s[lo] + (s[hi] - s[lo]) * (pos - lo)
    }

    /** RMS in dB (wie common/pipeline_v2.win_db) */
    fun rmsDb(x: FloatArray, from: Int, len: Int): Float {
        val end = min(x.size, from + len)
        if (end <= from) return -100f
        var s = 0.0
        for (i in from until end) s += x[i].toDouble() * x[i]
        return (20 * log10(sqrt(s / (end - from)) + 1e-9)).toFloat()
    }

    private const val N = 512
    private val HANN = FloatArray(N) { (0.5 - 0.5 * cos(2 * PI * it / (N - 1))).toFloat() } // np.hanning (symmetrisch)

    /** [Tieffrequenz-Anteil < 500 Hz, spektrale Flachheit] über die lautere Hälfte der Frames */
    fun spectralFeats(input: FloatArray): FloatArray {
        val x = if (input.size < N) input.copyOf(N) else input
        val hop = 256
        val nf = 1 + (x.size - N) / hop
        val bins = N / 2 + 1
        val power = Array(nf) { DoubleArray(bins) }
        val re = DoubleArray(N)
        val im = DoubleArray(N)
        val e = FloatArray(nf)
        for (f in 0 until nf) {
            for (i in 0 until N) {
                re[i] = (x[f * hop + i] * HANN[i]).toDouble()
                im[i] = 0.0
            }
            fft(re, im)
            var tot = 0.0
            for (k in 0 until bins) {
                val p = re[k] * re[k] + im[k] * im[k] + 1e-12
                power[f][k] = p
                tot += p
            }
            e[f] = tot.toFloat()
        }
        val thr = quantile(e, 0.5)
        val k500 = (500.0 / 16000 * N).toInt()
        var low = 0.0
        var flat = 0.0
        var cnt = 0
        for (f in 0 until nf) {
            if (e[f] < thr) continue
            var sAll = 0.0
            var sLow = 0.0
            var sLog = 0.0
            for (k in 1 until bins) {
                val p = power[f][k]
                sAll += p
                sLog += ln(p)
                if (k < k500) sLow += p
            }
            val m = bins - 1
            low += sLow / sAll
            flat += exp(sLog / m) / (sAll / m)
            cnt++
        }
        return floatArrayOf((low / max(1, cnt)).toFloat(), (flat / max(1, cnt)).toFloat())
    }

    /** In-place Radix-2-FFT */
    fun fft(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                var t = re[i]
                re[i] = re[j]
                re[j] = t
                t = im[i]
                im[i] = im[j]
                im[j] = t
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            val wr = cos(ang)
            val wi = sin(ang)
            var i = 0
            while (i < n) {
                var cr = 1.0
                var ci = 0.0
                for (k in 0 until len / 2) {
                    val ar = re[i + k + len / 2] * cr - im[i + k + len / 2] * ci
                    val ai = re[i + k + len / 2] * ci + im[i + k + len / 2] * cr
                    re[i + k + len / 2] = re[i + k] - ar
                    im[i + k + len / 2] = im[i + k] - ai
                    re[i + k] += ar
                    im[i + k] += ai
                    val ncr = cr * wr - ci * wi
                    ci = cr * wi + ci * wr
                    cr = ncr
                }
                i += len
            }
            len = len shl 1
        }
    }
}
