/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import android.content.Context
import de.aaron.moonlight.MoonlightApp

object Prefs {
    private val sp get() = MoonlightApp.appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var sensitivityDb: Float
        get() = sp.getFloat("sensitivity", 10f)
        set(v) {
            sp.edit().putFloat("sensitivity", v).apply()
        }

    /** Absoluter Pfad eines importierten Modells, null = mitgeliefertes Standardmodell */
    var customModelPath: String?
        get() = sp.getString("model_path", null)
        set(v) {
            sp.edit().putString("model_path", v).apply()
        }

    var recordSpeech: Boolean
        get() = sp.getBoolean("show_speech", true)
        set(v) {
            sp.edit().putBoolean("show_speech", v).apply()
        }

    /** Snoring is not recorded by default (switch on in the settings); a saved choice is kept. */
    var recordSnore: Boolean
        get() = sp.getBoolean("show_snore", false)
        set(v) {
            sp.edit().putBoolean("show_snore", v).apply()
        }
    var recordCough: Boolean
        get() = sp.getBoolean("show_cough", true)
        set(v) {
            sp.edit().putBoolean("show_cough", v).apply()
        }

    /** Alte Nächte aufräumen nach X Tagen, 0 = nie */
    var cleanupDays: Int
        get() = sp.getInt("cleanup_days", 30)
        set(v) {
            sp.edit().putInt("cleanup_days", v).apply()
        }

    /**
     * Whether events of this category are recorded (stored). Switched-off categories are still
     * detected – so snoring is not mistaken for speech – but the event and, if nothing else is in
     * the clip, its audio are discarded. Already stored events are never deleted by this.
     */
    fun isRecorded(c: Category) = when (c) {
        Category.SPRECHEN, Category.MURMELN -> recordSpeech
        Category.SCHNARCHEN -> recordSnore
        Category.HUSTEN, Category.NIESEN -> recordCough
        Category.SONSTIGES -> true
    }
}
