/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.aaron.moonlight.R
import de.aaron.moonlight.audio.LiveStatus
import kotlinx.coroutines.delay

@Composable
fun RecordingScreen(st: LiveStatus, eventsSoFar: Int, sortingClips: Boolean = false, onStop: () -> Unit) {
    val activity = LocalContext.current as? Activity
    val res = LocalContext.current.resources
    var lastTouch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dark by remember { mutableStateOf(false) }
    // Bildschirm anlassen, aber nach 20 s abdunkeln; Tippen hellt wieder auf
    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.let { w ->
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                w.attributes = w.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
            }
        }
    }
    LaunchedEffect(lastTouch) {
        dark = false
        delay(20_000)
        dark = true
    }
    LaunchedEffect(dark) {
        activity?.window?.let { w ->
            w.attributes = w.attributes.apply { screenBrightness = if (dark) 0.01f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { lastTouch = System.currentTimeMillis() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(22.dp)).background(Dusk.Light).padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(Dusk.Pink))
            Spacer(Modifier.width(8.dp))
            Text(
                if (st.finishing) stringResource(R.string.rec_finishing) else stringResource(R.string.rec_listening, clock(st.startedAt)),
                style = MaterialTheme.typography.labelLarge,
                color = Dusk.Text
            )
        }
        Spacer(Modifier.height(18.dp))
        MoonIllustration(264.dp)
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.rec_title), style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp))
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.rec_text),
            style = MaterialTheme.typography.bodyLarge,
            color = Dusk.TextSoft,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        liveCountText(res, eventsSoFar)?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = Dusk.Text) }
        if (st.recording) {
            liveActivityText(res, hearing = st.inSegment, sorting = sortingClips)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
            }
        }
        analysisText(res, st)?.takeIf { st.finishing }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
        }
        st.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.weight(1f))
        if (st.recording) {
            SlideButton(stringResource(R.string.slide_stop), reverse = true, a11yLabel = stringResource(R.string.slide_stop), onComplete = onStop)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.rec_stop_hint), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
        }
        Spacer(Modifier.height(12.dp))
    }
}
