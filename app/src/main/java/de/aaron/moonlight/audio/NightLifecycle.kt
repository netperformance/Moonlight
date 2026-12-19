/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

/**
 * Rules for starting and ending nights while earlier nights are still being analysed.
 *
 * Bug in 0.0.5: a new night could only be started once the analysis of the previous one had
 * completely finished (minutes after "stop"), so "Ab ins Traumland" silently snapped back.
 * Now a night can always be started; the older analysis continues in the background.
 */
object NightLifecycle {
    /** A start request is accepted unless a night is being recorded right now. */
    fun acceptStart(recording: Boolean) = !recording

    /** When the analysis queue is empty, the service may stop only if no new night is recording. */
    fun stopWhenDrained(recording: Boolean) = !recording
}
