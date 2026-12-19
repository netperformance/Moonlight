/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.Session
import de.aaron.moonlight.data.SessionJson
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionJsonTest {
    @Test fun roundTrip() {
        val s = Session(
            "20261218_230400",
            1000L,
            9000L,
            10f,
            listOf(
                Segment(
                    1, "seg_1.wav", 1500L, 6000L, analyzed = true, category = Category.SPRECHEN, score = 0.9f,
                    text = "Hallo „Welt“ 🌙",
                    events = listOf(
                        Event(1000, 3000, Category.SPRECHEN, 0.9f, text = "Hallo „Welt“ 🌙", whisperP = 0.8f, favorite = true, peaks = listOf(0.5f, 1f), clarity = 0.75f),
                        Event(3500, 5000, Category.HUSTEN, 0.7f, hidden = true)
                    )
                ),
                Segment(2, "seg_2.wav", 7000L, 3000L)
            )
        )
        val back = SessionJson.decode(JSONObject(SessionJson.encode(s).toString()))
        assertEquals(s, back)
    }

    @Test fun readsOldFilesWithoutNewFields() {
        val old = """{"id":"x","startedAt":1,"endedAt":null,"segments":[{"index":1,"file":"a.wav","startMs":5,"durationMs":6}]}"""
        val s = SessionJson.decode(JSONObject(old))
        assertEquals(null, s.endedAt)
        assertEquals(false, s.segments[0].analyzed)
        assertEquals(emptyList<Event>(), s.segments[0].events)
    }
}
