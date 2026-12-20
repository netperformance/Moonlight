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

/** All saved moments that were not deleted, as (recording, clip, event) */
fun savedMoments(sessions: List<Session>): List<Triple<Session, Segment, Event>> =
    sessions.flatMap { s -> shownEvents(s).filter { it.second.favorite }.map { Triple(s, it.first, it.second) } }

/** Default of the "Gemerkt" filter: newest moments first, like the review */
val SAVED_DEFAULT = ReviewFilter()

/** Sort orders offered in the review and in "Gemerkt" (first = default) */
val SORTS = listOf(
    ReviewSort.NEWEST to R.string.sort_newest,
    ReviewSort.TIME to R.string.sort_oldest,
    ReviewSort.LENGTH to R.string.sort_length,
    ReviewSort.LOUDNESS to R.string.sort_loudness
)

@Composable
fun FavoritesScreen(
    sessions: List<Session>,
    onMore: () -> Unit,
    contentPadding: PaddingValues,
    filter: ReviewFilter = ReviewFilter(),
    onFilter: (ReviewFilter) -> Unit = {}
) {
    var showFilter by remember { mutableStateOf(false) }
    val player = rememberClipPlayer()
    val res = LocalContext.current.resources
    var message by remember { mutableStateOf<String?>(null) }
    var undo by remember { mutableStateOf<Triple<Session, Segment, Event>?>(null) }
    LaunchedEffect(undo) {
        if (undo != null) {
            delay(5000)
            undo = null
        }
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(3500)
            message = null
        }
    }
    // all saved moments (only enabled categories), as (night, segment, event)
    val all = savedMoments(sessions)
    val listed = filter.applyTo(all, { it.second }, { it.third })
    // by date: grouped per night; by length/loudness: one flat list with the date in the meta line
    val byDate = filter.sort == ReviewSort.NEWEST || filter.sort == ReviewSort.TIME
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenHeader(stringResource(R.string.saved_kicker), stringResource(R.string.saved_title), onMore) }
            item { Text(stringResource(R.string.saved_hint), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft) }
            if (all.isEmpty()) {
                item { EmptyState(stringResource(R.string.saved_empty_title), stringResource(R.string.saved_empty_text)) }
            } else {
                item {
                    FilterBar(
                        listed.size,
                        all.size,
                        filter,
                        onOpen = { showFilter = true },
                        onReset = { onFilter(SAVED_DEFAULT) },
                        default = SAVED_DEFAULT,
                        allText = R.plurals.saved_filter_all,
                        someText = R.plurals.saved_filter_some
                    )
                }
                if (listed.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.filter_empty_title), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            WhitePill(stringResource(R.string.filter_empty_reset)) { onFilter(SAVED_DEFAULT) }
                        }
                    }
                }
            }
            var lastNight: String? = null
            listed.forEach { (s, seg, e) ->
                val nightKey = de.aaron.moonlight.data.Night.dayKey(s.startedAt).toString()
                if (byDate && nightKey != lastNight) {
                    lastNight = nightKey
                    item(key = "h_$nightKey") {
                        Text(res.nightTitle(s), style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), modifier = Modifier.padding(top = 6.dp))
                    }
                }
                item(key = "${s.id}_${seg.index}_${e.startOffsetMs}") {
                    val time = res.clockUhr(seg.startMs + e.startOffsetMs)
                    val meta = if (byDate) time else res.nightTitle(s) + " · " + time
                    EventCard(
                        s.id, seg, e, seg.startMs + e.startOffsetMs, player, "${s.id}/${seg.index}/${e.startOffsetMs}",
                        onFavorite = { SessionStore.updateEvent(s.id, seg.index, e.startOffsetMs) { it.copy(favorite = false) } },
                        // same heart + bin block as in the review; deleting hides it everywhere (with undo)
                        onDelete = {
                            val key = "${s.id}/${seg.index}/${e.startOffsetMs}"
                            if (player.playingKey == key) player.stop()
                            deleteEvent(s, seg, e)
                            message = null
                            undo = Triple(s, seg, e)
                        },
                        metaOverride = stringResource(R.string.meta_dot, stringResource(e.category.pastTense), meta),
                        headerActions = { MomentActions(s.id, seg, e) { message = it } }
                    )
                }
            }
        }
        if (showFilter) {
            FilterSheet(all.map { it.second to it.third }, filter, onFilter, showSavedToggle = false, sorts = SORTS) { showFilter = false }
        }
        undo?.let { UndoDeleteBar(it, Modifier.align(Alignment.BottomCenter).padding(bottom = contentPadding.calculateBottomPadding() + 10.dp)) { undo = null } }
        message?.takeIf { undo == null }?.let {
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
