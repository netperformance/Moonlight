/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.aaron.moonlight.R
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Night
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.Session
import de.aaron.moonlight.data.SessionStore
import kotlinx.coroutines.delay

@Composable
fun ReviewScreen(
    night: Night?,
    onCalendar: () -> Unit,
    onMore: () -> Unit,
    contentPadding: PaddingValues,
    filter: ReviewFilter = ReviewFilter(),
    onFilter: (ReviewFilter) -> Unit = {}
) {
    val player = rememberClipPlayer()
    val res = LocalContext.current.resources
    var showFilter by remember { mutableStateOf(false) }
    var undo by remember { mutableStateOf<Triple<Session, Segment, Event>?>(null) }
    LaunchedEffect(undo) {
        if (undo != null) {
            delay(5000)
            undo = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenHeader(stringResource(R.string.review_kicker), stringResource(R.string.review_title), onMore) }
            if (night == null) {
                item { EmptyState(stringResource(R.string.review_empty_title), stringResource(R.string.review_empty_text)) }
                return@LazyColumn
            }
            val all = night.events()
            val ev = all.map { it.segment to it.event }
            val listed = filter.applyTo(all, { it.segment }, { it.event })
            item {
                DuskCard(Modifier.fillMaxWidth(), light = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(res.nightTitle(night), style = MaterialTheme.typography.titleSmall, color = Dusk.TextSoft, modifier = Modifier.weight(1f))
                        WhitePill(stringResource(R.string.review_other_night), Icons.Filled.CalendarMonth, onClick = onCalendar)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(res.nightHeadline(night, ev.size), style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(res.nightSummary(night, ev.map { it.second }), style = MaterialTheme.typography.bodyLarge, color = Dusk.TextSoft)
                    res.recordingsLine(night)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft, modifier = Modifier.padding(top = 4.dp)) }
                    val pending = night.pendingWork
                    // the count adds nothing while the whole night is still "wird ausgewertet"
                    if (pending > 0 && !stillAnalysing(night, ev.size)) Text(res.getQuantityString(R.plurals.review_pending, pending, pending), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
                }
            }
            items(night.interrupted, key = { "interrupted_${it.id}" }) { s ->
                DuskCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.review_interrupted, clock(s.startedAt), clock(s.endedAt ?: s.startedAt)), style = MaterialTheme.typography.bodyMedium)
                }
            }
            val unsorted = night.unsortedClips()
            if (ev.isEmpty() && unsorted.isEmpty()) {
                item { EmptyState(stringResource(R.string.review_quiet_title), stringResource(R.string.review_quiet_text)) }
            } else if (ev.isNotEmpty()) {
                item { FilterBar(listed.size, ev.size, filter, onOpen = { showFilter = true }, onReset = { onFilter(ReviewFilter()) }) }
                if (listed.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.filter_empty_title), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            WhitePill(stringResource(R.string.filter_empty_reset)) { onFilter(ReviewFilter()) }
                        }
                    }
                }
            }
            // Clips that are still being sorted: one calm placeholder each, replaced by the real
            // events as soon as the analysis has finished. Newest first: on top, above the events.
            if (filter.sort == ReviewSort.NEWEST) pendingClips(night)
            items(listed, key = { it.key }) { item ->
                val (session, seg, e) = item
                val key = item.key
                EventCard(
                    session.id,
                    seg,
                    e,
                    timeMs = item.timeMs,
                    player = player,
                    playKey = key,
                    onFavorite = { SessionStore.updateEvent(session.id, seg.index, e.startOffsetMs) { it.copy(favorite = !it.favorite) } },
                    onDelete = {
                        if (player.playingKey == key) player.stop()
                        deleteEvent(session, seg, e)
                        undo = Triple(session, seg, e)
                    }
                )
            }
            // Clips still being sorted are the newest: at the end when sorted oldest first
            if (night != null && filter.sort != ReviewSort.NEWEST) pendingClips(night)
        }
        if (showFilter && night != null) {
            FilterSheet(night.events().map { it.segment to it.event }, filter, onFilter) { showFilter = false }
        }
        undo?.let { UndoDeleteBar(it, Modifier.align(Alignment.BottomCenter).padding(bottom = contentPadding.calculateBottomPadding() + 10.dp)) { undo = null } }
    }
}

/**
 * Deletes an event: it is hidden everywhere and no longer saved, so the automatic clean-up may
 * remove its night later. [UndoDeleteBar] restores both.
 */
fun deleteEvent(s: Session, seg: Segment, e: Event) = SessionStore.updateEvent(s.id, seg.index, e.startOffsetMs) { it.copy(hidden = true, favorite = false) }

/** "Husten-Ereignis gelöscht · Rückgängig" after deleting an event (review and "Gemerkt") */
@Composable
fun UndoDeleteBar(deleted: Triple<Session, Segment, Event>, modifier: Modifier = Modifier, onDone: () -> Unit) {
    val (s, seg, e) = deleted
    Row(
        modifier.padding(horizontal = 16.dp)
            .fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.review_deleted, stringResource(e.category.label)), color = Dusk.ButtonText, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Box(
            Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp)).clickable {
                SessionStore.updateEvent(s.id, seg.index, e.startOffsetMs) { it.copy(hidden = false, favorite = e.favorite) }
                onDone()
            }.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.undo), color = Dusk.Undo, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.pendingClips(night: Night) =
    items(night.unsortedClips().sortedByDescending { it.second.startMs }, key = { (s, seg) -> "pending_${s.id}_${seg.index}" }) { (_, seg) -> PendingClipCard(seg.startMs) }

/** Placeholder for a clip that is still being analysed: "02:14 Uhr · wird ausgewertet …" */
@Composable
private fun PendingClipCard(timeMs: Long) {
    val res = LocalContext.current.resources
    val alpha = gentlePulse()
    DuskCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White.copy(alpha = alpha)))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.clip_analysing, res.clockUhr(timeMs)), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft)
        }
    }
}

/** Slow breathing alpha for "in progress" dots; constant when the user turned animations off. */
@Composable
private fun gentlePulse(): Float {
    val ctx = LocalContext.current
    val animationsOff = remember {
        android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    if (animationsOff) return 0.7f
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(
        0.35f,
        0.9f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween<Float>(1400),
            androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "alpha"
    )
    return a
}

@Composable
fun EventCard(
    sessionId: String,
    seg: Segment,
    e: Event,
    timeMs: Long,
    player: ClipPlayer,
    playKey: String,
    onFavorite: () -> Unit,
    onDelete: (() -> Unit)?,
    metaOverride: String? = null,
    headerActions: (@Composable () -> Unit)? = null
) {
    val playing = player.playingKey == playKey
    val res = LocalContext.current.resources
    DuskCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(e.category.color))
            Spacer(Modifier.width(8.dp))
            Text(
                metaOverride ?: stringResource(R.string.meta_event, stringResource(e.category.label), res.clockUhr(timeMs), res.secs(e)),
                style = MaterialTheme.typography.bodySmall,
                color = Dusk.TextSoft,
                modifier = Modifier.weight(1f)
            )
            headerActions?.invoke()
        }
        if (e.pending) {
            Spacer(Modifier.height(6.dp))
            e.provisionalText?.let {
                Text(stringResource(R.string.quote, it), style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic, fontSize = 16.sp), color = Dusk.TextSoft)
            }
            Text(
                stringResource(if (e.provisionalText != null) R.string.event_provisional else R.string.event_pending),
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                color = Dusk.TextSoft
            )
        }
        e.text?.let {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.quote, it), style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic, fontSize = 16.sp), color = Dusk.Text)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val playDesc = stringResource(if (playing) R.string.cd_pause else R.string.cd_play)
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White).clickable { player.toggle(playKey, sessionId, seg, e) }
                    .semantics { contentDescription = playDesc },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = Dusk.ButtonText)
            }
            Spacer(Modifier.width(10.dp))
            Waveform(rememberPeaks(sessionId, seg, e), if (playing) player.progress else 0f, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Row(Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0x1FFFFFFF))) {
                val favDesc = stringResource(if (e.favorite) R.string.cd_unsave else R.string.cd_save)
                Box(
                    Modifier.size(44.dp).clickable(onClick = onFavorite)
                        .semantics { contentDescription = favDesc },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (e.favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null, tint = if (e.favorite) Dusk.Pink else Color.White)
                }
                if (onDelete != null) {
                    val delDesc = stringResource(R.string.cd_delete)
                    Box(Modifier.size(44.dp).clickable(onClick = onDelete).semantics { contentDescription = delDesc }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.DeleteOutline, null, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(title: String, text: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Bedtime, null, tint = Dusk.Moon, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft, textAlign = TextAlign.Center)
    }
}
