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

    var showSpeech: Boolean
        get() = sp.getBoolean("show_speech", true)
        set(v) {
            sp.edit().putBoolean("show_speech", v).apply()
        }

    /**
     * Snoring is still detected (so it is not mistaken for speech or noise) but hidden by default;
     * the user can switch it on in the settings. An explicitly saved value is kept.
     */
    var showSnore: Boolean
        get() = sp.getBoolean("show_snore", false)
        set(v) {
            sp.edit().putBoolean("show_snore", v).apply()
        }
    var showCough: Boolean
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

    fun isShown(c: Category) = when (c) {
        Category.SPRECHEN, Category.MURMELN -> showSpeech
        Category.SCHNARCHEN -> showSnore
        Category.HUSTEN, Category.NIESEN -> showCough
        Category.SONSTIGES -> true
    }
}
