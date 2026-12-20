/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import androidx.test.core.app.ApplicationProvider
import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.Session
import de.aaron.moonlight.ui.liveCountText
import de.aaron.moonlight.ui.nightTitle
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-rDE")
class LiveCountTest {
    private val res get() = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    private fun session(vararg cats: Category, hidden: Int = -1) = Session(
        "n",
        0,
        null,
        10f,
        listOf(Segment(1, "a.wav", 0, 9000, analyzed = true, events = cats.mapIndexed { i, c -> Event(i * 1000L, i * 1000L + 500, c, .9f, hidden = i == hidden) }))
    )

    @Test fun countsOnlyVisibleAndEnabledCategories() {
        val s = session(Category.SPRECHEN, Category.SCHNARCHEN, Category.HUSTEN, Category.SCHNARCHEN, hidden = 2)
        assertEquals(3, s.countShown { true })
        assertEquals(1, s.countShown { it != Category.SCHNARCHEN })
    }

    @Test fun snoringIsNotRecordedByDefault() {
        assertEquals(false, de.aaron.moonlight.data.Prefs.isRecorded(Category.SCHNARCHEN))
        assertEquals(true, de.aaron.moonlight.data.Prefs.isRecorded(Category.SPRECHEN))
        assertEquals(true, de.aaron.moonlight.data.Prefs.isRecorded(Category.HUSTEN))
        val s = session(Category.SPRECHEN, Category.SCHNARCHEN, Category.SCHNARCHEN)
        assertEquals(1, s.countShown(de.aaron.moonlight.data.Prefs::isRecorded))
    }

    @Test fun exportFileNameIsReadableAndSafe() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ms = java.util.Calendar.getInstance().apply { set(2026, 11, 19, 11, 59, 0) }.timeInMillis
        assertEquals("Moonlight_2026-12-19_1159_Gesprochen", de.aaron.moonlight.data.ClipExport.baseName(ctx, ms, Category.SPRECHEN))
        assertEquals("Moonlight_2026-12-19_1159_Geräusch", de.aaron.moonlight.data.ClipExport.baseName(ctx, ms, Category.SONSTIGES))
    }

    @Test fun friendlyGermanTexts() {
        assertEquals(null, liveCountText(res, 0)) // no "Noch keine Ereignisse" (Aaron, 0.0.7)
        assertEquals("Bisher: 1 Ereignis", liveCountText(res, 1))
        assertEquals("Bisher: 7 Ereignisse", liveCountText(res, 7))
    }

    @Config(qualifiers = "en-rUS")
    @Test
    fun friendlyEnglishTexts() {
        assertEquals(null, liveCountText(res, 0))
        assertEquals("So far: 1 event", liveCountText(res, 1))
        assertEquals("So far: 7 events", liveCountText(res, 7))
        assertEquals("December 17–18", res.nightTitle(night(2026, 11, 17)))
        assertEquals("December 31 – January 1", res.nightTitle(night(2026, 11, 31)))
    }

    @Test fun germanNightTitles() {
        assertEquals("17. auf 18. Dezember", res.nightTitle(night(2026, 11, 17)))
        assertEquals("31. Dezember auf 1. Januar", res.nightTitle(night(2026, 11, 31)))
    }

    /** A night that started at 23:00 on the given day */
    private fun night(y: Int, m: Int, d: Int): Session {
        val t = java.util.Calendar.getInstance().apply { set(y, m, d, 23, 0, 0) }.timeInMillis
        return Session(id = "n", startedAt = t, endedAt = t + 8 * 3_600_000L, sensitivityDb = 10f, segments = emptyList())
    }

    @Test fun liveActivityOnlyAboutThisRecording() {
        assertEquals("Ich höre gerade etwas …", de.aaron.moonlight.ui.liveActivityText(res, hearing = true, sorting = true))
        assertEquals("Wird ausgewertet …", de.aaron.moonlight.ui.liveActivityText(res, hearing = false, sorting = true))
        assertEquals(null, de.aaron.moonlight.ui.liveActivityText(res, hearing = false, sorting = false))
    }
}
