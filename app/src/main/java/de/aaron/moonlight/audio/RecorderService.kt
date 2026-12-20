/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import de.aaron.moonlight.MainActivity
import de.aaron.moonlight.MoonlightApp
import de.aaron.moonlight.R
import de.aaron.moonlight.analysis.Analyzer
import de.aaron.moonlight.data.Prefs
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.SessionStore
import de.aaron.moonlight.ui.analysisText
import de.aaron.moonlight.ui.liveCountText
import java.io.File

class RecorderService : Service() {

    @Volatile private var running = false
    private var thread: Thread? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var sessionId: String? = null
    private var startedAt = 0L
    private var segCount = 0
    private val main = Handler(Looper.getMainLooper())

    override fun attachBaseContext(newBase: android.content.Context) = super.attachBaseContext(de.aaron.moonlight.data.AppLanguage.wrap(newBase))

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopRecording()
            ACTION_START -> if (NightLifecycle.acceptStart(recording = running)) startRecording()
            // null intent = system restart after the process was killed. A microphone service may
            // not restart from the background (Android 14+), so close the interrupted night instead
            // and let the analysis finish what was recorded.
            else -> if (!running) recoverAfterKill()
        }
        return START_STICKY
    }

    private fun startRecording() {
        // The previous night may still be analysed in the background; it simply continues.
        wakeLock?.let { if (it.isHeld) it.release() }
        val session = SessionStore.create(Prefs.sensitivityDb)
        Log.i(Analyzer.TRACE, "night ${session.id} started (backlog of earlier nights: ${Analyzer.backlog})")
        sessionId = session.id
        startedAt = session.startedAt
        segCount = 0
        startFg(buildNotification())
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Moonlight:rec").apply { acquire() }
        running = true
        RecorderState.set {
            LiveStatus(
                recording = true,
                sessionId = session.id,
                startedAt = startedAt,
                analysisDone = 0,
                analysisTotal = 0
            )
        }
        thread = Thread({ recordLoop(session.id) }, "Moonlight-Rec").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
        // Load all models now and keep them warm, so every sound is analysed while you sleep
        Analyzer.warmUp()
        main.postDelayed(heartbeat, HEARTBEAT_MS)
    }

    /** Writes a heartbeat into session.json so an unexpectedly ended night can be dated later. */
    private val heartbeat = object : Runnable {
        override fun run() {
            val id = sessionId ?: return
            if (!running) return
            Thread { SessionStore.update(id) { it.copy(lastAliveMs = System.currentTimeMillis()) } }.start()
            main.postDelayed(this, HEARTBEAT_MS)
        }
    }

    private fun recoverAfterKill() {
        startFg(buildNotification())
        Thread {
            SessionRecovery.closeInterruptedNights(currentlyRecording = null)
            Analyzer.resumePending()
            Analyzer.whenDrained {
                main.post {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }.start()
    }

    private fun stopRecording() {
        if (!running) return
        running = false
        main.removeCallbacks(heartbeat)
        thread?.join(3000)
        thread = null
        val id = sessionId ?: return
        SessionStore.update(id) { it.copy(endedAt = System.currentTimeMillis(), lastAliveMs = System.currentTimeMillis()) }
        RecorderState.set { it.copy(recording = false, finishing = true, inSegment = false) }
        updateNotification()
        Analyzer.onStop(id)
        // The review is available immediately; whatever is still queued (normally only the last
        // segment) finishes in the background, then the service stops itself.
        Analyzer.whenDrained {
            main.post {
                // A new night was started while this one was still being analysed: keep running,
                // that night stops the service when it ends.
                if (!NightLifecycle.stopWhenDrained(recording = running)) return@post
                RecorderState.set { it.copy(finishing = false, analysisPhase = null) }
                wakeLock?.let { if (it.isHeld) it.release() }
                wakeLock = null
                sessionId = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        instance = null
        running = false
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    // ---------------- Aufnahme + Segmentierung ----------------

    @SuppressLint("MissingPermission")
    private fun openRecorder(): AudioRecord? {
        val sr = WavIO.SAMPLE_RATE
        val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        return try {
            AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, Segmenter.FRAME_SAMPLES * 2 * 10))
                .takeIf { it.state == AudioRecord.STATE_INITIALIZED }
                ?.also { it.startRecording() }
        } catch (e: Exception) {
            Log.e(TAG, "AudioRecord failed", e)
            null
        }
    }

    /**
     * Reads 100 ms frames all night. If the microphone fails (another app/call took it, audio
     * server restarted) the recorder is reopened every few seconds instead of giving up.
     */
    private fun recordLoop(id: String) {
        val frame = Segmenter.FRAME_SAMPLES
        var rec = openRecorder()
        if (rec == null) {
            fail(getString(R.string.mic_unavailable))
            return
        }
        val segmenter = Segmenter(sensitivityDb = { Prefs.sensitivityDb }) { pcm, startMs ->
            val idx = ++segCount
            val name = "seg_$idx.wav"
            WavIO.write(File(SessionStore.dir(id), name), pcm)
            SessionStore.addSegment(id, Segment(idx, name, startMs, pcm.size * 1000L / Segmenter.SAMPLE_RATE))
            Log.i(Analyzer.TRACE, "clip $idx recorded: ${pcm.size / 16} ms -> queued for analysis (backlog ${Analyzer.backlog})")
            Analyzer.enqueue(id, idx)
            RecorderState.set { it.copy(segments = segCount) }
            main.post { updateNotification() }
        }
        var lastUi = 0L
        val buf = ShortArray(frame)
        while (running) {
            var read = 0
            var error = false
            while (read < frame && running) {
                val n = rec!!.read(buf, read, frame - read)
                if (n < 0) {
                    error = true
                    break
                }
                read += n
            }
            if (!running) break
            if (error) {
                Log.w(TAG, "microphone read error – reopening")
                segmenter.flush()
                runCatching { rec?.stop() }
                rec?.release()
                rec = null
                while (running && rec == null) {
                    Thread.sleep(3000)
                    rec = openRecorder()
                }
                continue
            }
            segmenter.feed(buf.copyOf())
            val now = System.currentTimeMillis()
            if (now - lastUi > 200) {
                lastUi = now
                RecorderState.set { it.copy(levelDb = segmenter.levelDb, floorDb = segmenter.floorDb, inSegment = segmenter.active) }
            }
        }
        segmenter.flush()
        runCatching { rec?.stop() }
        rec?.release()
    }

    private fun fail(msg: String) {
        Log.e(TAG, msg)
        RecorderState.set { it.copy(error = msg) }
        main.post { stopRecording() }
    }

    // ---------------- Benachrichtigung ----------------

    private fun startFg(n: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    fun updateNotification() {
        val nm = getSystemService(android.app.NotificationManager::class.java)
        try {
            nm.notify(NOTIF_ID, buildNotification())
        } catch (_: SecurityException) {}
    }

    private fun buildNotification(): Notification {
        val st = RecorderState.status.value
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, RecorderService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = Notification.Builder(this, MoonlightApp.CHANNEL_REC)
            .setSmallIcon(R.drawable.ic_notif)
            .setOngoing(true)
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_SERVICE)
        if (running || st.recording) {
            b.setContentTitle(getString(R.string.notif_recording))
                .setContentText(liveCountText(resources, st.events)) // nothing before the first event
                .setUsesChronometer(true).setWhen(startedAt).setShowWhen(true)
                .addAction(Notification.Action.Builder(null, getString(R.string.notif_stop), stop).build())
        } else {
            b.setContentTitle(getString(R.string.notif_analyzing))
                .setContentText(analysisText(resources, st) ?: getString(R.string.rec_finishing))
        }
        return b.build()
    }

    companion object {
        private const val TAG = "RecorderService"
        const val ACTION_START = "de.aaron.moonlight.START"
        const val ACTION_STOP = "de.aaron.moonlight.STOP"
        const val NOTIF_ID = 42
        private const val HEARTBEAT_MS = 60_000L

        /** vom Analyzer aufgerufen, um den Fortschritt in der Benachrichtigung zu zeigen */
        @Volatile var instance: RecorderService? = null

        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, RecorderService::class.java).setAction(ACTION_START))
        }
        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, RecorderService::class.java).setAction(ACTION_STOP))
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}
