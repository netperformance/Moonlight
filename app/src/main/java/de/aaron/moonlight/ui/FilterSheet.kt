/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.aaron.moonlight.R
import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment

private val SheetInk = Color(0xFF3B2F6B)
private val ChipOff = Color(0xFFF1E8F3)

/** Round counter badge – makes "3" readable as a count, not as "the third". */
@Composable
fun CountBadge(n: Int, color: Color, textColor: Color) {
    Box(Modifier.heightIn(min = 22.dp).widthIn(min = 22.dp).clip(CircleShape).background(color).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text("$n", color = textColor, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
    }
}

/** Selectable chip for the white filter sheet; optional colour dot and count badge. */
@Composable
private fun SheetChip(label: String, selected: Boolean, dot: Color? = null, count: Int? = null, icon: ImageVector? = null, a11y: String? = null, onClick: () -> Unit) {
    val res = LocalContext.current.resources
    val desc = a11y ?: if (count != null) res.getQuantityString(R.plurals.cd_count, count, label, count) else label
    Row(
        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp))
            .background(if (selected) Dusk.NightButton else ChipOff)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = desc
                this.selected = selected
                role = Role.Checkbox
            }
            .padding(start = 12.dp, end = if (count != null) 8.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot != null) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(7.dp))
        }
        if (icon != null) {
            Icon(icon, null, tint = if (selected) Color.White else SheetInk, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = if (selected) Color.White else SheetInk, style = MaterialTheme.typography.labelLarge)
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            CountBadge(count, if (selected) Color.White else (dot ?: Color.White), if (selected) Dusk.NightButton else SheetInk)
        }
    }
}

/** "Alle 9 Ereignisse" / "5 von 9 Ereignissen" + Filter button (+ reset when active). */
@Composable
fun FilterBar(shown: Int, total: Int, filter: ReviewFilter, onOpen: () -> Unit, onReset: () -> Unit) {
    val res = LocalContext.current.resources
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (filter.isDefault || shown == total && filter.activeCount == 0) {
                res.getQuantityString(R.plurals.filter_all, total, total)
            } else {
                res.getQuantityString(R.plurals.filter_some, total, shown, total)
            },
            style = MaterialTheme.typography.titleSmall,
            color = Dusk.TextSoft,
            modifier = Modifier.weight(1f)
        )
        if (!filter.isDefault) {
            Box(Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).clickable(onClick = onReset).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.filter_reset), style = MaterialTheme.typography.labelLarge, color = Dusk.Text)
            }
        }
        Row(
            Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).background(Color.White).clickable(onClick = onOpen).padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.filter_button), color = Dusk.ButtonText, style = MaterialTheme.typography.labelLarge)
            if (filter.activeCount > 0) {
                Spacer(Modifier.width(6.dp))
                CountBadge(filter.activeCount, Dusk.NightButton, Color.White)
            }
            Icon(Icons.Filled.ExpandMore, null, tint = Dusk.ButtonText)
        }
    }
}

/** Bottom sheet "Filtern und sortieren"; changes apply live, the button just closes it. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(events: List<Pair<Segment, Event>>, filter: ReviewFilter, onChange: (ReviewFilter) -> Unit, onDismiss: () -> Unit) {
    val res = LocalContext.current.resources
    val counts = events.groupingBy { it.second.category }.eachCount()
    val shown = filter.apply(events).size
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        scrimColor = Color(0x99140E28)
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.filter_title), style = MaterialTheme.typography.headlineSmall, color = SheetInk)
            Text(stringResource(R.string.filter_what), style = MaterialTheme.typography.titleSmall, color = SheetInk)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.filter { (counts[it] ?: 0) > 0 }.forEach { c ->
                    val on = c in filter.categories
                    SheetChip(stringResource(c.label), on, dot = c.color, count = counts[c]) {
                        onChange(filter.copy(categories = if (on) filter.categories - c else filter.categories + c))
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetChip(stringResource(R.string.filter_only_text), filter.onlyText, a11y = stringResource(R.string.cd_filter_only_text)) { onChange(filter.copy(onlyText = !filter.onlyText)) }
                SheetChip(stringResource(R.string.filter_only_saved), filter.onlySaved, icon = Icons.Filled.Favorite) { onChange(filter.copy(onlySaved = !filter.onlySaved)) }
            }
            Text(stringResource(R.string.filter_sort), style = MaterialTheme.typography.titleSmall, color = SheetInk, modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ReviewSort.TIME to R.string.sort_time, ReviewSort.LENGTH to R.string.sort_length, ReviewSort.LOUDNESS to R.string.sort_loudness).forEach { (s, l) ->
                    SheetChip(stringResource(l), filter.sort == s) { onChange(filter.copy(sort = s)) }
                }
            }
            Box(
                Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(Dusk.NightButton).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Text(res.getQuantityString(R.plurals.filter_show, shown, shown), color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
