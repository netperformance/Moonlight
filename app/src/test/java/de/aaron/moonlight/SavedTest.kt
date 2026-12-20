/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.SessionStore
import de.aaron.moonlight.ui.deleteEvent
import de.aaron.moonlight.ui.savedMoments
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SavedTest {
    /** "Gemerkt": the bin deletes a moment (gone everywhere), undo brings it back; the heart only un-saves it. */
    @Test fun deleteAndUnsaveInSaved() {
        SessionStore.root.deleteRecursively()
        val s = SessionStore.create(10f)
        SessionStore.addSegment(
            s.id,
            Segment(
                1,
                "seg_1.wav",
                s.startedAt,
                9000,
                analyzed = true,
                events = listOf(Event(0, 2000, Category.SPRECHEN, .9f, favorite = true), Event(3000, 5000, Category.HUSTEN, .9f, favorite = true))
            )
        )
        fun saved() = savedMoments(SessionStore.list()).map { it.third.startOffsetMs }
        assertEquals(listOf(0L, 3000L), saved())

        val (night, seg, e) = savedMoments(SessionStore.list()).first()
        deleteEvent(night, seg, e)
        assertEquals(listOf(3000L), saved())
        assertEquals(1, SessionStore.load(s.id)!!.visibleEvents().size) // also gone from the review

        assertEquals(false, SessionStore.load(s.id)!!.segments[0].events[0].favorite) // no longer keeps the night forever
        SessionStore.updateEvent(s.id, seg.index, e.startOffsetMs) { it.copy(hidden = false, favorite = e.favorite) } // "Rückgängig"
        assertEquals(listOf(0L, 3000L), saved())

        SessionStore.updateEvent(s.id, 1, 3000) { it.copy(favorite = false) } // heart: no longer saved …
        assertEquals(listOf(0L), saved())
        assertEquals(2, SessionStore.load(s.id)!!.visibleEvents().size) // … but still in the review
    }
}
