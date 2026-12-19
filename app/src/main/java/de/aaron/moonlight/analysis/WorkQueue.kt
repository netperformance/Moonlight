/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import java.util.Collections
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Prioritised work queue with two independent workers (pure Kotlin, unit-tested).
 *
 * - [Lane.FAST]: sorting sounds (stage 1, ~2 s per clip). It never waits for Whisper, so every new
 *   clip is sorted and counted at once – even while a transcription takes a minute.
 * - [Lane.SLOW]: Whisper (stage 2), compression and callbacks.
 *
 * Within a lane a lower [Kind] ordinal runs first and equal kinds run in submission order; a key is
 * queued at most once. A [Kind.CALLBACK] runs only when *both* lanes are idle and empty.
 */
class WorkQueue(name: String, private val onChange: () -> Unit = {}, private val onError: (String, Throwable) -> Unit = { _, _ -> }) {
    enum class Lane { FAST, SLOW }

    enum class Kind(val lane: Lane) {
        WARMUP(Lane.FAST), // load the sound models
        CLASSIFY(Lane.FAST), // stage 1
        PRELOAD(Lane.SLOW), // load Whisper
        PROVISIONAL(Lane.SLOW), // quick text after "stop"
        TRANSCRIBE(Lane.SLOW), // stage 2
        COMPRESS(Lane.SLOW),
        CALLBACK(Lane.SLOW) // e.g. "analysis finished, stop the service"
    }

    private class Task(val kind: Kind, val seq: Long, val key: String, val run: () -> Unit) : Comparable<Task> {
        override fun compareTo(other: Task) = compareValuesBy(this, other, { it.kind.ordinal }, { it.seq })
    }

    private inner class Worker(val lane: Lane, threadName: String, priority: Int) {
        val queue = PriorityBlockingQueue<Task>()

        @Volatile var running: Kind? = null

        val idle get() = running == null && queue.isEmpty()

        init {
            Thread({ loop(this) }, threadName).apply {
                isDaemon = true
                this.priority = priority
                start()
            }
        }
    }

    private val seq = AtomicLong()
    private val keys = Collections.synchronizedSet(HashSet<String>())
    private val idleLock = Object()
    private val finished = AtomicInteger()

    // Sorting is short and decides what the user sees first: slightly higher thread priority
    private val fast = Worker(Lane.FAST, "$name-sounds", Thread.NORM_PRIORITY)
    private val slow = Worker(Lane.SLOW, "$name-speech", Thread.NORM_PRIORITY - 1)

    private fun worker(kind: Kind) = if (kind.lane == Lane.FAST) fast else slow

    /** What runs right now in each lane (null = idle) */
    val runningFast: Kind? get() = fast.running
    val runningSlow: Kind? get() = slow.running

    /** Finished CLASSIFY/TRANSCRIBE tasks since the queue was last empty */
    val done: Int get() = finished.get()

    /** @return false if a task with this key is already queued */
    fun submit(kind: Kind, key: String, run: () -> Unit): Boolean {
        if (!keys.add(key)) return false
        worker(kind).queue.put(Task(kind, seq.incrementAndGet(), key, run))
        wakeWaiters()
        onChange()
        return true
    }

    /** Queued analysis tasks of both lanes (without warm-up/callbacks) */
    val backlog: Int get() = fast.queue.count { it.kind.counts } + slow.queue.count { it.kind.counts }

    private val Kind.counts get() = this == Kind.CLASSIFY || this == Kind.TRANSCRIBE

    fun nextSeq() = seq.get()

    private fun wakeWaiters() = synchronized(idleLock) { idleLock.notifyAll() }

    private fun loop(w: Worker) {
        while (true) {
            val t = w.queue.take()
            if (t.kind == Kind.CALLBACK) {
                // Wait until stage 1 is done as well; it may still queue new transcriptions
                synchronized(idleLock) { while (!fast.idle) idleLock.wait(500) }
                val next = w.queue.peek()
                if (next != null && next < t) {
                    w.queue.put(t) // higher-priority work arrived meanwhile: do that first
                    continue
                }
            }
            keys.remove(t.key)
            w.running = t.kind
            onChange()
            try {
                t.run()
            } catch (e: Throwable) {
                onError(t.key, e)
            } finally {
                if (t.kind.counts) finished.incrementAndGet()
                w.running = null
                if (fast.idle && slow.idle) finished.set(0)
                wakeWaiters()
                onChange()
            }
        }
    }
}
