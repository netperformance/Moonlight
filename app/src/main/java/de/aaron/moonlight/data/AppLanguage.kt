/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Language of the app texts and of the speech recognition.
 *
 * App texts use Android's per-app language: on Android 13+ the choice is stored by the system
 * (it also shows up under Settings → Apps → Moonlight → Language); on older versions it is kept in
 * [Prefs] and applied by wrapping the context in [wrap].
 *
 * The spoken language (for Whisper) is a separate choice: you might use the app in English but
 * talk in your sleep in German. Until it is set explicitly it follows the app language.
 */
object AppLanguage {
    enum class App(val tag: String) { SYSTEM(""), GERMAN("de"), ENGLISH("en") }

    /** Whisper language codes; [AUTO] lets Whisper detect the language of every clip */
    enum class Speech(val code: String) { GERMAN("de"), ENGLISH("en"), AUTO("auto") }

    /** Languages the app has texts for; everything else falls back to English */
    private val SUPPORTED = setOf("de", "en")

    fun app(ctx: Context): App {
        val tag = if (Build.VERSION.SDK_INT >= 33) {
            ctx.getSystemService(LocaleManager::class.java).applicationLocales.takeIf { !it.isEmpty }?.get(0)?.language ?: ""
        } else {
            Prefs.appLanguageTag
        }
        return App.entries.firstOrNull { it.tag == tag } ?: App.SYSTEM
    }

    /** Applies the app language; the activity is recreated so every text changes at once. */
    fun setApp(activity: Activity, choice: App) {
        if (Build.VERSION.SDK_INT >= 33) {
            // The system stores the choice and recreates the activities itself
            activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(choice.tag)
        } else {
            Prefs.appLanguageTag = choice.tag
            de.aaron.moonlight.MoonlightApp.relocalize()
            activity.recreate()
        }
    }

    /** Android 8–12 only: a context whose resources use the chosen language (no-op otherwise). */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = base.getSharedPreferences(Prefs.FILE, Context.MODE_PRIVATE).getString(Prefs.KEY_APP_LANGUAGE, "") ?: ""
        if (tag.isEmpty()) return base
        val cfg = Configuration(base.resources.configuration).apply { setLocales(LocaleList.forLanguageTags(tag)) }
        return base.createConfigurationContext(cfg)
    }

    /** Spoken language as chosen; not chosen yet = like the app language (or auto for other phone languages). */
    fun speech(ctx: Context): Speech {
        Prefs.speechLanguage?.let { c -> Speech.entries.firstOrNull { it.code == c }?.let { return it } }
        return defaultSpeech(app(ctx), systemLanguage())
    }

    /** Pure rule behind [speech] (unit-tested) */
    fun defaultSpeech(app: App, systemLanguage: String): Speech = when (app) {
        App.GERMAN -> Speech.GERMAN
        App.ENGLISH -> Speech.ENGLISH
        App.SYSTEM -> when (systemLanguage) {
            "de" -> Speech.GERMAN
            "en" -> Speech.ENGLISH
            else -> Speech.AUTO // the UI is English then, but the sleeper may speak French, Turkish, …
        }
    }

    fun setSpeech(choice: Speech) {
        Prefs.speechLanguage = choice.code
    }

    /** Whisper code for the next transcription */
    fun whisperCode(ctx: Context): String = speech(ctx).code

    /** The phone's own language, unaffected by the per-app language */
    private fun systemLanguage(): String = Resources.getSystem().configuration.locales[0]?.language ?: Locale.getDefault().language

    fun isSupported(language: String) = language in SUPPORTED
}
