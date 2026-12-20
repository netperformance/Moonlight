/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.aaron.moonlight.R
import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Night
import de.aaron.moonlight.data.Session
import java.util.Calendar

private fun dayKey(c: Calendar) = c.get(Calendar.YEAR) * 10000 + c.get(Calendar.MONTH) * 100 + c.get(Calendar.DAY_OF_MONTH) // same key as Night.dayKey

@Composable
fun CalendarScreen(sessions: List<Session>, selectedId: String?, onOpen: (String) -> Unit, onMore: () -> Unit, contentPadding: PaddingValues) {
    val byDay = remember(sessions) { sessions.groupBy { dayKey(nightDay(it.startedAt)) } }
    val initial = sessions.firstOrNull { it.id == selectedId } ?: sessions.firstOrNull()
    var month by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                initial?.let { timeInMillis = nightDay(it.startedAt).timeInMillis }
                set(Calendar.DAY_OF_MONTH, 1)
            }
        )
    }
    var selDay by remember { mutableStateOf(initial?.let { dayKey(nightDay(it.startedAt)) }) }
    val today = dayKey(Calendar.getInstance())
    val res = LocalContext.current.resources

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(stringResource(R.string.cal_kicker), stringResource(R.string.cal_title), onMore)
        DuskCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NavIcon(Icons.Filled.ChevronLeft, stringResource(R.string.cal_prev)) { month = (month.clone() as Calendar).apply { add(Calendar.MONTH, -1) } }
                Text(
                    monthYear(month),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                NavIcon(Icons.Filled.ChevronRight, stringResource(R.string.cal_next)) { month = (month.clone() as Calendar).apply { add(Calendar.MONTH, 1) } }
            }
            Spacer(Modifier.height(8.dp))
            Row {
                stringResource(R.string.cal_weekdays).split(",").forEach {
                    Text(it, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = Dusk.TextSoft)
                }
            }
            Spacer(Modifier.height(6.dp))
            val first = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Montag = 0
            val days = month.getActualMaximum(Calendar.DAY_OF_MONTH)
            val cells = first + days
            for (row in 0 until (cells + 6) / 7) {
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0 until 7) {
                        val d = row * 7 + col - first + 1
                        Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                            if (d in 1..days) {
                                val c = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, d) }
                                val k = dayKey(c)
                                DayCell(d, byDay[k], selected = k == selDay, future = k > today) { selDay = k }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Legend(1, stringResource(R.string.cal_little))
                Legend(3, stringResource(R.string.cal_much))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Favorite, null, tint = Dusk.Pink, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.cal_saved), style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
                }
            }
        }
        val night = selDay?.let { k -> byDay[k]?.let { Night(it.sortedBy { s -> s.startedAt }) } }
        if (night != null) {
            val ev = night.events().map { it.segment to it.event }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(18.dp)) {
                Text(res.nightTitle(night), color = Dusk.NightButton, style = MaterialTheme.typography.titleSmall)
                Text(res.nightHeadline(night, ev.size), color = Dusk.ButtonText, style = MaterialTheme.typography.headlineSmall)
                val spoken = ev.count { it.second.category == Category.SPRECHEN }
                Text(
                    res.getQuantityString(R.plurals.cal_saved_moments, night.favoriteCount, spoken, night.favoriteCount),
                    color = Dusk.ButtonText,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(Dusk.NightButton)
                        .clickable { onOpen(night.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.cal_open), color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        } else if (selDay != null) {
            Text(stringResource(R.string.cal_nothing), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft)
        }
    }
}

@Composable
private fun NavIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White)
    }
}

@Composable
private fun DayCell(day: Int, nights: List<Session>?, selected: Boolean, future: Boolean, onClick: () -> Unit) {
    val n = nights?.sumOf { shownEvents(it).size } ?: 0
    val fav = nights?.any { it.favoriteCount > 0 } == true
    val has = nights != null
    val dots = when {
        !has -> 0
        n <= 5 -> 1
        n <= 15 -> 2
        else -> 3
    }
    Box(
        Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White else Color(0x1AFFFFFF))
            .clickable(enabled = has, onClick = onClick)
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$day",
                fontWeight = FontWeight.Bold,
                fontFamily = Nunito,
                fontSize = 15.sp,
                color = when {
                    selected -> Dusk.ButtonText
                    !has || future -> Dusk.Text.copy(alpha = .4f)
                    else -> Dusk.Text
                }
            )
            Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(dots) { Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) Dusk.Berry else Dusk.Pink)) }
            }
        }
        if (fav) {
            Icon(
                Icons.Filled.Favorite,
                stringResource(R.string.cal_saved),
                tint = if (selected) Dusk.Berry else Dusk.Pink,
                modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(9.dp)
            )
        }
    }
}

@Composable
private fun Legend(dots: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(dots) { Box(Modifier.padding(end = 2.dp).size(5.dp).clip(CircleShape).background(Dusk.Pink)) }
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
    }
}
