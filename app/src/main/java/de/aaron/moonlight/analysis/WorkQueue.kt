/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import java.util.Collections
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.atomic.AtomicLong

/**
 * Prioritised single-worker queue (pure Kotlin, unit-tested).
 * Lower [Kind] ordinal runs first; equal kinds run in submission order; a key is queued at most once.
 */
class WorkQueue(name: String, private val onChange: () -> Unit = {}, private val onError: (String, Throwable) -> Unit = { _, _ -> }) {
    enum class Kind { WARMUP, CLASSIFY, PROVISIONAL, TRANSCRIBE, COMPRESS, CALLBACK }

    private class Task(val kind: Kind, val seq: Long, val key: String, val run: () -> Unit) : Comparable<Task> {
        override fun compareTo(other: Task) = compareValuesBy(this, other, { it.kind.ordinal }, { it.seq })
    }

    private val seq = AtomicLong()
    private val queue = PriorityBlockingQueue<Task>()
    private val keys = Collections.synchronizedSet(HashSet<String>())

    /** Kind of the task currently running, or null */
    @Volatile var running: Kind? = null
        private set

    /** Finished CLASSIFY/TRANSCRIBE tasks since the queue was last empty */
    @Volatile var done = 0
        private set

    init {
        Thread({ loop() }, name).apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
            start()
        }
    }

    /** @return false if a task with this key is already queued */
    fun submit(kind: Kind, key: String, run: () -> Unit): Boolean {
        if (!keys.add(key)) return false
        queue.put(Task(kind, seq.incrementAndGet(), key, run))
        onChange()
        return true
    }

    /** Queued analysis tasks (without warm-up/callbacks) */
    val backlog: Int get() = queue.count { it.kind == Kind.CLASSIFY || it.kind == Kind.TRANSCRIBE }

    fun nextSeq() = seq.get()

    private fun loop() {
        while (true) {
            val t = queue.take()
            keys.remove(t.key)
            running = t.kind
            onChange()
            try {
                t.run()
            } catch (e: Throwable) {
                onError(t.key, e)
            } finally {
                if (t.kind == Kind.CLASSIFY || t.kind == Kind.TRANSCRIBE) done++
                running = null
                if (backlog == 0) done = 0
                onChange()
            }
        }
    }
}
