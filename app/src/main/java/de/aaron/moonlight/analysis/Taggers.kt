/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.analysis

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import java.io.FileInputStream
import java.nio.FloatBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import org.tensorflow.lite.Interpreter

private fun mapAsset(ctx: Context, name: String): MappedByteBuffer {
    val fd = ctx.assets.openFd(name)
    FileInputStream(fd.fileDescriptor).use { s ->
        return s.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
    }
}

fun readLabels(ctx: Context, asset: String): List<String> =
    ctx.assets.open(asset).bufferedReader().readLines().drop(1).filter { it.isNotBlank() }.map {
        val p = it.split(',', limit = 3)
        if (p.size < 3) it else p[2].trim().trim('"')
    }

/** YAMNet (LiteRT): 0,975-s-Fenster, Hop 0,25 s -> [W][521] */
class Yamnet(ctx: Context) {
    val labels = readLabels(ctx, "yamnet_class_map.csv")
    private val interpreter = Interpreter(mapAsset(ctx, "yamnet.tflite"), Interpreter.Options().setNumThreads(2))

    fun windows(audio: FloatArray, hop: Int = 4000): Array<FloatArray> {
        val win = 15600
        val out = ArrayList<FloatArray>()
        val input = FloatArray(win)
        var start = 0
        while (true) {
            val len = minOf(win, audio.size - start)
            if (len <= 0) break
            input.fill(0f)
            System.arraycopy(audio, start, input, 0, len)
            val o = Array(1) { FloatArray(labels.size) }
            interpreter.run(input, o)
            out.add(o[0])
            if (start + win >= audio.size) break
            start += hop
        }
        return out.toTypedArray()
    }

    fun close() = interpreter.close()
}

/** EfficientAT mn40_as_ext (ONNX Runtime): 3-s-Fenster bei 32 kHz, Hop 1 s -> [W][527] */
class EfficientAt(ctx: Context) {
    val labels = readLabels(ctx, "audioset_labels.csv")
    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession = env.createSession(
        mapAsset(ctx, MODEL),
        OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(4)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
    )

    /** @return Paar aus Scores und Fensterstartzeiten in Sekunden */
    fun windows(audio16k: FloatArray): Pair<Array<FloatArray>, DoubleArray> {
        var x = Dsp.up2(audio16k)
        val w = (WIN_S * SR).toInt()
        val h = (HOP_S * SR).toInt()
        if (x.size < w) x = x.copyOf(w)
        val starts = ArrayList<Int>()
        var s = 0
        while (s <= x.size - w) {
            starts.add(s)
            s += h
        }
        if (starts.last() + w < x.size) starts.add(x.size - w)
        val res = Array(starts.size) { i ->
            val buf = FloatBuffer.wrap(x, starts[i], w).slice()
            OnnxTensor.createTensor(env, buf, longArrayOf(1, w.toLong())).use { t ->
                session.run(mapOf("wav" to t)).use { r ->
                    @Suppress("UNCHECKED_CAST")
                    (r[0].value as Array<FloatArray>)[0]
                }
            }
        }
        return res to DoubleArray(starts.size) { starts[it].toDouble() / SR }
    }

    fun close() = session.close()

    companion object {
        const val MODEL = "mn40_as_ext.onnx"
        const val SR = 32000
        const val WIN_S = 3.0
        const val HOP_S = 1.0
    }
}
