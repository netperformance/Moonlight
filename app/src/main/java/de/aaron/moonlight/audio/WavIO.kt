/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavIO {
    const val SAMPLE_RATE = 16000

    fun write(file: File, pcm: ShortArray, count: Int = pcm.size) {
        val dataLen = count * 2
        val bb = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray())
        bb.putInt(36 + dataLen)
        bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray())
        bb.putInt(16)
        bb.putShort(1)
        bb.putShort(1)
        bb.putInt(SAMPLE_RATE)
        bb.putInt(SAMPLE_RATE * 2)
        bb.putShort(2)
        bb.putShort(16)
        bb.put("data".toByteArray())
        bb.putInt(dataLen)
        for (i in 0 until count) bb.putShort(pcm[i])
        file.writeBytes(bb.array())
    }

    /** Reads the PCM16 samples of a mono WAV file */
    fun readPcm16(file: File): ShortArray {
        val f = readFloat(file)
        return ShortArray(f.size) { (f[it] * 32768f).toInt().coerceIn(-32768, 32767).toShort() }
    }

    /** Liest 16-bit-Mono-WAV als Float in [-1,1] (nimmt Standard-44-Byte-Header an, sucht aber "data"). */
    fun readFloat(file: File): FloatArray {
        RandomAccessFile(file, "r").use { raf ->
            val bytes = ByteArray(raf.length().toInt())
            raf.readFully(bytes)
            var off = 12
            var dataOff = 44
            var dataLen = bytes.size - 44
            while (off + 8 <= bytes.size) {
                val id = String(bytes, off, 4)
                val len = ByteBuffer.wrap(bytes, off + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (id == "data") {
                    dataOff = off + 8
                    dataLen = minOf(len, bytes.size - dataOff)
                    break
                }
                off += 8 + len
            }
            val sb = ByteBuffer.wrap(bytes, dataOff, dataLen).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            return FloatArray(sb.remaining()) { sb.get(it) / 32768f }
        }
    }
}
