package com.lormusic.llib

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Official LLIB (LorMusic Library) client for third-party LorMusic forks.
 *
 * Exposes ONLY official LorMusic server features with strict typing and server-side enforcement.
 * Forks cannot invoke arbitrary endpoints, inject custom Lorraine system prompts, or store custom data.
 */
object LlibClient {
    const val VERSION: String = LlibTransport.VERSION

    fun init(forkKey: String, forkName: String) {
        LlibTransport.configure(forkKey, forkName)
    }

    fun setSessionToken(token: String) {
        LlibTransport.bearerToken = token.trim()
    }

    fun getSessionToken(): String = LlibTransport.bearerToken

    fun clearSession() {
        LlibTransport.bearerToken = ""
    }

    val auth = AuthApi()
    val playlists = PublicPlaylistsApi()
    val news = NewsApi()
    val lorraine = LorraineApi()
    val emojis = EmojiStoreApi()

    class AuthApi internal constructor() {
        suspend fun loginEmail(login: String, password: String): Result<Pair<String, LlibUser>> =
            LlibTransport.postJson(
                "/auth/login",
                JSONObject().put("login", login.trim()).put("password", password)
            ).map { res ->
                val tok = res.getString("token")
                LlibTransport.bearerToken = tok
                tok to parseUser(res.getJSONObject("user"))
            }

        suspend fun sendEmailCode(email: String, purpose: String = "register"): Result<Unit> =
            LlibTransport.postJson(
                "/auth/email/send-code",
                JSONObject().put("email", email.trim()).put("purpose", purpose)
            ).map {}

        suspend fun verifyEmailCode(email: String, code: String, purpose: String = "register"): Result<String> =
            LlibTransport.postJson(
                "/auth/email/verify-code",
                JSONObject().put("email", email.trim()).put("code", code.trim()).put("purpose", purpose)
            ).map { it.getString("verify_token") }

        suspend fun registerEmail(email: String, verifyToken: String, password: String): Result<Pair<String, LlibUser>> =
            LlibTransport.postJson(
                "/auth/email/register",
                JSONObject().put("email", email.trim()).put("verify_token", verifyToken).put("password", password)
            ).map { res ->
                val tok = res.getString("token")
                LlibTransport.bearerToken = tok
                tok to parseUser(res.getJSONObject("user"))
            }

        suspend fun logout(): Result<Unit> =
            LlibTransport.postJson("/auth/logout", JSONObject(), auth = true).also {
                LlibTransport.bearerToken = ""
            }.map {}

        suspend fun me(): Result<LlibUser> =
            LlibTransport.getJson("/auth/me", auth = true).map { parseUser(it.getJSONObject("user")) }

        suspend fun updateProfile(
            nickname: String? = null,
            username: String? = null,
            bio: String? = null,
            nickColorStart: String? = null,
            nickColorMid: String? = null,
            nickColorEnd: String? = null,
            profileBgStart: String? = null,
            profileBgEnd: String? = null,
            avatarBase64: String? = null,
            avatarExt: String = "",
            bannerBase64: String? = null,
            bannerExt: String = ""
        ): Result<LlibUser> {
            val body = JSONObject()
            nickname?.let { body.put("nickname", it.trim().take(40)) }
            username?.let { body.put("username", it.trim().take(30)) }
            bio?.let { body.put("bio", it.trim().take(200)) }
            nickColorStart?.let { body.put("nick_color_start", it.trim()) }
            nickColorMid?.let { body.put("nick_color_mid", it.trim()) }
            nickColorEnd?.let { body.put("nick_color_end", it.trim()) }
            profileBgStart?.let { body.put("profile_bg_start", it.trim()) }
            profileBgEnd?.let { body.put("profile_bg_end", it.trim()) }
            if (!avatarBase64.isNullOrBlank()) {
                body.put("avatar_b64", avatarBase64)
                if (avatarExt.isNotBlank()) body.put("avatar_ext", avatarExt.trim())
            }
            if (!bannerBase64.isNullOrBlank()) {
                body.put("banner_b64", bannerBase64)
                if (bannerExt.isNotBlank()) body.put("banner_ext", bannerExt.trim())
            }
            return LlibTransport.postJson("/auth/profile", body, auth = true).map { parseUser(it.getJSONObject("user")) }
        }

        suspend fun setFavoriteTrack(track: LlibFavTrack?): Result<Unit> {
            val body = JSONObject()
            if (track != null) {
                body.put(
                    "track",
                    JSONObject()
                        .put("id", track.id)
                        .put("title", track.title)
                        .put("artist", track.artist)
                        .put("album", track.album)
                        .put("duration_ms", track.durationMs)
                        .put("uri", track.uri)
                        .put("album_art_uri", track.albumArtUri ?: "")
                        .put("is_remote_yt", track.isRemoteYt)
                        .put("is_remote_sc", track.isRemoteSc)
                )
            } else {
                body.put("track", JSONObject.NULL)
            }
            return LlibTransport.postJson("/auth/favorite-track", body, auth = true).map {}
        }

        suspend fun devices(): Result<List<LlibDevice>> =
            LlibTransport.getJson("/auth/sessions", auth = true).map { res ->
                val arr = res.optJSONArray("sessions") ?: JSONArray()
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    LlibDevice(
                        id = o.optString("id"),
                        deviceName = o.optString("device_name", "Device"),
                        platform = o.optString("platform", "android"),
                        lastActive = o.optLong("last_active", 0L),
                        isCurrent = o.optBoolean("is_current", false),
                        appClient = o.optString("app_client", "")
                    )
                }
            }

        suspend fun revokeDevice(sessionId: String): Result<Unit> =
            LlibTransport.postJson("/auth/sessions/revoke", JSONObject().put("session_id", sessionId), auth = true).map {}

        suspend fun setPinnedAchievement(achievementId: Int): Result<LlibUser> =
            LlibTransport.postJson(
                "/auth/pinned-achievement",
                JSONObject().put("achievement_id", achievementId.coerceAtLeast(0)),
                auth = true
            ).map { parseUser(it.getJSONObject("user")) }

        suspend fun recordCheckersWin(): Result<LlibUser> =
            LlibTransport.postJson("/auth/checkers/win", JSONObject(), auth = true)
                .map { parseUser(it.getJSONObject("user")) }

        suspend fun createQrLogin(): Result<Pair<String, String>> =
            LlibTransport.postJson("/auth/qr/create", JSONObject(), auth = false)
                .map { it.getString("code") to it.getString("qr_payload") }

        suspend fun approveQrLogin(code: String): Result<Unit> =
            LlibTransport.postJson("/auth/qr/approve", JSONObject().put("code", code.trim()), auth = true).map {}

        suspend fun pollQrLogin(code: String): Result<Pair<String, LlibUser?>> =
            LlibTransport.getJson("/auth/qr/poll?code=${enc(code.trim())}", auth = false).map { res ->
                val status = res.optString("status", "pending")
                val tok = res.optString("token", "")
                val uObj = res.optJSONObject("user")
                if (status == "approved" && tok.isNotBlank()) {
                    LlibTransport.bearerToken = tok
                }
                status to (uObj?.let { parseUser(it) })
            }

        suspend fun publicProfile(userIdOrUsername: String): Result<LlibUser> =
            LlibTransport.getJson("/users/${enc(userIdOrUsername.trim())}", auth = false)
                .map { parseUser(it.getJSONObject("user")) }

        suspend fun searchUsers(query: String): Result<List<LlibUser>> =
            LlibTransport.getJson("/users/search?q=${enc(query.trim())}", auth = false).map { res ->
                val arr = res.optJSONArray("users") ?: JSONArray()
                List(arr.length()) { parseUser(arr.getJSONObject(it)) }
            }
    }

    class PublicPlaylistsApi internal constructor() {
        suspend fun list(): Result<List<LlibPublicPlaylist>> =
            LlibTransport.getJson("/playlists/public", auth = true).map { res ->
                val arr = res.optJSONArray("playlists") ?: JSONArray()
                List(arr.length()) { parsePlaylist(arr.getJSONObject(it)) }
            }

        suspend fun create(name: String, description: String = "", tracks: List<LlibTrack> = emptyList()): Result<LlibPublicPlaylist> {
            val arr = JSONArray()
            tracks.forEach { arr.put(encodeTrack(it)) }
            val body = JSONObject().put("name", name.trim()).put("description", description.trim()).put("tracks", arr)
            return LlibTransport.postJson("/playlists/public", body, auth = true).map { parsePlaylist(it.getJSONObject("playlist")) }
        }

        suspend fun addTrack(playlistId: String, track: LlibTrack): Result<LlibPublicPlaylist> =
            LlibTransport.postJson(
                "/playlists/public/add-track",
                JSONObject().put("playlist_id", playlistId).put("track", encodeTrack(track)),
                auth = true
            ).map { parsePlaylist(it.getJSONObject("playlist")) }

        suspend fun removeTrack(playlistId: String, trackId: String): Result<LlibPublicPlaylist> =
            LlibTransport.postJson(
                "/playlists/public/remove-track",
                JSONObject().put("playlist_id", playlistId).put("track_id", trackId),
                auth = true
            ).map { parsePlaylist(it.getJSONObject("playlist")) }

        suspend fun update(playlistId: String, name: String, description: String): Result<LlibPublicPlaylist> =
            LlibTransport.postJson(
                "/playlists/public/update",
                JSONObject()
                    .put("playlist_id", playlistId)
                    .put("name", name.trim())
                    .put("description", description.trim()),
                auth = true
            ).map { parsePlaylist(it.getJSONObject("playlist")) }

        suspend fun delete(playlistId: String): Result<Unit> =
            LlibTransport.postJson("/playlists/public/delete", JSONObject().put("playlist_id", playlistId), auth = true).map {}
    }

    class NewsApi internal constructor() {
        suspend fun listNews(): Result<List<LlibNewsEntry>> =
            LlibTransport.getJson("/news").map { res ->
                val arr = res.optJSONArray("items") ?: JSONArray()
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    val imgs = o.optJSONArray("images") ?: JSONArray()
                    LlibNewsEntry(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        body = o.optString("body"),
                        dateIso = o.optString("date"),
                        images = List(imgs.length()) { LlibTransport.fullUrl(imgs.optString(it)) }
                    )
                }
            }

        suspend fun listComments(postId: String): Result<List<LlibComment>> =
            LlibTransport.getJson("/news/comments?post_id=${enc(postId)}", auth = true).map { res ->
                val arr = res.optJSONArray("comments") ?: JSONArray()
                List(arr.length()) { parseComment(arr.getJSONObject(it), postId) }
            }

        suspend fun postComment(
            postId: String,
            text: String = "",
            replyToId: String = "",
            imageBase64: String? = null,
            voiceBase64: String? = null,
            voiceDurationMs: Long = 0L,
            voiceWaveform: String = "",
            fileBase64: String? = null,
            fileName: String = ""
        ): Result<LlibComment> =
            LlibTransport.postJson(
                "/news/comments",
                JSONObject()
                    .put("post_id", postId)
                    .put("text", text.trim().take(600))
                    .apply {
                        if (replyToId.isNotBlank()) put("reply_to_id", replyToId.trim())
                        if (!imageBase64.isNullOrBlank()) put("image_b64", imageBase64)
                        if (!voiceBase64.isNullOrBlank()) {
                            put("voice_b64", voiceBase64)
                            put("voice_duration_ms", voiceDurationMs.coerceAtLeast(0L))
                            if (voiceWaveform.isNotBlank()) put("voice_waveform", voiceWaveform)
                        }
                        if (!fileBase64.isNullOrBlank()) {
                            put("file_b64", fileBase64)
                            put("file_name", fileName.ifBlank { "file" })
                        }
                    },
                auth = true
            ).map { parseComment(it.getJSONObject("comment"), postId) }

        suspend fun editComment(commentId: String, newText: String): Result<String> =
            LlibTransport.postJson(
                "/news/comments/edit",
                JSONObject().put("comment_id", commentId).put("text", newText.trim().take(500)),
                auth = true
            ).map { it.optString("text", newText.trim()) }

        suspend fun deleteComment(commentId: String): Result<Unit> =
            LlibTransport.postJson("/news/comments/delete", JSONObject().put("comment_id", commentId), auth = true).map {}

        suspend fun markCommentsRead(postId: String): Result<Int> =
            LlibTransport.postJson("/news/comments/read", JSONObject().put("post_id", postId), auth = true)
                .map { it.optInt("marked", 0) }
    }

    val social = SocialApi()

    class SocialApi internal constructor() {
        suspend fun getFriends(): Result<LlibFriendsBundle> =
            LlibTransport.getJson("/friends", auth = true).map { res ->
                val fArr = res.optJSONArray("friends") ?: JSONArray()
                val iArr = res.optJSONArray("incoming") ?: JSONArray()
                val oArr = res.optJSONArray("outgoing") ?: JSONArray()
                LlibFriendsBundle(
                    friends = List(fArr.length()) { parseFriend(fArr.getJSONObject(it)) },
                    incoming = List(iArr.length()) { parseFriend(iArr.getJSONObject(it)) },
                    outgoing = List(oArr.length()) { parseFriend(oArr.getJSONObject(it)) }
                )
            }

        suspend fun getFriendStatus(userId: String): Result<String> =
            LlibTransport.getJson("/friends/status?user_id=${enc(userId)}", auth = true)
                .map { it.optString("status", "none") }

        suspend fun sendFriendRequest(userId: String): Result<String> =
            LlibTransport.postJson("/friends/request", JSONObject().put("user_id", userId), auth = true)
                .map { it.optString("status", "pending_out") }

        suspend fun respondFriendRequest(userId: String, accept: Boolean): Result<String> =
            LlibTransport.postJson("/friends/respond", JSONObject().put("user_id", userId).put("accept", accept), auth = true)
                .map { it.optString("status", "none") }

        suspend fun removeFriend(userId: String): Result<String> =
            LlibTransport.postJson("/friends/remove", JSONObject().put("user_id", userId), auth = true)
                .map { it.optString("status", "none") }

        suspend fun getDirectMessages(peerId: String): Result<List<LlibDirectMessage>> =
            LlibTransport.getJson("/dm/messages?peer_id=${enc(peerId)}", auth = true).map { res ->
                val arr = res.optJSONArray("messages") ?: JSONArray()
                List(arr.length()) { parseDirectMessage(arr.getJSONObject(it)) }
            }

        suspend fun sendDirectMessage(
            peerId: String,
            text: String = "",
            payloadType: String = "text",
            payloadJson: String = "",
            replyToId: String = "",
            replyToAuthor: String = "",
            replyToText: String = "",
            imageBase64: String? = null,
            imageMime: String = "image/jpeg",
            voiceBase64: String? = null,
            voiceDurationMs: Long = 0L,
            voiceWaveform: List<Int> = emptyList(),
            fileBase64: String? = null,
            fileName: String? = null
        ): Result<LlibDirectMessage> {
            val body = JSONObject()
                .put("peer_id", peerId)
                .put("text", text.trim())
                .put("payload_type", payloadType)
            if (payloadJson.isNotBlank()) body.put("payload_json", payloadJson)
            if (replyToId.isNotBlank()) {
                body.put("reply_to_id", replyToId)
                    .put("reply_to_author", replyToAuthor)
                    .put("reply_to_text", replyToText)
            }
            if (!imageBase64.isNullOrBlank()) {
                body.put("image_base64", imageBase64)
                    .put("image_mime", imageMime)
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
            }
            return LlibTransport.postJson("/dm/send", body, auth = true)
                .map { parseDirectMessage(it.getJSONObject("message")) }
        }

        suspend fun editDirectMessage(messageId: String, newText: String): Result<LlibDirectMessage> =
            LlibTransport.postJson("/dm/edit", JSONObject().put("id", messageId).put("text", newText.trim()), auth = true)
                .map { parseDirectMessage(it.getJSONObject("message")) }

        suspend fun deleteDirectMessage(messageId: String): Result<Unit> =
            LlibTransport.postJson("/dm/delete", JSONObject().put("id", messageId), auth = true).map {}

        suspend fun getNotifications(unreadOnly: Boolean = true): Result<List<LlibNotification>> {
            val suffix = if (unreadOnly) "" else "?all=1"
            return LlibTransport.getJson("/notifications$suffix", auth = true).map { res ->
                val arr = res.optJSONArray("notifications") ?: JSONArray()
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    LlibNotification(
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
        }

        suspend fun markNotificationsRead(ids: List<String>? = null): Result<Unit> {
            val body = JSONObject()
            if (ids != null) {
                val arr = JSONArray()
                ids.forEach { arr.put(it) }
                body.put("ids", arr)
            }
            return LlibTransport.postJson("/notifications/read", body, auth = true).map {}
        }
    }

    class LorraineApi internal constructor() {
        suspend fun getGemmaStatus(): Result<String> =
            LlibTransport.getJson("/v1/model/status?model=gemma2", auth = false)
                .map { it.optString("status", "unavailable").ifBlank { "unavailable" } }

        suspend fun isGemmaReady(): Result<Boolean> =
            getGemmaStatus().map { it == "ready" }

        /**
         * Official Lorraine chat endpoint. Custom system prompts are intentionally NOT supported.
         */
        suspend fun chat(
            messages: List<LlibChatMessage>,
            reasoningLevel: LlibReasoningLevel = LlibReasoningLevel.MEDIUM,
            model: LlibServerModel = LlibServerModel.GPT_OSS
        ): Result<String> {
            val arr = JSONArray()
            messages.filter { it.role == "user" || it.role == "assistant" }.takeLast(12).forEach { m ->
                arr.put(JSONObject().put("role", m.role).put("content", m.content.take(4000)))
            }
            val body = JSONObject()
                .put("model", model.id)
                .put("messages", arr)
                .put("max_tokens", reasoningLevel.maxTokens)
                .put("reasoning_effort", reasoningLevel.id)
            return LlibTransport.postJson("/v1/chat/completions", body, auth = true).map { res ->
                res.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
            }
        }

        suspend fun resetLimit(): Result<Int> =
            LlibTransport.postJson("/auth/lorraine/reset-limit", JSONObject(), auth = true).map { it.optInt("limit_resets", 0) }
    }

    class EmojiStoreApi internal constructor() {
        suspend fun listPacks(): Result<List<LlibEmojiPack>> =
            LlibTransport.getJson("/emojis").map { res ->
                val arr = res.optJSONArray("packs") ?: JSONArray()
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    LlibEmojiPack(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        sizeBytes = o.optLong("size_bytes", 0L),
                        downloadUrl = LlibTransport.fullUrl(o.optString("url"))
                    )
                }
            }
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun parseUser(o: JSONObject): LlibUser {
        val bArr = o.optJSONArray("badges") ?: JSONArray()
        val ft = (o.optJSONObject("fav_track") ?: o.optJSONObject("favorite_track"))?.let {
            val id = it.optString("id")
            if (id.isBlank()) null else LlibFavTrack(
                id = id,
                title = it.optString("title"),
                artist = it.optString("artist"),
                album = it.optString("album", "LorMusic"),
                durationMs = it.optLong("duration_ms", 0L),
                uri = it.optString("uri"),
                albumArtUri = it.optString("album_art_uri").takeIf { u -> u.isNotBlank() && u != "null" },
                isRemoteYt = it.optBoolean("is_remote_yt", id.startsWith("yt_")),
                isRemoteSc = it.optBoolean("is_remote_sc", id.startsWith("sc_"))
            )
        }
        return LlibUser(
            id = o.optString("id"),
            publicId = o.optInt("public_id", 0),
            email = o.optString("email"),
            nickname = o.optString("nickname"),
            username = o.optString("username"),
            bio = o.optString("bio"),
            avatarUrl = o.optString("avatar_url"),
            bannerUrl = o.optString("banner_url"),
            badges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() },
            nickColorStart = o.optString("nick_color_start"),
            nickColorMid = o.optString("nick_color_mid"),
            nickColorEnd = o.optString("nick_color_end"),
            profileBgStart = o.optString("profile_bg_start"),
            profileBgEnd = o.optString("profile_bg_end"),
            limitResets = o.optInt("limit_resets", 0),
            checkersWins = o.optInt("checkers_wins", 0),
            pinnedAchievementId = o.optInt("pinned_achievement_id", 0),
            favoriteTrack = ft
        )
    }

    private fun encodeTrack(t: LlibTrack): JSONObject = JSONObject()
        .put("id", t.id)
        .put("title", t.title)
        .put("artist", t.artist)
        .put("album", t.album)
        .put("duration_ms", t.durationMs)
        .put("uri", t.uri)
        .put("album_art_uri", t.albumArtUri ?: "")
        .put("is_remote_yt", t.isRemoteYt)
        .put("is_remote_sc", t.isRemoteSc)

    private fun parseTrack(o: JSONObject): LlibTrack {
        val id = o.optString("id")
        return LlibTrack(
            id = id,
            title = o.optString("title"),
            artist = o.optString("artist"),
            album = o.optString("album", "LorMusic"),
            durationMs = o.optLong("duration_ms", 0L),
            uri = o.optString("uri"),
            albumArtUri = o.optString("album_art_uri").takeIf { it.isNotBlank() && it != "null" },
            isRemoteYt = o.optBoolean("is_remote_yt", id.startsWith("yt_")),
            isRemoteSc = o.optBoolean("is_remote_sc", id.startsWith("sc_"))
        )
    }

    private fun parsePlaylist(o: JSONObject): LlibPublicPlaylist {
        val bArr = o.optJSONArray("owner_badges") ?: JSONArray()
        val tArr = o.optJSONArray("tracks") ?: JSONArray()
        val tracks = List(tArr.length()) { parseTrack(tArr.getJSONObject(it)) }
        return LlibPublicPlaylist(
            id = o.optString("id"),
            name = o.optString("name"),
            description = o.optString("description"),
            ownerId = o.optString("owner_id"),
            ownerName = o.optString("owner_name").ifBlank { o.optString("owner_username", "LorMusic") },
            ownerUsername = o.optString("owner_username"),
            ownerBadges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() },
            tracks = tracks,
            trackCount = o.optInt("track_count", tracks.size)
        )
    }

    private fun parseComment(o: JSONObject, postId: String): LlibComment {
        val bArr = o.optJSONArray("badges") ?: JSONArray()
        val img = o.optString("image_url", "")
        val voice = o.optString("voice_url", "")
        val file = o.optString("file_url", "")
        val wf = o.optString("voice_waveform", "")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..100 }
        return LlibComment(
            id = o.optString("id"),
            postId = o.optString("post_id", postId),
            userId = o.optString("user_id"),
            nickname = o.optString("nickname"),
            username = o.optString("username"),
            badges = List(bArr.length()) { bArr.optString(it) }.filter { it.isNotBlank() },
            nickColorStart = o.optString("nick_color_start", ""),
            nickColorMid = o.optString("nick_color_mid", ""),
            nickColorEnd = o.optString("nick_color_end", ""),
            text = o.optString("text"),
            createdAt = o.optLong("created_at", 0L),
            replyToId = o.optString("reply_to_id", ""),
            replyToAuthor = o.optString("reply_to_author", ""),
            replyToText = o.optString("reply_to_text", ""),
            imageUrl = if (img.isNotBlank()) LlibTransport.fullUrl(img) else "",
            voiceUrl = if (voice.isNotBlank()) LlibTransport.fullUrl(voice) else "",
            voiceDurationMs = o.optLong("voice_duration_ms", 0L),
            voiceWaveform = wf,
            fileUrl = if (file.isNotBlank()) LlibTransport.fullUrl(file) else "",
            fileName = o.optString("file_name", ""),
            fileSize = o.optLong("file_size", 0L),
            editedAt = o.optLong("edited_at", 0L),
            readBy = run {
                val rArr = o.optJSONArray("read_by") ?: JSONArray()
                List(rArr.length()) { ri ->
                    val ro = rArr.getJSONObject(ri)
                    val av = ro.optString("avatar_url", "")
                    LlibCommentReader(
                        userId = ro.optString("user_id"),
                        nickname = ro.optString("nickname").ifBlank { ro.optString("username", "LorMusic") },
                        username = ro.optString("username"),
                        avatarUrl = if (av.isNotBlank()) LlibTransport.fullUrl(av) else "",
                        identiconId = ro.optInt("identicon_id", 1).coerceIn(1, 6),
                        readAt = ro.optLong("read_at", 0L)
                    )
                }
            }
        )
    }

    private fun parseFriend(o: JSONObject): LlibFriendUser {
        val bArr = o.optJSONArray("badges") ?: JSONArray()
        val av = o.optString("avatar_url", "")
        return LlibFriendUser(
            id = o.optString("id"),
            publicId = o.optInt("public_id", 0),
            nickname = o.optString("nickname").ifBlank { o.optString("username", "LorMusic") },
            username = o.optString("username", ""),
            avatarUrl = if (av.isNotBlank()) LlibTransport.fullUrl(av) else "",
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

    private fun parseDirectMessage(o: JSONObject): LlibDirectMessage {
        val wfArr = o.optJSONArray("voice_waveform")
        val wf = if (wfArr != null) List(wfArr.length()) { wfArr.optInt(it, 20) } else emptyList()
        val img = o.optString("image_url", "")
        val voice = o.optString("voice_url", "")
        val file = o.optString("file_url", "")
        return LlibDirectMessage(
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
            imageUrl = if (img.isNotBlank()) LlibTransport.fullUrl(img) else "",
            voiceUrl = if (voice.isNotBlank()) LlibTransport.fullUrl(voice) else "",
            voiceDurationMs = o.optLong("voice_duration_ms", 0L),
            voiceWaveform = wf,
            fileUrl = if (file.isNotBlank()) LlibTransport.fullUrl(file) else "",
            fileName = o.optString("file_name", ""),
            fileSize = o.optLong("file_size", 0L),
            isRead = o.optInt("is_read", 0) != 0,
            readAt = o.optLong("read_at", 0L),
            editedAt = o.optLong("edited_at", 0L)
        )
    }
}
