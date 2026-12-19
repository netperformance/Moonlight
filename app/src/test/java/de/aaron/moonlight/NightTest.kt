/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import androidx.test.core.app.ApplicationProvider
import de.aaron.moonlight.audio.NightLifecycle
import de.aaron.moonlight.ui.eventsAndDuration
import de.aaron.moonlight.ui.lastNightLabel
import de.aaron.moonlight.ui.nightHeadline
import de.aaron.moonlight.ui.nightSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-rDE")
class NightTest {
    private val res get() = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    /** Regression (0.0.5): a second night could not be started while the first was still being analysed. */
    @Test fun secondNightStartsWhileTheFirstIsStillAnalysed() {
        // first night: start, stop -> analysis continues (not recording any more)
        assertTrue(NightLifecycle.acceptStart(recording = false))
        // second night is accepted immediately, even though the queue is not empty
        assertTrue(NightLifecycle.acceptStart(recording = false))
        // the first night's "analysis finished" must not stop the service of the running second night
        assertFalse(NightLifecycle.stopWhenDrained(recording = true))
        // a double tap while recording does not start a parallel night
        assertFalse(NightLifecycle.acceptStart(recording = true))
        // after the second night ended and everything is analysed, the service stops
        assertTrue(NightLifecycle.stopWhenDrained(recording = false))
    }

    @Test fun shortRecordingShowsNoZeroMinutes() {
        assertEquals("2 Ereignisse", res.eventsAndDuration(2, 35_000))
        assertEquals("2 Ereignisse · 1 Min", res.eventsAndDuration(2, 60_000))
        assertEquals("11 Ereignisse · 7 Std 12 Min", res.eventsAndDuration(11, (7 * 60 + 12) * 60_000L))
        assertEquals("Letzte Nacht", res.lastNightLabel(35_000))
        assertEquals("Letzte Nacht · 7 Std 12 Min", res.lastNightLabel((7 * 60 + 12) * 60_000L))
    }

    @Config(qualifiers = "en-rUS")
    @Test
    fun shortRecordingShowsNoZeroMinutesInEnglish() {
        assertEquals("2 events", res.eventsAndDuration(2, 35_000))
        assertEquals("Last night · 7 h 12 min", res.lastNightLabel((7 * 60 + 12) * 60_000L))
    }

    /** Regression (0.0.5): 8 Whisper threads on the 4 cores HyperOS allows a background app */
    @Test fun whisperUsesOnlyTheCoresItMayRunOn() {
        val d9400 = listOf(2_400_000L, 2_400_000, 2_400_000, 2_400_000, 3_300_000, 3_300_000, 3_300_000, 3_730_000)
        assertEquals(8, de.aaron.moonlight.analysis.CpuInfo.threadsFor(null, d9400))
        assertEquals(8, de.aaron.moonlight.analysis.CpuInfo.threadsFor((0..7).toSet(), d9400))
        assertEquals(4, de.aaron.moonlight.analysis.CpuInfo.threadsFor(setOf(0, 1, 2, 3), d9400))
        assertEquals(setOf(0, 1, 2, 3, 6), de.aaron.moonlight.analysis.CpuInfo.parseCpuList("0-3,6"))
    }

    /** Regression (0.0.6): "Es war eine ruhige Nacht" was shown while clips were still being analysed. */
    @Test fun nightIsNotCalledQuietWhileClipsAreStillAnalysed() {
        val t = 1_797_700_000_000L
        val waiting = de.aaron.moonlight.data.Session(
            id = "n",
            startedAt = t,
            endedAt = t + 40_000,
            sensitivityDb = 10f,
            segments = listOf(de.aaron.moonlight.data.Segment(1, "seg_1.wav", t + 5_000, 9_000, analyzed = false))
        )
        assertEquals("Wird ausgewertet …", res.nightHeadline(waiting, 0))
        assertEquals("Deine Aufnahmen werden gerade ausgewertet und sind gleich da.", res.nightSummary(waiting, emptyList()))
        // analysed and really nothing found: now it is a quiet night
        val done = waiting.copy(segments = waiting.segments.map { it.copy(analyzed = true) })
        assertEquals("0 Ereignisse", res.nightHeadline(done, 0))
        assertEquals("Es war eine ruhige Nacht.", res.nightSummary(done, emptyList()))
    }
}
