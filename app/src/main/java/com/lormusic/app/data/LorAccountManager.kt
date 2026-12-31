package com.lormusic.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lormusic.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@androidx.compose.runtime.Immutable
data class LorFavTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val uri: String = "",
    val albumArtUri: String? = null,
    val isRemoteYt: Boolean = false,
    val isRemoteSc: Boolean = false
)

@androidx.compose.runtime.Immutable
data class LorUser(
    val id: String,
    val email: String,
    val username: String,
    val nickname: String,
    val bio: String,
    val avatarUrl: String,
    val bannerUrl: String,
    val identiconId: Int,
    val profileCompleted: Boolean,
    val hasGoogle: Boolean,
    val hasGithub: Boolean,
    val badges: List<String> = emptyList(),
    val nickColorStart: String = "",
    val nickColorMid: String = "",
    val nickColorEnd: String = "",
    val publicId: Int = 0,
    val favTrack: LorFavTrack? = null,
    val profileBgStart: String = "",
    val profileBgEnd: String = "",
    val limitResets: Int = 1,
    val checkersWins: Int = 0,
    val pinnedAchievementId: Int = 0
) {
    val displayName: String
        get() = nickname.ifBlank { username.ifBlank { email.substringBefore("@").ifBlank { "LorMusic" } } }
    val hasBetaBadge: Boolean
        get() = badges.any { it.lowercase() in setOf("author", "coauthor", "beta") }
    val hasAnyBadge: Boolean
        get() = badges.isNotEmpty()
    val hasVideoAvatar: Boolean
        get() = checkersWins >= 15 || badges.any { it.equals("author", ignoreCase = true) }
    val hasTripleNick: Boolean
        get() = checkersWins >= 20 || badges.any { it.equals("author", ignoreCase = true) }
}

@androidx.compose.runtime.Immutable
data class LorDeviceSession(
    val sessionId: String,
    val deviceName: String,
    val appClient: String = "",
    val createdAt: Long,
    val lastActive: Long,
    val isCurrent: Boolean
)

data class LorPublicUser(
    val id: String,
    val username: String,
    val nickname: String,
    val bio: String,
    val avatarUrl: String,
    val bannerUrl: String,
    val identiconId: Int,
    val createdAt: Long,
    val badges: List<String> = emptyList(),
    val nickColorStart: String = "",
    val nickColorMid: String = "",
    val nickColorEnd: String = "",
    val publicId: Int = 0,
    val favTrack: LorFavTrack? = null,
    val profileBgStart: String = "",
    val profileBgEnd: String = "",
    val pinnedAchievementId: Int = 0
) {
    val displayName: String
        get() = nickname.ifBlank { username.ifBlank { "LorMusic" } }
}

@androidx.compose.runtime.Immutable
data class CommentReader(
    val userId: String,
    val nickname: String,
    val username: String,
    val avatarUrl: String,
    val identiconId: Int,
    val readAt: Long
)

@androidx.compose.runtime.Immutable
data class NewsComment(
    val id: String,
    val postId: String,
    val userId: String,
    val text: String,
    val createdAt: Long,
    val username: String,
    val nickname: String,
    val avatarUrl: String,
    val identiconId: Int,
    val badges: List<String> = emptyList(),
    val nickColorStart: String = "",
    val nickColorMid: String = "",
    val nickColorEnd: String = "",
    val replyToId: String = "",
    val replyToAuthor: String = "",
    val replyToText: String = "",
    val imageUrl: String = "",
    val voiceUrl: String = "",
    val voiceDurationMs: Long = 0L,
    val voiceWaveform: List<Int> = emptyList(),
    val fileUrl: String = "",
    val fileName: String = "",
    val fileSize: Long = 0L,
    val editedAt: Long = 0L,
    val readBy: List<CommentReader> = emptyList()
)

@androidx.compose.runtime.Immutable
data class LorPublicPlaylist(
    val id: String,
    val ownerId: String,
    val name: String,
    val description: String,
    val coverUrl: String,
    val tracks: List<com.lormusic.app.model.Song>,
    val trackCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val authorUsername: String,
    val authorNickname: String,
    val authorAvatarUrl: String,
    val authorIdenticonId: Int,
    val authorBadges: List<String> = emptyList(),
    val authorNickColorStart: String = "",
    val authorNickColorEnd: String = ""
)

data class SavedLorAccount(
    val token: String,
    val user: LorUser
)

object LorAccountManager {
    private const val MAX_ACCOUNTS = 3
    private const val KEY_SAVED_ACCOUNTS = "saved_accounts_v1"

    var savedAccounts by mutableStateOf<List<SavedLorAccount>>(emptyList())
        private set

    private fun deviceNameHeader(): String {
        val m = android.os.Build.MANUFACTURER.orEmpty().trim()
        val model = android.os.Build.MODEL.orEmpty().trim()
        return if (model.startsWith(m, ignoreCase = true)) model else "$m $model".trim().ifBlank { "Android" }
    }
    private const val PREFS = "lor_account_v1"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER_JSON = "user_json"
    private const val KEY_V110_WELCOME_SHOWN = "v110_welcome_shown"

    var token by mutableStateOf<String?>(null)
        private set

    var currentUser by mutableStateOf<LorUser?>(null)
        private set

    var pendingProfileSetup by mutableStateOf(false)
        private set

    var authEventNonce by mutableIntStateOf(0)
        private set

    val isLoggedIn: Boolean
        get() = !token.isNullOrBlank() && currentUser != null

    fun serverOrigin(): String {
        val ep = BuildConfig.LORRAINE_ENDPOINT.trim()
        if (ep.isBlank()) return ""
        return runCatching {
            val u = URL(ep)
            "${u.protocol}://${u.authority}"
        }.getOrDefault("")
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context) {
        val p = prefs(context)
        token = p.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
        val raw = p.getString(KEY_USER_JSON, null)
        currentUser = raw?.let { runCatching { parseUser(JSONObject(it)) }.getOrNull() }
        val listRaw = p.getString(KEY_SAVED_ACCOUNTS, null)
        val parsed = runCatching {
            val arr = org.json.JSONArray(listRaw ?: "[]")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val t = o.optString("token")
                val uo = o.optJSONObject("user")
                if (t.isNotBlank() && uo != null) SavedLorAccount(t, parseUser(uo)) else null
            }.filterNotNull()
        }.getOrDefault(emptyList())
        savedAccounts = if (parsed.isEmpty() && !token.isNullOrBlank() && currentUser != null) {
            listOf(SavedLorAccount(token!!, currentUser!!))
        } else {
            parsed.take(MAX_ACCOUNTS)
        }
    }

    private fun encodeUserJson(user: LorUser): JSONObject = JSONObject()
        .put("id", user.id)
        .put("email", user.email)
        .put("username", user.username)
        .put("nickname", user.nickname)
        .put("bio", user.bio)
        .put("avatar_url", user.avatarUrl)
        .put("banner_url", user.bannerUrl)
        .put("identicon_id", user.identiconId)
        .put("profile_completed", user.profileCompleted)
        .put("has_google", user.hasGoogle)
        .put("has_github", user.hasGithub)
        .put("badges", org.json.JSONArray(user.badges))
        .put("nick_color_start", user.nickColorStart)
        .put("nick_color_mid", user.nickColorMid)
        .put("nick_color_end", user.nickColorEnd)
        .put("public_id", user.publicId)
        .apply { user.favTrack?.let { put("fav_track", encodeFavTrack(it)) } }

    private fun saveAccountsList(context: Context, list: List<SavedLorAccount>) {
        val trimmed = list.distinctBy { it.user.id }.take(MAX_ACCOUNTS)
        savedAccounts = trimmed
        val arr = org.json.JSONArray()
        trimmed.forEach { acc ->
            arr.put(JSONObject().put("token", acc.token).put("user", encodeUserJson(acc.user)))
        }
        prefs(context).edit().putString(KEY_SAVED_ACCOUNTS, arr.toString()).apply()
    }

    fun switchAccount(context: Context, userId: String): Boolean {
        val target = savedAccounts.firstOrNull { it.user.id == userId } ?: return false
        persist(context, target.token, target.user)
        return true
    }

    fun shouldShowV110Welcome(context: Context): Boolean =
        !prefs(context).getBoolean(KEY_V110_WELCOME_SHOWN, false)

    fun markV110WelcomeShown(context: Context) {
        prefs(context).edit().putBoolean(KEY_V110_WELCOME_SHOWN, true).apply()
    }

    fun clearPendingProfileSetup() {
        pendingProfileSetup = false
    }

    private fun persist(context: Context, tok: String?, user: LorUser?, rawUserObj: JSONObject? = null) {
        token = tok
        currentUser = user
        val ed = prefs(context).edit()
        if (tok.isNullOrBlank() || user == null) {
            ed.remove(KEY_TOKEN).remove(KEY_USER_JSON)
        } else {
            ed.putString(KEY_TOKEN, tok)
            val json = rawUserObj ?: JSONObject()
                .put("id", user.id)
                .put("email", user.email)
                .put("username", user.username)
                .put("nickname", user.nickname)
                .put("bio", user.bio)
                .put("avatar_url", user.avatarUrl)
                .put("banner_url", user.bannerUrl)
                .put("identicon_id", user.identiconId)
                .put("profile_completed", user.profileCompleted)
                .put("has_google", user.hasGoogle)
                .put("has_github", user.hasGithub)
                .put("badges", org.json.JSONArray(user.badges))
                .put("nick_color_start", user.nickColorStart)
                .put("nick_color_mid", user.nickColorMid)
                .put("nick_color_end", user.nickColorEnd)
                .put("public_id", user.publicId)
                .put("profile_bg_start", user.profileBgStart)
                .put("profile_bg_end", user.profileBgEnd)
                .put("limit_resets", user.limitResets)
                .put("checkers_wins", user.checkersWins)
                .put("pinned_achievement_id", user.pinnedAchievementId)
                .apply {
                    user.favTrack?.let { put("fav_track", encodeFavTrack(it)) }
                }
            ed.putString(KEY_USER_JSON, json.toString())
            val updatedList = (listOf(SavedLorAccount(tok, user)) + savedAccounts.filterNot { it.user.id == user.id }).take(MAX_ACCOUNTS)
            saveAccountsList(context, updatedList)
        }
        ed.apply()
        authEventNonce++
    }

    private fun encodeFavTrack(t: LorFavTrack): JSONObject = JSONObject()
        .put("id", t.id)
        .put("title", t.title)
        .put("artist", t.artist)
        .put("album", t.album)
        .put("durationMs", t.durationMs)
        .put("uri", t.uri)
        .put("albumArtUri", t.albumArtUri ?: "")
        .put("isRemoteYt", t.isRemoteYt)
        .put("isRemoteSc", t.isRemoteSc)

    private fun parseFavTrack(o: JSONObject?): LorFavTrack? {
        if (o == null) return null
        val title = o.optString("title").ifBlank { return null }
        return LorFavTrack(
            id = o.optString("id"),
            title = title,
            artist = o.optString("artist"),
            album = o.optString("album"),
            durationMs = o.optLong("durationMs", 0L),
            uri = o.optString("uri"),
            albumArtUri = o.optString("albumArtUri").takeIf { it.isNotBlank() },
            isRemoteYt = o.optBoolean("isRemoteYt", false),
            isRemoteSc = o.optBoolean("isRemoteSc", false)
        )
    }

    private fun parseBadges(o: JSONObject): List<String> {
        val arr = o.optJSONArray("badges") ?: return emptyList()
        return List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }

    private fun parseUser(o: JSONObject): LorUser = LorUser(
        id = o.optString("id"),
        email = o.optString("email"),
        username = o.optString("username"),
        nickname = o.optString("nickname"),
        bio = o.optString("bio"),
        avatarUrl = o.optString("avatar_url"),
        bannerUrl = o.optString("banner_url"),
        identiconId = o.optInt("identicon_id", 1).coerceIn(1, 6),
        profileCompleted = o.optBoolean("profile_completed", false),
        hasGoogle = o.optBoolean("has_google", false),
        hasGithub = o.optBoolean("has_github", false),
        badges = parseBadges(o),
        nickColorStart = o.optString("nick_color_start", ""),
        nickColorMid = o.optString("nick_color_mid", ""),
        nickColorEnd = o.optString("nick_color_end", ""),
        publicId = o.optInt("public_id", 0),
        favTrack = parseFavTrack(o.optJSONObject("fav_track")),
        profileBgStart = o.optString("profile_bg_start", ""),
        profileBgEnd = o.optString("profile_bg_end", ""),
        limitResets = o.optInt("limit_resets", 1),
        checkersWins = o.optInt("checkers_wins", 0),
        pinnedAchievementId = o.optInt("pinned_achievement_id", 0)
    )

    fun openOAuth(context: Context, provider: String) {
        val origin = serverOrigin()
        if (origin.isBlank()) return
        val redirect = URLEncoder.encode("lormusic://auth/callback", "UTF-8")
        val url = "$origin/auth/$provider/start?redirect=$redirect"
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun handleOAuthCallback(context: Context, uri: Uri): Boolean {
        if (uri.scheme != "lormusic" || uri.host != "auth") return false
        val tok = uri.getQueryParameter("token")?.trim().orEmpty()
        if (tok.isBlank()) return false
        val needsProfile = uri.getQueryParameter("needs_profile") == "1"
        token = tok
        prefs(context).edit().putString(KEY_TOKEN, tok).apply()
        val ok = refreshMe(context)
        if (ok) {
            pendingProfileSetup = needsProfile || currentUser?.profileCompleted == false
            authEventNonce++
        }
        return ok
    }

    suspend fun refreshMe(context: Context): Boolean = withContext(Dispatchers.IO) {
        val tok = token ?: return@withContext false
        val origin = serverOrigin()
        if (origin.isBlank()) return@withContext false
        runCatching {
            val conn = (URL("$origin/auth/me").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("X-Device-Name", deviceNameHeader())
                setRequestProperty("X-App-Client", "LorMusic ${com.lormusic.app.BuildConfig.VERSION_NAME}")
                connectTimeout = 9000
                readTimeout = 12000
                setRequestProperty("Authorization", "Bearer $tok")
            }
            try {
                if (conn.responseCode == 401) {
                    withContext(Dispatchers.Main) { persist(context, null, null) }
                    return@runCatching false
                }
                if (conn.responseCode != 200) return@runCatching false
                val obj = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val uObj = obj.getJSONObject("user")
                val user = parseUser(uObj)
                withContext(Dispatchers.Main) { persist(context, tok, user, uObj) }
                true
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
    }

    private suspend fun postJson(path: String, body: JSONObject, auth: Boolean = false): Result<JSONObject> =
        withContext(Dispatchers.IO) {
            val origin = serverOrigin()
            if (origin.isBlank()) return@withContext Result.failure(IllegalStateException("Сервер не настроен"))
            runCatching {
                val conn = (URL("$origin$path").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 12000
                    readTimeout = 25000
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    if (auth && !token.isNullOrBlank()) {
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                }
                try {
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                    if (code !in 200..299) {
                        throw IllegalStateException(json.optString("error").ifBlank { "Ошибка сервера ($code)" })
                    }
                    json
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun sendEmailCode(email: String, purpose: String = "register"): Result<Unit> =
        postJson("/auth/email/send-code", JSONObject().put("email", email.trim()).put("purpose", purpose)).map { Unit }

    suspend fun verifyEmailCode(email: String, code: String, purpose: String = "register"): Result<String> =
        postJson(
            "/auth/email/verify-code",
            JSONObject().put("email", email.trim()).put("code", code.trim()).put("purpose", purpose)
        ).map { it.getString("verify_token") }

    suspend fun registerWithEmail(context: Context, email: String, verifyToken: String, password: String): Result<LorUser> =
        postJson(
            "/auth/email/register",
            JSONObject().put("email", email.trim()).put("verify_token", verifyToken).put("password", password)
        ).map { json ->
            val tok = json.getString("token")
            val uObj = json.getJSONObject("user")
            val user = parseUser(uObj)
            withContext(Dispatchers.Main) {
                persist(context, tok, user, uObj)
                pendingProfileSetup = true
            }
            user
        }

    suspend fun resetPassword(context: Context, email: String, verifyToken: String, password: String): Result<LorUser> =
        postJson(
            "/auth/email/reset-password",
            JSONObject().put("email", email.trim()).put("verify_token", verifyToken).put("password", password)
        ).map { json ->
            val tok = json.getString("token")
            val uObj = json.getJSONObject("user")
            val user = parseUser(uObj)
            withContext(Dispatchers.Main) { persist(context, tok, user, uObj) }
            user
        }

    suspend fun loginWithPassword(context: Context, login: String, password: String): Result<LorUser> =
        postJson(
            "/auth/login",
            JSONObject().put("login", login.trim()).put("password", password)
        ).map { json ->
            val tok = json.getString("token")
            val uObj = json.getJSONObject("user")
            val user = parseUser(uObj)
            withContext(Dispatchers.Main) {
                persist(context, tok, user, uObj)
                pendingProfileSetup = !user.profileCompleted
            }
            user
        }

    suspend fun updateProfile(
        context: Context,
        nickname: String,
        username: String,
        bio: String,
        identiconId: Int,
        avatarBytes: ByteArray? = null,
        avatarExt: String = "",
        bannerBytes: ByteArray? = null,
        bannerExt: String = "",
        clearAvatar: Boolean = false,
        nickColorStart: String? = null,
        nickColorMid: String? = null,
        nickColorEnd: String? = null,
        profileBgStart: String? = null,
        profileBgEnd: String? = null
    ): Result<LorUser> {
        val payload = JSONObject()
            .put("nickname", nickname.trim())
            .put("username", username.trim().removePrefix("@"))
            .put("bio", bio.trim())
            .put("identicon_id", identiconId.coerceIn(1, 6))
            .put("clear_avatar", clearAvatar)
            .put("nick_color_start", nickColorStart ?: currentUser?.nickColorStart.orEmpty())
            .put("nick_color_mid", nickColorMid ?: currentUser?.nickColorMid.orEmpty())
            .put("nick_color_end", nickColorEnd ?: currentUser?.nickColorEnd.orEmpty())
            .put("profile_bg_start", profileBgStart ?: currentUser?.profileBgStart.orEmpty())
            .put("profile_bg_end", profileBgEnd ?: currentUser?.profileBgEnd.orEmpty())
        if (avatarBytes != null && avatarBytes.isNotEmpty()) {
            payload.put("avatar_b64", Base64.encodeToString(avatarBytes, Base64.NO_WRAP))
            if (avatarExt.isNotBlank()) payload.put("avatar_ext", avatarExt)
        }
        if (bannerBytes != null && bannerBytes.isNotEmpty()) {
            payload.put("banner_b64", Base64.encodeToString(bannerBytes, Base64.NO_WRAP))
            if (bannerExt.isNotBlank()) payload.put("banner_ext", bannerExt)
        }
        return postJson("/auth/profile", payload, auth = true).map { json ->
            val uObj = json.getJSONObject("user")
            val user = parseUser(uObj)
            withContext(Dispatchers.Main) {
                persist(context, token, user, uObj)
                pendingProfileSetup = false
            }
            user
        }
    }

    suspend fun setFavoriteTrack(context: Context, track: LorFavTrack?): Result<LorUser> {
        val body = JSONObject().apply {
            if (track != null) put("track", encodeFavTrack(track)) else put("track", JSONObject.NULL)
        }
        return postJson("/auth/favorite-track", body, auth = true).map { json ->
            val uObj = json.getJSONObject("user")
            val user = parseUser(uObj)
            withContext(Dispatchers.Main) { persist(context, token, user, uObj) }
            user
        }
    }

    suspend fun logout(context: Context) {
        val leavingId = currentUser?.id
        runCatching { postJson("/auth/logout", JSONObject(), auth = true) }
        withContext(Dispatchers.Main) {
            val remaining = savedAccounts.filterNot { it.user.id == leavingId }
            saveAccountsList(context, remaining)
            val next = remaining.firstOrNull()
            if (next != null) {
                persist(context, next.token, next.user)
            } else {
                persist(context, null, null)
            }
            pendingProfileSetup = false
        }
    }

    suspend fun pullSyncJson(namespace: String): JSONObject? = withContext(Dispatchers.IO) {
        val tok = token ?: return@withContext null
        val origin = serverOrigin()
        if (origin.isBlank()) return@withContext null
        runCatching {
            val conn = (URL("$origin/sync/$namespace").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 15000
                setRequestProperty("Authorization", "Bearer $tok")
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun pushSyncJson(namespace: String, data: Any): Boolean = withContext(Dispatchers.IO) {
        val tok = token ?: return@withContext false
        val origin = serverOrigin()
        if (origin.isBlank()) return@withContext false
        runCatching {
            val body = JSONObject().put("data", data).toString().toByteArray(Charsets.UTF_8)
            val conn = (URL("$origin/sync/$namespace").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 9000
                readTimeout = 20000
                setRequestProperty("Authorization", "Bearer $tok")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            try {
                conn.outputStream.use { it.write(body) }
                conn.responseCode in 200..299
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
    }

    suspend fun fetchSessions(): List<LorDeviceSession> = withContext(Dispatchers.IO) {
        val tok = token ?: return@withContext emptyList()
        val origin = serverOrigin()
        if (origin.isBlank()) return@withContext emptyList()
        runCatching {
            val conn = (URL("$origin/auth/sessions").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 15000
                setRequestProperty("Authorization", "Bearer $tok")
                setRequestProperty("X-Device-Name", deviceNameHeader())
                setRequestProperty("X-App-Client", "LorMusic ${com.lormusic.app.BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode != 200) return@runCatching emptyList()
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("sessions")
                    ?: return@runCatching emptyList()
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    LorDeviceSession(
                        sessionId = o.optString("session_id"),
                        deviceName = o.optString("device_name", "LorMusic Device"),
                        appClient = o.optString("app_client", ""),
                        createdAt = o.optLong("created_at", 0L),
                        lastActive = o.optLong("last_active", 0L),
                        isCurrent = o.optBoolean("is_current", false)
                    )
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun revokeSession(sessionId: String = "", allOthers: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            postJson(
                "/auth/sessions/revoke",
                JSONObject().put("session_id", sessionId).put("all_others", allOthers),
                auth = true
            )
            true
        }.getOrDefault(false)
    }

    suspend fun fetchPublicUser(userId: String): LorPublicUser? = withContext(Dispatchers.IO) {
        val origin = serverOrigin()
        if (origin.isBlank() || userId.isBlank()) return@withContext null
        runCatching {
            val conn = (URL("$origin/users/${URLEncoder.encode(userId, "UTF-8")}").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                val u = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONObject("user")
                    ?: return@runCatching null
                LorPublicUser(
                    id = u.optString("id"),
                    username = u.optString("username"),
                    nickname = u.optString("nickname"),
                    bio = u.optString("bio"),
                    avatarUrl = u.optString("avatar_url"),
                    bannerUrl = u.optString("banner_url"),
                    identiconId = u.optInt("identicon_id", 1).coerceIn(1, 6),
                    createdAt = u.optLong("created_at", 0L),
                    badges = parseBadges(u),
                    nickColorStart = u.optString("nick_color_start", ""),
                    nickColorMid = u.optString("nick_color_mid", ""),
                    nickColorEnd = u.optString("nick_color_end", ""),
                    publicId = u.optInt("public_id", 0),
                    favTrack = parseFavTrack(u.optJSONObject("fav_track")),
                    profileBgStart = u.optString("profile_bg_start", ""),
                    profileBgEnd = u.optString("profile_bg_end", ""),
                    pinnedAchievementId = u.optInt("pinned_achievement_id", 0)
                )
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun fetchNewsComments(postId: String): List<NewsComment> = withContext(Dispatchers.IO) {
        val origin = serverOrigin()
        if (origin.isBlank() || postId.isBlank()) return@withContext emptyList()
        runCatching {
            val url = "$origin/news/comments?post_id=${URLEncoder.encode(postId, "UTF-8")}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
            }
            try {
                if (conn.responseCode != 200) return@runCatching emptyList()
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("comments")
                    ?: return@runCatching emptyList()
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    NewsComment(
                        id = o.optString("id"),
                        postId = o.optString("post_id"),
                        userId = o.optString("user_id"),
                        text = o.optString("text"),
                        createdAt = o.optLong("created_at", 0L),
                        username = o.optString("username"),
                        nickname = o.optString("nickname"),
                        avatarUrl = o.optString("avatar_url"),
                        identiconId = o.optInt("identicon_id", 1).coerceIn(1, 6),
                        badges = parseBadges(o),
                        nickColorStart = o.optString("nick_color_start", ""),
                        nickColorMid = o.optString("nick_color_mid", ""),
                        nickColorEnd = o.optString("nick_color_end", ""),
                        replyToId = o.optString("reply_to_id", ""),
                        replyToAuthor = o.optString("reply_to_author", ""),
                        replyToText = o.optString("reply_to_text", ""),
                        imageUrl = o.optString("image_url", ""),
                        voiceUrl = o.optString("voice_url", ""),
                        voiceDurationMs = o.optLong("voice_duration_ms", 0L),
                        voiceWaveform = o.optString("voice_waveform", "").split(",").mapNotNull { it.trim().toIntOrNull() },
                        fileUrl = o.optString("file_url", ""),
                        fileName = o.optString("file_name", ""),
                        fileSize = o.optLong("file_size", 0L),
                        editedAt = o.optLong("edited_at", 0L),
                        readBy = run {
                            val rArr = o.optJSONArray("read_by")
                            if (rArr == null) emptyList()
                            else List(rArr.length()) { ri ->
                                val ro = rArr.getJSONObject(ri)
                                CommentReader(
                                    userId = ro.optString("user_id"),
                                    nickname = ro.optString("nickname").ifBlank { ro.optString("username", "LorMusic") },
                                    username = ro.optString("username"),
                                    avatarUrl = ro.optString("avatar_url"),
                                    identiconId = ro.optInt("identicon_id", 1).coerceIn(1, 6),
                                    readAt = ro.optLong("read_at", 0L)
                                )
                            }
                        }
                    )
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun markNewsCommentsRead(postId: String) = withContext(Dispatchers.IO) {
        val origin = serverOrigin()
        val tok = token.orEmpty()
        if (origin.isBlank() || tok.isBlank() || postId.isBlank()) return@withContext
        runCatching {
            val conn = (URL("$origin/news/comments/read").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $tok")
                outputStream.use { it.write(JSONObject().put("post_id", postId).toString().toByteArray(Charsets.UTF_8)) }
            }
            try { conn.responseCode } finally { conn.disconnect() }
        }
    }

    suspend fun postNewsComment(
        postId: String,
        text: String,
        replyToId: String = "",
        replyToAuthor: String = "",
        replyToText: String = "",
        imageBytes: ByteArray? = null,
        voiceBytes: ByteArray? = null,
        voiceDurationMs: Long = 0L,
        voiceWaveform: String = "",
        fileBytes: ByteArray? = null,
        fileName: String = ""
    ): Result<NewsComment> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("post_id", postId)
                .put("text", text.trim())
                .put("reply_to_id", replyToId)
                .put("reply_to_author", replyToAuthor)
                .put("reply_to_text", replyToText)
            if (imageBytes != null && imageBytes.isNotEmpty()) {
                payload.put("image_b64", Base64.encodeToString(imageBytes, Base64.NO_WRAP))
            }
            if (voiceBytes != null && voiceBytes.isNotEmpty()) {
                payload.put("voice_b64", Base64.encodeToString(voiceBytes, Base64.NO_WRAP))
                payload.put("voice_duration_ms", voiceDurationMs)
                if (voiceWaveform.isNotBlank()) payload.put("voice_waveform", voiceWaveform)
            }
            if (fileBytes != null && fileBytes.isNotEmpty()) {
                payload.put("file_b64", Base64.encodeToString(fileBytes, Base64.NO_WRAP))
                payload.put("file_name", fileName.ifBlank { "file" })
            }
            val res = postJson("/news/comments", payload, auth = true).getOrThrow()
            val o = res.getJSONObject("comment")
            NewsComment(
                id = o.optString("id"),
                postId = o.optString("post_id"),
                userId = o.optString("user_id"),
                text = o.optString("text"),
                createdAt = o.optLong("created_at", 0L),
                username = o.optString("username"),
                nickname = o.optString("nickname"),
                avatarUrl = o.optString("avatar_url"),
                identiconId = o.optInt("identicon_id", 1).coerceIn(1, 6),
                badges = parseBadges(o),
                nickColorStart = o.optString("nick_color_start", ""),
                nickColorMid = o.optString("nick_color_mid", ""),
                nickColorEnd = o.optString("nick_color_end", ""),
                replyToId = o.optString("reply_to_id", ""),
                replyToAuthor = o.optString("reply_to_author", ""),
                replyToText = o.optString("reply_to_text", ""),
                imageUrl = o.optString("image_url", ""),
                voiceUrl = o.optString("voice_url", ""),
                voiceDurationMs = o.optLong("voice_duration_ms", 0L),
                voiceWaveform = o.optString("voice_waveform", "").split(",").mapNotNull { it.trim().toIntOrNull() },
                fileUrl = o.optString("file_url", ""),
                fileName = o.optString("file_name", ""),
                fileSize = o.optLong("file_size", 0L)
            )
        }
    }

    suspend fun searchUsers(query: String): List<LorPublicUser> = withContext(Dispatchers.IO) {
        val origin = serverOrigin()
        val q = query.trim().removePrefix("@")
        if (origin.isBlank() || q.isBlank()) return@withContext emptyList()
        runCatching {
            val url = "$origin/users/search?q=${URLEncoder.encode(q, "UTF-8")}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
            }
            try {
                if (conn.responseCode != 200) return@runCatching emptyList()
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("users")
                    ?: return@runCatching emptyList()
                List(arr.length()) { i ->
                    val u = arr.getJSONObject(i)
                    LorPublicUser(
                        id = u.optString("id"),
                        username = u.optString("username"),
                        nickname = u.optString("nickname"),
                        bio = u.optString("bio"),
                        avatarUrl = u.optString("avatar_url"),
                        bannerUrl = u.optString("banner_url"),
                        identiconId = u.optInt("identicon_id", 1).coerceIn(1, 6),
                        createdAt = u.optLong("created_at", 0L),
                        badges = parseBadges(u),
                        nickColorStart = u.optString("nick_color_start", ""),
                        nickColorMid = u.optString("nick_color_mid", ""),
                        nickColorEnd = u.optString("nick_color_end", ""),
                        publicId = u.optInt("public_id", 0),
                        favTrack = parseFavTrack(u.optJSONObject("fav_track")),
                        profileBgStart = u.optString("profile_bg_start", ""),
                        profileBgEnd = u.optString("profile_bg_end", "")
                    )
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePublicTrack(song: com.lormusic.app.model.Song): JSONObject = JSONObject()
        .put("id", song.id)
        .put("title", song.title)
        .put("artist", song.artist)
        .put("album", song.album)
        .put("durationMs", song.durationMs)
        .put("uri", song.uri)
        .put("coverColorSeed", song.coverColorSeed)
        .put("albumArtUri", song.albumArtUri ?: "")
        .put("isRemoteYt", song.isRemoteYt || song.id.startsWith("yt_") || song.uri.startsWith("yt://"))
        .put("isRemoteSc", song.isRemoteSc || song.id.startsWith("sc_") || song.uri.startsWith("sc://"))

    private fun parsePublicPlaylist(o: JSONObject): LorPublicPlaylist {
        val arr = o.optJSONArray("tracks")
        val tracks = if (arr != null) {
            List(arr.length()) { i ->
                val t = arr.getJSONObject(i)
                val tid = t.optString("id")
                val uri = t.optString("uri")
                com.lormusic.app.model.Song(
                    id = tid,
                    title = t.optString("title", "Track"),
                    artist = t.optString("artist", "Unknown"),
                    album = t.optString("album", ""),
                    durationMs = t.optLong("durationMs", 0L),
                    uri = uri,
                    coverColorSeed = t.optInt("coverColorSeed", tid.hashCode()),
                    albumArtUri = t.optString("albumArtUri").takeIf { it.isNotBlank() },
                    isLocal = false,
                    isRemoteYt = t.optBoolean("isRemoteYt", tid.startsWith("yt_") || uri.startsWith("yt://")),
                    isRemoteSc = t.optBoolean("isRemoteSc", tid.startsWith("sc_") || uri.startsWith("sc://"))
                )
            }
        } else emptyList()
        val badgesArr = o.optJSONArray("author_badges")
        val badges = if (badgesArr != null) List(badgesArr.length()) { badgesArr.optString(it) }.filter { it.isNotBlank() } else emptyList()
        return LorPublicPlaylist(
            id = o.optString("id"),
            ownerId = o.optString("owner_id"),
            name = o.optString("name", "Playlist"),
            description = o.optString("description", ""),
            coverUrl = o.optString("cover_url", ""),
            tracks = tracks,
            trackCount = o.optInt("track_count", tracks.size),
            createdAt = o.optLong("created_at", 0L),
            updatedAt = o.optLong("updated_at", 0L),
            authorUsername = o.optString("author_username", ""),
            authorNickname = o.optString("author_nickname", "LorMusic"),
            authorAvatarUrl = o.optString("author_avatar_url", ""),
            authorIdenticonId = o.optInt("author_identicon_id", 1).coerceIn(1, 6),
            authorBadges = badges,
            authorNickColorStart = o.optString("author_nick_color_start", ""),
            authorNickColorEnd = o.optString("author_nick_color_end", "")
        )
    }

    suspend fun fetchPublicPlaylists(ownerId: String = ""): List<LorPublicPlaylist> = withContext(Dispatchers.IO) {
        val origin = serverOrigin()
        if (origin.isBlank()) return@withContext emptyList()
        runCatching {
            val suffix = if (ownerId.isNotBlank()) "?owner_id=${URLEncoder.encode(ownerId, "UTF-8")}" else ""
            val conn = (URL("$origin/playlists/public$suffix").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
            }
            try {
                if (conn.responseCode != 200) return@runCatching emptyList()
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("playlists")
                    ?: return@runCatching emptyList()
                List(arr.length()) { parsePublicPlaylist(arr.getJSONObject(it)) }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun createPublicPlaylist(
        name: String,
        description: String = "",
        tracks: List<com.lormusic.app.model.Song> = emptyList()
    ): Result<LorPublicPlaylist> = withContext(Dispatchers.IO) {
        runCatching {
            val arr = org.json.JSONArray()
            tracks.forEach { arr.put(encodePublicTrack(it)) }
            val body = JSONObject()
                .put("name", name.trim())
                .put("description", description.trim())
                .put("tracks", arr)
            val res = postJson("/playlists/public", body, auth = true).getOrThrow()
            parsePublicPlaylist(res.getJSONObject("playlist"))
        }
    }

    suspend fun addTrackToPublicPlaylist(
        playlistId: String,
        song: com.lormusic.app.model.Song
    ): Result<LorPublicPlaylist> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("playlist_id", playlistId)
                .put("track", encodePublicTrack(song))
            val res = postJson("/playlists/public/add-track", body, auth = true).getOrThrow()
            parsePublicPlaylist(res.getJSONObject("playlist"))
        }
    }

    suspend fun updatePublicPlaylist(
        playlistId: String,
        name: String,
        description: String
    ): Result<LorPublicPlaylist> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("playlist_id", playlistId)
                .put("name", name.trim())
                .put("description", description.trim())
            val res = postJson("/playlists/public/update", body, auth = true).getOrThrow()
            parsePublicPlaylist(res.getJSONObject("playlist"))
        }
    }

    suspend fun removeTrackFromPublicPlaylist(
        playlistId: String,
        trackId: String
    ): Result<LorPublicPlaylist> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("playlist_id", playlistId)
                .put("track_id", trackId)
            val res = postJson("/playlists/public/remove-track", body, auth = true).getOrThrow()
            parsePublicPlaylist(res.getJSONObject("playlist"))
        }
    }

    suspend fun deletePublicPlaylist(playlistId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            postJson("/playlists/public/delete", JSONObject().put("playlist_id", playlistId), auth = true).isSuccess
        }.getOrDefault(false)
    }

    suspend fun useLorraineLimitReset(context: Context): Result<Int> = withContext(Dispatchers.IO) {
        postJson("/auth/lorraine/reset-limit", JSONObject(), auth = true).map { json ->
            val remaining = json.optInt("limit_resets", 0)
            val cur = currentUser
            if (cur != null) {
                val updated = cur.copy(limitResets = remaining)
                withContext(Dispatchers.Main) {
                    persist(context, token, updated)
                }
            }
            com.lormusic.app.LorraineStore.resetLimitsNow(context)
            remaining
        }
    }

    data class CheckersWinResult(
        val wins: Int,
        val badgeAwarded: Boolean,
        val resetAwarded: Boolean
    )

    suspend fun recordCheckersWin(context: Context): Result<CheckersWinResult> = withContext(Dispatchers.IO) {
        postJson("/auth/checkers/win", JSONObject(), auth = true).map { json ->
            val uObj = json.optJSONObject("user")
            if (uObj != null) {
                val user = parseUser(uObj)
                withContext(Dispatchers.Main) { persist(context, token, user, uObj) }
            }
            CheckersWinResult(
                wins = json.optInt("checkers_wins", 0),
                badgeAwarded = json.optBoolean("badge_awarded", false),
                resetAwarded = json.optBoolean("reset_awarded", false)
            )
        }
    }

    suspend fun deleteNewsComment(commentId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            postJson("/news/comments/delete", JSONObject().put("comment_id", commentId), auth = true)
            true
        }.getOrDefault(false)
    }

    suspend fun editNewsComment(commentId: String, newText: String): Result<String> = withContext(Dispatchers.IO) {
        postJson("/news/comments/edit", JSONObject().put("comment_id", commentId).put("text", newText.trim()), auth = true)
            .map { it.optString("text", newText.trim()) }
    }

    suspend fun setPinnedAchievement(context: Context, achievementId: Int): Boolean = withContext(Dispatchers.IO) {
        val res = postJson("/auth/pinned-achievement", JSONObject().put("achievement_id", achievementId), auth = true)
        res.onSuccess { json ->
            val uObj = json.optJSONObject("user")
            val updated = if (uObj != null) parseUser(uObj) else currentUser?.copy(pinnedAchievementId = achievementId)
            if (updated != null) {
                withContext(Dispatchers.Main) { persist(context, token, updated, uObj) }
            }
        }
        res.isSuccess
    }

    suspend fun createQrLogin(): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        postJson("/auth/qr/create", JSONObject(), auth = false).mapCatching { o ->
            o.getString("code") to o.getString("qr_payload")
        }
    }

    suspend fun approveQrLogin(rawCodeOrUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        postJson(
            "/auth/qr/approve",
            JSONObject().put("code", rawCodeOrUrl.trim()).put("device_name", deviceNameHeader()),
            auth = true
        ).map { Unit }
    }

    suspend fun pollQrLogin(context: Context, code: String): String = withContext(Dispatchers.IO) {
        val origin = serverOrigin()
        if (origin.isBlank() || code.isBlank()) return@withContext "expired"
        runCatching {
            val conn = (URL("$origin/auth/qr/poll?code=${URLEncoder.encode(code, "UTF-8")}").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("X-Device-Name", deviceNameHeader())
                setRequestProperty("X-App-Client", "LorMusic ${com.lormusic.app.BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode != 200) return@runCatching "pending"
                val o = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val status = o.optString("status", "pending")
                if (status == "approved") {
                    val tok = o.optString("token", "")
                    val uObj = o.optJSONObject("user")
                    if (tok.isNotBlank() && uObj != null) {
                        val user = parseUser(uObj)
                        withContext(Dispatchers.Main) {
                            persist(context, tok, user, uObj)
                            pendingProfileSetup = !user.profileCompleted
                        }
                    }
                }
                status
            } finally {
                conn.disconnect()
            }
        }.getOrDefault("pending")
    }
}
