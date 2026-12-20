/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import android.util.Log
import de.aaron.moonlight.MoonlightApp
import de.aaron.moonlight.data.Prefs
import java.io.File

/** Lädt das ggml-Modell lazy (Standard direkt aus den APK-Assets), nur im Analyse-Thread benutzen. */
object WhisperEngine {
    const val DEFAULT_ASSET = "ggml-large-v3-turbo-q8_0.bin"
    private var ctx = 0L
    private var loaded: String? = null

    /** Anzeigename des aktiven Modells */
    fun currentModelName(): String =
        Prefs.customModelPath?.let { File(it) }?.takeIf { it.exists() }?.name?.removePrefix("custom_") ?: DEFAULT_ASSET

    /** Loads the model now (e.g. when recording starts) so the first transcription is not delayed. */
    @Synchronized
    fun preload() {
        ensureLoaded()
    }

    @Synchronized
    private fun ensureLoaded() {
        val custom = Prefs.customModelPath?.let { File(it) }?.takeIf { it.exists() }
        val id = custom?.absolutePath ?: "asset:$DEFAULT_ASSET"
        if (ctx != 0L && loaded == id) return
        release()
        val t0 = System.currentTimeMillis()
        ctx = if (custom != null) {
            WhisperLib.initContext(custom.absolutePath)
        } else {
            WhisperLib.initContextFromAsset(MoonlightApp.appContext.assets, DEFAULT_ASSET)
        }
        if (ctx == 0L) error("Whisper model could not be loaded: $id")
        loaded = id
        Log.i("WhisperEngine", "loaded $id in ${System.currentTimeMillis() - t0} ms, ${WhisperLib.systemInfo()}")
    }

    /** Spoken language chosen in the settings ("de", "en" or "auto" = detect per clip) */
    private fun language() = de.aaron.moonlight.data.AppLanguage.whisperCode(MoonlightApp.appContext)

    /** True while a model is in memory */
    val isLoaded: Boolean get() = ctx != 0L

    @Synchronized
    fun transcribe(audio: FloatArray, threads: Int = CpuInfo.performanceCores): WhisperResult {
        ensureLoaded()
        // Whisper needs at least 1 s; pad short clips with silence
        val input = if (audio.size < 17600) audio.copyOf(17600) else audio
        return parse(String(WhisperLib.transcribe(ctx, input, language(), threads, FULL_AUDIO_CTX), Charsets.UTF_8))
    }

    /** Parses the JNI output "t0\tt1\tsum_p\tn\tno_speech\ttext" per segment */
    private fun parse(raw: String): WhisperResult {
        var psum = 0.0
        var n = 0
        var nsp = 0f
        val texts = ArrayList<String>()
        for (line in raw.lines()) {
            val p = line.split('\t', limit = 6)
            if (p.size < 6) continue
            psum += p[2].toDoubleOrNull() ?: 0.0
            n += p[3].toIntOrNull() ?: 0
            nsp = maxOf(nsp, p[4].toFloatOrNull() ?: 0f)
            texts += p[5].trim()
        }
        val text = texts.joinToString(" ").replace(Regex("\\s+"), " ").trim()
        return WhisperResult(text, if (n > 0) (psum / n).toFloat() else 0f, n, nsp)
    }

    /**
     * Catch-up mode: transcribes several short clips in ONE 30-s window (2 s of silence between
     * them) and assigns the words back to the clips by their token timestamps. About 4× faster
     * than one call per clip, but ~11 % of the words differ from single transcription
     * (tools/eval/batch_test.py) – so it is only used when a backlog has built up.
     */
    @Synchronized
    fun transcribeBatch(clips: List<FloatArray>, threads: Int = CpuInfo.performanceCores): List<WhisperResult> {
        ensureLoaded()
        val gap = BATCH_GAP
        val spans = ArrayList<LongRange>()
        var pos = 0
        val total = clips.sumOf { it.size + gap }
        val audio = FloatArray(maxOf(total, 17600))
        for (c in clips) {
            c.copyInto(audio, pos)
            spans += pos.toLong() until (pos + c.size).toLong()
            pos += c.size + gap
        }
        val raw = String(WhisperLib.transcribeTokens(ctx, audio, language(), threads), Charsets.UTF_8)
        val texts = Array(clips.size) { StringBuilder() }
        val pSum = DoubleArray(clips.size)
        val nTok = IntArray(clips.size)
        var cur = -1
        for (line in raw.lines()) {
            val p = line.split('\t', limit = 4)
            if (p.size < 4) continue
            val midSample = ((p[0].toLongOrNull() ?: 0) + (p[1].toLongOrNull() ?: 0)) / 2 * 16
            // whole words: a token without leading space belongs to the previous word
            if (p[3].startsWith(" ") || cur < 0) {
                cur = spans.indexOfFirst { midSample < it.last + gap / 2 }.let { if (it < 0) clips.size - 1 else it }
            }
            texts[cur].append(p[3])
            pSum[cur] += p[2].toDoubleOrNull() ?: 0.0
            nTok[cur]++
        }
        return clips.indices.map { i ->
            WhisperResult(texts[i].toString().replace(Regex("\\s+"), " ").trim(), if (nTok[i] > 0) (pSum[i] / nTok[i]).toFloat() else 0f, nTok[i], 0f)
        }
    }

    /** Silence between batched clips (2 s at 16 kHz) */
    const val BATCH_GAP = 32_000

    /** Max. audio per batch (stays inside one 30-s Whisper window) */
    const val BATCH_MAX_SAMPLES = 28 * 16_000

    /**
     * Encoder context passed to whisper.cpp: always the full 30 s window (0).
     * A shorter context (proportional to the clip) was measured in tools/eval/ctx_test.py: for
     * large-v3-turbo it is only ~1.1–1.9× faster but changes 22–99 % of the words – not acceptable.
     */
    private const val FULL_AUDIO_CTX = 0

    // ---- quick provisional transcription with the small model (used only right after "stop") ----

    /** Small, ~4–5× faster model for a provisional text; optional asset */
    const val QUICK_ASSET = "ggml-small-q5_1.bin"
    private var quickCtx = 0L

    /** True if the small model is bundled */
    val hasQuickModel: Boolean by lazy {
        runCatching { MoonlightApp.appContext.assets.openFd(QUICK_ASSET).close() }.isSuccess
    }

    /** Provisional text for [audio] with the small model (measured 4.2 s per event on a Dimensity 9400). */
    @Synchronized
    fun transcribeQuick(audio: FloatArray, threads: Int = CpuInfo.performanceCores): WhisperResult {
        if (quickCtx == 0L) {
            quickCtx = WhisperLib.initContextFromAsset(MoonlightApp.appContext.assets, QUICK_ASSET)
            if (quickCtx == 0L) error("quick model could not be loaded")
        }
        val input = if (audio.size < 17600) audio.copyOf(17600) else audio
        return parse(String(WhisperLib.transcribe(quickCtx, input, language(), threads, FULL_AUDIO_CTX), Charsets.UTF_8))
    }

    @Synchronized
    fun release() {
        if (quickCtx != 0L) WhisperLib.freeContext(quickCtx)
        quickCtx = 0L
        if (ctx != 0L) WhisperLib.freeContext(ctx)
        ctx = 0L
        loaded = null
    }
}
