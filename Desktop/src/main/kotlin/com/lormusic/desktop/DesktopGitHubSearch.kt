package com.lormusic.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Base64

internal object DesktopGitHubSearch {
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
            setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
        }
        try {
            if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    suspend fun fetchGitHubRepoContext(owner: String, repo: String): String = withContext(Dispatchers.IO) {
        val base = "https://api.github.com/repos/$owner/$repo"
        val repoBody = githubGet(base) ?: return@withContext "GitHub repository $owner/$repo could not be fetched."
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

        githubGet("$base/readme")?.let { body ->
            runCatching {
                val rj = JSONObject(body)
                val b64 = rj.optString("content").replace("\n", "").trim()
                if (b64.isNotBlank()) {
                    val decoded = String(Base64.getMimeDecoder().decode(b64), Charsets.UTF_8).trim().take(2600)
                    sb.appendLine("\nREADME excerpt:\n$decoded")
                }
            }
        }

        sb.appendLine("\nIMPORTANT: Only report contributors, commit authors, and co-authors explicitly listed in the GitHub data above. Never invent or hallucinate usernames.")
        sb.toString().trim()
    }

    suspend fun fetchGitHubUserContext(username: String): String = withContext(Dispatchers.IO) {
        val userBody = githubGet("https://api.github.com/users/$username")
            ?: return@withContext "GitHub user $username could not be fetched."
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
        sb.appendLine("Public repos: ${u.optInt("public_repos")} | Followers: ${u.optInt("followers")} | Following: ${u.optInt("following")}")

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

    suspend fun searchImages(query: String, limit: Int = 4): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()
        val urls = mutableListOf<String>()
        runCatching {
            val enc = URLEncoder.encode(clean, "UTF-8")
            val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$enc&gsrlimit=8&prop=imageinfo&iiprop=url&iiurlwidth=640&format=json"
            val conn = (URL(api).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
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
        urls.distinct().take(limit)
    }
}
