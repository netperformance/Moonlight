/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.data

import org.json.JSONArray
import org.json.JSONObject

/** JSON (de)serialization of a night (session.json). Pure functions, unit-tested. */
object SessionJson {
    fun encode(s: Session) = JSONObject().apply {
        put("id", s.id)
        put("startedAt", s.startedAt)
        put("endedAt", s.endedAt ?: JSONObject.NULL)
        put("sensitivityDb", s.sensitivityDb.toDouble())
        put("lastAliveMs", s.lastAliveMs ?: JSONObject.NULL)
        put("interrupted", s.interrupted)
        put(
            "segments",
            JSONArray().apply {
                s.segments.forEach { g ->
                    put(
                        JSONObject().apply {
                            put("index", g.index)
                            put("file", g.file)
                            put("startMs", g.startMs)
                            put("durationMs", g.durationMs)
                            put("analyzed", g.analyzed)
                            put("category", g.category?.name ?: JSONObject.NULL)
                            put("score", g.score.toDouble())
                            put("topLabels", JSONArray(g.topLabels))
                            put("speechFraction", g.speechFraction.toDouble())
                            put("text", g.text ?: JSONObject.NULL)
                            put("transcribeMs", g.transcribeMs)
                            put("analyzeMs", g.analyzeMs)
                            put("error", g.error ?: JSONObject.NULL)
                            put("windows", g.windows ?: JSONObject.NULL)
                            put(
                                "events",
                                JSONArray().apply {
                                    g.events.forEach { e ->
                                        put(
                                            JSONObject().apply {
                                                put("startOffsetMs", e.startOffsetMs)
                                                put("endOffsetMs", e.endOffsetMs)
                                                put("category", e.category.name)
                                                put("prob", e.prob.toDouble())
                                                put("text", e.text ?: JSONObject.NULL)
                                                put("whisperP", e.whisperP?.toDouble() ?: JSONObject.NULL)
                                                put("noSpeechProb", e.noSpeechProb?.toDouble() ?: JSONObject.NULL)
                                                put("favorite", e.favorite)
                                                put("hidden", e.hidden)
                                                put("clarity", e.clarity?.toDouble() ?: JSONObject.NULL)
                                                put("pending", e.pending)
                                                put("provisionalText", e.provisionalText ?: JSONObject.NULL)
                                                put("levelDb", e.levelDb?.toDouble() ?: JSONObject.NULL)
                                                e.peaks?.let { p -> put("peaks", JSONArray(p.map { v -> (v * 100).toInt() })) }
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    )
                }
            }
        )
    }

    fun decode(o: JSONObject): Session {
        val arr = o.optJSONArray("segments") ?: JSONArray()
        val segs = (0 until arr.length()).map { i ->
            val g = arr.getJSONObject(i)
            val labels = g.optJSONArray("topLabels")
            Segment(
                index = g.getInt("index"), file = g.getString("file"),
                startMs = g.getLong("startMs"), durationMs = g.getLong("durationMs"),
                analyzed = g.optBoolean("analyzed"),
                category = if (g.isNull("category")) null else Category.of(g.optString("category")),
                score = g.optDouble("score", 0.0).toFloat(),
                topLabels = labels?.let { l -> (0 until l.length()).map { l.getString(it) } } ?: emptyList(),
                speechFraction = g.optDouble("speechFraction", 0.0).toFloat(),
                text = if (g.isNull("text")) null else g.optString("text"),
                transcribeMs = g.optLong("transcribeMs"),
                analyzeMs = g.optLong("analyzeMs"),
                error = if (g.isNull("error")) null else g.optString("error"),
                windows = if (g.isNull("windows")) null else g.optString("windows"),
                events = g.optJSONArray("events")?.let { ev ->
                    (0 until ev.length()).mapNotNull { k ->
                        val e = ev.getJSONObject(k)
                        val c = Category.of(e.optString("category")) ?: return@mapNotNull null
                        Event(
                            startOffsetMs = e.getLong("startOffsetMs"), endOffsetMs = e.getLong("endOffsetMs"),
                            category = c, prob = e.optDouble("prob", 0.0).toFloat(),
                            text = if (e.isNull("text")) null else e.optString("text"),
                            whisperP = if (e.isNull("whisperP")) null else e.optDouble("whisperP").toFloat(),
                            noSpeechProb = if (e.isNull("noSpeechProb")) null else e.optDouble("noSpeechProb").toFloat(),
                            favorite = e.optBoolean("favorite"), hidden = e.optBoolean("hidden"),
                            clarity = if (e.isNull("clarity")) null else e.optDouble("clarity").toFloat(),
                            pending = e.optBoolean("pending"),
                            provisionalText = if (e.isNull("provisionalText")) null else e.optString("provisionalText"),
                            levelDb = if (e.isNull("levelDb")) null else e.optDouble("levelDb").toFloat(),
                            peaks = e.optJSONArray("peaks")?.let { a -> List(a.length()) { i -> a.getInt(i) / 100f } }
                        )
                    }
                } ?: emptyList()
            )
        }
        return Session(
            id = o.getString("id"),
            startedAt = o.getLong("startedAt"),
            endedAt = if (o.isNull("endedAt")) null else o.getLong("endedAt"),
            sensitivityDb = o.optDouble("sensitivityDb", 10.0).toFloat(),
            lastAliveMs = if (o.isNull("lastAliveMs")) null else o.optLong("lastAliveMs"),
            interrupted = o.optBoolean("interrupted"),
            segments = segs
        )
    }
}
