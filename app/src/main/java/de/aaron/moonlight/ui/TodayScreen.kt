/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import de.aaron.moonlight.R
import de.aaron.moonlight.data.DeviceChecks
import de.aaron.moonlight.data.Session

@Composable
fun TodayScreen(last: Session?, onStart: () -> Unit, onReview: () -> Unit, onMore: () -> Unit, onSetup: () -> Unit = {}) {
    val res = LocalContext.current.resources
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).padding(top = 6.dp)) {
                Text(todayLong(), style = MaterialTheme.typography.titleSmall, color = Dusk.TextSoft)
                Text(stringResource(R.string.today_title), style = MaterialTheme.typography.displaySmall)
            }
            MoreButton(onMore)
        }
        Text(stringResource(R.string.today_text), style = MaterialTheme.typography.bodyLarge, color = Dusk.TextSoft)
        MoonIllustration(290.dp)
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            SlideButton(stringResource(R.string.slide_start), reverse = false, a11yLabel = stringResource(R.string.a11y_start), onComplete = onStart)
        }
        val ctx = LocalContext.current
        var device by remember { mutableStateOf(DeviceChecks.status(ctx)) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { device = DeviceChecks.status(ctx) }
        if (!device.charging && device.batteryPercent < DeviceChecks.BATTERY_HINT) {
            Text(
                stringResource(R.string.check_battery_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = Dusk.TextSoft,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        if (!device.ignoresBatteryOptimizations) {
            DuskCard(Modifier.fillMaxWidth(), light = true) {
                Text(stringResource(R.string.setup_card_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.setup_card_text), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft)
                Spacer(Modifier.height(10.dp))
                WhitePill(stringResource(R.string.setup_open), onClick = onSetup)
            }
        }
        if (last != null) {
            val ev = shownEvents(last)
            DuskCard(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onReview)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(res.lastNightLabel(nightDuration(last)), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
                        Text(
                            if (stillAnalysing(last, ev.size)) {
                                stringResource(R.string.review_analysing_title)
                            } else {
                                stringResource(R.string.today_last_summary, res.eventsWord(ev.size), last.favoriteCount)
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(stringResource(R.string.today_view), style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Filled.ChevronRight, null)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Shield, null, tint = Dusk.TextSoft, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.today_private), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
        }
    }
}
