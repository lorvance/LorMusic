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

    sealed class GitHubTarget {
        abstract val inferredFromText: Boolean
        data class Repo(val owner: String, val repo: String, override val inferredFromText: Boolean) : GitHubTarget()
        data class User(val username: String, override val inferredFromText: Boolean) : GitHubTarget()
    }

    private val reservedGhPaths = setOf(
        "topics", "explore", "settings", "marketplace", "notifications", "pulls", "issues",
        "sponsors", "features", "pricing", "login", "signup", "search", "about", "orgs", "enterprise"
    )
    private val fillerWords = setOf(
        "github", "гитхаб", "гитхабе", "гитхаба", "проект", "репо", "репозиторий", "профиль",
        "пользователь", "пользователя", "аккаунт", "юзер", "юзера", "project", "repo", "repository",
        "user", "profile", "account", "com", "на", "в", "про", "о", "и", "с", "по", "the", "a", "an", "of", "on"
    )

    fun detectGitHubTarget(prompt: String): GitHubTarget? {
        val text = prompt.trim()
        if (text.isEmpty()) return null

        // 1. Direct github.com/owner/repo or github.com/user URL
        val urlRegex = Regex("""(?:https?://)?(?:www\.)?github\.com/([A-Za-z0-9](?:[A-Za-z0-9-]{0,38}))(?:/([A-Za-z0-9_.-]{1,100}))?""", RegexOption.IGNORE_CASE)
        urlRegex.find(text)?.let { m ->
            val first = m.groupValues[1]
            val second = m.groupValues.getOrNull(2).orEmpty().removeSuffix(".git").trimEnd('/', '.', ',', ')', ']')
            if (first.lowercase() !in reservedGhPaths) {
                return if (second.isNotBlank() && second.lowercase() !in setOf("repositories", "stars", "followers", "following", "projects", "packages")) {
                    GitHubTarget.Repo(first, second, inferredFromText = false)
                } else {
                    GitHubTarget.User(first, inferredFromText = false)
                }
            }
        }

        val lower = text.lowercase()
        val mentionsGitHub = listOf("github", "гитхаб", "гітхаб", "репозитор", "репо ", "repo ", "коммит", "commit", "readme", "ридми")
            .any { lower.contains(it) }

        // 2. Natural-language owner/repo (e.g. "изучи на гитхабе проект lorvance/lormusic")
        val slashRegex = Regex("""(?:^|[\s("'`])([A-Za-z0-9][A-Za-z0-9-]{0,38})/([A-Za-z0-9_.-]{1,100})(?:$|[\s)"'`,.!?])""")
        if (mentionsGitHub || lower.contains("проект") || lower.contains("project")) {
            slashRegex.find(text)?.let { m ->
                val owner = m.groupValues[1]
                val repo = m.groupValues[2].removeSuffix(".git")
                if (owner.lowercase() !in reservedGhPaths && !owner.all { it.isDigit() } && !repo.all { it.isDigit() }) {
                    return GitHubTarget.Repo(owner, repo, inferredFromText = true)
                }
            }
        }

        // 3. Natural-language GitHub user/profile query
        if (mentionsGitHub) {
            val userPatterns = listOf(
                Regex("""(?:профил[ььяе]|пользовател[ььяе]|аккаунт[ае]?|юзер[ае]?|разработчик[ае]?|user|profile|account)\s+(?:на\s+(?:гитхаб[еа]?|github)\s+)?@?([A-Za-z0-9][A-Za-z0-9-]{1,38})""", RegexOption.IGNORE_CASE),
                Regex("""(?:гитхаб[еа]?|github)\s+(?:профил[ььяе]|пользовател[ььяе]|аккаунт[ае]?|юзер[ае]?|user|profile|account)?\s*@?([A-Za-z0-9][A-Za-z0-9-]{1,38})""", RegexOption.IGNORE_CASE),
                Regex("""@([A-Za-z0-9][A-Za-z0-9-]{1,38})""")
            )
            for (pat in userPatterns) {
                pat.find(text)?.let { m ->
                    val candidate = m.groupValues[1].trim()
                    if (candidate.lowercase() !in fillerWords && candidate.lowercase() !in reservedGhPaths) {
                        return GitHubTarget.User(candidate, inferredFromText = true)
                    }
                }
            }
        }
        return null
    }

    fun isGitHubFollowUpQuestion(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return listOf(
            "контрибутор", "коммит", "релиз", "соавтор", "автор", "ветк", "репозитор", "репо",
            "ридми", "readme", "contributor", "commit", "release", "co-author", "author", "branch", "pull request", "issue"
        ).any { lower.contains(it) }
    }

    private fun githubGet(apiUrl: String): String? = runCatching {
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 12000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "LorMusic-Lorraine/1.9.3")
        }
        try {
            if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    suspend fun fetchGitHubRepoContext(owner: String, repo: String): String = withContext(Dispatchers.IO) {
        val base = "https://api.github.com/repos/$owner/$repo"
        val repoBody = githubGet(base) ?: return@withContext "GitHub repository $owner/$repo could not be fetched (not found or API rate limit)."
        val repoJson = runCatching { JSONObject(repoBody) }.getOrNull()
            ?: return@withContext "Failed to parse GitHub repository $owner/$repo."

        val sb = StringBuilder()
        sb.appendLine("GitHub Repository: ${repoJson.optString("full_name", "$owner/$repo")}")
        sb.appendLine("URL: ${repoJson.optString("html_url", "https://github.com/$owner/$repo")}")
        val desc = repoJson.optString("description").trim()
        if (desc.isNotBlank() && desc != "null") sb.appendLine("Description: $desc")
        val lang = repoJson.optString("language").trim()
        if (lang.isNotBlank() && lang != "null") sb.appendLine("Primary language: $lang")
        sb.appendLine("Stars: ${repoJson.optInt("stargazers_count")} | Forks: ${repoJson.optInt("forks_count")} | Open issues: ${repoJson.optInt("open_issues_count")}")
        val license = repoJson.optJSONObject("license")?.optString("name").orEmpty()
        if (license.isNotBlank() && license != "null") sb.appendLine("License: $license")
        sb.appendLine("Default branch: ${repoJson.optString("default_branch", "main")} | Last pushed: ${repoJson.optString("pushed_at")}")

        // Root files
        githubGet("$base/contents")?.let { body ->
            runCatching {
                val arr = JSONArray(body)
                val entries = (0 until minOf(arr.length(), 28)).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val name = o.optString("name")
                    val type = if (o.optString("type") == "dir") "/" else ""
                    if (name.isNotBlank()) "$name$type" else null
                }
                if (entries.isNotEmpty()) sb.appendLine("Root files: ${entries.joinToString(", ")}")
            }
        }

        // Latest releases
        githubGet("$base/releases?per_page=5")?.let { body ->
            runCatching {
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    sb.appendLine("\nRecent releases:")
                    for (i in 0 until arr.length()) {
                        val rel = arr.optJSONObject(i) ?: continue
                        val tag = rel.optString("tag_name")
                        val name = rel.optString("name").ifBlank { tag }
                        val date = rel.optString("published_at").take(10)
                        val notes = rel.optString("body").replace(Regex("\\s+"), " ").trim().take(280)
                        sb.appendLine("- $tag ($name, $date): $notes")
                    }
                }
            }
        }

        // Contributors
        githubGet("$base/contributors?per_page=25")?.let { body ->
            runCatching {
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    sb.appendLine("\nRepository contributors (exact GitHub list):")
                    for (i in 0 until arr.length()) {
                        val u = arr.optJSONObject(i) ?: continue
                        val login = u.optString("login")
                        val contribs = u.optInt("contributions")
                        if (login.isNotBlank()) sb.appendLine("- $login ($contribs commits)")
                    }
                }
            }
        }

        // Recent commits (including GitHub author login & Co-authored-by trailers)
        githubGet("$base/commits?per_page=8")?.let { body ->
            runCatching {
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    sb.appendLine("\nRecent commits:")
                    for (i in 0 until arr.length()) {
                        val c = arr.optJSONObject(i) ?: continue
                        val sha = c.optString("sha").take(7)
                        val commit = c.optJSONObject("commit")
                        val fullMsg = commit?.optString("message").orEmpty()
                        val msg = fullMsg.lineSequence().firstOrNull().orEmpty().take(120)
                        val coAuthors = fullMsg.lineSequence()
                            .map { it.trim() }
                            .filter { it.startsWith("Co-authored-by:", ignoreCase = true) }
                            .map { it.substringAfter(":").trim() }
                            .toList()
                        val gitAuthorName = commit?.optJSONObject("author")?.optString("name").orEmpty()
                        val ghAuthorLogin = c.optJSONObject("author")?.optString("login").orEmpty()
                        val authorLabel = if (ghAuthorLogin.isNotBlank() && !ghAuthorLogin.equals(gitAuthorName, ignoreCase = true)) {
                            "$gitAuthorName (@$ghAuthorLogin)"
                        } else gitAuthorName.ifBlank { ghAuthorLogin }
                        val date = commit?.optJSONObject("author")?.optString("date").orEmpty().take(10)
                        val coSuffix = if (coAuthors.isNotEmpty()) " | Co-authors: ${coAuthors.joinToString(", ")}" else ""
                        sb.appendLine("- [$sha] ($date, author: $authorLabel$coSuffix) $msg")
                    }
                }
            }
        }

        // README
        githubGet("$base/readme")?.let { body ->
            runCatching {
                val rj = JSONObject(body)
                val b64 = rj.optString("content").replace("\n", "").trim()
                if (b64.isNotBlank()) {
                    val decoded = String(android.util.Base64.decode(b64, android.util.Base64.DEFAULT), Charsets.UTF_8)
                        .trim()
                        .take(2600)
                    sb.appendLine("\nREADME excerpt:\n$decoded")
                }
            }
        }

        sb.appendLine("\nIMPORTANT: Only report contributors, commit authors, and co-authors explicitly listed in the GitHub data above. Never invent or hallucinate usernames.")
        sb.toString().trim()
    }

    suspend fun fetchGitHubUserContext(username: String): String = withContext(Dispatchers.IO) {
        val userBody = githubGet("https://api.github.com/users/$username")
            ?: return@withContext "GitHub user $username could not be fetched (not found or API rate limit)."
        val u = runCatching { JSONObject(userBody) }.getOrNull()
            ?: return@withContext "Failed to parse GitHub user $username."

        val sb = StringBuilder()
        sb.appendLine("GitHub User Profile: ${u.optString("login", username)}")
        sb.appendLine("URL: ${u.optString("html_url", "https://github.com/$username")}")
        val name = u.optString("name").trim()
        if (name.isNotBlank() && name != "null") sb.appendLine("Name: $name")
        val bio = u.optString("bio").trim()
        if (bio.isNotBlank() && bio != "null") sb.appendLine("Bio: $bio")
        val location = u.optString("location").trim()
        if (location.isNotBlank() && location != "null") sb.appendLine("Location: $location")
        val blog = u.optString("blog").trim()
        if (blog.isNotBlank() && blog != "null") sb.appendLine("Website: $blog")
        sb.appendLine("Public repos: ${u.optInt("public_repos")} | Followers: ${u.optInt("followers")} | Following: ${u.optInt("following")}")
        sb.appendLine("Joined: ${u.optString("created_at").take(10)}")

        githubGet("https://api.github.com/users/$username/repos?sort=updated&per_page=15")?.let { body ->
            runCatching {
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    sb.appendLine("\nPublic repositories (recently updated):")
                    for (i in 0 until arr.length()) {
                        val r = arr.optJSONObject(i) ?: continue
                        val rName = r.optString("name")
                        val rLang = r.optString("language").takeIf { it.isNotBlank() && it != "null" } ?: "—"
                        val stars = r.optInt("stargazers_count")
                        val rDesc = r.optString("description").takeIf { it.isNotBlank() && it != "null" }.orEmpty().take(160)
                        val forkTag = if (r.optBoolean("fork")) " [fork]" else ""
                        sb.appendLine("- $rName$forkTag ($rLang, ★$stars): $rDesc")
                    }
                }
            }
        }

        sb.toString().trim()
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
