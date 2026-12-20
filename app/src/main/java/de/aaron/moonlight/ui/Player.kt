/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import android.media.MediaPlayer
import androidx.compose.runtime.*
import de.aaron.moonlight.audio.WavIO
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.SessionStore
import java.io.File
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Ein gemeinsamer Player: immer nur ein Clip gleichzeitig, mit Fortschritt für die Wellenform. */
class ClipPlayer {
    var playingKey by mutableStateOf<String?>(null)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    private var mp: MediaPlayer? = null
    private var startMs = 0L
    private var endMs = 0L
    private var startedAt = 0L

    fun toggle(key: String, sessionId: String, seg: Segment, ev: Event) {
        if (playingKey == key) {
            stop()
            return
        }
        stop()
        val f = File(SessionStore.dir(sessionId), seg.file)
        if (!f.exists()) return
        startMs = maxOf(0, ev.startOffsetMs - 300)
        endMs = ev.endOffsetMs + 500
        mp = MediaPlayer().apply {
            setDataSource(f.absolutePath)
            setOnCompletionListener { stop() }
            setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            prepare()
            // The event plus padding may run past the end of the clip (e.g. a compressed .m4a is a
            // few ms shorter): the clip end is the end of playback then.
            if (duration > 0) endMs = minOf(endMs, duration.toLong())
            seekTo(startMs.toInt())
            start()
        }
        startedAt = System.currentTimeMillis()
        playingKey = key
        progress = 0f
    }

    fun stop() {
        mp?.release()
        mp = null
        playingKey = null
        progress = 0f
    }

    suspend fun tick() {
        while (true) {
            mp?.let { p ->
                val pos = runCatching { p.currentPosition }.getOrDefault(0)
                progress = ((pos - startMs).toFloat() / (endMs - startMs).coerceAtLeast(1)).coerceIn(0f, 1f)
                // Back to "play" when the end is reached – also if the player stopped by itself
                // without a completion callback (happened with compressed clips)
                val playing = runCatching { p.isPlaying }.getOrDefault(false)
                if (isFinished(pos.toLong(), endMs, playing, System.currentTimeMillis() - startedAt)) stop()
            }
            delay(60)
        }
    }
}

/**
 * Playback is over (the button turns back to "play") when the end of the event is reached, or
 * when the player stopped by itself – the end of the file was reached before the end of the event
 * (padding, slightly shorter compressed clip) or the completion callback never came.
 * The first 400 ms are ignored: the player may need a moment to start.
 */
internal fun isFinished(posMs: Long, endMs: Long, playing: Boolean, sinceStartMs: Long): Boolean =
    posMs >= endMs - 30 || (!playing && sinceStartMs > 400)

@Composable
fun rememberClipPlayer(): ClipPlayer {
    val p = remember { ClipPlayer() }
    DisposableEffect(Unit) { onDispose { p.stop() } }
    LaunchedEffect(p) { p.tick() }
    return p
}

private val peakCache = HashMap<String, FloatArray>()

/** Wellenform-Spitzen (normiert 0..1) eines Ereignisses, aus der WAV-Datei */
@Composable
fun rememberPeaks(sessionId: String, seg: Segment, ev: Event, bars: Int = 36): FloatArray? {
    ev.peaks?.let { stored -> return remember(stored) { stored.toFloatArray() } }
    val key = "$sessionId/${seg.file}/${ev.startOffsetMs}"
    var peaks by remember(key) { mutableStateOf(peakCache[key]) }
    LaunchedEffect(key) {
        if (peaks != null) return@LaunchedEffect
        peaks = withContext(Dispatchers.IO) {
            runCatching {
                val x = WavIO.readFloat(File(SessionStore.dir(sessionId), seg.file))
                val a = (ev.startOffsetMs * 16).toInt().coerceIn(0, x.size)
                val b = (ev.endOffsetMs * 16).toInt().coerceIn(a, x.size)
                val n = maxOf(1, (b - a) / bars)
                val r = FloatArray(bars) { i ->
                    var s = 0.0
                    var c = 0
                    for (k in a + i * n until minOf(b, a + (i + 1) * n)) {
                        s += x[k] * x[k]
                        c++
                    }
                    if (c == 0) 0f else sqrt(s / c).toFloat()
                }
                val mx = r.maxOrNull()?.takeIf { it > 0 } ?: 1f
                FloatArray(bars) { (r[it] / mx).coerceIn(0.08f, 1f) }
            }.getOrNull()?.also { peakCache[key] = it }
        }
    }
    return peaks
}
