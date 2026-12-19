/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/** Checks before a night and the settings that keep the recording alive on aggressive OEM ROMs. */
object DeviceChecks {
    const val MIN_FREE_BYTES = 1_000_000_000L
    const val BATTERY_HINT = 50
    const val BATTERY_WARN = 15

    data class Status(val batteryPercent: Int, val charging: Boolean, val freeBytes: Long, val ignoresBatteryOptimizations: Boolean)

    fun status(ctx: Context): Status {
        val b = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val plugged = (b?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        return Status(
            batteryPercent = if (level < 0) 100 else level * 100 / scale,
            charging = plugged,
            freeBytes = ctx.filesDir.usableSpace,
            ignoresBatteryOptimizations = pm.isIgnoringBatteryOptimizations(ctx.packageName)
        )
    }

    val isXiaomi: Boolean get() = Build.MANUFACTURER.equals("Xiaomi", true) || Build.BRAND.lowercase() in setOf("xiaomi", "redmi", "poco")

    /** System dialog "allow to run in background without restrictions" */
    fun batteryOptimizationIntent(ctx: Context) =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))

    /** Xiaomi/HyperOS autostart page; falls back to the app's system settings. */
    fun autostartIntents(ctx: Context): List<Intent> = listOfNotNull(
        if (isXiaomi) Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")) else null,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    )

    /** Starts the first intent that resolves; returns false if none worked. */
    fun startFirst(ctx: Context, intents: List<Intent>): Boolean {
        for (i in intents) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: Exception) {
            }
        }
        return false
    }
}
