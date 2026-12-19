/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.aaron.moonlight.R
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Verlaufshintergrund, optional mit dunkler Überlagerung (Aufnahme) */
@Composable
fun DuskBackground(dim: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Dusk.background)) {
        if (dim) Box(Modifier.fillMaxSize().background(Dusk.Overlay))
        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Dusk.Text) { content() }
    }
}

@Composable
fun DuskCard(modifier: Modifier = Modifier, light: Boolean = false, radius: Dp = 22.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(radius)).background(if (light) Dusk.Light else Dusk.Card).padding(16.dp), content = content)
}

/** Kopfzeile: kleiner Text + große Überschrift + Drei-Punkte-Menü */
@Composable
fun ScreenHeader(kicker: String, title: String, onMore: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f).padding(top = 6.dp)) {
            Text(kicker, style = MaterialTheme.typography.titleSmall, color = Dusk.TextSoft)
            Text(title, style = MaterialTheme.typography.displaySmall, color = Dusk.Text)
        }
        trailing?.invoke()
        if (onMore != null) MoreButton(onMore)
    }
}

@Composable
fun MoreButton(onClick: () -> Unit) {
    val desc = stringResource(R.string.cd_settings)
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.MoreVert, null, tint = Color.White)
    }
}

/** Weißer Pillen-Button */
@Composable
fun WhitePill(text: String, icon: ImageVector? = null, color: Color = Dusk.ButtonText, onClick: () -> Unit) {
    Row(
        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).background(Color.White).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = color, style = MaterialTheme.typography.labelLarge)
    }
}

enum class Tab(@androidx.annotation.StringRes val label: Int, val icon: ImageVector) {
    HEUTE(R.string.tab_today, Icons.Filled.Bedtime),
    RUECKBLICK(R.string.tab_review, Icons.Filled.CalendarMonth),
    GEMERKT(R.string.tab_saved, Icons.Filled.Favorite)
}

@Composable
fun BottomBar(active: Tab?, onSelect: (Tab) -> Unit) {
    Row(
        Modifier.padding(start = 14.dp, end = 14.dp, bottom = 18.dp).fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)).background(Dusk.Bar).padding(6.dp)
    ) {
        Tab.entries.forEach { t ->
            val on = t == active
            Column(
                Modifier.weight(1f).heightIn(min = 54.dp).clip(RoundedCornerShape(22.dp))
                    .background(if (on) Dusk.BarActive else Color.Transparent).clickable { onSelect(t) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(t.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Text(stringResource(t.label), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = Nunito, color = Color.White)
            }
        }
    }
}

/** true, wenn der Nutzer Animationen systemweit ausgeschaltet hat */
@Composable
fun animationsOff(): Boolean {
    val ctx = LocalContext.current
    return remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

private val P = PathParser()
private fun path(d: String) = P.parsePathString(d).toPath()
private val sparkle1 = path("M50 118l3 7 7 3-7 3-3 7-3-7-7-3 7-3z")
private val sparkle2 = path("M274 28l2.4 5.6 5.6 2.4-5.6 2.4L274 44l-2.4-5.6-5.6-2.4 5.6-2.4z")
private val moon = path("M200 102a58 58 0 1 0 34 100 48 48 0 0 1-34-100z")
private val eyes = path("M178 152q7 7 14 0M154 165q7 7 14 0")
private val cloud1 = path("M-20 256c20-40 70-44 92-20 18-30 70-30 86 4 22-24 66-22 80 8 26-14 70 0 76 30 20 0 40 10 52 28v40H-20z")
private val cloud2 = path("M-20 276c30-24 70-20 86 0 24-20 64-16 80 6 28-16 66-12 84 10 28-10 60-4 72 14h44v20H-20z")

/** Schaukelnder Mond über Wolken (viewBox 346 x 300) */
@Composable
fun MoonIllustration(height: Dp, modifier: Modifier = Modifier) {
    val still = animationsOff()
    val angle = if (still) {
        0f
    } else {
        val t = rememberInfiniteTransition(label = "schaukel")
        t.animateFloat(-3f, 3f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a").value
    }
    val desc = stringResource(R.string.cd_moon)
    Canvas(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(32.dp)).background(Dusk.Light)
            .semantics { contentDescription = desc }
    ) {
        val s = maxOf(size.width / 346f, size.height / 300f)
        translate((size.width - 346f * s) / 2, (size.height - 300f * s) / 2) {
            scale(s, s, pivot = Offset.Zero) {
                drawCircle(Color.White.copy(alpha = .8f), 2.4f, Offset(56f, 50f))
                drawCircle(Color.White.copy(alpha = .7f), 2f, Offset(296f, 70f))
                drawCircle(Color.White.copy(alpha = .6f), 1.6f, Offset(306f, 170f))
                drawPath(sparkle1, Color.White)
                drawPath(sparkle2, Dusk.Rose)
                rotate(angle, pivot = Offset(176f, 0f)) {
                    drawLine(Dusk.Rose, Offset(138f, 0f), Offset(138f, 88f), 2f)
                    drawLine(Dusk.Rose, Offset(214f, 0f), Offset(214f, 88f), 2f)
                    drawRoundRect(Dusk.Rose, Offset(126f, 86f), Size(100f, 10f), CornerRadius(5f, 5f))
                    drawPath(moon, Dusk.Moon)
                    drawPath(eyes, Dusk.Top, style = Stroke(2.6f, cap = StrokeCap.Round))
                    drawCircle(Dusk.Cheek.copy(alpha = .8f), 7f, Offset(152f, 180f))
                }
                drawPath(cloud1, Color.White.copy(alpha = .55f))
                drawPath(cloud2, Color.White.copy(alpha = .35f))
            }
        }
    }
}

/**
 * Schiebe-Button. [reverse] = Knopf startet rechts und wird nach links gezogen.
 * Löst bei >= 85 % aus, sonst federt er zurück.
 */
@Composable
fun SlideButton(text: String, reverse: Boolean, a11yLabel: String, onComplete: () -> Unit) {
    val knob = 52.dp
    val h = 66.dp
    val pad = 7.dp
    val density = LocalDensity.current
    var widthPx by remember { mutableIntStateOf(0) }
    val maxPx = with(density) { (widthPx - (knob + pad * 2).roundToPx()).coerceAtLeast(1) }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var fired by remember { mutableStateOf(false) }
    val progress = offset.value / maxPx

    Box(
        Modifier.widthIn(max = 360.dp).fillMaxWidth().height(h)
            .shadow(14.dp, RoundedCornerShape(33.dp), ambientColor = Dusk.Top, spotColor = Dusk.Top)
            .clip(RoundedCornerShape(33.dp)).background(Color.White)
            .onSizeChanged { widthPx = it.width }
            .semantics(mergeDescendants = true) {
                contentDescription = text
                onClick(a11yLabel) {
                    onComplete()
                    true
                }
            }
            .pointerInput(maxPx) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (offset.value / maxPx >= 0.85f) {
                                offset.animateTo(maxPx.toFloat(), tween(120))
                                fired = true
                                onComplete()
                                offset.snapTo(0f)
                                fired = false
                            } else {
                                offset.animateTo(0f, spring(dampingRatio = 0.6f))
                            }
                        }
                    },
                    onHorizontalDrag = { ch, d ->
                        ch.consume()
                        val delta = if (reverse) -d else d
                        scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, maxPx.toFloat())) }
                    }
                )
            }
    ) {
        // Text + Chevrons
        Row(
            Modifier.fillMaxSize().padding(start = if (reverse) 14.dp else knob + pad * 2, end = if (reverse) knob + pad * 2 else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (reverse) Chevrons(left = true)
            Text(
                text, Modifier.weight(1f), textAlign = TextAlign.Center, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false,
                fontSize = 20.sp, color = Dusk.PlumText.copy(alpha = (1f - progress * 1.4f).coerceIn(0f, 1f))
            )
            if (!reverse) Chevrons(left = false)
        }
        val x = if (reverse) maxPx - offset.value else offset.value
        Box(
            Modifier.padding(pad).offset { IntOffset(x.roundToInt(), 0) }.size(knob).clip(CircleShape).background(Dusk.Plum),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (reverse) Icons.AutoMirrored.Filled.ArrowBack else Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White)
        }
    }
}

@Composable
private fun Chevrons(left: Boolean) {
    Row {
        repeat(3) { i ->
            Icon(
                if (left) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,
                null,
                tint = Dusk.Chevron.copy(alpha = if (left) 0.4f + 0.3f * (2 - i) else 0.4f + 0.3f * i),
                modifier = Modifier.size(18.dp).offset(x = (if (left) 7 else -7).dp * i)
            )
        }
    }
}

/** Wellenform aus Spitzenwerten; Balken bis [progress] heller */
@Composable
fun Waveform(peaks: FloatArray?, progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.height(34.dp)) {
        val p = peaks ?: return@Canvas
        if (p.isEmpty()) return@Canvas
        val n = p.size
        val gap = 2.dp.toPx()
        val bw = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
        for (i in 0 until n) {
            val h = (p[i] * size.height).coerceAtLeast(3.dp.toPx())
            val x = i * (bw + gap)
            val played = progress > 0f && i.toFloat() / n <= progress
            drawRoundRect(Color.White.copy(alpha = if (played) 1f else .55f), Offset(x, (size.height - h) / 2), Size(bw, h), CornerRadius(bw / 2, bw / 2))
        }
    }
}
