/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.aaron.moonlight.analysis.Analyzer
import de.aaron.moonlight.audio.RecorderService
import de.aaron.moonlight.audio.RecorderState
import de.aaron.moonlight.audio.SessionRecovery
import de.aaron.moonlight.data.DeviceChecks
import de.aaron.moonlight.data.Prefs
import de.aaron.moonlight.data.Session
import de.aaron.moonlight.data.SessionStore
import de.aaron.moonlight.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(de.aaron.moonlight.data.AppLanguage.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MoonlightTheme { App() } }
    }
}

@Composable
private fun App() {
    val ctx = LocalContext.current
    val st by RecorderState.status.collectAsStateWithLifecycle()
    val version by SessionStore.version.collectAsStateWithLifecycle()
    var sessions by remember { mutableStateOf<List<Session>>(emptyList()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val live = RecorderState.status.value
            if (!live.recording) {
                SessionRecovery.closeInterruptedNights(currentlyRecording = live.sessionId)
                SessionStore.cleanup(Prefs.cleanupDays)
            }
            // Finish anything a killed process left behind (classification + transcription)
            Analyzer.resumePending()
        }
    }
    LaunchedEffect(version) { sessions = withContext(Dispatchers.IO) { SessionStore.list() } }

    // "heute" | "rueckblick" | "gemerkt" | "kalender" | "einstellungen" | "profi"
    var screen by rememberSaveable { mutableStateOf("heute") }
    var nightId by rememberSaveable { mutableStateOf<String?>(null) }
    // Review filter: kept while the app runs (also when switching nights), reset on restart
    var reviewFilter by remember { mutableStateOf(de.aaron.moonlight.ui.ReviewFilter()) }
    var savedFilter by remember { mutableStateOf(de.aaron.moonlight.ui.SAVED_DEFAULT) }
    var prefsVersion by remember { mutableIntStateOf(0) } // Neuzeichnen nach Einstellungen
    val finished = sessions.filter { it.endedAt != null }
    // A night = all recordings started on the same sleep day (starting twice must not hide the first)
    val nights = remember(sessions) { de.aaron.moonlight.data.Night.group(finished) }

    val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res[Manifest.permission.RECORD_AUDIO] == true) {
            RecorderService.start(ctx)
        } else {
            Toast.makeText(ctx, R.string.mic_needed, Toast.LENGTH_LONG).show()
        }
    }
    var startWarning by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun startNow() {
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val notifOk = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (ok && notifOk) {
            RecorderService.start(ctx)
        } else {
            perms.launch(
                buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }.toTypedArray()
            )
        }
    }

    /** Checks battery and storage first; a warning can be skipped with "Trotzdem starten". */
    fun start() {
        val d = DeviceChecks.status(ctx)
        val res = ctx.resources
        startWarning = when {
            d.freeBytes < DeviceChecks.MIN_FREE_BYTES ->
                res.getString(R.string.check_storage_title) to res.getString(R.string.check_storage_text, "%.1f".format(d.freeBytes / 1e9))
            !d.charging && d.batteryPercent < DeviceChecks.BATTERY_WARN ->
                res.getString(R.string.check_battery_low_title) to res.getString(R.string.check_battery_low_text, d.batteryPercent)
            else -> null
        }
        if (startWarning == null) startNow()
    }

    // Only the recording itself takes over the screen. After "stop" the review opens at once;
    // anything still being analysed shows up there as "wird ausgewertet".
    val live = st.recording
    var wasRecording by remember { mutableStateOf(st.recording) }
    LaunchedEffect(st.recording) {
        if (wasRecording && !st.recording) {
            nightId = st.sessionId
            screen = "rueckblick"
        }
        wasRecording = st.recording
    }
    startWarning?.let { (title, text) ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { startWarning = null },
            title = { androidx.compose.material3.Text(title) },
            text = { androidx.compose.material3.Text(text) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    startWarning = null
                    startNow()
                }) {
                    androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.check_start_anyway))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { startWarning = null }) {
                    androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.cancel))
                }
            }
        )
    }
    DuskBackground(dim = live) {
        if (live) {
            // live: the analysis updates RecorderState.events after every classified/transcribed clip;
            // the session file is the fallback (e.g. after the activity was recreated)
            val current = sessions.firstOrNull { it.id == st.sessionId }
            val n = maxOf(st.events, current?.let { shownEvents(it).size } ?: 0)
            // only clips of *this* recording count as "wird ausgewertet" (not older work in the queue)
            val sorting = current?.segments?.any { !it.analyzed } == true
            Box(Modifier.fillMaxSize().safeDrawingPadding()) { RecordingScreen(st, n, sorting) { RecorderService.stop(ctx) } }
            return@DuskBackground
        }
        key(prefsVersion) {
            val tab = when (screen) {
                "heute" -> Tab.HEUTE
                "rueckblick", "kalender" -> Tab.RUECKBLICK
                "gemerkt" -> Tab.GEMERKT
                else -> null
            }
            val barPad = PaddingValues(bottom = if (tab != null) 96.dp else 0.dp)
            if (screen != "heute") {
                BackHandler {
                    screen = when (screen) {
                        "profi" -> "einstellungen"
                        "lizenzen" -> "profi"
                        "zuverlaessig" -> "heute"
                        "kalender" -> "rueckblick"
                        else -> "heute"
                    }
                }
            }
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                when (screen) {
                    "heute" -> Box(Modifier.padding(barPad)) {
                        TodayScreen(
                            nights.firstOrNull(),
                            onStart = ::start,
                            onSetup = { screen = "zuverlaessig" },
                            onReview = {
                                nightId = nights.firstOrNull()?.id
                                screen = "rueckblick"
                            },
                            onMore = { screen = "einstellungen" }
                        )
                    }
                    "rueckblick" -> ReviewScreen(
                        nights.firstOrNull { it.contains(nightId) } ?: nights.firstOrNull(),
                        onCalendar = { screen = "kalender" },
                        onMore = { screen = "einstellungen" },
                        contentPadding = barPad,
                        filter = reviewFilter,
                        onFilter = { reviewFilter = it }
                    )
                    "kalender" -> CalendarScreen(
                        finished,
                        nightId,
                        onOpen = {
                            nightId = it
                            screen = "rueckblick"
                        },
                        onMore = { screen = "einstellungen" },
                        contentPadding = barPad
                    )
                    "gemerkt" -> FavoritesScreen(
                        sessions,
                        onMore = { screen = "einstellungen" },
                        contentPadding = barPad,
                        filter = savedFilter,
                        onFilter = { savedFilter = it }
                    )
                    "einstellungen" -> SettingsScreen(onDone = {
                        prefsVersion++
                        screen = "heute"
                    }, onPro = { screen = "profi" }, onLicenses = { screen = "lizenzen" })
                    "profi" -> ProScreen(onBack = { screen = "einstellungen" }, onLicenses = { screen = "lizenzen" })
                    "lizenzen" -> LicensesScreen(onBack = { screen = "profi" })
                    "zuverlaessig" -> ReliabilityScreen(onBack = { screen = "heute" })
                }
                if (tab != null) {
                    Box(Modifier.align(Alignment.BottomCenter)) {
                        BottomBar(tab) { t ->
                            screen = when (t) {
                                Tab.HEUTE -> "heute"
                                Tab.RUECKBLICK -> {
                                    nightId = null
                                    "rueckblick"
                                }
                                Tab.GEMERKT -> "gemerkt"
                            }
                        }
                    }
                }
            }
        }
    }
}
