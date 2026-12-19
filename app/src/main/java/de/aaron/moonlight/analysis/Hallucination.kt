/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

/**
 * Texts Whisper typically invents on silence or noise (it was trained on subtitled videos).
 * Such a text is not kept; the event then counts as mumbling.
 */
object Hallucination {
    /** Phrases inside a short text (German and English) */
    private val PHRASES = listOf(
        // German
        "untertitel",
        "vielen dank fürs zuschauen",
        "vielen dank für's zuschauen",
        "danke fürs zuschauen",
        "bis zum nächsten mal",
        "abonnieren",
        "zdf",
        // English
        "thanks for watching",
        "thank you for watching",
        "thank you so much for watching",
        "please subscribe",
        "like and subscribe",
        "subscribe to my channel",
        "subtitles by",
        "captions by",
        "transcribed by",
        "see you in the next video",
        "see you next time",
        // both
        "amara.org",
        "copyright"
    )

    /** Whole texts that Whisper produces on silence (compared without punctuation) */
    private val WHOLE = setOf("you", "bye", "uh", "um", "hmm", "mhm", "hm", "äh", "ähm")

    fun matches(text: String): Boolean {
        val l = text.lowercase().trim()
        if (l.matches(Regex("[\\p{Punct}\\s♪*]*"))) return true
        if (l.replace(Regex("[\\p{Punct}\\s]+"), " ").trim() in WHOLE) return true
        return PHRASES.any { l.contains(it) } && l.length < 80
    }
}
