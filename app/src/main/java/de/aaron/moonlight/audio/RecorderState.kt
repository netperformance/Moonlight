/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class LiveStatus(
    val recording: Boolean = false,
    val finishing: Boolean = false, // Aufnahme gestoppt, Analyse läuft noch
    val sessionId: String? = null,
    val startedAt: Long = 0,
    val segments: Int = 0,
    val levelDb: Float = -100f,
    val floorDb: Float = -100f,
    val inSegment: Boolean = false,
    val analysisDone: Int = 0,
    val analysisTotal: Int = 0,
    val analysisPhase: AnalysisPhase? = null,
    /** Events found so far in the running night (only categories switched on in the settings) */
    val events: Int = 0,
    val error: String? = null
)

/** What the analysis thread is doing right now (for progress texts) */
enum class AnalysisPhase { SOUNDS, TRANSCRIPTION }

object RecorderState {
    private val _status = MutableStateFlow(LiveStatus())
    val status: StateFlow<LiveStatus> = _status
    fun set(f: (LiveStatus) -> LiveStatus) = _status.update(f)
}
