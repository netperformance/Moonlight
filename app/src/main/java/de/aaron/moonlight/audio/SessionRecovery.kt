/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

import de.aaron.moonlight.MoonlightApp
import de.aaron.moonlight.data.SessionStore

/** Closes nights whose recording ended unexpectedly (process killed, phone restarted). */
object SessionRecovery {
    /**
     * Every night without an end time, except [currentlyRecording], gets the end time of its last
     * heartbeat (or last segment) and is marked as interrupted.
     * @return number of nights closed
     */
    fun closeInterruptedNights(currentlyRecording: String?): Int {
        var n = 0
        for (s in SessionStore.list()) {
            if (s.endedAt != null || s.id == currentlyRecording) continue
            if (s.startedAt >= MoonlightApp.processStartMs) continue // started by this process
            val lastSeg = s.segments.maxOfOrNull { it.startMs + it.durationMs }
            val end = listOfNotNull(s.lastAliveMs, lastSeg, s.startedAt).max()
            SessionStore.update(s.id) { it.copy(endedAt = end, interrupted = true) }
            n++
        }
        return n
    }
}
