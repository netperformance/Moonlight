/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import java.util.Calendar

/** One event of a night together with the recording (session) and clip it belongs to. */
data class NightEvent(val session: Session, val segment: Segment, val event: Event) {
    val timeMs: Long get() = segment.startMs + event.startOffsetMs
    val key: String get() = "${session.id}/${segment.index}/${event.startOffsetMs}"
}

/**
 * A night as the user sees it: every recording (start → stop) whose start falls on the same
 * sleep day (noon to noon). Each recording stays its own [Session] with its own folder and ID –
 * the analysis always writes into the session a clip belongs to; a night is only a view on them.
 *
 * Until 0.0.7 the review showed only the newest recording of a night, so starting twice in one
 * night hid the first recording (the data was never lost).
 */
data class Night(val sessions: List<Session>) {
    init {
        require(sessions.isNotEmpty())
    }

    /** Stable ID of the night: the ID of its first recording */
    val id: String get() = sessions.first().id
    val startedAt: Long get() = sessions.first().startedAt

    /** Time actually recorded: sum of all recordings (gaps between them do not count) */
    val recordedMs: Long get() = sessions.sumOf { ((it.endedAt ?: System.currentTimeMillis()) - it.startedAt).coerceAtLeast(0) }

    fun contains(sessionId: String?) = sessions.any { it.id == sessionId }

    /** All visible events of all recordings, chronologically */
    fun events(): List<NightEvent> =
        sessions.flatMap { s -> s.visibleEvents().map { (seg, e) -> NightEvent(s, seg, e) } }.sortedBy { it.timeMs }

    /** Clips of all recordings that are not sorted yet */
    fun unsortedClips(): List<Pair<Session, Segment>> =
        sessions.flatMap { s -> s.segments.filter { !it.analyzed }.map { s to it } }.sortedBy { it.second.startMs }

    val pendingWork: Int get() = sessions.sumOf { it.pendingWork }
    val favoriteCount: Int get() = sessions.sumOf { it.favoriteCount }
    val interrupted: List<Session> get() = sessions.filter { it.interrupted }

    companion object {
        /** Groups recordings into nights, newest night first; recordings within a night oldest first. */
        fun group(sessions: List<Session>): List<Night> =
            sessions.groupBy { dayKey(it.startedAt) }.values
                .map { Night(it.sortedBy { s -> s.startedAt }) }
                .sortedByDescending { it.startedAt }

        /** Calendar day a night belongs to: a start before noon counts to the previous day. */
        fun dayOf(startMs: Long): Calendar = Calendar.getInstance().apply {
            timeInMillis = startMs
            if (get(Calendar.HOUR_OF_DAY) < 12) add(Calendar.DAY_OF_MONTH, -1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun dayKey(startMs: Long): Int = dayOf(startMs).let { it.get(Calendar.YEAR) * 10000 + it.get(Calendar.MONTH) * 100 + it.get(Calendar.DAY_OF_MONTH) }
    }
}
