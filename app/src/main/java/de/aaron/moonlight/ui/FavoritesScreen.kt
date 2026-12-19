/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.aaron.moonlight.R
import de.aaron.moonlight.data.Session
import de.aaron.moonlight.data.SessionStore

@Composable
fun FavoritesScreen(sessions: List<Session>, onMore: () -> Unit, contentPadding: PaddingValues) {
    val player = rememberClipPlayer()
    val res = LocalContext.current.resources
    val groups = sessions.mapNotNull { s ->
        val fav = s.visibleEvents().filter { it.second.favorite }
        if (fav.isEmpty()) null else s to fav
    }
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
        item { ScreenHeader(stringResource(R.string.saved_kicker), stringResource(R.string.saved_title), onMore) }
        item {
            Text(
                stringResource(R.string.saved_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = Dusk.TextSoft
            )
        }
        if (groups.isEmpty()) item { EmptyState(stringResource(R.string.saved_empty_title), stringResource(R.string.saved_empty_text)) }
        groups.forEach { (s, evs) ->
            item(key = "h_${s.id}") { Text(res.nightTitle(s), style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), modifier = Modifier.padding(top = 6.dp)) }
            items(evs, key = { "${s.id}_${it.first.index}_${it.second.startOffsetMs}" }) { (seg, e) ->
                EventCard(
                    s.id, seg, e, seg.startMs + e.startOffsetMs, player, "${s.id}/${seg.index}/${e.startOffsetMs}",
                    onFavorite = { SessionStore.updateEvent(s.id, seg.index, e.startOffsetMs) { it.copy(favorite = false) } },
                    onDelete = null, metaOverride = stringResource(R.string.meta_dot, stringResource(e.category.pastTense), res.clockUhr(seg.startMs + e.startOffsetMs))
                )
            }
        }
    }
}
