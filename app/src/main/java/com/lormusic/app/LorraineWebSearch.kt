package com.lormusic.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private val remoteBitmapCache = object : LruCache<String, Bitmap>(24) {}

@Composable
fun RemoteUrlImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    var bmp by remember(url) { mutableStateOf(remoteBitmapCache.get(url)) }
    LaunchedEffect(url) {
        if (bmp == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 9000
                        readTimeout = 12000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) LorMusic/1.9.2")
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { BitmapFactory.decodeStream(it) }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
            if (loaded != null) {
                remoteBitmapCache.put(url, loaded)
                bmp = loaded
            }
        }
    }
    val ready = bmp
    if (ready != null) {
        Image(
            bitmap = ready.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh))
    }
}

data class WebSearchResult(
    val title: String,
    val snippet: String,
    val url: String
)

object LorraineWebSearch {
    private const val UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    suspend fun searchWeb(query: String, lang: String = "ru", limit: Int = 5): List<WebSearchResult> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext emptyList()
            val results = mutableListOf<WebSearchResult>()

            // 1. DuckDuckGo HTML search
            runCatching {
                val enc = URLEncoder.encode(clean, "UTF-8")
                val conn = (URL("https://html.duckduckgo.com/html/?q=$enc").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000
                    readTimeout = 12000
                    setRequestProperty("User-Agent", UA)
                    setRequestProperty("Accept-Language", "$lang,en;q=0.8")
                }
                val html = try {
                    if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else ""
                } finally {
                    conn.disconnect()
                }
                if (html.isNotBlank()) {
                    val blockRegex = Regex(
                        """<a[^>]*class="result__a"[^>]*href="([^"]+)"[^>]*>(.*?)</a>.*?<a[^>]*class="result__snippet"[^>]*>(.*?)</a>""",
                        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
                    )
                    blockRegex.findAll(html).take(limit).forEach { m ->
                        val rawUrl = stripHtml(m.groupValues[1])
                        val title = stripHtml(m.groupValues[2])
                        val snippet = stripHtml(m.groupValues[3])
                        if (title.isNotBlank() && snippet.isNotBlank()) {
                            results += WebSearchResult(title, snippet, normalizeDdgUrl(rawUrl))
                        }
                    }
                }
            }

            // 2. Wikipedia search supplement/fallback (great for logos, brands, facts, tech)
            if (results.size < 3) {
                val wikiLang = when (lang) {
                    "ru", "uk", "de", "pl", "kk" -> lang
                    else -> "en"
                }
                val wiki = queryWikipedia(clean, wikiLang, 3) +
                    if (wikiLang != "en") queryWikipedia(clean, "en", 2) else emptyList()
                wiki.forEach { w ->
                    if (results.none { it.title.equals(w.title, ignoreCase = true) }) {
                        results += w
                    }
                }
            }

            results.take(limit)
        }

    private fun queryWikipedia(query: String, wikiLang: String, limit: Int): List<WebSearchResult> =
        runCatching {
            val enc = URLEncoder.encode(query, "UTF-8")
            val url = "https://$wikiLang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$enc&srlimit=$limit&format=json&utf8=1"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 9000
                setRequestProperty("User-Agent", "LorMusic-Lorraine/1.9.2")
            }
            val body = try {
                if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            } finally {
                conn.disconnect()
            }
            if (body.isBlank()) return emptyList()
            val arr = JSONObject(body).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val snippet = stripHtml(item.optString("snippet"))
                    if (title.isNotBlank()) {
                        val pageUrl = "https://$wikiLang.wikipedia.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8")}"
                        add(WebSearchResult(title, snippet, pageUrl))
                    }
                }
            }
        }.getOrDefault(emptyList())

    suspend fun searchImages(query: String, limit: Int = 4): List<String> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext emptyList()
            val urls = mutableListOf<String>()

            // 1. DuckDuckGo Image Search (vqd token -> i.js)
            runCatching {
                val enc = URLEncoder.encode(clean, "UTF-8")
                val initConn = (URL("https://duckduckgo.com/?q=$enc&iax=images&ia=images").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000
                    readTimeout = 10000
                    setRequestProperty("User-Agent", UA)
                }
                val page = try {
                    if (initConn.responseCode in 200..299) initConn.inputStream.bufferedReader().use { it.readText() } else ""
                } finally {
                    initConn.disconnect()
                }
                val vqd = Regex("""vqd=["']?([0-9a-zA-Z_-]+)["']?""").find(page)?.groupValues?.get(1)
                if (!vqd.isNullOrBlank()) {
                    val apiUrl = "https://duckduckgo.com/i.js?l=us-en&o=json&q=$enc&vqd=${URLEncoder.encode(vqd, "UTF-8")}&f=,,,&p=1"
                    val imgConn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 9000
                        readTimeout = 10000
                        setRequestProperty("User-Agent", UA)
                        setRequestProperty("Referer", "https://duckduckgo.com/")
                        setRequestProperty("Accept", "application/json")
                    }
                    val jsonText = try {
                        if (imgConn.responseCode == 200) imgConn.inputStream.bufferedReader().use { it.readText() } else ""
                    } finally {
                        imgConn.disconnect()
                    }
                    if (jsonText.isNotBlank()) {
                        val results = JSONObject(jsonText).optJSONArray("results") ?: JSONArray()
                        for (i in 0 until results.length()) {
                            if (urls.size >= limit) break
                            val obj = results.optJSONObject(i) ?: continue
                            val imgUrl = obj.optString("image").ifBlank { obj.optString("thumbnail") }
                            if (imgUrl.startsWith("https://") && !imgUrl.endsWith(".svg", true)) {
                                urls += imgUrl
                            }
                        }
                    }
                }
            }

            // 2. Wikimedia Commons fallback if DDG returned nothing
            if (urls.isEmpty()) {
                runCatching {
                    val enc = URLEncoder.encode(clean, "UTF-8")
                    val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$enc&gsrlimit=8&prop=imageinfo&iiprop=url&iiurlwidth=640&format=json"
                    val conn = (URL(api).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 10000
                        setRequestProperty("User-Agent", "LorMusic-Lorraine/1.9.2")
                    }
                    val body = try {
                        if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
                    } finally {
                        conn.disconnect()
                    }
                    val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
                    val keys = pages?.keys()
                    while (keys != null && keys.hasNext() && urls.size < limit) {
                        val pageObj = pages.optJSONObject(keys.next()) ?: continue
                        val info = pageObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                        val thumb = info.optString("thumburl").ifBlank { info.optString("url") }
                        if (thumb.startsWith("https://") && !thumb.endsWith(".svg", true) && !thumb.endsWith(".pdf", true)) {
                            urls += thumb
                        }
                    }
                }
            }

            urls.distinct().take(limit)
        }

    fun formatWebContext(results: List<WebSearchResult>): String {
        if (results.isEmpty()) return ""
        return buildString {
            appendLine("Web search results:")
            results.forEachIndexed { idx, r ->
                appendLine("${idx + 1}. ${r.title} (${r.url})")
                appendLine("   ${r.snippet}")
            }
        }.trim()
    }

    private fun normalizeDdgUrl(raw: String): String {
        val uddg = Regex("""[?&]uddg=([^&]+)""").find(raw)?.groupValues?.get(1)
        if (!uddg.isNullOrBlank()) {
            return runCatching { java.net.URLDecoder.decode(uddg, "UTF-8") }.getOrDefault(raw)
        }
        return if (raw.startsWith("//")) "https:$raw" else raw
    }

    private fun stripHtml(s: String): String =
        s.replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
