/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import de.aaron.moonlight.R

/**
 * Event categories. The enum names are persisted in session.json and must not be renamed.
 * [label] and [pastTense] are string resources, [color] is the dot colour in the UI.
 */
enum class Category(@StringRes val label: Int, @StringRes val pastTense: Int, val color: Color) {
    SPRECHEN(R.string.cat_speech, R.string.cat_speech_past, Color(0xFFFFC2D6)),
    MURMELN(R.string.cat_mumble, R.string.cat_mumble_past, Color(0xFFD9C8FF)),
    SCHNARCHEN(R.string.cat_snore, R.string.cat_snore_past, Color(0xFFA8E0D6)),
    HUSTEN(R.string.cat_cough, R.string.cat_cough_past, Color(0xFFFFD3B0)),
    NIESEN(R.string.cat_sneeze, R.string.cat_sneeze_past, Color(0xFFFFE9B8)),
    SONSTIGES(R.string.cat_other, R.string.cat_other_past, Color(0xFFE0E0F0));

    companion object {
        fun of(name: String?): Category? = entries.firstOrNull { it.name == name }
    }
}

/** Ein erkanntes Ereignis innerhalb eines Aufnahme-Segments */
data class Event(
    val startOffsetMs: Long,
    val endOffsetMs: Long,
    val category: Category,
    val prob: Float,
    val text: String? = null,
    /** Mean Whisper token probability */
    val whisperP: Float? = null,
    val noSpeechProb: Float? = null,
    /** Speech clarity from the sound models (decides Sprechen vs. Murmeln together with Whisper) */
    val clarity: Float? = null,
    /** Speech event whose transcription (stage 2) has not run yet */
    val pending: Boolean = false,
    /** Loudness of the event (max RMS of 100-ms frames, dBFS) for sorting */
    val levelDb: Float? = null,
    /** Quick provisional transcript (small model) shown until the accurate text is ready */
    val provisionalText: String? = null,
    /** Waveform for the UI (normalised RMS bars), stored so compressed clips need no decoding */
    val peaks: List<Float>? = null,
    /** Saved by the user ("Gemerkt"); survives the automatic clean-up */
    val favorite: Boolean = false,
    /** Deleted by the user (soft delete, can be undone) */
    val hidden: Boolean = false
)

data class Segment(
    val index: Int,
    val file: String,
    val startMs: Long, // Wanduhrzeit Start (inkl. Vorlauf)
    val durationMs: Long,
    val analyzed: Boolean = false,
    val category: Category? = null, // dominierende Kategorie
    val score: Float = 0f,
    val topLabels: List<String> = emptyList(),
    val speechFraction: Float = 0f,
    val text: String? = null,
    val transcribeMs: Long = 0,
    val analyzeMs: Long = 0,
    val events: List<Event> = emptyList(),
    /** Diagnose: pro YAMNet-Fenster (Hop 0,25 s) Gruppen-Scores + Pegel, kompakt */
    val windows: String? = null,
    val error: String? = null
)

data class Session(
    val id: String,
    val startedAt: Long,
    val endedAt: Long?,
    val sensitivityDb: Float,
    val segments: List<Segment>,
    /** Last heartbeat of the recording service (detects nights cut short by the system) */
    val lastAliveMs: Long? = null,
    /** The recording ended unexpectedly (app killed, phone restarted) */
    val interrupted: Boolean = false
) {
    /** Work still open for the analysis (stage 1 segments + stage 2 transcriptions) */
    val pendingWork: Int get() = segments.count { !it.analyzed } + segments.sumOf { s -> s.events.count { it.pending } }

    /** Zählt Ereignisse (nicht Segmente) pro Kategorie */
    fun counts(): Map<Category, Int> = visibleEvents().groupingBy { it.second.category }.eachCount()

    /** Alle sichtbaren Ereignisse (Segment, Ereignis) chronologisch */
    fun visibleEvents(): List<Pair<Segment, Event>> =
        segments.flatMap { s -> s.events.filter { !it.hidden }.map { s to it } }
            .sortedBy { it.first.startMs + it.second.startOffsetMs }

    /** Number of visible events whose category passes [isShown] (live counter, review) */
    fun countShown(isShown: (Category) -> Boolean): Int = visibleEvents().count { isShown(it.second.category) }

    val favoriteCount get() = segments.sumOf { s -> s.events.count { it.favorite && !it.hidden } }
}
