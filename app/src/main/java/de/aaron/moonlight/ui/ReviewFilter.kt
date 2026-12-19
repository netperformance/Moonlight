/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment

/** Sort order of the review list */
enum class ReviewSort { TIME, LENGTH, LOUDNESS }

/**
 * Filter of the review list. Kept for the app session (also when switching nights), reset on restart.
 * [categories] empty = all categories.
 */
data class ReviewFilter(
    val categories: Set<Category> = emptySet(),
    val onlyText: Boolean = false,
    val onlySaved: Boolean = false,
    val sort: ReviewSort = ReviewSort.TIME
) {
    /** Number of active filter criteria (for the badge on the Filter button; sorting excluded) */
    val activeCount: Int get() = (if (categories.isEmpty()) 0 else 1) + (if (onlyText) 1 else 0) + (if (onlySaved) 1 else 0)

    val isDefault: Boolean get() = this == ReviewFilter()

    fun apply(events: List<Pair<Segment, Event>>): List<Pair<Segment, Event>> {
        val kept = events.filter { (_, e) ->
            (categories.isEmpty() || e.category in categories) &&
                (!onlyText || !e.text.isNullOrBlank()) &&
                (!onlySaved || e.favorite)
        }
        return when (sort) {
            ReviewSort.TIME -> kept.sortedBy { it.first.startMs + it.second.startOffsetMs }
            ReviewSort.LENGTH -> kept.sortedByDescending { it.second.endOffsetMs - it.second.startOffsetMs }
            ReviewSort.LOUDNESS -> kept.sortedByDescending { it.second.levelDb ?: -100f }
        }
    }
}
