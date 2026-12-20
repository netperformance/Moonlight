/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import android.content.res.Resources
import de.aaron.moonlight.R
import de.aaron.moonlight.audio.AnalysisPhase
import de.aaron.moonlight.audio.LiveStatus
import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Night
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.Session
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Human-readable formatting of times, durations and night summaries (texts from strings.xml). */

/**
 * Locale for dates and times: the language of the UI texts (strings.xml `format_locale`),
 * so a German UI never shows "December" or "PM" on an English phone.
 */
private fun locale(): Locale = Locale.forLanguageTag(de.aaron.moonlight.MoonlightApp.appContext.getString(R.string.format_locale))
private fun pattern(p: String) = SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale(), p), locale())

fun todayLong(): String = pattern("EEEEdMMMM").format(Date())
fun clock(ms: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT, locale()).format(Date(ms))
fun monthYear(c: Calendar): String = pattern("MMMMyyyy").format(c.time)
fun Resources.clockUhr(ms: Long): String = getString(R.string.time_uhr, clock(ms))

/** "7 Std 12 Min" */
fun Resources.hoursMin(ms: Long): String {
    val m = (ms / 60_000).coerceAtLeast(0).toInt()
    return if (m >= 60) getString(R.string.duration_h_min, m / 60, m % 60) else getString(R.string.duration_min, m)
}

/** Calendar day a night belongs to (a start before noon counts to the previous day). */
fun nightDay(startMs: Long): Calendar = Night.dayOf(startMs)

/**
 * "17. auf 18. Dezember" / "December 17–18". The word order is in strings.xml; the arguments are
 * 1 = first day, 2 = second day, 3 = first date, 4 = second date, 5 = month of the second date.
 */
fun Resources.nightTitle(s: Session): String = nightTitle(s.startedAt)

fun Resources.nightTitle(n: Night): String = nightTitle(n.startedAt)

fun Resources.nightTitle(startedAt: Long): String {
    val d = nightDay(startedAt)
    val next = (d.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
    val sameMonth = d.get(Calendar.MONTH) == next.get(Calendar.MONTH)
    return getString(
        if (sameMonth) R.string.night_title_same_month else R.string.night_title,
        pattern("d").format(d.time),
        pattern("d").format(next.time),
        pattern("dMMMM").format(d.time),
        pattern("dMMMM").format(next.time),
        SimpleDateFormat("LLLL", locale()).format(next.time)
    )
}

fun nightDuration(s: Session) = (s.endedAt ?: System.currentTimeMillis()) - s.startedAt

/*
 * While clips are still waiting for the analysis and nothing was found yet, a night must say
 * "wird ausgewertet", never "ruhige Nacht".
 */

/** Nothing found so far, but clips of this night are still waiting for the analysis */
fun stillAnalysing(n: Night, events: Int): Boolean = events == 0 && n.unsortedClips().isNotEmpty()

/** "2 Ereignisse · 7 Std 12 Min", or "Wird ausgewertet …" while nothing is sorted yet */
fun Resources.nightHeadline(n: Night, events: Int): String =
    if (stillAnalysing(n, events)) getString(R.string.review_analysing_title) else eventsAndDuration(events, n.recordedMs)

/** Plain-words summary, or "Deine Aufnahmen werden gerade ausgewertet …" while nothing is sorted yet */
fun Resources.nightSummary(n: Night, events: List<Event>): String =
    if (stillAnalysing(n, events.size)) getString(R.string.review_analysing_text) else plainSummary(events)

/** "3 Aufnahmen: 23:04–02:13, 03:40–06:55, 07:01–07:30"; null for a night with a single recording */
fun Resources.recordingsLine(n: Night): String? {
    if (n.sessions.size < 2) return null
    val spans = n.sessions.joinToString(", ") { s -> clock(s.startedAt) + "–" + (s.endedAt?.let { clock(it) } ?: "…") }
    return getQuantityString(R.plurals.night_recordings, n.sessions.size, n.sessions.size, spans)
}

/** Durations under a minute are not shown: "0 Min" reads as if nothing had been recorded. */
fun showsDuration(ms: Long) = ms >= 60_000

/** "2 Ereignisse · 7 Std 12 Min", or only "2 Ereignisse" for a recording shorter than a minute */
fun Resources.eventsAndDuration(events: Int, durationMs: Long): String =
    if (showsDuration(durationMs)) getString(R.string.meta_dot, eventsWord(events), hoursMin(durationMs)) else eventsWord(events)

/** "Letzte Nacht · 7 Std 12 Min", or only "Letzte Nacht" for a recording shorter than a minute */
fun Resources.lastNightLabel(durationMs: Long): String =
    if (showsDuration(durationMs)) getString(R.string.today_last_night, hoursMin(durationMs)) else getString(R.string.review_kicker)

/** Events of a night that were not deleted by the user */
fun shownEvents(s: Session): List<Pair<Segment, Event>> = s.visibleEvents()

fun Resources.eventsWord(n: Int): String = getQuantityString(R.plurals.events, n, n)

/** "3× gesprochen, 5× gemurmelt, etwas geschnarcht und 2× gehustet." */
fun Resources.plainSummary(events: List<Event>): String {
    if (events.isEmpty()) return getString(R.string.summary_quiet)
    val c = events.groupingBy { it.category }.eachCount()
    val parts = ArrayList<String>()
    c[Category.SPRECHEN]?.let { parts += getString(R.string.summary_spoke, it) }
    c[Category.MURMELN]?.let { parts += getString(R.string.summary_mumbled, it) }
    c[Category.SCHNARCHEN]?.let { n ->
        val ms = events.filter { it.category == Category.SCHNARCHEN }.sumOf { it.endOffsetMs - it.startOffsetMs }
        parts += getString(
            when {
                n >= 10 || ms > 600_000 -> R.string.summary_snored_much
                n >= 3 -> R.string.summary_snored_some
                else -> R.string.summary_snored_little
            }
        )
    }
    c[Category.HUSTEN]?.let { parts += getString(R.string.summary_coughed, it) }
    c[Category.NIESEN]?.let { parts += getString(R.string.summary_sneezed, it) }
    c[Category.SONSTIGES]?.let { parts += getQuantityString(R.plurals.summary_noises, it, it) }
    val txt = if (parts.size == 1) parts[0] else parts.dropLast(1).joinToString(", ") + " " + getString(R.string.list_and) + " " + parts.last()
    return txt.replaceFirstChar { it.uppercase() } + "."
}

fun Resources.secs(e: Event): String =
    getString(R.string.seconds_short, ((e.endOffsetMs - e.startOffsetMs + 500) / 1000).coerceAtLeast(1).toInt())

/** "Auswertung 3 von 7 · Sprache" while the analysis queue is not empty, else null */
fun analysisText(res: Resources, st: LiveStatus): String? {
    if (st.analysisTotal == 0 || st.analysisDone >= st.analysisTotal) return null
    val n = st.analysisDone + 1
    val phase = when (st.analysisPhase) {
        AnalysisPhase.SOUNDS -> res.getString(R.string.phase_sounds)
        AnalysisPhase.TRANSCRIPTION -> res.getString(R.string.phase_transcription)
        null -> return res.getString(R.string.analysis_progress, n, st.analysisTotal)
    }
    return res.getString(R.string.analysis_progress_phase, n, st.analysisTotal, phase)
}

/** "Bisher: 1 Ereignis" / "Bisher: 5 Ereignisse"; nothing before the first event */
fun liveCountText(res: Resources, n: Int): String? =
    if (n == 0) null else res.getQuantityString(R.plurals.rec_so_far, n, n)

/**
 * What is happening right now during a recording – only about *this* recording:
 * "Ich höre gerade etwas …" while a sound is being recorded (the clip ends after 3 s of quiet),
 * then "Wird ausgewertet …" until its events are sorted and counted. Null when nothing happens.
 * (Older work still in the queue, e.g. texts of an earlier recording, is not mentioned here.)
 */
fun liveActivityText(res: Resources, hearing: Boolean, sorting: Boolean): String? = when {
    hearing -> res.getString(R.string.rec_hearing)
    sorting -> res.getString(R.string.review_analysing_title)
    else -> null
}
