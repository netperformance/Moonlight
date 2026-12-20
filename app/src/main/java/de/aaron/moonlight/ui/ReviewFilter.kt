/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment

/** Sort order of the review list */
enum class ReviewSort { TIME, NEWEST, LENGTH, LOUDNESS }

/**
 * Filter of the review list. Kept for the app session (also when switching nights), reset on restart.
 * [categories] empty = all categories.
 */
data class ReviewFilter(
    val categories: Set<Category> = emptySet(),
    val onlySaved: Boolean = false,
    // Newest first, everywhere: what just happened is what you want to see (Aaron, 0.0.8)
    val sort: ReviewSort = ReviewSort.NEWEST
) {
    /** Number of active filter criteria (for the badge on the Filter button; sorting excluded) */
    val activeCount: Int get() = (if (categories.isEmpty()) 0 else 1) + (if (onlySaved) 1 else 0)

    /** True when nothing deviates from [default] (each screen has its own default sort) */
    fun isDefault(default: ReviewFilter = ReviewFilter()): Boolean = this == default

    val isDefault: Boolean get() = isDefault()

    fun apply(events: List<Pair<Segment, Event>>): List<Pair<Segment, Event>> = applyTo(events, { it.first }, { it.second })

    /** Filters and sorts any list whose items carry a segment and an event. */
    fun <T> applyTo(items: List<T>, seg: (T) -> Segment, ev: (T) -> Event): List<T> {
        val kept = items.filter {
            val e = ev(it)
            (categories.isEmpty() || e.category in categories) && (!onlySaved || e.favorite)
        }
        val start = { t: T -> seg(t).startMs + ev(t).startOffsetMs }
        return when (sort) {
            ReviewSort.TIME -> kept.sortedBy(start)
            ReviewSort.NEWEST -> kept.sortedByDescending(start)
            ReviewSort.LENGTH -> kept.sortedByDescending { ev(it).endOffsetMs - ev(it).startOffsetMs }
            ReviewSort.LOUDNESS -> kept.sortedByDescending { ev(it).levelDb ?: -100f }
        }
    }
}
