/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import androidx.test.core.app.ApplicationProvider
import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.Session
import de.aaron.moonlight.ui.liveCountText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-rDE")
class LiveCountTest {
    private val res get() = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    private fun session(vararg cats: Category, hidden: Int = -1) = Session(
        "n",
        0,
        null,
        10f,
        listOf(Segment(1, "a.wav", 0, 9000, analyzed = true, events = cats.mapIndexed { i, c -> Event(i * 1000L, i * 1000L + 500, c, .9f, hidden = i == hidden) }))
    )

    @Test fun countsOnlyVisibleAndEnabledCategories() {
        val s = session(Category.SPRECHEN, Category.SCHNARCHEN, Category.HUSTEN, Category.SCHNARCHEN, hidden = 2)
        assertEquals(3, s.countShown { true })
        assertEquals(1, s.countShown { it != Category.SCHNARCHEN })
    }

    @Test fun snoringIsHiddenByDefaultOtherCategoriesShown() {
        assertEquals(false, de.aaron.moonlight.data.Prefs.isShown(Category.SCHNARCHEN))
        assertEquals(true, de.aaron.moonlight.data.Prefs.isShown(Category.SPRECHEN))
        assertEquals(true, de.aaron.moonlight.data.Prefs.isShown(Category.HUSTEN))
        val s = session(Category.SPRECHEN, Category.SCHNARCHEN, Category.SCHNARCHEN)
        assertEquals(1, s.countShown(de.aaron.moonlight.data.Prefs::isShown))
    }

    @Test fun exportFileNameIsReadableAndSafe() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ms = java.util.Calendar.getInstance().apply { set(2026, 11, 19, 11, 59, 0) }.timeInMillis
        assertEquals("Moonlight_2026-12-19_1159_Gesprochen", de.aaron.moonlight.data.ClipExport.baseName(ctx, ms, Category.SPRECHEN))
        assertEquals("Moonlight_2026-12-19_1159_Geräusch", de.aaron.moonlight.data.ClipExport.baseName(ctx, ms, Category.SONSTIGES))
    }

    @Test fun friendlyGermanTexts() {
        assertEquals("Noch keine Ereignisse", liveCountText(res, 0))
        assertEquals("Bisher: 1 Ereignis", liveCountText(res, 1))
        assertEquals("Bisher: 7 Ereignisse", liveCountText(res, 7))
    }
}
