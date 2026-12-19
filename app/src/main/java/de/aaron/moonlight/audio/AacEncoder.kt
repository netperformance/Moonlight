/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.audio

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Compresses a 16 kHz mono PCM16 clip to AAC-LC in an .m4a container (~32 kbit/s, ≈ 8× smaller
 * than WAV). Used only after a segment is fully analysed – the analysis always runs on the
 * original PCM. Plays with MediaPlayer like the WAV did.
 */
object AacEncoder {
    private const val MIME = MediaFormat.MIMETYPE_AUDIO_AAC
    const val BITRATE = 32_000
    private const val TIMEOUT_US = 10_000L

    /** Encodes [pcm] into [out] (written via a temp file, renamed when complete). */
    fun encode(pcm: ShortArray, sampleRate: Int, out: File) {
        val tmp = File(out.parentFile, out.name + ".tmp")
        val format = MediaFormat.createAudioFormat(MIME, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BITRATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val codec = MediaCodec.createEncoderByType(MIME)
        val muxer = MediaMuxer(tmp.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var track = -1
        var muxing = false
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val info = MediaCodec.BufferInfo()
            var inPos = 0
            var inputDone = false
            var outputDone = false
            while (!outputDone) {
                if (!inputDone) {
                    val i = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (i >= 0) {
                        val buf = codec.getInputBuffer(i)!!
                        buf.clear()
                        val n = minOf(buf.remaining() / 2, pcm.size - inPos)
                        if (n <= 0) {
                            codec.queueInputBuffer(i, 0, 0, ptsUs(inPos, sampleRate), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val bb = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN)
                            for (k in 0 until n) bb.putShort(pcm[inPos + k])
                            buf.put(bb.array())
                            codec.queueInputBuffer(i, 0, n * 2, ptsUs(inPos, sampleRate), 0)
                            inPos += n
                        }
                    }
                }
                val o = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxing = true
                    }
                    o >= 0 -> {
                        val data = codec.getOutputBuffer(o)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && muxing) {
                            data.position(info.offset)
                            data.limit(info.offset + info.size)
                            muxer.writeSampleData(track, data, info)
                        }
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
            runCatching { if (muxing) muxer.stop() }
            muxer.release()
        }
        check(tmp.length() > 0) { "AAC encoder produced no data" }
        if (!tmp.renameTo(out)) {
            out.delete()
            check(tmp.renameTo(out)) { "cannot rename ${tmp.name}" }
        }
    }

    private fun ptsUs(samples: Int, sampleRate: Int) = samples * 1_000_000L / sampleRate
}
