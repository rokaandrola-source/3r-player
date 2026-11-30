package com.mohamedgamil.r3player.data.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Loudness per [stepMs] (0..1, normalised to the loudest step) plus the track length. */
class Envelope(val stepMs: Int, val values: FloatArray, val durationMs: Long)

/** Decodes a track once (on-device, offline) just to measure how loud each moment is. */
object AudioAnalyzer {

    private const val MAX_MINUTES = 15

    suspend fun analyze(ctx: Context, uri: Uri, stepMs: Int = 250): Envelope? = withContext(Dispatchers.Default) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(ctx, uri, null)
            var track = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) { track = i; format = f; break }
            }
            if (track < 0 || format == null) return@withContext null
            extractor.selectTrack(track)

            val c = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            codec = c
            c.configure(format, null, null, 0)
            c.start()

            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var isFloat = false
            var perStep = sampleRate.toLong() * channels * stepMs / 1000
            val levels = ArrayList<Float>()
            var acc = 0.0
            var cnt = 0L
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val maxSteps = MAX_MINUTES * 60 * 1000 / stepMs

            while (!outputDone && levels.size < maxSteps) {
                coroutineContext.ensureActive()
                if (!inputDone) {
                    val i = c.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val buf = c.getInputBuffer(i)!!
                        val n = extractor.readSampleData(buf, 0)
                        if (n < 0) {
                            c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            c.queueInputBuffer(i, 0, n, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val o = c.dequeueOutputBuffer(info, 10_000)
                when {
                    o >= 0 -> {
                        val out = c.getOutputBuffer(o)!!
                        out.order(ByteOrder.nativeOrder())
                        out.position(info.offset)
                        out.limit(info.offset + info.size)
                        if (isFloat) {
                            val fb = out.asFloatBuffer()
                            while (fb.hasRemaining()) {
                                val v = fb.get().toDouble()
                                acc += v * v; cnt++
                                if (cnt >= perStep) { levels.add(sqrt(acc / cnt).toFloat()); acc = 0.0; cnt = 0 }
                            }
                        } else {
                            val sb = out.asShortBuffer()
                            while (sb.hasRemaining()) {
                                val v = sb.get() / 32768.0
                                acc += v * v; cnt++
                                if (cnt >= perStep) { levels.add(sqrt(acc / cnt).toFloat()); acc = 0.0; cnt = 0 }
                            }
                        }
                        c.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val f = c.outputFormat
                        sampleRate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        isFloat = f.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                            f.getInteger(MediaFormat.KEY_PCM_ENCODING) == android.media.AudioFormat.ENCODING_PCM_FLOAT
                        perStep = sampleRate.toLong() * channels * stepMs / 1000
                    }
                }
            }
            if (levels.isEmpty()) return@withContext null

            val peak = levels.max().coerceAtLeast(1e-6f)
            val values = FloatArray(levels.size) { sqrt(levels[it] / peak) }   // sqrt: quiet parts stay visible
            val durMs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) / 1000
            else values.size.toLong() * stepMs
            Envelope(stepMs, values, durMs.coerceAtLeast(values.size.toLong() * stepMs / 2))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            extractor.release()
        }
    }
}
