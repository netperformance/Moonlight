/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import de.aaron.moonlight.audio.Segmenter
import de.aaron.moonlight.audio.Segmenter.Companion.FRAME_MS
import de.aaron.moonlight.audio.Segmenter.Companion.FRAME_SAMPLES
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmenterTest {
    private var now = 1_000_000L
    private val segments = ArrayList<Pair<ShortArray, Long>>()
    private val seg = Segmenter({ 10f }, { now }) { pcm, start -> segments += pcm to start }
    private val rnd = Random(1)

    private fun frame(amplitude: Double) = ShortArray(FRAME_SAMPLES) { i ->
        (amplitude * sin(i * 0.3) + rnd.nextDouble(-30.0, 30.0)).toInt().toShort()
    }
    private fun feed(frames: Int, amplitude: Double) = repeat(frames) {
        now += FRAME_MS
        seg.feed(frame(amplitude))
    } // clock = end of frame, like AudioRecord.read

    @Test fun quietStreamProducesNothing() {
        feed(300, 0.0)
        seg.flush()
        assertTrue(segments.isEmpty())
    }

    @Test fun loudBurstBecomesOneSegmentWithPreRoll() {
        feed(50, 0.0) // 5 s quiet
        val burstStart = now
        feed(10, 8000.0) // 1 s loud
        feed(40, 0.0) // 4 s quiet -> ends after 3 s
        assertEquals(1, segments.size)
        val (pcm, start) = segments[0]
        // 2 s pre-roll window (ends with the 2 trigger frames) + remaining 0.8 s loud + 3 s quiet tail
        assertEquals(5.8, pcm.size / 16000.0, 0.01)
        assertEquals(burstStart - 1800, start)
    }

    @Test fun tooShortBurstIsDropped() {
        feed(50, 0.0)
        feed(2, 8000.0) // 0.2 s < MIN_ACTIVE_MS
        feed(40, 0.0)
        assertTrue(segments.isEmpty())
    }

    @Test fun longSoundIsSplitAtMaxLength() {
        feed(50, 0.0)
        feed(Segmenter.MAX_SEGMENT_MS / FRAME_MS + 100, 8000.0)
        feed(40, 0.0)
        assertEquals(2, segments.size)
        assertEquals(Segmenter.MAX_SEGMENT_MS / 1000.0, segments[0].first.size / 16000.0, 0.01)
    }

    @Test fun levelIsDbfs() {
        assertEquals(-100f, Segmenter.frameDb(ShortArray(1600)), 0f)
        val full = ShortArray(1600) { if (it % 2 == 0) Short.MAX_VALUE else Short.MIN_VALUE }
        assertEquals(0f, Segmenter.frameDb(full), 0.01f)
    }

    /** Regression (0.0.4 on the phone): a lasting louder background kept the clip open until stop. */
    @Test fun lastingBackgroundNoiseStillEndsClips() {
        feed(50, 0.0) // quiet room
        feed(5, 8000.0) // someone speaks
        feed(600, 1200.0) // a fan starts and keeps running (far above the old floor)
        assertTrue("a clip must be finished during the noise, not only at stop", segments.isNotEmpty())
    }

    @Test fun continuousSoundIsSplitAtLeastEvery30Seconds() {
        feed(50, 0.0)
        feed(Segmenter.MAX_SEGMENT_MS / FRAME_MS * 3, 8000.0) // 90 s of sound
        assertTrue(segments.size >= 3)
        segments.forEach { assertTrue(it.first.size <= (Segmenter.MAX_SEGMENT_MS + Segmenter.PRE_ROLL_MS) * 16) }
    }
}
