/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import de.aaron.moonlight.analysis.Hallucination
import de.aaron.moonlight.data.AppLanguage
import de.aaron.moonlight.data.AppLanguage.App
import de.aaron.moonlight.data.AppLanguage.Speech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageTest {
    @Test fun spokenLanguageFollowsTheAppLanguage() {
        assertEquals(Speech.GERMAN, AppLanguage.defaultSpeech(App.GERMAN, "en"))
        assertEquals(Speech.ENGLISH, AppLanguage.defaultSpeech(App.ENGLISH, "de"))
    }

    @Test fun systemLanguageDecidesWhenTheAppFollowsThePhone() {
        assertEquals(Speech.GERMAN, AppLanguage.defaultSpeech(App.SYSTEM, "de"))
        assertEquals(Speech.ENGLISH, AppLanguage.defaultSpeech(App.SYSTEM, "en"))
        // English texts, but the sleeper may speak French: let Whisper detect it
        assertEquals(Speech.AUTO, AppLanguage.defaultSpeech(App.SYSTEM, "fr"))
    }

    @Test fun whisperPhantasiesAreRejectedInBothLanguages() {
        listOf(
            "Untertitel im Auftrag des ZDF, 2021",
            "Vielen Dank fürs Zuschauen!",
            "Thanks for watching!",
            "Thank you for watching.",
            "Please subscribe to my channel.",
            "Subtitles by the Amara.org community",
            "you",
            "You.",
            "...",
            "♪"
        ).forEach { assertTrue(it, Hallucination.matches(it)) }
    }

    @Test fun realSleepTalkIsKept() {
        listOf(
            "Nein, die Katze soll draußen bleiben",
            "Where are you going?",
            "Thank you, Mum",
            "Morgen fahren wir ans Meer"
        ).forEach { assertFalse(it, Hallucination.matches(it)) }
    }
}
