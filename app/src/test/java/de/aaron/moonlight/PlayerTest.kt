/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import de.aaron.moonlight.ui.isFinished
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTest {
    @Test fun stillPlayingInTheMiddle() = assertFalse(isFinished(posMs = 1_500, endMs = 4_000, playing = true, sinceStartMs = 1_200))

    @Test fun endOfEventReached() = assertTrue(isFinished(posMs = 3_980, endMs = 4_000, playing = true, sinceStartMs = 3_700))

    /** Regression (0.0.7): the file ended before the event end, the button stayed on "pause". */
    @Test fun playerStoppedByItselfBeforeTheEventEnd() = assertTrue(isFinished(posMs = 3_600, endMs = 4_000, playing = false, sinceStartMs = 3_700))

    @Test fun notYetStartedIsNotFinished() = assertFalse(isFinished(posMs = 0, endMs = 4_000, playing = false, sinceStartMs = 100))
}
