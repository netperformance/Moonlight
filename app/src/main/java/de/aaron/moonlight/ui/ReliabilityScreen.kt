/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import de.aaron.moonlight.R
import de.aaron.moonlight.data.DeviceChecks

/** One-time setup so HyperOS/MIUI and other OEM ROMs do not kill the recording at night. */
@Composable
fun ReliabilityScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var status by remember { mutableStateOf(DeviceChecks.status(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = DeviceChecks.status(ctx) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(stringResource(R.string.setup_kicker), stringResource(R.string.setup_title), null, trailing = {
            WhitePill(stringResource(R.string.done), onClick = onBack)
        })
        Step(R.string.setup_step1_title, R.string.setup_step1_text) {
            if (status.ignoresBatteryOptimizations) {
                Text(stringResource(R.string.setup_step1_done), style = MaterialTheme.typography.labelLarge)
            } else {
                WhitePill(stringResource(R.string.setup_open_settings)) {
                    DeviceChecks.startFirst(ctx, listOf(DeviceChecks.batteryOptimizationIntent(ctx)))
                }
            }
        }
        Step(R.string.setup_step2_title, R.string.setup_step2_text) {
            WhitePill(stringResource(R.string.setup_open_settings)) { DeviceChecks.startFirst(ctx, DeviceChecks.autostartIntents(ctx)) }
        }
        if (DeviceChecks.isXiaomi) Step(R.string.setup_step3_title, R.string.setup_step3_text) {}
    }
}

@Composable
private fun Step(title: Int, text: Int, action: @Composable () -> Unit) {
    DuskCard(Modifier.fillMaxWidth()) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft)
        Spacer(Modifier.height(10.dp))
        action()
    }
}
