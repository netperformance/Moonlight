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
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkQueueTest {
    /** Regression (0.0.6): a running Whisper job (~50 s on the efficiency cores) blocked the sorting of new clips. */
    @Test fun soundsAreSortedWhileWhisperIsStillRunning() {
        val whisperRunning = CountDownLatch(1)
        val releaseWhisper = CountDownLatch(1)
        val sorted = CountDownLatch(2)
        val q = WorkQueue("lanes")
        q.submit(Kind.TRANSCRIBE, "t1") {
            whisperRunning.countDown()
            releaseWhisper.await(10, TimeUnit.SECONDS) // an artificially endless Whisper job
        }
        assertTrue(whisperRunning.await(5, TimeUnit.SECONDS))
        q.submit(Kind.CLASSIFY, "c1") { sorted.countDown() }
        q.submit(Kind.CLASSIFY, "c2") { sorted.countDown() }
        assertTrue("stage 1 must not wait for Whisper", sorted.await(2, TimeUnit.SECONDS))
        assertEquals(Kind.TRANSCRIBE, q.runningSlow)
        releaseWhisper.countDown()
    }

    @Test fun eachLaneKeepsItsPriorities() {
        val order = Collections.synchronizedList(ArrayList<String>())
        val gate = CountDownLatch(1)
        val done = CountDownLatch(1)
        val q = WorkQueue("order")
        q.submit(Kind.PRELOAD, "preload") { gate.await() } // blocks the speech lane while we queue
        q.submit(Kind.COMPRESS, "z1") { order += "z1" }
        q.submit(Kind.TRANSCRIBE, "t1") { order += "t1" }
        q.submit(Kind.PROVISIONAL, "p1") { order += "p1" }
        q.submit(Kind.CALLBACK, "stop") {
            order += "stop"
            done.countDown()
        }
        gate.countDown()
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("p1", "t1", "z1", "stop"), order)
    }

    @Test fun callbackWaitsForBothLanesIncludingWorkQueuedByStage1() {
        val order = Collections.synchronizedList(ArrayList<String>())
        val gate = CountDownLatch(1)
        val done = CountDownLatch(1)
        val q = WorkQueue("drain")
        q.submit(Kind.CLASSIFY, "c1") {
            gate.await()
            order += "c1"
            // sorting found speech: its transcription is queued while the callback is already waiting
            q.submit(Kind.TRANSCRIBE, "t1") { order += "t1" }
        }
        q.submit(Kind.CALLBACK, "stop") {
            order += "stop"
            done.countDown()
        }
        Thread.sleep(200)
        assertFalse("callback must wait for stage 1", order.contains("stop"))
        gate.countDown()
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("c1", "t1", "stop"), order)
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
