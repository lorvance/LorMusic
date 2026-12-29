package com.lormusic.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DesktopFavTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "LorMusic",
    val durationMs: Long = 0L,
    val uri: String = "",
    val albumArtUri: String? = null,
    val isRemoteYt: Boolean = false,
    val isRemoteSc: Boolean = false
)

data class DesktopLorUser(
    val id: String,
    val publicId: Int = 0,
    val email: String = "",
    val nickname: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val bannerUrl: String = "",
    val badges: List<String> = emptyList(),
    val nickColorStart: String = "",
    val nickColorEnd: String = "",
    val profileBgStart: String = "",
    val profileBgEnd: String = "",
    val limitResets: Int = 0,
    val favoriteTrack: DesktopFavTrack? = null
) {
    val displayName: String get() = nickname.ifBlank { username.ifBlank { email.substringBefore("@").ifBlank { "LorMusic" } } }
    val hasAuthorBadge: Boolean get() = badges.any { it.equals("author", ignoreCase = true) }
    val hasAnyBadge: Boolean get() = badges.isNotEmpty()
}

data class DesktopDeviceSession(
    val id: String,
    val deviceName: String,
    val platform: String,
    val lastActive: Long,
    val isCurrent: Boolean
)

data class DesktopNewsComment(
    val id: String,
    val postId: String,
    val userId: String,
    val nickname: String,
    val username: String,
    val badges: List<String>,
    val nickColorStart: String,
    val nickColorEnd: String,
    val text: String,
    val createdAt: Long
)

data class DesktopPublicPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val ownerId: String,
    val ownerName: String,
    val ownerUsername: String,
    val ownerBadges: List<String>,
    val ownerNickColorStart: String,
    val ownerNickColorEnd: String,
    val tracks: List<Song>,
    val trackCount: Int
)

object DesktopLorAccount {
    private val sessionFile get() = File(dataDir, "lor_account.json")
    var token by mutableStateOf(""); private set
    var currentUser by mutableStateOf<DesktopLorUser?>(null); private set
    val isLoggedIn: Boolean get() = token.isNotBlank() && currentUser != null

    fun serverOrigin(): String = resolveServerOrigin().ifBlank { "https://lormusic.duckdns.org" }.trimEnd('/')

    fun loadSaved() {
        if (!sessionFile.isFile) return
        runCatching {
            val obj = JSONObject(sessionFile.readText())
            token = obj.optString("token", "")
            val u = obj.optJSONObject("user")
            if (u != null && token.isNotBlank()) currentUser = parseUser(u)
        }
    }

    private fun saveSession() {
        runCatching {
            sessionFile.parentFile?.mkdirs()
            val obj = JSONObject().put("token", token)
            currentUser?.let { u ->
                obj.put("user", JSONObject()
                    .put("id", u.id)
                    .put("public_id", u.publicId)
                    .put("email", u.email)
                    .put("nickname", u.nickname)
                    .put("username", u.username)
                    .put("bio", u.bio)
                    .put("avatar_url", u.avatarUrl)
                    .put("banner_url", u.bannerUrl)
                    .put("badges", JSONArray(u.badges))
                    .put("nick_color_start", u.nickColorStart)
                    .put("nick_color_end", u.nickColorEnd)
                    .put("profile_bg_start", u.profileBgStart)
                    .put("profile_bg_end", u.profileBgEnd)
                    .put("limit_resets", u.limitResets)
                )
            }
            sessionFile.writeText(obj.toString(2))
        }
    }

    fun logout() {
        token = ""
        currentUser = null
        runCatching { sessionFile.delete() }
    }

    private fun requestJson(method: String, path: String, body: JSONObject? = null, auth: Boolean = false): Result<JSONObject> = runCatching {
        val conn = (URL("${serverOrigin()}$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
            setRequestProperty("X-Device-Name", "${System.getProperty("os.name") ?: "Desktop"} PC")
            setRequestProperty("X-Device-Platform", "desktop")
            if (auth && token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
        }
        val code = conn.responseCode
        val raw = runCatching {
            (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()
        conn.disconnect()
        val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
        if (code !in 200..299) {
            error(json.optString("error").ifBlank { "HTTP $code" })
        }
        json
    }

    private fun parseUser(o: JSONObject): DesktopLorUser {
        val bArr = o.optJSONArray("badges") ?: JSONArray()
        val badges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() }
        val ftObj = o.optJSONObject("favorite_track")
        val favTrack = ftObj?.let {
            val id = it.optString("id")
            if (id.isBlank()) null else DesktopFavTrack(
                id = id,
                title = it.optString("title"),
                artist = it.optString("artist"),
                album = it.optString("album", "LorMusic"),
                durationMs = it.optLong("duration_ms", 0L),
                uri = it.optString("uri"),
                albumArtUri = it.optString("album_art_uri").takeIf { s -> s.isNotBlank() && s != "null" },
                isRemoteYt = it.optBoolean("is_remote_yt", id.startsWith("yt_")),
                isRemoteSc = it.optBoolean("is_remote_sc", id.startsWith("sc_"))
            )
        }
        return DesktopLorUser(
            id = o.optString("id"),
            publicId = o.optInt("public_id", 0),
            email = o.optString("email"),
            nickname = o.optString("nickname"),
            username = o.optString("username"),
            bio = o.optString("bio"),
            avatarUrl = o.optString("avatar_url"),
            bannerUrl = o.optString("banner_url"),
            badges = badges,
            nickColorStart = o.optString("nick_color_start"),
            nickColorEnd = o.optString("nick_color_end"),
            profileBgStart = o.optString("profile_bg_start"),
            profileBgEnd = o.optString("profile_bg_end"),
            limitResets = o.optInt("limit_resets", 0),
            favoriteTrack = favTrack
        )
    }

    suspend fun loginEmail(email: String, password: String): Result<DesktopLorUser> = withContext(Dispatchers.IO) {
        requestJson("POST", "/auth/login", JSONObject().put("login", email.trim()).put("password", password)).map { res ->
            token = res.getString("token")
            val u = parseUser(res.getJSONObject("user"))
            currentUser = u
            saveSession()
            u
        }
    }

    suspend fun createQrLogin(): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        requestJson("POST", "/auth/qr/create", JSONObject(), auth = false).map { res ->
            res.getString("code") to res.getString("qr_payload")
        }
    }

    suspend fun pollQrLogin(code: String): String = withContext(Dispatchers.IO) {
        if (code.isBlank()) return@withContext "expired"
        val res = requestJson("GET", "/auth/qr/poll?code=${URLEncoder.encode(code, "UTF-8")}", auth = false).getOrNull()
            ?: return@withContext "pending"
        val st = res.optString("status", "pending")
        if (st == "approved") {
            val tok = res.optString("token", "")
            val uObj = res.optJSONObject("user")
            if (tok.isNotBlank() && uObj != null) {
                token = tok
                currentUser = parseUser(uObj)
                saveSession()
                return@withContext "approved"
            }
        }
        st
    }

    suspend fun refreshMe(): DesktopLorUser? = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext null
        requestJson("GET", "/auth/me", auth = true).getOrNull()?.optJSONObject("user")?.let {
            val u = parseUser(it)
            currentUser = u
            saveSession()
            u
        }
    }

    suspend fun updateProfile(nickname: String, username: String, bio: String): Result<DesktopLorUser> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("nickname", nickname.trim()).put("username", username.trim()).put("bio", bio.trim())
        requestJson("POST", "/auth/profile", body, auth = true).map { res ->
            val u = parseUser(res.getJSONObject("user"))
            currentUser = u
            saveSession()
            u
        }
    }

    suspend fun fetchDevices(): List<DesktopDeviceSession> = withContext(Dispatchers.IO) {
        val arr = requestJson("GET", "/auth/sessions", auth = true).getOrNull()?.optJSONArray("sessions") ?: return@withContext emptyList()
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DesktopDeviceSession(
                id = o.optString("id"),
                deviceName = o.optString("device_name", "Device"),
                platform = o.optString("platform", "desktop"),
                lastActive = o.optLong("last_active", 0L),
                isCurrent = o.optBoolean("is_current", false)
            )
        }
    }

    suspend fun revokeDevice(sessionId: String): Boolean = withContext(Dispatchers.IO) {
        requestJson("POST", "/auth/sessions/revoke", JSONObject().put("session_id", sessionId), auth = true).isSuccess
    }

    suspend fun useLorraineLimitReset(): Result<Int> = withContext(Dispatchers.IO) {
        requestJson("POST", "/auth/lorraine/reset-limit", JSONObject(), auth = true).map { json ->
            val left = json.optInt("limit_resets", 0)
            currentUser = currentUser?.copy(limitResets = left)
            DesktopLorraineStore.resetLimitsNow()
            saveSession()
            left
        }
    }

    suspend fun fetchPublicProfile(uid: String): DesktopLorUser? = withContext(Dispatchers.IO) {
        requestJson("GET", "/auth/public-profile?user_id=${URLEncoder.encode(uid, "UTF-8")}", auth = isLoggedIn)
            .getOrNull()?.optJSONObject("user")?.let { parseUser(it) }
    }

    suspend fun searchUsers(query: String): List<DesktopLorUser> = withContext(Dispatchers.IO) {
        val arr = requestJson("GET", "/auth/users/search?q=${URLEncoder.encode(query.trim(), "UTF-8")}", auth = isLoggedIn)
            .getOrNull()?.optJSONArray("users") ?: return@withContext emptyList()
        List(arr.length()) { parseUser(arr.getJSONObject(it)) }
    }

    suspend fun fetchNewsComments(postId: String): List<DesktopNewsComment> = withContext(Dispatchers.IO) {
        val arr = requestJson("GET", "/news/comments?post_id=${URLEncoder.encode(postId, "UTF-8")}", auth = isLoggedIn)
            .getOrNull()?.optJSONArray("comments") ?: return@withContext emptyList()
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val bArr = o.optJSONArray("badges") ?: JSONArray()
            DesktopNewsComment(
                id = o.optString("id"),
                postId = o.optString("post_id", postId),
                userId = o.optString("user_id"),
                nickname = o.optString("nickname"),
                username = o.optString("username"),
                badges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() },
                nickColorStart = o.optString("nick_color_start"),
                nickColorEnd = o.optString("nick_color_end"),
                text = o.optString("text"),
                createdAt = o.optLong("created_at", 0L)
            )
        }
    }

    suspend fun postNewsComment(postId: String, text: String): Result<DesktopNewsComment> = withContext(Dispatchers.IO) {
        requestJson("POST", "/news/comments", JSONObject().put("post_id", postId).put("text", text.trim()), auth = true).map { res ->
            val o = res.getJSONObject("comment")
            val bArr = o.optJSONArray("badges") ?: JSONArray()
            DesktopNewsComment(
                id = o.optString("id"),
                postId = o.optString("post_id", postId),
                userId = o.optString("user_id"),
                nickname = o.optString("nickname"),
                username = o.optString("username"),
                badges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() },
                nickColorStart = o.optString("nick_color_start"),
                nickColorEnd = o.optString("nick_color_end"),
                text = o.optString("text"),
                createdAt = o.optLong("created_at", System.currentTimeMillis() / 1000L)
            )
        }
    }

    suspend fun deleteNewsComment(commentId: String): Boolean = withContext(Dispatchers.IO) {
        requestJson("POST", "/news/comments/delete", JSONObject().put("comment_id", commentId), auth = true).isSuccess
    }

    private fun parsePublicTrack(o: JSONObject): Song {
        val id = o.optString("id")
        val uri = o.optString("uri")
        return Song(
            id = id,
            title = o.optString("title"),
            artist = o.optString("artist"),
            album = o.optString("album", "LorMusic"),
            durationMs = o.optLong("duration_ms", 0L),
            uri = uri,
            coverColorSeed = o.optString("title").hashCode(),
            albumArtUri = o.optString("album_art_uri").takeIf { it.isNotBlank() && it != "null" },
            isLocal = false,
            isRemoteYt = o.optBoolean("is_remote_yt", id.startsWith("yt_")),
            isRemoteSc = o.optBoolean("is_remote_sc", id.startsWith("sc_"))
        )
    }

    private fun encodePublicTrack(s: Song): JSONObject = JSONObject()
        .put("id", s.id)
        .put("title", s.title)
        .put("artist", s.artist)
        .put("album", s.album)
        .put("duration_ms", s.durationMs)
        .put("uri", s.uri)
        .put("album_art_uri", s.albumArtUri ?: "")
        .put("is_remote_yt", s.isRemoteYt || s.id.startsWith("yt_"))
        .put("is_remote_sc", s.isRemoteSc || s.id.startsWith("sc_"))

    suspend fun fetchPublicPlaylists(): List<DesktopPublicPlaylist> = withContext(Dispatchers.IO) {
        val arr = requestJson("GET", "/playlists/public", auth = isLoggedIn).getOrNull()?.optJSONArray("playlists") ?: return@withContext emptyList()
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val bArr = o.optJSONArray("owner_badges") ?: JSONArray()
            val tArr = o.optJSONArray("tracks") ?: JSONArray()
            val tracks = List(tArr.length()) { parsePublicTrack(tArr.getJSONObject(it)) }
            DesktopPublicPlaylist(
                id = o.optString("id"),
                name = o.optString("name"),
                description = o.optString("description"),
                ownerId = o.optString("owner_id"),
                ownerName = o.optString("owner_name").ifBlank { o.optString("owner_username", "LorMusic") },
                ownerUsername = o.optString("owner_username"),
                ownerBadges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() },
                ownerNickColorStart = o.optString("owner_nick_color_start"),
                ownerNickColorEnd = o.optString("owner_nick_color_end"),
                tracks = tracks,
                trackCount = o.optInt("track_count", tracks.size)
            )
        }
    }

    suspend fun createPublicPlaylist(name: String, description: String, tracks: List<Song>): Result<Unit> = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        tracks.forEach { arr.put(encodePublicTrack(it)) }
        requestJson("POST", "/playlists/public", JSONObject().put("name", name.trim()).put("description", description.trim()).put("tracks", arr), auth = true).map {}
    }

    suspend fun deletePublicPlaylist(playlistId: String): Boolean = withContext(Dispatchers.IO) {
        requestJson("POST", "/playlists/public/delete", JSONObject().put("playlist_id", playlistId), auth = true).isSuccess
    }
}

private fun badgeTitleDesc(id: String): Triple<String, String, Color>? = when (id.lowercase()) {
    "author" -> Triple("Автор проекта", "Создатель и главный разработчик LorMusic.", Color(0xFF7BB5F9))
    "coauthor" -> Triple("Соавтор проекта", "Ключевой участник разработки LorMusic.", Color(0xFFF5B731))
    "supporter" -> Triple("Поддержавший проект", "Выдаётся за ценную поддержку сообщества LorMusic.", Color(0xFFF26B8A))
    "beta" -> Triple("Бета-тестер", "Участник бета-тестирования LorMusic.", Color(0xFF36D38A))
    "cat_checkers" -> Triple("Обыграл кота в шашки", "Новогодний значок за 5 побед над котом в шашки (до 2 января).", Color(0xFFB388FF))
    else -> null
}

@Composable
internal fun DesktopBadgesRow(badges: List<String>) {
    var activeBadge by remember { mutableStateOf<Triple<String, String, Color>?>(null) }
    if (badges.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        badges.forEach { b ->
            val info = badgeTitleDesc(b) ?: return@forEach
            Surface(
                shape = CircleShape,
                color = info.third.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, info.third.copy(alpha = 0.7f)),
                modifier = Modifier.clip(CircleShape).clickable { activeBadge = info }
            ) {
                Text(
                    text = info.first,
                    color = info.third,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
    activeBadge?.let { (title, desc, accent) ->
        AlertDialog(
            onDismissRequest = { activeBadge = null },
            title = { Text(title, color = accent, fontWeight = FontWeight.Bold) },
            text = { Text(desc) },
            confirmButton = { TextButton({ activeBadge = null }) { Text(t("Понятно")) } }
        )
    }
}

@Composable
internal fun DesktopFreezeNoticeDialog(onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.AcUnit,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "LorMusic 1.10.0 Desktop",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Проект LorMusic Desktop временно заморожен в связи с трудностями разработки.",
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Версия 1.10.0 — последняя версия десктопного клиента, и в дальнейшем он больше не будет получать обновления. Все функции версии 1.10.0, включая аккаунты, облако, публичные плейлисты и Lorraine AI, портированы и продолжат работать.",
                    color = scheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Text(
                    text = "Спасибо, что пользовались LorMusic Desktop! 💙",
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) {
                Text("Спасибо и до встречи")
            }
        }
    )
}

@Composable
internal fun DesktopLorAccountDialog(onDismiss: () -> Unit, onPlaySong: (Song) -> Unit) {
    val scope = rememberCoroutineScope()
    val user = DesktopLorAccount.currentUser
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var editNick by remember(user?.id) { mutableStateOf(user?.nickname.orEmpty()) }
    var editUser by remember(user?.id) { mutableStateOf(user?.username.orEmpty()) }
    var editBio by remember(user?.id) { mutableStateOf(user?.bio.orEmpty()) }
    var devices by remember { mutableStateOf<List<DesktopDeviceSession>>(emptyList()) }
    var showDevices by remember { mutableStateOf(false) }
    var qrMode by remember { mutableStateOf(false) }
    var qrCode by remember { mutableStateOf("") }
    var qrPayload by remember { mutableStateOf("") }
    var qrLoading by remember { mutableStateOf(false) }

    LaunchedEffect(qrMode, qrCode) {
        if (!qrMode) return@LaunchedEffect
        if (qrCode.isBlank()) {
            qrLoading = true
            status = ""
            DesktopLorAccount.createQrLogin()
                .onSuccess { (c, p) -> qrCode = c; qrPayload = p }
                .onFailure { status = it.message ?: "Не удалось создать QR-код" }
            qrLoading = false
            return@LaunchedEffect
        }
        while (qrMode && !DesktopLorAccount.isLoggedIn && qrCode.isNotBlank()) {
            kotlinx.coroutines.delay(2000L)
            when (DesktopLorAccount.pollQrLogin(qrCode)) {
                "approved" -> {
                    qrMode = false
                    qrCode = ""
                    qrPayload = ""
                    status = "Вход по QR-коду выполнен!"
                    break
                }
                "expired" -> {
                    qrCode = ""
                    qrPayload = ""
                    status = "QR-код истёк, нажмите «Обновить»"
                    break
                }
            }
        }
    }

    LaunchedEffect(DesktopLorAccount.isLoggedIn) {
        if (DesktopLorAccount.isLoggedIn) {
            DesktopLorAccount.refreshMe()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (user != null) "Аккаунт LorMusic" else "Вход в аккаунт LorMusic",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.widthIn(min = 380.dp, max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (user == null) {
                    if (qrMode) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Откройте LorMusic на телефоне → Настройки → Устройства → QR → Сканировать",
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                modifier = Modifier.size(220.dp)
                            ) {
                                Box(Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
                                    if (qrLoading) {
                                        CircularProgressIndicator()
                                    } else if (qrPayload.isNotBlank()) {
                                        val matrix = remember(qrPayload) {
                                            runCatching {
                                                com.google.zxing.qrcode.QRCodeWriter().encode(
                                                    qrPayload,
                                                    com.google.zxing.BarcodeFormat.QR_CODE,
                                                    1,
                                                    1
                                                )
                                            }.getOrNull()
                                        }
                                        if (matrix != null) {
                                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                                val cols = matrix.width
                                                val rows = matrix.height
                                                val cellW = size.width / cols
                                                val cellH = size.height / rows
                                                for (y in 0 until rows) {
                                                    for (x in 0 until cols) {
                                                        if (matrix.get(x, y)) {
                                                            drawRect(
                                                                color = Color.Black,
                                                                topLeft = androidx.compose.ui.geometry.Offset(x * cellW, y * cellH),
                                                                size = androidx.compose.ui.geometry.Size(cellW + 0.5f, cellH + 0.5f)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Text("QR истёк", color = Color.Black)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { qrCode = ""; qrPayload = "" }) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Обновить QR")
                                }
                                TextButton(onClick = { qrMode = false; qrCode = ""; qrPayload = "" }) {
                                    Text("Назад")
                                }
                            }
                        }
                    } else {
                        Text(
                            "Войдите в аккаунт LorMusic для синхронизации, публичных плейлистов, комментариев и Lorraine AI.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { qrMode = true; qrCode = ""; qrPayload = "" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Войти по QR-коду (с телефона)")
                        }
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email или @username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Пароль") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilledTonalButton(
                            enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                            onClick = {
                                busy = true; status = ""
                                scope.launch {
                                    DesktopLorAccount.loginEmail(email, password)
                                        .onSuccess { status = "Вход выполнен!" }
                                        .onFailure { status = it.message ?: "Ошибка входа" }
                                    busy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Войти через Email") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { browse("${DesktopLorAccount.serverOrigin()}/auth/google/start") },
                                modifier = Modifier.weight(1f)
                            ) { Text("Google OAuth") }
                            OutlinedButton(
                                onClick = { browse("${DesktopLorAccount.serverOrigin()}/auth/github/start") },
                                modifier = Modifier.weight(1f)
                            ) { Text("GitHub OAuth") }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(user.displayName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            if (user.username.isNotBlank()) {
                                Text("@${user.username} · ID #${user.publicId}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    DesktopBadgesRow(user.badges)
                    user.favoriteTrack?.let { fav ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                onPlaySong(
                                    Song(
                                        id = fav.id, title = fav.title, artist = fav.artist, album = fav.album,
                                        durationMs = fav.durationMs, uri = fav.uri, coverColorSeed = fav.title.hashCode(),
                                        albumArtUri = fav.albumArtUri, isLocal = false, isRemoteYt = fav.isRemoteYt, isRemoteSc = fav.isRemoteSc
                                    )
                                )
                            }
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.PlayCircle, null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f)) {
                                    Text(fav.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(fav.artist, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                    OutlinedTextField(editNick, { editNick = it.take(40) }, label = { Text("Никнейм") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editUser, { editUser = it.take(30) }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editBio, { editBio = it.take(180) }, label = { Text("О себе") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    DesktopLorAccount.updateProfile(editNick, editUser, editBio)
                                        .onSuccess { status = "Профиль сохранён" }
                                        .onFailure { status = it.message ?: "Ошибка" }
                                    busy = false
                                }
                            }
                        ) { Text("Сохранить") }
                        OutlinedButton(onClick = {
                            showDevices = !showDevices
                            if (showDevices) scope.launch { devices = DesktopLorAccount.fetchDevices() }
                        }) { Text("Устройства") }
                        TextButton(onClick = { DesktopLorAccount.logout(); status = "Вы вышли" }) {
                            Text("Выйти", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (showDevices) {
                        HorizontalDivider()
                        devices.forEach { dev ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (dev.platform == "desktop") Icons.Rounded.Laptop else Icons.Rounded.Smartphone, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(dev.deviceName + if (dev.isCurrent) " (текущее)" else "", Modifier.weight(1f), fontSize = 12.sp)
                                if (!dev.isCurrent) {
                                    TextButton(onClick = {
                                        scope.launch {
                                            if (DesktopLorAccount.revokeDevice(dev.id)) {
                                                devices = devices.filterNot { it.id == dev.id }
                                            }
                                        }
                                    }) { Text("Выйти", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
                if (status.isNotBlank()) {
                    Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t("Закрыть")) } }
    )
}

@Composable
internal fun DesktopPublicPlaylistsPage(actions: Actions) {
    val scope = rememberCoroutineScope()
    var playlists by remember { mutableStateOf<List<DesktopPublicPlaylist>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<DesktopPublicPlaylist?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        playlists = DesktopLorAccount.fetchPublicPlaylists()
        loading = false
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (selected != null) {
                TextButton(onClick = { selected = null }) {
                    Icon(Icons.Rounded.ArrowBack, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Назад к публичным плейлистам")
                }
            } else {
                Text("Плейлисты сообщества LorMusic", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            OutlinedButton(onClick = {
                scope.launch { loading = true; playlists = DesktopLorAccount.fetchPublicPlaylists(); loading = false }
            }) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Обновить")
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (selected != null) {
            val pl = selected!!
            Text(pl.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Автор: ${pl.ownerName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                DesktopBadgesRow(pl.ownerBadges)
            }
            if (pl.description.isNotBlank()) Text(pl.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(pl.tracks) { song ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().clickable { actions.player.play(song, pl.tracks) }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)) {
                                Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Text(if (song.isRemoteSc || song.id.startsWith("sc_")) "SC" else "YT", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(playlists) { pl ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().clickable { selected = pl }
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.Public, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                            Column(Modifier.weight(1f)) {
                                Text(pl.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Автор: ${pl.ownerName} · ${pl.trackCount} треков", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    DesktopBadgesRow(pl.ownerBadges)
                                }
                            }
                            if (pl.tracks.isNotEmpty()) {
                                FilledTonalIconButton(onClick = { actions.player.play(pl.tracks.first(), pl.tracks) }) {
                                    Icon(Icons.Rounded.PlayArrow, null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
