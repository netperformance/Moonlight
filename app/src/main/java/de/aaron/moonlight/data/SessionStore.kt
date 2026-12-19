/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import de.aaron.moonlight.MoonlightApp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

/** Persistenz pro Nacht in sessions/<id>/session.json (org.json, synchronisiert). */
object SessionStore {
    private val lock = Any()
    private val _version = MutableStateFlow(0)

    /** Wird bei jeder Änderung erhöht -> UI lädt neu */
    val version: StateFlow<Int> = _version

    val root: File get() = File(MoonlightApp.appContext.filesDir, "sessions").apply { mkdirs() }

    fun dir(id: String) = File(root, id)
    private fun jsonFile(id: String) = File(dir(id), "session.json")

    fun create(sensitivityDb: Float): Session {
        val now = System.currentTimeMillis()
        val id = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.GERMANY).format(Date(now))
        val s = Session(id, now, null, sensitivityDb, emptyList())
        synchronized(lock) {
            dir(id).mkdirs()
            write(s)
        }
        bump()
        return s
    }

    fun load(id: String): Session? = synchronized(lock) {
        val f = jsonFile(id)
        if (!f.exists()) null else runCatching { SessionJson.decode(JSONObject(f.readText())) }.getOrNull()
    }

    fun list(): List<Session> = synchronized(lock) {
        (root.listFiles() ?: emptyArray()).filter { it.isDirectory }
            .mapNotNull { d -> runCatching { SessionJson.decode(JSONObject(File(d, "session.json").readText())) }.getOrNull() }
            .sortedByDescending { it.startedAt }
    }

    fun update(id: String, f: (Session) -> Session) {
        synchronized(lock) {
            val s = load(id) ?: return
            write(f(s))
        }
        bump()
    }

    fun addSegment(id: String, seg: Segment) = update(id) { it.copy(segments = it.segments + seg) }

    fun updateSegment(id: String, index: Int, f: (Segment) -> Segment) = update(id) { s ->
        s.copy(segments = s.segments.map { if (it.index == index) f(it) else it })
    }

    /** Ein Ereignis ändern (z.B. merken, ausblenden) */
    fun updateEvent(id: String, segIndex: Int, startOffsetMs: Long, f: (Event) -> Event) =
        updateSegment(id, segIndex) { s -> s.copy(events = s.events.map { if (it.startOffsetMs == startOffsetMs) f(it) else it }) }

    /** Belegter Speicher aller Nächte in Bytes */
    fun usedBytes(): Long = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /**
     * Nächte älter als [days] Tage aufräumen. Segmente mit gemerkten Ereignissen bleiben immer erhalten.
     */
    fun cleanup(days: Int) {
        if (days <= 0) return
        val limit = System.currentTimeMillis() - days * 86_400_000L
        for (s in list()) {
            if (s.startedAt >= limit || s.endedAt == null) continue
            val keep = s.segments.filter { g -> g.events.any { it.favorite } }
            synchronized(lock) {
                if (keep.isEmpty()) {
                    dir(s.id).deleteRecursively()
                    return@synchronized
                }
                s.segments.filter { it !in keep }.forEach { File(dir(s.id), it.file).delete() }
                write(s.copy(segments = keep.map { g -> g.copy(events = g.events.filter { it.favorite }) }))
            }
        }
        bump()
    }

    fun delete(id: String) {
        synchronized(lock) { dir(id).deleteRecursively() }
        bump()
    }

    private fun bump() {
        _version.value = _version.value + 1
    }

    private fun write(s: Session) {
        val f = jsonFile(s.id)
        val tmp = File(f.parentFile, "session.json.tmp")
        tmp.writeText(SessionJson.encode(s).toString(2))
        if (!tmp.renameTo(f)) {
            f.delete()
            tmp.renameTo(f)
        }
    }
}
