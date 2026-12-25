package com.lormusic.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPOutputStream

internal data class DesktopServerMixPlan(
    val overlapMs: Long,
    val tailTrimMs: Long,
    val cueMs: Long,
    val speed: Float,
    val levelMatch: Double
)

internal object DesktopAutoMix {
    private val prefsFile get() = dataDir.resolve("desktop-193-prefs.properties")
    private var loaded = false
    private val planCache = ConcurrentHashMap<String, DesktopServerMixPlan>()

    var enabled by mutableStateOf(false)
        private set

    var updateNotificationsEnabled by mutableStateOf(true)
        private set

    private var lastNotifiedVersion: String = ""

    fun ensureLoaded() {
        if (loaded) return
        loaded = true
        runCatching {
            if (prefsFile.isFile) {
                val p = Properties()
                prefsFile.inputStream().use { p.load(it) }
                enabled = p.getProperty("automix", "false").toBoolean()
                updateNotificationsEnabled = p.getProperty("update_notify", "true").toBoolean()
                lastNotifiedVersion = p.getProperty("last_notified_version", "")
            }
        }
    }

    private fun save() {
        runCatching {
            prefsFile.parentFile?.mkdirs()
            val p = Properties()
            p.setProperty("automix", enabled.toString())
            p.setProperty("update_notify", updateNotificationsEnabled.toString())
            p.setProperty("last_notified_version", lastNotifiedVersion)
            prefsFile.outputStream().use { p.store(it, "LorMusic Desktop 1.9.3") }
        }
    }

    fun setAutoMixEnabled(value: Boolean) {
        ensureLoaded()
        enabled = value
        save()
    }

    fun setUpdateNotifyEnabled(value: Boolean) {
        ensureLoaded()
        updateNotificationsEnabled = value
        save()
    }

    fun notifyNewRelease(version: String, notes: String) {
        ensureLoaded()
        if (!updateNotificationsEnabled || version.isBlank() || version == lastNotifiedVersion) return
        lastNotifiedVersion = version
        save()
        val firstLine = notes.lineSequence()
            .map { it.trim().trimStart('-', '*', '#', ' ') }
            .firstOrNull { it.isNotBlank() }
            ?: "Доступна новая версия LorMusic $version"
        val title = "LorMusic $version"
        val os = System.getProperty("os.name", "").lowercase()
        runCatching {
            if (os.contains("linux")) {
                ProcessBuilder("notify-send", "-a", "LorMusic", "-i", "lormusic-desktop", title, firstLine)
                    .redirectErrorStream(true)
                    .start()
            } else if (SystemTray.isSupported()) {
                val tray = SystemTray.getSystemTray()
                val img = Toolkit.getDefaultToolkit().createImage(ByteArray(0))
                val icon = TrayIcon(img, "LorMusic").apply { isImageAutoSize = true }
                tray.add(icon)
                icon.displayMessage(title, firstLine, TrayIcon.MessageType.INFO)
                Thread {
                    Thread.sleep(6000)
                    runCatching { tray.remove(icon) }
                }.apply { isDaemon = true }.start()
            }
        }
    }

    private fun gzipBytes(raw: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream(raw.size / 2)
        GZIPOutputStream(baos).use { it.write(raw) }
        return baos.toByteArray()
    }

    private fun extractPcmWithFfmpeg(filePath: String, ending: Boolean): ByteArray? = runCatching {
        val f = File(filePath)
        if (!f.isFile) return null
        val cmd = if (ending) {
            listOf("ffmpeg", "-v", "error", "-sseof", "-14", "-i", f.absolutePath, "-t", "14", "-ac", "1", "-ar", "11025", "-f", "s16le", "pipe:1")
        } else {
            listOf("ffmpeg", "-v", "error", "-i", f.absolutePath, "-t", "14", "-ac", "1", "-ar", "11025", "-f", "s16le", "pipe:1")
        }
        val proc = ProcessBuilder(cmd).start()
        val bytes = proc.inputStream.use { it.readBytes() }
        proc.waitFor()
        bytes.takeIf { it.size >= 11025 * 4 }
    }.getOrNull()

    suspend fun requestPlan(
        outgoingPath: String,
        incomingPath: String,
        outgoingDurationMs: Long,
        incomingDurationMs: Long
    ): DesktopServerMixPlan? = withContext(Dispatchers.IO) {
        val origin = resolveServerOrigin()
        if (origin.isBlank()) return@withContext null
        val key = "$outgoingPath->$incomingPath"
        planCache[key]?.let { return@withContext it }

        val outPcm = extractPcmWithFfmpeg(outgoingPath, ending = true) ?: return@withContext null
        val inPcm = extractPcmWithFfmpeg(incomingPath, ending = false) ?: return@withContext null
        val payload = JSONObject()
            .put("sample_rate", 11025)
            .put("gzip", true)
            .put("outgoing_duration_ms", outgoingDurationMs)
            .put("incoming_duration_ms", incomingDurationMs.coerceAtLeast(30_000L))
            .put("outgoing_pcm", Base64.getEncoder().encodeToString(gzipBytes(outPcm)))
            .put("incoming_pcm", Base64.getEncoder().encodeToString(gzipBytes(inPcm)))
            .toString()

        runCatching {
            val conn = (URL("$origin/automix/plan").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 7000
                readTimeout = 14000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode != 200) return@runCatching null
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                DesktopServerMixPlan(
                    overlapMs = json.optLong("overlap_ms", 6000L).coerceIn(4800L, 10_000L),
                    tailTrimMs = json.optLong("tail_trim_ms", 0L).coerceIn(0L, 5000L),
                    cueMs = json.optLong("cue_ms", 0L).coerceIn(0L, 6500L),
                    speed = json.optDouble("speed", 1.0).toFloat().coerceIn(0.92f, 1.08f),
                    levelMatch = json.optDouble("level_match", 1.0).coerceIn(0.70, 1.35)
                ).also { planCache[key] = it }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
