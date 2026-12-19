/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.aaron.moonlight.MainActivity
import de.aaron.moonlight.MoonlightApp
import de.aaron.moonlight.R

/**
 * After a phone restart during a night: Android does not allow starting a microphone service from
 * the background, so the night is closed as "interrupted" and the user gets a notification.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        Thread {
            try {
                if (SessionRecovery.closeInterruptedNights(currentlyRecording = null) > 0) notify(context)
            } finally {
                pending.finish()
            }
        }.start()
    }

    private fun notify(ctx: Context) {
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(ctx, MoonlightApp.CHANNEL_REC)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(ctx.getString(R.string.boot_title))
            .setContentText(ctx.getString(R.string.boot_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { ctx.getSystemService(NotificationManager::class.java).notify(43, n) }
    }
}
