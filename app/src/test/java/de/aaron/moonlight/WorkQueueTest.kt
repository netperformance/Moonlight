/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight

import de.aaron.moonlight.analysis.Analyzer
import de.aaron.moonlight.analysis.WorkQueue
import de.aaron.moonlight.analysis.WorkQueue.Kind
import de.aaron.moonlight.data.Category
import de.aaron.moonlight.data.Event
import de.aaron.moonlight.data.Segment
import de.aaron.moonlight.data.Session
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WorkQueueTest {
    @Test fun classificationRunsBeforeTranscriptionAndCallbackLast() {
        val order = Collections.synchronizedList(ArrayList<String>())
        val gate = CountDownLatch(1)
        val done = CountDownLatch(1)
        val q = WorkQueue("test")
        q.submit(Kind.WARMUP, "warm") { gate.await() } // blocks the worker while we queue the rest
        q.submit(Kind.CALLBACK, "stop") {
            order += "stop"
            done.countDown()
        }
        q.submit(Kind.TRANSCRIBE, "t1") { order += "t1" }
        q.submit(Kind.CLASSIFY, "c1") { order += "c1" }
        q.submit(Kind.TRANSCRIBE, "t2") { order += "t2" }
        q.submit(Kind.CLASSIFY, "c2") { order += "c2" }
        gate.countDown()
        done.await(5, TimeUnit.SECONDS)
        assertEquals(listOf("c1", "c2", "t1", "t2", "stop"), order)
    }

    @Test fun sameKeyIsQueuedOnce() {
        val gate = CountDownLatch(1)
        val q = WorkQueue("test2")
        q.submit(Kind.WARMUP, "warm") { gate.await() }
        q.submit(Kind.CLASSIFY, "c/1") {}
        assertFalse(q.submit(Kind.CLASSIFY, "c/1") {})
        assertEquals(1, q.backlog)
        gate.countDown()
    }

    @Test fun failingTaskDoesNotStopTheWorker() {
        val done = CountDownLatch(1)
        val q = WorkQueue("test3")
        q.submit(Kind.CLASSIFY, "boom") { error("model crashed") }
        q.submit(Kind.CLASSIFY, "ok") { done.countDown() }
        assertEquals(true, done.await(5, TimeUnit.SECONDS))
    }

    @Test fun pendingWorkIsRebuiltFromSessionJsonState() {
        val s = Session(
            "n1",
            1,
            null,
            10f,
            listOf(
                Segment(1, "seg_1.wav", 1, 5000, analyzed = true, events = listOf(Event(0, 900, Category.SPRECHEN, .9f, pending = true), Event(1000, 2000, Category.HUSTEN, .9f))),
                Segment(2, "seg_2.wav", 9, 5000, analyzed = false)
            )
        )
        val work = Analyzer.pendingWork(listOf(s))
        assertEquals(listOf(Analyzer.WorkItem("n1", 1, 0L), Analyzer.WorkItem("n1", 2, null)), work)
    }
}
