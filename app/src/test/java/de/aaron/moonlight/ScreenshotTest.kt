/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import de.aaron.moonlight.audio.LiveStatus
import de.aaron.moonlight.audio.WavIO
import de.aaron.moonlight.data.*
import de.aaron.moonlight.ui.*
import java.io.File
import java.util.Calendar
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the German screens on the PC (Robolectric) as PNG into app/build/outputs/roborazzi */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "de-rDE-w390dp-h844dp-xxhdpi")
class ScreenshotTest : ScreenshotBase(english = false)

/** The same screens in English (file names start with "en_") */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w390dp-h844dp-xxhdpi")
class ScreenshotEnTest : ScreenshotBase(english = true)

abstract class ScreenshotBase(private val english: Boolean) {
    @get:Rule val rule = createComposeRule()
    private lateinit var sessions: List<Session>

    @Before fun data() {
        SessionStore.root.deleteRecursively()
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, -1)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 4)
        }
        val start = cal.timeInMillis
        val s = SessionStore.create(10f)
        val texts = if (english) {
            listOf("No, the cat has to stay outside", null, "But I already got the keys", null, null, "Tomorrow we're going to the sea")
        } else {
            listOf("Nein, die Katze soll draußen bleiben", null, "Ich hab doch die Schlüssel schon geholt", null, null, "Morgen fahren wir ans Meer")
        }
        val cats = listOf(
            Category.SPRECHEN, Category.SCHNARCHEN, Category.SPRECHEN, Category.MURMELN, Category.HUSTEN, Category.SPRECHEN,
            Category.MURMELN, Category.SCHNARCHEN, Category.NIESEN, Category.MURMELN, Category.HUSTEN
        )
        val r = Random(3)
        cats.forEachIndexed { i, c ->
            val name = "seg_${i + 1}.wav"
            val pcm = ShortArray(16000 * 9) { k -> (sin(k * 0.05) * 9000 * (0.3 + r.nextDouble()) * sin(k / 16000.0 * 1.3).let { it * it }).toInt().toShort() }
            WavIO.write(File(SessionStore.dir(s.id), name), pcm)
            SessionStore.addSegment(
                s.id,
                Segment(
                    i + 1,
                    name,
                    start + i * 2_400_000L,
                    9000,
                    analyzed = true,
                    category = c,
                    events = listOf(
                        Event(
                            1000,
                            1000 + 2000L + i * 600,
                            c,
                            0.9f,
                            text = if (c == Category.SPRECHEN) texts[i % texts.size] else null,
                            favorite = i == 0 || i == 5
                        )
                    )
                )
            )
        }
        SessionStore.update(s.id) { it.copy(startedAt = start, endedAt = start + (7 * 60 + 12) * 60_000L) }
        sessions = SessionStore.list()
    }

    private fun shot(name: String, dim: Boolean = false, bar: Tab? = null, content: @Composable () -> Unit) {
        rule.setContent {
            MoonlightTheme {
                DuskBackground(dim) {
                    Box(Modifier.fillMaxSize().padding(top = 24.dp)) {
                        content()
                        if (bar != null) Box(Modifier.align(Alignment.BottomCenter)) { BottomBar(bar) {} }
                    }
                }
            }
        }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/${prefix}$name.png")
    }

    private val pad = PaddingValues(bottom = 96.dp)
    private val prefix get() = if (english) "en_" else ""

    @Test fun heute() = shot("1_heute", bar = Tab.HEUTE) { Box(Modifier.padding(pad)) { TodayScreen(Night(listOf(sessions.first())), {}, {}, {}) } }

    @Test fun aufnahme() = shot("2_aufnahme", dim = true) {
        RecordingScreen(LiveStatus(recording = true, startedAt = sessions.first().startedAt, segments = 3), 3) {}
    }

    @Test fun rueckblick() = shot("3_rueckblick", bar = Tab.RUECKBLICK) { ReviewScreen(Night(listOf(sessions.first())), {}, {}, pad) }

    @Test fun rueckblickGefiltert() = shot("3b_rueckblick_filter", bar = Tab.RUECKBLICK) {
        ReviewScreen(Night(listOf(sessions.first())), {}, {}, pad, filter = ReviewFilter(categories = setOf(Category.SPRECHEN), onlySaved = true))
    }

    /** A short night right after "stop": nothing sorted yet, one clip still being analysed */
    @Test fun rueckblickAuswertung() = shot("3d_rueckblick_auswertung", bar = Tab.RUECKBLICK) {
        val t = sessions.first().startedAt
        val waiting = sessions.first().copy(
            endedAt = t + 40_000,
            segments = listOf(Segment(1, "seg_1.wav", t + 5_000, 9_000, analyzed = false), Segment(2, "seg_2.wav", t + 25_000, 9_000, analyzed = false))
        )
        ReviewScreen(Night(listOf(waiting)), {}, {}, pad)
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test
    fun filterBlatt() {
        rule.setContent {
            MoonlightTheme {
                DuskBackground {
                    FilterSheet(shownEvents(sessions.first()), ReviewFilter(categories = setOf(Category.SPRECHEN, Category.MURMELN)), {}, onDismiss = {})
                }
            }
        }
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/outputs/roborazzi/${prefix}3c_filter_blatt.png")
    }

    @Test fun kalender() = shot("4_kalender", bar = Tab.RUECKBLICK) { CalendarScreen(sessions, sessions.first().id, {}, {}, pad) }

    @Test fun gemerkt() = shot("5_gemerkt", bar = Tab.GEMERKT) { FavoritesScreen(sessions, {}, pad) }

    @Test fun gemerktGefiltert() = shot("5b_gemerkt_filter", bar = Tab.GEMERKT) {
        FavoritesScreen(sessions, {}, pad, filter = ReviewFilter(categories = setOf(Category.SPRECHEN), sort = ReviewSort.LENGTH))
    }

    // Taller screen so the whole settings page (incl. the language card) is on one image
    @Config(qualifiers = "+h1500dp")
    @Test
    fun einstellungen() = shot("6_einstellungen") { SettingsScreen({}, {}) }

    @Test fun profi() = shot("7_profi") { ProScreen({}, {}) }

    @Test fun lizenzen() = shot("8_lizenzen") { LicensesScreen {} }

    @Test fun zuverlaessig() = shot("9_zuverlaessig") { ReliabilityScreen {} }
}
