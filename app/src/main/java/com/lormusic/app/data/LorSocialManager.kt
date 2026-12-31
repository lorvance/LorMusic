package com.lormusic.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationCompat
import com.lormusic.app.MainActivity
import com.lormusic.app.R
import com.lormusic.app.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LorNotification(
    val id: String,
    val kind: String, // "mention", "friend_request", "friend_accepted", "dm"
    val fromUserId: String,
    val fromNickname: String,
    val fromUsername: String,
    val fromAvatarUrl: String,
    val postId: String,
    val commentId: String,
    val text: String,
    val createdAt: Long,
    val isRead: Boolean
)

data class LorFriendUser(
    val id: String,
    val publicId: Int,
    val nickname: String,
    val username: String,
    val avatarUrl: String,
    val identiconId: Int,
    val badges: List<String>,
    val nickColorStart: String,
    val nickColorMid: String,
    val nickColorEnd: String,
    val unreadCount: Int = 0,
    val lastMessage: String = "",
    val lastMessageAt: Long = 0L
)

data class LorFriendsBundle(
    val friends: List<LorFriendUser> = emptyList(),
    val incoming: List<LorFriendUser> = emptyList(),
    val outgoing: List<LorFriendUser> = emptyList()
)

data class LorDirectMessage(
    val id: String,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val payloadType: String, // "text", "track", "artist"
    val payloadJson: String,
    val createdAt: Long,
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
    val isRead: Boolean = false,
    val readAt: Long = 0L,
    val editedAt: Long = 0L
)

object LorSocialManager {
    private const val CHANNEL_ID = "lormusic_social_notifications"
    private const val PREFS_NOTIF = "lormusic_social_notif_prefs"

    val pendingRequestsCount = mutableIntStateOf(0)
    val unreadSocialCount = mutableIntStateOf(0)
    val cachedFriends = mutableStateOf<List<LorFriendUser>>(emptyList())

    private fun authHeaders(conn: HttpURLConnection) {
        val tok = LorAccountManager.token.orEmpty()
        if (tok.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $tok")
        conn.setRequestProperty("X-App-Client", "LorMusic ${com.lormusic.app.BuildConfig.VERSION_NAME}")
    }

    private suspend fun getJson(path: String): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val origin = LorAccountManager.serverOrigin()
            check(origin.isNotBlank() && LorAccountManager.isLoggedIn) { "Not logged in" }
            val conn = (URL("$origin$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
                authHeaders(this)
            }
            try {
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
                if (code !in 200..299) throw IllegalStateException(json.optString("error").ifBlank { "HTTP $code" })
                json
            } finally {
                conn.disconnect()
            }
        }
    }

    private suspend fun postJson(path: String, bodyObj: JSONObject): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val origin = LorAccountManager.serverOrigin()
            check(origin.isNotBlank() && LorAccountManager.isLoggedIn) { "Not logged in" }
            val conn = (URL("$origin$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 15000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                authHeaders(this)
                outputStream.use { it.write(bodyObj.toString().toByteArray(Charsets.UTF_8)) }
            }
            try {
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
                if (code !in 200..299) throw IllegalStateException(json.optString("error").ifBlank { "HTTP $code" })
                json
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun parseFriend(o: JSONObject): LorFriendUser {
        val bArr = o.optJSONArray("badges") ?: JSONArray()
        return LorFriendUser(
            id = o.optString("id"),
            publicId = o.optInt("public_id", 0),
            nickname = o.optString("nickname").ifBlank { o.optString("username", "LorMusic") },
            username = o.optString("username", ""),
            avatarUrl = o.optString("avatar_url", ""),
            identiconId = o.optInt("identicon_id", 1).coerceIn(1, 6),
            badges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() },
            nickColorStart = o.optString("nick_color_start", ""),
            nickColorMid = o.optString("nick_color_mid", ""),
            nickColorEnd = o.optString("nick_color_end", ""),
            unreadCount = o.optInt("unread_count", 0),
            lastMessage = o.optString("last_message", ""),
            lastMessageAt = o.optLong("last_message_at", o.optLong("updated_at", 0L))
        )
    }

    private fun parseMessage(o: JSONObject): LorDirectMessage {
        val wfArr = o.optJSONArray("voice_waveform")
        val wfList = if (wfArr != null) List(wfArr.length()) { wfArr.optInt(it, 20) } else emptyList()
        return LorDirectMessage(
            id = o.optString("id"),
            senderId = o.optString("sender_id"),
            receiverId = o.optString("receiver_id"),
            text = o.optString("text", ""),
            payloadType = o.optString("payload_type", "text"),
            payloadJson = o.optString("payload_json", ""),
            createdAt = o.optLong("created_at", 0L),
            replyToId = o.optString("reply_to_id", ""),
            replyToAuthor = o.optString("reply_to_author", ""),
            replyToText = o.optString("reply_to_text", ""),
            imageUrl = o.optString("image_url", ""),
            voiceUrl = o.optString("voice_url", ""),
            voiceDurationMs = o.optLong("voice_duration_ms", 0L),
            voiceWaveform = wfList,
            fileUrl = o.optString("file_url", ""),
            fileName = o.optString("file_name", ""),
            fileSize = o.optLong("file_size", 0L),
            isRead = o.optInt("is_read", 0) != 0,
            readAt = o.optLong("read_at", 0L),
            editedAt = o.optLong("edited_at", 0L)
        )
    }

    suspend fun fetchFriends(): LorFriendsBundle {
        val res = getJson("/friends").getOrNull() ?: return LorFriendsBundle()
        val fArr = res.optJSONArray("friends") ?: JSONArray()
        val iArr = res.optJSONArray("incoming") ?: JSONArray()
        val oArr = res.optJSONArray("outgoing") ?: JSONArray()
        val bundle = LorFriendsBundle(
            friends = List(fArr.length()) { parseFriend(fArr.getJSONObject(it)) },
            incoming = List(iArr.length()) { parseFriend(iArr.getJSONObject(it)) },
            outgoing = List(oArr.length()) { parseFriend(oArr.getJSONObject(it)) }
        )
        withContext(Dispatchers.Main) {
            cachedFriends.value = bundle.friends
            pendingRequestsCount.intValue = bundle.incoming.size
            unreadSocialCount.intValue = bundle.incoming.size + bundle.friends.sumOf { it.unreadCount }
        }
        return bundle
    }

    suspend fun getFriendStatus(userId: String): String {
        val enc = URLEncoder.encode(userId, "UTF-8")
        return getJson("/friends/status?user_id=$enc").getOrNull()?.optString("status", "none") ?: "none"
    }

    suspend fun sendFriendRequest(userId: String): Result<String> =
        postJson("/friends/request", JSONObject().put("user_id", userId)).map { it.optString("status", "pending_out") }

    suspend fun respondFriendRequest(userId: String, accept: Boolean): Result<String> =
        postJson("/friends/respond", JSONObject().put("user_id", userId).put("accept", accept)).map { it.optString("status", "none") }

    suspend fun removeFriend(userId: String): Result<String> =
        postJson("/friends/remove", JSONObject().put("user_id", userId)).map { it.optString("status", "none") }

    suspend fun fetchDmMessages(peerId: String): Result<List<LorDirectMessage>> {
        val enc = URLEncoder.encode(peerId, "UTF-8")
        return getJson("/dm/messages?peer_id=$enc").map { res ->
            val arr = res.optJSONArray("messages") ?: JSONArray()
            List(arr.length()) { parseMessage(arr.getJSONObject(it)) }
        }
    }

    suspend fun sendDmText(peerId: String, text: String): Result<LorDirectMessage> =
        postJson("/dm/send", JSONObject().put("peer_id", peerId).put("text", text.trim()).put("payload_type", "text"))
            .map { parseMessage(it.getJSONObject("message")) }

    suspend fun sendDmRich(
        peerId: String,
        text: String,
        replyToId: String = "",
        replyToAuthor: String = "",
        replyToText: String = "",
        imageBase64: String? = null,
        imageMime: String = "image/jpeg",
        voiceBase64: String? = null,
        voiceDurationMs: Long = 0L,
        voiceWaveform: List<Int> = emptyList(),
        fileBase64: String? = null,
        fileName: String? = null,
        fileMime: String? = null
    ): Result<LorDirectMessage> {
        val body = JSONObject()
            .put("peer_id", peerId)
            .put("text", text.trim())
            .put("payload_type", "text")
        if (replyToId.isNotBlank()) {
            body.put("reply_to_id", replyToId)
                .put("reply_to_author", replyToAuthor)
                .put("reply_to_text", replyToText)
        }
        if (!imageBase64.isNullOrBlank()) {
            body.put("image_base64", imageBase64).put("image_mime", imageMime)
        }
        if (!voiceBase64.isNullOrBlank()) {
            val arr = JSONArray()
            voiceWaveform.forEach { arr.put(it) }
            body.put("voice_base64", voiceBase64)
                .put("voice_duration_ms", voiceDurationMs)
                .put("voice_waveform", arr)
        }
        if (!fileBase64.isNullOrBlank()) {
            body.put("file_base64", fileBase64)
                .put("file_name", fileName ?: "file")
                .put("file_mime", fileMime ?: "application/octet-stream")
        }
        return postJson("/dm/send", body).map { parseMessage(it.getJSONObject("message")) }
    }

    suspend fun editDmMessage(messageId: String, text: String): Result<LorDirectMessage> =
        postJson("/dm/edit", JSONObject().put("id", messageId).put("text", text.trim()))
            .map { parseMessage(it.getJSONObject("message")) }

    suspend fun deleteDmMessage(messageId: String): Result<Unit> =
        postJson("/dm/delete", JSONObject().put("id", messageId)).map { Unit }

    suspend fun sendDmTrack(peerId: String, song: Song, note: String = ""): Result<LorDirectMessage> {
        val payload = JSONObject()
            .put("id", song.id)
            .put("title", song.title)
            .put("artist", song.artist)
            .put("album", song.album)
            .put("durationMs", song.durationMs)
            .put("uri", song.uri)
            .put("albumArtUri", song.albumArtUri ?: "")
            .put("isRemoteYt", song.isRemoteYt || song.id.startsWith("yt_"))
            .put("isRemoteSc", song.isRemoteSc || song.id.startsWith("sc_"))
        return postJson(
            "/dm/send",
            JSONObject()
                .put("peer_id", peerId)
                .put("text", note.trim())
                .put("payload_type", "track")
                .put("payload_json", payload.toString())
        ).map { parseMessage(it.getJSONObject("message")) }
    }

    suspend fun sendDmArtist(peerId: String, artistName: String, avatarUrl: String? = null, note: String = ""): Result<LorDirectMessage> {
        val payload = JSONObject()
            .put("name", artistName.trim())
            .put("avatarUrl", avatarUrl ?: "")
        return postJson(
            "/dm/send",
            JSONObject()
                .put("peer_id", peerId)
                .put("text", note.trim())
                .put("payload_type", "artist")
                .put("payload_json", payload.toString())
        ).map { parseMessage(it.getJSONObject("message")) }
    }

    fun parseSharedTrack(payloadJson: String): Song? = runCatching {
        val o = JSONObject(payloadJson)
        val id = o.optString("id")
        if (id.isBlank()) return null
        val uri = o.optString("uri")
        Song(
            id = id,
            title = o.optString("title", "Track"),
            artist = o.optString("artist", "Unknown"),
            album = o.optString("album", "LorMusic"),
            durationMs = o.optLong("durationMs", 0L),
            uri = uri,
            coverColorSeed = id.hashCode(),
            albumArtUri = o.optString("albumArtUri").takeIf { it.isNotBlank() && it != "null" },
            isLocal = false,
            isRemoteYt = o.optBoolean("isRemoteYt", id.startsWith("yt_") || uri.startsWith("yt://")),
            isRemoteSc = o.optBoolean("isRemoteSc", id.startsWith("sc_") || uri.startsWith("sc://"))
        )
    }.getOrNull()

    fun parseSharedArtist(payloadJson: String): Pair<String, String?>? = runCatching {
        val o = JSONObject(payloadJson)
        val name = o.optString("name").trim()
        if (name.isBlank()) return null
        name to o.optString("avatarUrl").takeIf { it.isNotBlank() && it != "null" }
    }.getOrNull()

    suspend fun fetchNotifications(unreadOnly: Boolean = true): List<LorNotification> {
        val suffix = if (unreadOnly) "" else "?all=1"
        val res = getJson("/notifications$suffix").getOrNull() ?: return emptyList()
        val arr = res.optJSONArray("notifications") ?: JSONArray()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            LorNotification(
                id = o.optString("id"),
                kind = o.optString("kind"),
                fromUserId = o.optString("from_user_id"),
                fromNickname = o.optString("from_nickname").ifBlank { o.optString("from_username", "LorMusic") },
                fromUsername = o.optString("from_username"),
                fromAvatarUrl = o.optString("from_avatar_url"),
                postId = o.optString("post_id"),
                commentId = o.optString("comment_id"),
                text = o.optString("text"),
                createdAt = o.optLong("created_at", 0L),
                isRead = o.optBoolean("is_read", false)
            )
        }
    }

    suspend fun markNotificationsRead(ids: List<String>? = null) {
        val body = JSONObject()
        if (ids != null) {
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            body.put("ids", arr)
        }
        postJson("/notifications/read", body)
    }

    suspend fun pollAndNotify(context: Context) {
        if (!LorAccountManager.isLoggedIn) return
        val notifs = fetchNotifications(unreadOnly = true)
        if (notifs.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NOTIF, Context.MODE_PRIVATE)
        val shown = prefs.getStringSet("shown_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        val newlyShown = mutableListOf<LorNotification>()
        for (n in notifs) {
            if (n.id !in shown) {
                shown.add(n.id)
                newlyShown.add(n)
            }
        }
        if (newlyShown.isEmpty()) return
        prefs.edit().putStringSet("shown_ids", shown.toList().takeLast(120).toSet()).apply()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "LorMusic Social", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, 4201, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        newlyShown.take(4).forEach { n ->
            val (title, body) = when (n.kind) {
                "mention" -> "Упоминание от ${n.fromNickname}" to n.text
                "friend_request" -> "Заявка в друзья" to "${n.fromNickname} (@${n.fromUsername}) хочет добавить вас в друзья"
                "friend_accepted" -> "Новая дружба" to "${n.fromNickname} принял(а) вашу заявку в друзья"
                "dm" -> n.fromNickname to n.text
                else -> "LorMusic" to n.text
            }
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            runCatching { nm.notify(n.id.hashCode(), notif) }
        }
    }
}
