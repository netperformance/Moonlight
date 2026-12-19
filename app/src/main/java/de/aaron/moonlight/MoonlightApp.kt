/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import de.aaron.moonlight.data.AppLanguage

class MoonlightApp : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = AppLanguage.wrap(applicationContext)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REC, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
        )
    }

    companion object {
        const val CHANNEL_REC = "recording"

        /** Start of this process; nights started before it cannot still be recording. */
        val processStartMs = System.currentTimeMillis()
        lateinit var appContext: Context
            private set

        /** Android 8–12: re-apply the app language after it was changed in the settings */
        fun relocalize() {
            appContext = AppLanguage.wrap(appContext.applicationContext)
        }
    }
}
