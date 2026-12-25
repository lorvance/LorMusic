package com.lormusic.app.service

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import android.util.Base64
import android.util.LruCache
import com.lormusic.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPOutputStream

internal data class ServerMixPlan(
    val style: String,
    val overlapMs: Long,
    val tailTrimMs: Long,
    val cueMs: Long,
    val speed: Float,
    val levelMatch: Double,
    val outgoingBpm: Double?,
    val incomingBpm: Double?
)

/**
 * Connects to the LorMusic Oracle server (/automix/plan) running AkeHook's mixingbyakezhan.onnx
 * model server-side so no ONNX inference runs locally on the phone.
 */
internal class ServerAutoMixClient(private val context: Context) {
    private val cache = LruCache<String, ServerMixPlan>(32)

    private fun serverOrigin(): String {
        val ep = BuildConfig.LORRAINE_ENDPOINT.trim()
        if (ep.isBlank()) return ""
        return runCatching {
            val u = URL(ep)
            "${u.protocol}://${u.authority}"
        }.getOrDefault("")
    }

    suspend fun requestPlan(
        outgoingUri: Uri,
        incomingUri: Uri,
        outgoingDurationMs: Long,
        incomingDurationMs: Long
    ): ServerMixPlan? = withContext(Dispatchers.IO) {
        val origin = serverOrigin()
        if (origin.isBlank()) return@withContext null
        val key = "$outgoingUri->$incomingUri"
        cache.get(key)?.let { return@withContext it }

        val (outPcm, inPcm) = coroutineScope {
            val a = async { extractPcmMono(outgoingUri, ending = true) }
            val b = async { extractPcmMono(incomingUri, ending = false) }
            a.await() to b.await()
        }
        if (outPcm == null || inPcm == null) return@withContext null

        val outB64 = Base64.encodeToString(gzipBytes(outPcm), Base64.NO_WRAP)
        val inB64 = Base64.encodeToString(gzipBytes(inPcm), Base64.NO_WRAP)

        val payload = JSONObject()
            .put("sample_rate", TARGET_RATE)
            .put("gzip", true)
            .put("outgoing_duration_ms", outgoingDurationMs)
            .put("incoming_duration_ms", incomingDurationMs.coerceAtLeast(30_000L))
            .put("outgoing_pcm", outB64)
            .put("incoming_pcm", inB64)
            .toString()

        runCatching {
            val conn = (URL("$origin/automix/plan").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 7000
                readTimeout = 14000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "LorMusic-Android")
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode != 200) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                ServerMixPlan(
                    style = json.optString("style", "simple"),
                    overlapMs = json.optLong("overlap_ms", 3200L).coerceIn(1400L, 10_000L),
                    tailTrimMs = json.optLong("tail_trim_ms", 0L).coerceIn(0L, 5000L),
                    cueMs = json.optLong("cue_ms", 0L).coerceIn(0L, 7000L),
                    speed = json.optDouble("speed", 1.0).toFloat().coerceIn(0.92f, 1.08f),
                    levelMatch = json.optDouble("level_match", 1.0).coerceIn(0.70, 1.35),
                    outgoingBpm = json.optDouble("outgoing_bpm").takeIf { !it.isNaN() },
                    incomingBpm = json.optDouble("incoming_bpm").takeIf { !it.isNaN() }
                ).also { cache.put(key, it) }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun gzipBytes(raw: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream(raw.size / 2)
        GZIPOutputStream(baos).use { it.write(raw) }
        return baos.toByteArray()
    }

    private suspend fun extractPcmMono(uri: Uri, ending: Boolean): ByteArray? {
        if (uri.scheme != "file" && uri.scheme != "content") return null
        if (uri.scheme == "file" && uri.path?.let { !File(it).isFile } == true) return null
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return null
            val format = extractor.getTrackFormat(track)
            if (ending && !format.containsKey(MediaFormat.KEY_DURATION)) return null
            val windowUs = CLIP_SECONDS * 1_000_000L
            val endUs = if (ending) format.getLong(MediaFormat.KEY_DURATION) else windowUs
            val startUs = if (ending) (endUs - windowUs).coerceAtLeast(0L) else 0L
            extractor.selectTrack(track)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val decoder = MediaCodec.createDecoderByType(mime)
            try {
                decoder.configure(format, null, null, 0)
                decoder.start()
                var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                val maxSamples = TARGET_RATE * CLIP_SECONDS
                val outBuf = ByteBuffer.allocate(maxSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
                var produced = 0
                var fracPos = 0.0
                var endOfInput = false
                val info = MediaCodec.BufferInfo()
                val deadline = SystemClock.elapsedRealtime() + 4500L

                while (produced < maxSamples && SystemClock.elapsedRealtime() < deadline) {
                    currentCoroutineContext().ensureActive()
                    val input = if (endOfInput) -1 else decoder.dequeueInputBuffer(5000)
                    if (input >= 0) {
                        val buffer = checkNotNull(decoder.getInputBuffer(input))
                        val ts = extractor.sampleTime
                        val len = if (ts in 0..endUs) extractor.readSampleData(buffer, 0) else -1
                        endOfInput = len < 0
                        decoder.queueInputBuffer(
                            input, 0, len.coerceAtLeast(0), ts.coerceAtLeast(0),
                            if (endOfInput) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                        )
                        if (!endOfInput) extractor.advance()
                    }
                    val output = decoder.dequeueOutputBuffer(info, 5000)
                    if (output == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val pcm = decoder.outputFormat
                        sampleRate = pcm.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = pcm.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        if (pcm.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                            pcm.getInteger(MediaFormat.KEY_PCM_ENCODING) != AudioFormat.ENCODING_PCM_16BIT
                        ) return null
                    } else if (output >= 0) {
                        val buffer = decoder.getOutputBuffer(output)
                        if (buffer != null && info.presentationTimeUs >= startUs && info.size >= 2 * channels) {
                            buffer.order(ByteOrder.nativeOrder())
                            buffer.limit(info.offset + info.size)
                            buffer.position(info.offset)
                            val step = sampleRate.toDouble() / TARGET_RATE.toDouble()
                            val frameCount = info.size / (2 * channels)
                            var idx = 0
                            while (idx < frameCount && produced < maxSamples) {
                                var sum = 0
                                for (c in 0 until channels) {
                                    sum += buffer.short.toInt()
                                }
                                val mono = (sum / channels).coerceIn(-32768, 32767).toShort()
                                if (fracPos <= idx.toDouble()) {
                                    outBuf.putShort(mono)
                                    produced++
                                    fracPos += step
                                }
                                idx++
                            }
                            fracPos -= frameCount.toDouble()
                            if (fracPos < 0.0) fracPos = 0.0
                        }
                        decoder.releaseOutputBuffer(output, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    }
                }
                if (produced < TARGET_RATE * 2) return null
                return outBuf.array().copyOf(produced * 2)
            } finally {
                decoder.release()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        } finally {
            extractor.release()
        }
    }

    companion object {
        private const val TARGET_RATE = 11025
        private const val CLIP_SECONDS = 14
    }
}
