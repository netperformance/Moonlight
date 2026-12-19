/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import de.aaron.moonlight.R
import de.aaron.moonlight.data.ClipExport
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.Session
import de.aaron.moonlight.data.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FavoritesScreen(sessions: List<Session>, onMore: () -> Unit, contentPadding: PaddingValues) {
    val player = rememberClipPlayer()
    val res = LocalContext.current.resources
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message) {
        if (message != null) {
            delay(3500)
            message = null
        }
    }
    val groups = sessions.mapNotNull { s ->
        val fav = s.visibleEvents().filter { it.second.favorite }
        if (fav.isEmpty()) null else s to fav
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenHeader(stringResource(R.string.saved_kicker), stringResource(R.string.saved_title), onMore) }
            item { Text(stringResource(R.string.saved_hint), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft) }
            if (groups.isEmpty()) item { EmptyState(stringResource(R.string.saved_empty_title), stringResource(R.string.saved_empty_text)) }
            groups.forEach { (s, evs) ->
                item(key = "h_${s.id}") {
                    Text(res.nightTitle(s), style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), modifier = Modifier.padding(top = 6.dp))
                }
                items(evs, key = { "${s.id}_${it.first.index}_${it.second.startOffsetMs}" }) { (seg, e) ->
                    EventCard(
                        s.id, seg, e, seg.startMs + e.startOffsetMs, player, "${s.id}/${seg.index}/${e.startOffsetMs}",
                        onFavorite = { SessionStore.updateEvent(s.id, seg.index, e.startOffsetMs) { it.copy(favorite = false) } },
                        onDelete = null,
                        metaOverride = stringResource(R.string.meta_dot, stringResource(e.category.pastTense), res.clockUhr(seg.startMs + e.startOffsetMs)),
                        headerActions = { MomentActions(s.id, seg, e) { message = it } }
                    )
                }
            }
        }
        message?.let {
            Text(
                it,
                color = Dusk.ButtonText,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = contentPadding.calculateBottomPadding() + 10.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(horizontal = 18.dp, vertical = 14.dp)
            )
        }
    }
}

/** "Herunterladen" and "Teilen" for one saved moment (top right of its card). */
@Composable
private fun MomentActions(sessionId: String, seg: Segment, e: Event, onMessage: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    fun download() = scope.launch {
        val r = withContext(Dispatchers.IO) { runCatching { ClipExport.download(ctx, sessionId, seg, e) } }
        onMessage(r.fold({ ctx.getString(R.string.saved_to, it) }, { ctx.getString(R.string.save_failed, it.message ?: "") }))
    }
    val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) download() }
    Row {
        SmallIcon(Icons.Outlined.FileDownload, stringResource(R.string.cd_download)) {
            val granted = !ClipExport.needsLegacyPermission ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            if (granted) download() else legacyPermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        SmallIcon(Icons.Outlined.Share, stringResource(R.string.cd_share)) {
            runCatching { ClipExport.share(ctx, sessionId, seg, e) }
                .onFailure { onMessage(ctx.getString(R.string.save_failed, it.message ?: "")) }
        }
    }
}

@Composable
private fun SmallIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}
