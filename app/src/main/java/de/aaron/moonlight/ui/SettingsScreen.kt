/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.aaron.moonlight.R
import de.aaron.moonlight.analysis.WhisperEngine
import de.aaron.moonlight.audio.RecorderState
import de.aaron.moonlight.data.AppLanguage
import de.aaron.moonlight.data.ClipExport
import de.aaron.moonlight.data.DiagnoseExport
import de.aaron.moonlight.data.Prefs
import de.aaron.moonlight.data.SessionStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Sensitivity presets: label and dB above the noise floor */
private val LEVELS = listOf(R.string.sens_relaxed to 14f, R.string.sens_normal to 10f, R.string.sens_precise to 6f)

/** Clean-up presets in days (0 = never) */
private val CLEANUP = listOf(R.string.cleanup_7 to 7, R.string.cleanup_30 to 30, R.string.cleanup_never to 0)

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0x1FFFFFFF)).padding(4.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (on) Color.White else Color.Transparent).clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(o, color = if (on) Dusk.ButtonText else Dusk.Text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun ToggleRow(@StringRes label: Int, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!value) }, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Dusk.Plum,
                checkedTrackColor = Color.White,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0x33FFFFFF),
                uncheckedBorderColor = Color(0x55FFFFFF)
            )
        )
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Dusk.Card).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, null, tint = Color.White)
    }
}

@Composable
fun SettingsScreen(onDone: () -> Unit, onPro: () -> Unit, onLicenses: () -> Unit = {}) {
    val ctx = LocalContext.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?" }
    var level by remember { mutableIntStateOf(LEVELS.indexOfFirst { it.second == Prefs.sensitivityDb }.takeIf { it >= 0 } ?: 1) }
    var speech by remember { mutableStateOf(Prefs.recordSpeech) }
    var snore by remember { mutableStateOf(Prefs.recordSnore) }
    var cough by remember { mutableStateOf(Prefs.recordCough) }
    var clean by remember { mutableIntStateOf(CLEANUP.indexOfFirst { it.second == Prefs.cleanupDays }.takeIf { it >= 0 } ?: 1) }
    var used by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { used = withContext(Dispatchers.IO) { SessionStore.usedBytes() } }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(stringResource(R.string.settings_kicker), stringResource(R.string.settings_title), null, trailing = {
            WhitePill(stringResource(R.string.done), onClick = onDone)
        })
        DuskCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.sens_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Segmented(LEVELS.map { stringResource(it.first) }, level) {
                level = it
                Prefs.sensitivityDb = LEVELS[it].second
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.sens_hint), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
        }
        DuskCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.show_title), style = MaterialTheme.typography.titleMedium)
            ToggleRow(R.string.show_speech, speech) {
                speech = it
                Prefs.recordSpeech = it
            }
            ToggleRow(R.string.show_snore, snore) {
                snore = it
                Prefs.recordSnore = it
            }
            ToggleRow(R.string.show_cough, cough) {
                cough = it
                Prefs.recordCough = it
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.record_hint), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
        }
        DuskCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.cleanup_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Segmented(CLEANUP.map { stringResource(it.first) }, clean) {
                clean = it
                Prefs.cleanupDays = CLEANUP[it].second
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.cleanup_hint, "%.2f".format(used / 1e9)),
                style = MaterialTheme.typography.bodySmall,
                color = Dusk.TextSoft
            )
        }
        LanguageCard()
        LinkRow(stringResource(R.string.pro_link), onPro)
        // License / author note – tap opens "Open-Source-Lizenzen"
        Text(
            stringResource(R.string.license_footer, version),
            style = MaterialTheme.typography.bodySmall,
            color = Dusk.TextSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onLicenses).padding(vertical = 12.dp)
        )
    }
}

/** App language (texts) and spoken language (transcription) */
@Composable
private fun LanguageCard() {
    val ctx = LocalContext.current
    val app = remember { AppLanguage.app(ctx) }
    var speech by remember { mutableStateOf(AppLanguage.speech(ctx)) }
    val appOptions = listOf(AppLanguage.App.SYSTEM, AppLanguage.App.GERMAN, AppLanguage.App.ENGLISH)
    val speechOptions = listOf(AppLanguage.Speech.GERMAN, AppLanguage.Speech.ENGLISH, AppLanguage.Speech.AUTO)
    DuskCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.lang_app_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Segmented(
            listOf(stringResource(R.string.lang_system), stringResource(R.string.lang_german), stringResource(R.string.lang_english)),
            appOptions.indexOf(app)
        ) { i ->
            val activity = ctx as? Activity
            if (activity != null && appOptions[i] != app) AppLanguage.setApp(activity, appOptions[i])
        }
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.lang_speech_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Segmented(
            listOf(stringResource(R.string.lang_german), stringResource(R.string.lang_english), stringResource(R.string.lang_auto)),
            speechOptions.indexOf(speech)
        ) { i ->
            speech = speechOptions[i]
            AppLanguage.setSpeech(speechOptions[i])
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.lang_speech_hint), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
    }
}

/** "Für Profis": about/attribution, diagnostics export, custom model import. */
@Composable
fun ProScreen(onBack: () -> Unit, onLicenses: () -> Unit) {
    val ctx = LocalContext.current
    val st by RecorderState.status.collectAsStateWithLifecycle()
    val busy = st.recording || st.finishing
    var modelName by remember { mutableStateOf(WhisperEngine.currentModelName()) }
    var importing by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?" }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            val msg = withContext(Dispatchers.IO) { importModel(ctx, uri) }
            importing = false
            modelName = WhisperEngine.currentModelName()
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(stringResource(R.string.pro_kicker), stringResource(R.string.pro_title), null, trailing = {
            WhitePill(stringResource(R.string.back), onClick = onBack)
        })
        DuskCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft)
            Text(stringResource(R.string.about_by), style = MaterialTheme.typography.bodyLarge)
            // Opens the browser via ACTION_VIEW – the app itself has no internet permission.
            Text(
                stringResource(R.string.author_site),
                style = MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.Underline),
                modifier = Modifier.clickable {
                    try {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ctx.getString(R.string.author_url))))
                    } catch (_: ActivityNotFoundException) {
                    }
                }.padding(vertical = 6.dp)
            )
            Text(stringResource(R.string.about_open_source), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.about_tech, modelName), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
        }
        LinkRow(stringResource(R.string.about_licenses), onLicenses)
        DuskCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.diag_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.diag_text), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Export = save the ZIP to Downloads/Moonlight; Share = Android share sheet
                for (share in listOf(false, true)) {
                    WhitePill(
                        stringResource(
                            if (exporting) {
                                R.string.diag_packing
                            } else if (share) {
                                R.string.diag_share
                            } else {
                                R.string.diag_export
                            }
                        )
                    ) {
                        if (exporting) return@WhitePill
                        exporting = true
                        scope.launch {
                            val r = withContext(Dispatchers.IO) {
                                runCatching {
                                    val zip = DiagnoseExport.buildZip(ctx, emptyList())
                                    // Android 8/9 would need a storage permission: use the share sheet there
                                    val save = !share && !ClipExport.needsLegacyPermission
                                    val msg = if (save) ctx.getString(R.string.saved_to, ClipExport.saveToDownloads(ctx, zip, "application/zip")) else null
                                    msg to zip
                                }
                            }
                            exporting = false
                            r.onSuccess { (msg, zip) ->
                                if (msg == null) DiagnoseExport.share(ctx, zip) else Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                            }.onFailure { Toast.makeText(ctx, ctx.getString(R.string.diag_failed, it.message ?: ""), Toast.LENGTH_LONG).show() }
                        }
                    }
                }
            }
        }
        DuskCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.model_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.model_text), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WhitePill(stringResource(if (importing) R.string.model_importing else R.string.model_import)) {
                    if (!importing && !busy) importLauncher.launch(arrayOf("*/*"))
                }
                if (Prefs.customModelPath != null) {
                    WhitePill(stringResource(R.string.model_reset)) {
                        if (!busy) {
                            Prefs.customModelPath?.let { File(it).delete() }
                            Prefs.customModelPath = null
                            modelName = WhisperEngine.currentModelName()
                        }
                    }
                }
            }
        }
    }
}
