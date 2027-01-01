package com.lormusic.llib

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Internal locked-down HTTPS transport for LLIB.
 * Not exposed to fork code: forks cannot call arbitrary endpoints or change the server URL.
 */
internal object LlibTransport {
    internal const val VERSION = "1.10.3.1"
    private const val ORIGIN = "https://lormusic.duckdns.org"

    @Volatile
    private var forkKey: String = ""

    @Volatile
    private var forkName: String = "LorMusicFork"

    @Volatile
    internal var bearerToken: String = ""

    internal fun configure(key: String, name: String) {
        val k = key.trim()
        require(k.startsWith("llib_fk_") && k.length >= 20) {
            "Invalid LLIB Fork Key. Obtain an official key from the LorMusic author."
        }
        forkKey = k
        forkName = name.trim().take(48).ifBlank { "LorMusicFork" }
    }

    internal fun fullUrl(relativeOrAbsolute: String): String =
        if (relativeOrAbsolute.startsWith("https://")) relativeOrAbsolute else "$ORIGIN$relativeOrAbsolute"

    internal suspend fun getJson(path: String, auth: Boolean = false): Result<JSONObject> =
        request("GET", path, null, auth)

    internal suspend fun postJson(path: String, body: JSONObject, auth: Boolean = false): Result<JSONObject> =
        request("POST", path, body, auth)

    private suspend fun request(
        method: String,
        path: String,
        body: JSONObject?,
        auth: Boolean
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val k = forkKey
            check(k.isNotBlank()) { "LlibClient.init(forkKey, forkName) must be called before making requests." }
            val conn = (URL("$ORIGIN$path").openConnection() as HttpsURLConnection).apply {
                requestMethod = method
                instanceFollowRedirects = false
                connectTimeout = 12_000
                readTimeout = 180_000
                setRequestProperty("User-Agent", "LLIB/$VERSION ($forkName)")
                setRequestProperty("X-LLIB-Key", k)
                setRequestProperty("X-LLIB-Client", forkName)
                setRequestProperty("X-LLIB-Version", VERSION)
                setRequestProperty("X-App-Client", "$forkName ($VERSION)")
                if (auth && bearerToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }
                if (body != null) {
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
            }
            val code = conn.responseCode
            val raw = runCatching {
                (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            conn.disconnect()
            val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (code !in 200..299) {
                throw IllegalStateException(json.optString("error").ifBlank { "HTTP $code" })
            }
            json
        }
    }
}
