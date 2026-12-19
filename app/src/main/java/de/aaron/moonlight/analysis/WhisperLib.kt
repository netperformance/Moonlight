/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import android.content.res.AssetManager

object WhisperLib {
    init {
        System.loadLibrary("whisper_jni")
    }
    external fun initContext(path: String): Long
    external fun initContextFromAsset(assets: AssetManager, name: String): Long
    external fun freeContext(ctx: Long)
    external fun systemInfo(): String

    /** UTF-8, pro Zeile "t0ms\tt1ms\tsumme_p\tn_tokens\tno_speech\ttext" */
    /** Token-level output "t0ms\tt1ms\tp\ttext" per line (timestamps relative to the input) */
    external fun transcribeTokens(ctx: Long, audio: FloatArray, lang: String, threads: Int): ByteArray

    external fun transcribe(ctx: Long, audio: FloatArray, lang: String, threads: Int, audioCtx: Int): ByteArray
}

data class WhisperResult(val text: String, val avgP: Float, val tokens: Int, val noSpeechProb: Float)
