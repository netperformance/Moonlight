/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Splits a continuous 16 kHz PCM stream (fed in 100 ms frames) into sound segments.
 *
 * - Level per frame as RMS in dBFS, adaptive noise floor (slow EMA over quiet frames, faster downwards).
 * - A segment starts when the level is above `floor + sensitivity` for [TRIGGER_FRAMES] frames
 *   and includes a [PRE_ROLL_MS] pre-roll; it ends after [END_QUIET_MS] of quiet.
 * - Segments longer than [MAX_SEGMENT_MS] are split; segments whose loud part is shorter than
 *   [MIN_ACTIVE_MS] are dropped (short coughs/sneezes still pass).
 *
 * Pure Kotlin without Android dependencies, so it can be unit-tested.
 *
 * @param sensitivityDb returns the current trigger threshold above the noise floor (may change live)
 * @param clock wall-clock time in ms (injectable for tests)
 * @param onSegment receives the finished segment PCM and its wall-clock start time
 */
class Segmenter(
    private val sensitivityDb: () -> Float,
    private val clock: () -> Long = System::currentTimeMillis,
    private val onSegment: (pcm: ShortArray, startMs: Long) -> Unit
) {
    /** Current frame level in dBFS */
    var levelDb = -100f
        private set

    /** Current adaptive noise floor in dBFS */
    var floorDb = Float.NaN
        private set

    /** True while a segment is being collected */
    var active = false
        private set

    private val preFrames = PRE_ROLL_MS / FRAME_MS
    private val ring = ArrayDeque<ShortArray>(preFrames + 1)
    private val seg = ArrayList<ShortArray>()
    private var loudRun = 0
    private var segStart = 0L
    private var quiet = 0
    private var activeFrames = 0
    private var framesSinceTrigger = 0

    /** Processes one frame of [FRAME_SAMPLES] samples. */
    fun feed(frame: ShortArray) {
        val db = frameDb(frame)
        levelDb = db
        if (floorDb.isNaN()) floorDb = db
        val loud = db > floorDb + sensitivityDb()
        floorDb = when {
            db < floorDb -> floorDb * 0.9f + db * 0.1f // quieter: follow quickly
            !loud -> floorDb * 0.995f + db * 0.005f // quiet frame: slow EMA (~20 s)
            // Loud frame: drift up very slowly (~100 s). Without this a lasting new background noise
            // (fan, rain, heating) kept every frame "loud", so a clip never ended during the night.
            else -> floorDb * 0.999f + db * 0.001f
        }

        if (!active) {
            ring.addLast(frame)
            if (ring.size > preFrames) ring.removeFirst()
            loudRun = if (loud) loudRun + 1 else 0
            if (loudRun >= TRIGGER_FRAMES) {
                active = true
                seg.addAll(ring)
                ring.clear()
                segStart = clock() - seg.size.toLong() * FRAME_MS
                quiet = 0
                framesSinceTrigger = TRIGGER_FRAMES
                activeFrames = TRIGGER_FRAMES
            }
            return
        }
        seg.add(frame)
        framesSinceTrigger++
        if (loud) {
            quiet = 0
            activeFrames = framesSinceTrigger
        } else {
            quiet++
        }
        if (quiet >= END_QUIET_MS / FRAME_MS) {
            finish()
            active = false
            loudRun = 0
        } else if (seg.size >= MAX_SEGMENT_MS / FRAME_MS) {
            val stillLoud = quiet == 0
            finish()
            if (stillLoud) {
                segStart = clock()
                framesSinceTrigger = 0
                activeFrames = 0
            } else {
                active = false
                loudRun = 0
            }
        }
    }

    /** Flushes a segment that is still open (e.g. when recording stops). */
    fun flush() {
        if (active) finish()
        active = false
    }

    private fun finish() {
        if (seg.isNotEmpty() && activeFrames.toLong() * FRAME_MS >= MIN_ACTIVE_MS) {
            val pcm = ShortArray(seg.sumOf { it.size })
            var o = 0
            for (f in seg) {
                f.copyInto(pcm, o)
                o += f.size
            }
            onSegment(pcm, segStart)
        }
        seg.clear()
        quiet = 0
        activeFrames = 0
        framesSinceTrigger = 0
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val FRAME_MS = 100
        const val FRAME_SAMPLES = SAMPLE_RATE * FRAME_MS / 1000
        const val PRE_ROLL_MS = 2000
        const val TRIGGER_FRAMES = 2
        const val END_QUIET_MS = 3000

        /** Long sounds are split so the analysis (and the live counter) never waits longer than this */
        const val MAX_SEGMENT_MS = 30_000

        /** Minimum loud part. Deliberately 0.3 s so that short coughs/sneezes are kept. */
        const val MIN_ACTIVE_MS = 300L

        /** RMS level of a PCM16 frame in dBFS, clamped to -100 */
        fun frameDb(frame: ShortArray): Float {
            var sum = 0.0
            for (s in frame) sum += s.toDouble() * s
            val rms = sqrt(sum / frame.size)
            return if (rms < 1e-3) -100f else (20 * log10(rms / 32768.0)).toFloat().coerceAtLeast(-100f)
        }
    }
}
