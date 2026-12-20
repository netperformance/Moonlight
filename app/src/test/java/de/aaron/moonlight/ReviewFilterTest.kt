/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.ui.ReviewFilter
import de.aaron.moonlight.ui.ReviewSort
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewFilterTest {
    private fun ev(i: Int, c: Category, len: Long, db: Float, text: String? = null, fav: Boolean = false) =
        Segment(i, "s$i.wav", i * 1000L, 9000) to Event(0, len, c, .9f, text = text, favorite = fav, levelDb = db)

    private val all = listOf(
        ev(1, Category.SPRECHEN, 2000, -30f, text = "Hallo"),
        ev(2, Category.MURMELN, 5000, -20f),
        ev(3, Category.HUSTEN, 1000, -10f, fav = true),
        ev(4, Category.SPRECHEN, 3000, -40f)
    )

    /** Newest on top by default (Aaron: oldest on top "ist doch unlogisch") */
    @Test fun defaultShowsAllNewestFirst() {
        assertEquals(listOf(4, 3, 2, 1), ReviewFilter().apply(all).map { it.first.index })
        assertEquals(listOf(1, 2, 3, 4), ReviewFilter(sort = ReviewSort.TIME).apply(all).map { it.first.index })
        assertEquals(0, ReviewFilter().activeCount)
    }

    @Test fun categoriesAreMultiSelect() {
        val f = ReviewFilter(categories = setOf(Category.SPRECHEN, Category.HUSTEN))
        assertEquals(listOf(4, 3, 1), f.apply(all).map { it.first.index })
        assertEquals(1, f.activeCount)
    }

    @Test fun quickFiltersAndSorting() {
        assertEquals(listOf(3), ReviewFilter(onlySaved = true).apply(all).map { it.first.index })
        assertEquals(listOf(4, 3, 2, 1), ReviewFilter(sort = ReviewSort.NEWEST).apply(all).map { it.first.index })
        assertEquals(listOf(2, 4, 1, 3), ReviewFilter(sort = ReviewSort.LENGTH).apply(all).map { it.first.index })
        assertEquals(listOf(3, 2, 1, 4), ReviewFilter(sort = ReviewSort.LOUDNESS).apply(all).map { it.first.index })
    }
}
