/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import de.aaron.moonlight.MoonlightApp
import de.aaron.moonlight.audio.AnalysisPhase
import de.aaron.moonlight.audio.RecorderService
import de.aaron.moonlight.audio.RecorderState
import de.aaron.moonlight.audio.WavIO
import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.SessionStore
import java.io.File

/**
 * Continuous background analysis on one worker thread, running *during* the night.
 *
 * Work items are prioritised so the morning result is ready right away:
 *  1. [WorkQueue.Kind.WARMUP]      load all models once when recording starts (kept warm all night)
 *  2. [WorkQueue.Kind.CLASSIFY]    stage 1: sound events of a finished segment (fast) – visible immediately
 *  3. [WorkQueue.Kind.TRANSCRIBE]  stage 2: Whisper for one speech event (slower)
 *  4. [WorkQueue.Kind.CALLBACK]    runs once nothing with higher priority is queued (e.g. "stop service")
 *
 * The queue itself is not persisted: the persistent state is session.json (segments with
 * `analyzed = false`, events with `pending = true`), and [resumePending] rebuilds the queue from it
 * after an app restart.
 */
object Analyzer {
    private const val TAG = "Analyzer"

    /** One tag that follows each clip: recorded -> classified -> transcribed -> compressed (adb logcat -s MoonlightClip) */
    const val TRACE = "MoonlightClip"

    private val work = WorkQueue("Moonlight-Analysis", onChange = { publish() }, onError = { key, e -> Log.e(TAG, "task $key failed", e) })
    private var yamnet: Yamnet? = null
    private var effAt: EfficientAt? = null
    private var detector: EventDetector? = null

    /** Typical Whisper hallucinations on silence/noise (German) */
    private val HALLUCINATIONS = listOf(
        "untertitel",
        "vielen dank fürs zuschauen",
        "vielen dank für's zuschauen",
        "amara.org",
        "copyright",
        "zdf",
        "bis zum nächsten mal",
        "abonnieren"
    )

    // ---------------------------------------------------------------- public API

    /** Load all models in the background (call when recording starts). */
    fun warmUp() = work.submit(WorkQueue.Kind.WARMUP, "warmup") {
        ensureClassifiers()
        WhisperEngine.preload()
    }

    /** Stage 1 for a finished segment. */
    fun enqueue(sessionId: String, index: Int) = work.submit(WorkQueue.Kind.CLASSIFY, "c/$sessionId/$index") {
        throttleIfHot()
        classify(sessionId, index)
    }

    /** Rebuilds the queue from session.json, e.g. after the app was killed. */
    fun resumePending() {
        val sessions = SessionStore.list()
        for (item in pendingWork(sessions)) {
            if (item.startOffsetMs == null) enqueue(item.sessionId, item.segment) else enqueueTranscription(item.sessionId, item.segment, item.startOffsetMs)
        }
        for (s in sessions) {
            s.segments.filter { it.analyzed && it.file.endsWith(".wav") && it.events.none { e -> e.pending } }
                .forEach { enqueueCompression(s.id, it.index) }
        }
    }

    /** Open work recorded in session.json (persistent queue), oldest first. Pure, unit-tested. */
    data class WorkItem(val sessionId: String, val segment: Int, val startOffsetMs: Long?)

    fun pendingWork(sessions: List<de.aaron.moonlight.data.Session>): List<WorkItem> =
        sessions.sortedBy { it.startedAt }.flatMap { s ->
            s.segments.sortedBy { it.index }.flatMap { seg ->
                if (!seg.analyzed) {
                    listOf(WorkItem(s.id, seg.index, null))
                } else {
                    seg.events.filter { it.pending }.map { WorkItem(s.id, seg.index, it.startOffsetMs) }
                }
            }
        }

    /** Re-run missing analysis of one night (button in the review). */
    fun enqueueMissing(sessionId: String) = resumePending()

    /** Nights that were just stopped: their last speech events get a quick provisional text. */
    private val stopping = java.util.Collections.synchronizedSet(HashSet<String>())

    /**
     * Called when the recording stops. Open speech events of this night first get a provisional
     * text from the small model (~4–5 s); the accurate large-v3-turbo text replaces it (~20 s).
     */
    fun onStop(sessionId: String) {
        if (!WhisperEngine.hasQuickModel) return
        stopping += sessionId
        SessionStore.load(sessionId)?.segments?.forEach { seg ->
            seg.events.filter { it.pending && it.provisionalText == null }.forEach { enqueueProvisional(sessionId, seg.index, it.startOffsetMs) }
        }
    }

    private fun enqueueProvisional(sessionId: String, index: Int, startOffsetMs: Long) =
        work.submit(WorkQueue.Kind.PROVISIONAL, "p/$sessionId/$index/$startOffsetMs") { provisional(sessionId, index, startOffsetMs) }

    private fun provisional(sessionId: String, index: Int, startOffsetMs: Long) {
        val seg = SessionStore.load(sessionId)?.segments?.firstOrNull { it.index == index } ?: return
        val ev = seg.events.firstOrNull { it.startOffsetMs == startOffsetMs && it.pending && it.provisionalText == null } ?: return
        val job = loadJob(sessionId, seg, ev) ?: return
        val t0 = System.currentTimeMillis()
        val r = WhisperEngine.transcribeQuick(job.audio)
        Log.i(TRACE, "clip $index provisional text (${job.audio.size / 16} ms audio) in ${System.currentTimeMillis() - t0} ms")
        val text = r.text.takeIf { it.isNotBlank() && !isHallucination(it) } ?: return
        SessionStore.updateEvent(sessionId, index, startOffsetMs) { if (it.pending) it.copy(provisionalText = text) else it }
    }

    /** Runs [block] once all work of higher priority is done; then frees the models. */
    fun whenDrained(block: () -> Unit) = work.submit(WorkQueue.Kind.CALLBACK, "drain/${work.nextSeq()}") {
        stopping.clear()
        releaseModels()
        block()
    }

    /** Number of queued work items (for the notification/backlog) */
    val backlog: Int get() = work.backlog

    // ---------------------------------------------------------------- worker

    private fun enqueueTranscription(sessionId: String, index: Int, startOffsetMs: Long) =
        work.submit(WorkQueue.Kind.TRANSCRIBE, "t/$sessionId/$index/$startOffsetMs") {
            throttleIfHot()
            transcribe(sessionId, index, startOffsetMs)
        }

    /** Updates the live event counter if [sessionId] is the night being recorded. */
    private fun refreshLiveCount(sessionId: String) {
        if (RecorderState.status.value.sessionId != sessionId) return
        val n = SessionStore.load(sessionId)?.visibleEvents()?.size ?: return
        RecorderState.set { it.copy(events = n) }
        Log.i(TRACE, "live counter = $n")
    }

    private fun publish() {
        val running = work.running
        val phase = when (running) {
            WorkQueue.Kind.CLASSIFY -> AnalysisPhase.SOUNDS
            WorkQueue.Kind.TRANSCRIBE -> AnalysisPhase.TRANSCRIPTION
            else -> null
        }
        val open = work.backlog + if (phase != null) 1 else 0
        RecorderState.set { it.copy(analysisDone = work.done, analysisTotal = work.done + open, analysisPhase = phase) }
        RecorderService.instance?.let { svc -> Handler(Looper.getMainLooper()).post { svc.updateNotification() } }
    }

    /** Thermal protection: never stop, but slow down when the phone gets hot. */
    private fun throttleIfHot() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val pm = MoonlightApp.appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_SEVERE -> Thread.sleep(10_000)
            PowerManager.THERMAL_STATUS_CRITICAL, PowerManager.THERMAL_STATUS_EMERGENCY, PowerManager.THERMAL_STATUS_SHUTDOWN -> Thread.sleep(60_000)
            else -> Unit
        }
    }

    /** Fewer threads when the phone is warm */
    private fun whisperThreads(): Int {
        val n = CpuInfo.performanceCores
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return n
        val pm = MoonlightApp.appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        return if (pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE) (n / 2).coerceAtLeast(1) else n
    }

    private fun ensureClassifiers(): EventDetector {
        val ctx = MoonlightApp.appContext
        val y = yamnet ?: Yamnet(ctx).also { yamnet = it }
        val e = effAt ?: EfficientAt(ctx).also { effAt = it }
        return detector ?: EventDetector(ctx, y.labels, e.labels).also { detector = it }
    }

    private fun releaseModels() {
        runCatching { WhisperEngine.release() }
        runCatching {
            effAt?.close()
            yamnet?.close()
        }
        effAt = null
        yamnet = null
        detector = null
    }

    // ---------------------------------------------------------------- stage 1

    private fun classify(sessionId: String, index: Int) {
        val seg = SessionStore.load(sessionId)?.segments?.firstOrNull { it.index == index } ?: return
        if (seg.analyzed) return
        val file = File(SessionStore.dir(sessionId), seg.file)
        if (!file.exists()) return
        val t0 = System.currentTimeMillis()
        val x = WavIO.readFloat(file)
        val det = ensureClassifiers()
        val sy = yamnet!!.windows(x)
        val (se, te) = effAt!!.windows(x)
        val (raw, diag) = det.detect(x, sy, se, te)

        val merged = mergeNeighbours(
            raw.map { d ->
                val cat = when (d.cls) {
                    "sprechen" -> Category.SPRECHEN
                    "schnarchen" -> Category.SCHNARCHEN
                    "husten" -> Category.HUSTEN
                    "niesen" -> Category.NIESEN
                    else -> Category.SONSTIGES
                }
                Event(
                    (d.t0 * 1000).toLong(),
                    (d.t1 * 1000).toLong(),
                    cat,
                    d.prob,
                    clarity = d.clarity.toFloat(),
                    pending = cat == Category.SPRECHEN
                )
            }
        )
        // Categories switched off under "Was möchtest du aufzeichnen?" are detected but not stored
        val recorded = merged.filter { de.aaron.moonlight.data.Prefs.isRecorded(it.category) }
        if (merged.isNotEmpty() && recorded.isEmpty()) {
            file.delete()
            SessionStore.updateSegment(sessionId, index) {
                it.copy(analyzed = true, category = null, events = emptyList(), file = "", windows = null, analyzeMs = System.currentTimeMillis() - t0)
            }
            Log.i(TRACE, "clip $index classified in ${System.currentTimeMillis() - t0} ms: only categories not recorded -> discarded")
            return
        }
        // Waveform + loudness are stored now, so the UI never has to decode the (later compressed) clip
        val events = recorded.map {
            it.copy(peaks = Waveform.peaks(x, it.startOffsetMs, it.endOffsetMs), levelDb = Waveform.levelDb(x, it.startOffsetMs, it.endOffsetMs))
        }
        SessionStore.updateSegment(sessionId, index) {
            it.copy(
                analyzed = true,
                category = dominant(events),
                events = events,
                windows = diag,
                analyzeMs = System.currentTimeMillis() - t0,
                error = null
            )
        }
        Log.i(TRACE, "clip $index classified in ${System.currentTimeMillis() - t0} ms: ${events.joinToString { "${it.category}@${it.startOffsetMs}" }.ifEmpty { "no events" }}")
        refreshLiveCount(sessionId)
        events.filter { it.pending }.forEach {
            if (sessionId in stopping) enqueueProvisional(sessionId, index, it.startOffsetMs)
            enqueueTranscription(sessionId, index, it.startOffsetMs)
        }
        if (events.none { it.pending }) enqueueCompression(sessionId, index)
    }

    /** Joins adjacent events of the same category (gap < 1.5 s). */
    private fun mergeNeighbours(events: List<Event>): List<Event> = mergeEvents(events)

    private fun mergeEvents(events: List<Event>): List<Event> {
        val merged = ArrayList<Event>()
        for (ev in events) {
            val last = merged.lastOrNull()
            if (last != null && last.category == ev.category && ev.startOffsetMs - last.endOffsetMs < 1500) {
                merged[merged.size - 1] = last.copy(
                    endOffsetMs = ev.endOffsetMs,
                    prob = maxOf(last.prob, ev.prob),
                    clarity = maxOf(last.clarity ?: 0f, ev.clarity ?: 0f)
                )
            } else {
                merged.add(ev)
            }
        }
        return merged
    }

    /** Dominant category of a segment (duration × probability; "other" only if nothing else) */
    private fun dominant(events: List<Event>): Category {
        val weight = HashMap<Category, Double>()
        for (ev in events) weight[ev.category] = (weight[ev.category] ?: 0.0) + (ev.endOffsetMs - ev.startOffsetMs) * ev.prob
        return weight.filterKeys { it != Category.SONSTIGES }.maxByOrNull { it.value }?.key ?: Category.SONSTIGES
    }

    // ---------------------------------------------------------------- stage 2

    /** From this many open speech events on, stage 2 switches to batched (catch-up) transcription. */
    private const val CATCH_UP_FROM = 3

    /** Longer events are always transcribed alone. */
    private const val BATCH_MAX_EVENT_SAMPLES = 10 * 16_000

    private data class Job(val segIndex: Int, val event: Event, val audio: FloatArray)

    private fun transcribe(sessionId: String, index: Int, startOffsetMs: Long) {
        val session = SessionStore.load(sessionId) ?: return
        val seg = session.segments.firstOrNull { it.index == index } ?: return
        val ev = seg.events.firstOrNull { it.startOffsetMs == startOffsetMs && it.pending } ?: return
        val det = ensureClassifiers()
        val first = loadJob(sessionId, seg, ev) ?: return

        // Normal night: one event at a time (best quality). Backlog: bundle short events.
        val jobs = arrayListOf(first)
        val open = session.segments.sumOf { s -> s.events.count { it.pending } }
        if (open >= CATCH_UP_FROM && first.audio.size <= BATCH_MAX_EVENT_SAMPLES) {
            var total = first.audio.size + WhisperEngine.BATCH_GAP
            loop@ for (s in session.segments.sortedBy { it.startMs }) {
                for (e in s.events.filter { it.pending }) {
                    if (s.index == index && e.startOffsetMs == startOffsetMs) continue
                    val j = loadJob(sessionId, s, e) ?: continue
                    if (j.audio.size > BATCH_MAX_EVENT_SAMPLES) continue
                    if (total + j.audio.size + WhisperEngine.BATCH_GAP > WhisperEngine.BATCH_MAX_SAMPLES) break@loop
                    jobs += j
                    total += j.audio.size + WhisperEngine.BATCH_GAP
                }
            }
        }
        val t0 = System.currentTimeMillis()
        val results = if (jobs.size == 1) {
            listOf(WhisperEngine.transcribe(first.audio, whisperThreads()))
        } else {
            WhisperEngine.transcribeBatch(jobs.map { it.audio }, whisperThreads())
        }
        val ms = System.currentTimeMillis() - t0
        Log.i(TRACE, "clip $index transcribed: ${jobs.size} event(s) in $ms ms")
        jobs.map { it.segIndex }.distinct().forEach { segIndex ->
            // compressed after all of its speech events are done (see below)
            pendingCompress += sessionId to segIndex
        }
        jobs.zip(results).groupBy { it.first.segIndex }.forEach { (segIndex, list) ->
            SessionStore.updateSegment(sessionId, segIndex) { s ->
                val events = s.events.map { e ->
                    val hit = list.firstOrNull { it.first.event.startOffsetMs == e.startOffsetMs } ?: return@map e
                    val r = hit.second
                    val usable = r.text.isNotBlank() &&
                        !isHallucination(r.text) &&
                        r.tokens >= det.minTokens &&
                        r.avgP >= det.minP &&
                        (e.clarity ?: 0f) >= det.minClarity
                    e.copy(
                        category = if (usable) Category.SPRECHEN else Category.MURMELN,
                        text = r.text.takeIf { usable },
                        whisperP = r.avgP,
                        noSpeechProb = r.noSpeechProb,
                        pending = false
                    )
                }
                s.copy(
                    events = events,
                    category = dominant(events),
                    transcribeMs = s.transcribeMs + ms / jobs.size,
                    text = events.mapNotNull { it.text }.joinToString(" ").ifBlank { null }
                )
            }
        }
        refreshLiveCount(sessionId)
        flushCompression()
    }

    private val pendingCompress = java.util.Collections.synchronizedSet(HashSet<Pair<String, Int>>())

    /** Queues compression for segments whose speech events are all transcribed now. */
    private fun flushCompression() {
        val done = pendingCompress.filter { (id, idx) ->
            SessionStore.load(id)?.segments?.firstOrNull { it.index == idx }?.events?.none { it.pending } == true
        }
        done.forEach { (id, idx) -> enqueueCompression(id, idx) }
        pendingCompress.removeAll(done.toSet())
    }

    private fun enqueueCompression(sessionId: String, index: Int) =
        work.submit(WorkQueue.Kind.COMPRESS, "z/$sessionId/$index") { compress(sessionId, index) }

    /**
     * Replaces the WAV of a fully analysed segment by AAC (.m4a, ≈ 8× smaller). On any error the
     * WAV is kept, so nothing is lost.
     */
    private fun compress(sessionId: String, index: Int) {
        val seg = SessionStore.load(sessionId)?.segments?.firstOrNull { it.index == index } ?: return
        if (!seg.analyzed || seg.events.any { it.pending } || !seg.file.endsWith(".wav")) return
        val wav = File(SessionStore.dir(sessionId), seg.file)
        if (!wav.exists()) return
        val m4a = File(wav.parentFile, seg.file.removeSuffix(".wav") + ".m4a")
        try {
            de.aaron.moonlight.audio.AacEncoder.encode(WavIO.readPcm16(wav), WavIO.SAMPLE_RATE, m4a)
            SessionStore.updateSegment(sessionId, index) { it.copy(file = m4a.name) }
            Log.i(TRACE, "clip $index compressed: ${wav.length() / 1024} KB -> ${m4a.length() / 1024} KB")
            wav.delete()
        } catch (e: Throwable) {
            Log.w(TAG, "compression failed, keeping WAV: ${seg.file}", e)
            m4a.delete()
        }
    }

    /** Audio of one event (+0.3 s padding) from its segment file */
    private fun loadJob(sessionId: String, seg: de.aaron.moonlight.data.Segment, ev: Event): Job? {
        val file = File(SessionStore.dir(sessionId), seg.file)
        if (!file.exists()) return null
        val x = WavIO.readFloat(file)
        val pad = (0.3 * 16000).toInt()
        val a = maxOf(0, (ev.startOffsetMs * 16).toInt() - pad)
        val b = minOf(x.size, (ev.endOffsetMs * 16).toInt() + pad)
        return Job(seg.index, ev, x.copyOfRange(a, b))
    }

    private fun isHallucination(t: String): Boolean {
        val l = t.lowercase()
        if (l.matches(Regex("[\\p{Punct}\\s♪*]*"))) return true
        return HALLUCINATIONS.any { l.contains(it) } && l.length < 80
    }
}
