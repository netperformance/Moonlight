/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import android.content.Context
import kotlin.math.abs
import kotlin.math.exp
import org.json.JSONObject

/**
 * Ereigniserkennung v2 – 1:1-Port von tools/eval/pipeline_v2.py.
 * Fensterlabels (YAMNet) -> Ereignisse -> Merkmale (YAMNet + EfficientAT + Spektrum) -> log. Regression.
 */
class EventDetector(lrJson: String, yamLabels: List<String>, effLabels: List<String>) {

    constructor(ctx: Context, yamLabels: List<String>, effLabels: List<String>) :
        this(ctx.assets.open("event_lr.json").bufferedReader().readText(), yamLabels, effLabels)

    data class RawEvent(val a: Int, val b: Int)

    /** clarity = Sprach-Deutlichkeit (Mittel der Sprach-Scores YAMNet + EfficientAT) */
    data class Detected(val t0: Double, val t1: Double, val cls: String, val prob: Float, val clarity: Double)

    private val gy = groupIdx(yamLabels)
    private val ge = groupIdx(effLabels)
    private val classes: List<String>
    private val mean: DoubleArray
    private val std: DoubleArray
    private val coef: Array<DoubleArray>
    private val intercept: DoubleArray
    val minP: Double
    val minTokens: Int
    val minClarity: Double

    init {
        val o = JSONObject(lrJson)
        fun arr(n: String) = o.getJSONArray(n).let { a -> DoubleArray(a.length()) { a.getDouble(it) } }
        classes = o.getJSONArray("classes").let { a -> List(a.length()) { a.getString(it) } }
        mean = arr("mean")
        std = arr("std")
        intercept = arr("intercept")
        coef = o.getJSONArray("coef").let { a -> Array(a.length()) { i -> a.getJSONArray(i).let { r -> DoubleArray(r.length()) { r.getDouble(it) } } } }
        val sp = o.getJSONObject("speech")
        minP = sp.getDouble("min_p")
        minTokens = sp.getInt("min_tokens")
        minClarity = sp.getDouble("min_clarity")
    }

    /** Gruppen-Score pro Fenster (max über die Labels der Gruppe) */
    private fun groupScores(S: Array<FloatArray>, G: List<IntArray>) =
        Array(S.size) { w -> FloatArray(GROUPS.size) { g -> G[g].maxOfOrNull { S[w][it] } ?: 0f } }

    /** Fensterlabels: 0..5 Gruppe, 6 = sonstiges Geräusch, -1 = Ruhe. Gibt auch Pegel zurück. */
    fun windowLabels(x: FloatArray, Sy: Array<FloatArray>): Triple<IntArray, FloatArray, Array<FloatArray>> {
        val g = groupScores(Sy, gy)
        val db = FloatArray(Sy.size) { Dsp.rmsDb(x, (it * HOP_Y * 16000).toInt(), 15600) }
        val floor = Dsp.quantile(db, 0.10)
        val lab = IntArray(Sy.size) { w ->
            val mx = g[w].max()
            val l = if (mx >= MIN_SCORE) g[w].indexOfFirst { it == mx } else GROUPS.size
            if (db[w] > floor + ACT_DB) l else -1
        }
        // Modus-Glättung (bei Gleichstand kleinster Wert, wie np.unique)
        val h = SMOOTH / 2
        val sm = IntArray(lab.size) { i ->
            val win = (maxOf(0, i - h)..minOf(lab.size - 1, i + h)).map { lab[it] }
            val counts = win.groupingBy { it }.eachCount().toSortedMap()
            val best = counts.maxByOrNull { it.value }!! // erstes Maximum in sortierter Reihenfolge
            val maxCnt = best.value
            val mode = counts.entries.first { it.value == maxCnt }.key
            if (maxCnt > 1) mode else lab[i]
        }
        return Triple(sm, db, g)
    }

    fun eventsFromLabels(lab: IntArray): List<RawEvent> {
        val ev = ArrayList<RawEvent>()
        var i = 0
        val n = lab.size
        while (i < n) {
            if (lab[i] < 0) {
                i++
                continue
            }
            var j = i
            while (j < n && lab[j] >= 0) j++
            var start = i
            var cur = lab[i]
            var k = i
            while (k < j) {
                if (lab[k] != cur) {
                    var r = k
                    while (r < j && lab[r] == lab[k]) r++
                    if (r - k >= MIN_SPLIT && k - start >= MIN_SPLIT) {
                        ev.add(RawEvent(start, k))
                        start = k
                    }
                    cur = lab[k]
                    k = r
                } else {
                    k++
                }
            }
            ev.add(RawEvent(start, j))
            i = j
        }
        return ev
    }

    fun feats(Sy: List<FloatArray>, Se: List<FloatArray>, xs: FloatArray): DoubleArray {
        val f = ArrayList<Double>(40)
        for ((S, G) in listOf(Sy to gy, Se to ge)) {
            for (gi in GROUPS.indices) {
                val v = S.map { w -> G[gi].maxOfOrNull { w[it] } ?: 0f }.ifEmpty { listOf(0f) }
                val sorted = v.sorted()
                f += v.average()
                f += sorted.last().toDouble()
                f += sorted.takeLast(3).average()
            }
        }
        val sp = Dsp.spectralFeats(xs)
        f += sp[0].toDouble()
        f += sp[1].toDouble()
        return f.toDoubleArray()
    }

    private fun probs(f: DoubleArray): DoubleArray {
        val z = DoubleArray(classes.size) { c ->
            var s = intercept[c]
            for (k in f.indices) s += coef[c][k] * (f[k] - mean[k]) / std[k]
            s
        }
        val mx = z.max()
        val e = z.map { exp(it - mx) }
        val sum = e.sum()
        return e.map { it / sum }.toDoubleArray()
    }

    /** Ereignisse eines Segments (ohne Whisper-Entscheidung Sprechen/Murmeln) */
    fun detect(x: FloatArray, Sy: Array<FloatArray>, Se: Array<FloatArray>, te: DoubleArray): Pair<List<Detected>, String> {
        val (lab, db, g) = windowLabels(x, Sy)
        val out = ArrayList<Detected>()
        for (ev in eventsFromLabels(lab)) {
            val t0 = ev.a * HOP_Y
            val t1 = (ev.b - 1) * HOP_Y + WIN_Y
            var sel = te.indices.filter { te[it] < t1 && te[it] + EfficientAt.WIN_S > t0 }
            if (sel.isEmpty()) sel = listOf(te.indices.minByOrNull { abs(te[it] - t0) }!!)
            val xs = x.copyOfRange(minOf(x.size, (t0 * 16000).toInt()), minOf(x.size, (t1 * 16000).toInt()))
            val f = feats(Sy.slice(ev.a until ev.b), sel.map { Se[it] }, xs)
            val p = probs(f)
            val best = p.indices.maxByOrNull { p[it] }!!
            out.add(Detected(t0, t1, classes[best], p[best].toFloat(), (f[0] + f[18]) / 2))
        }
        // Diagnose: pro Fenster "label;dB;s0,s1,..,s5"
        val diag = buildString {
            for (w in lab.indices) {
                if (w > 0) append('|')
                append(lab[w]).append(';').append(db[w].toInt()).append(';')
                g[w].joinTo(this, ",") { "%.2f".format(java.util.Locale.ROOT, it) }
            }
        }
        return out to diag
    }

    companion object {
        val GROUPS = listOf("sprechen", "schnarchen", "husten", "niesen", "atmen", "lachen")
        private val GROUP_LABELS = listOf(
            listOf(
                "Speech", "Child speech, kid speaking", "Conversation", "Narration, monologue", "Babbling",
                "Whispering", "Male speech, man speaking", "Female speech, woman speaking", "Shout", "Yell", "Bellow", "Mumble"
            ),
            listOf("Snoring", "Snort"),
            listOf("Cough", "Throat clearing"),
            listOf("Sneeze"),
            listOf("Breathing", "Gasp", "Pant", "Wheeze"),
            listOf("Laughter", "Giggle", "Snicker", "Belly laugh", "Chuckle, chortle", "Baby laughter")
        )
        const val HOP_Y = 0.25
        const val WIN_Y = 0.975
        const val MIN_SCORE = 0.15f
        const val ACT_DB = 6.0
        const val SMOOTH = 5
        const val MIN_SPLIT = 4

        fun groupIdx(labels: List<String>): List<IntArray> =
            GROUP_LABELS.map { names -> names.mapNotNull { n -> labels.indexOf(n).takeIf { it >= 0 } }.toIntArray() }
    }
}
