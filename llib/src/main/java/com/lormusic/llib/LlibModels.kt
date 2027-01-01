package com.lormusic.llib

data class LlibFavTrack(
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

data class LlibUser(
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
    val nickColorMid: String = "",
    val nickColorEnd: String = "",
    val profileBgStart: String = "",
    val profileBgEnd: String = "",
    val limitResets: Int = 0,
    val checkersWins: Int = 0,
    val pinnedAchievementId: Int = 0,
    val favoriteTrack: LlibFavTrack? = null
)

data class LlibDevice(
    val id: String,
    val deviceName: String,
    val platform: String,
    val lastActive: Long,
    val isCurrent: Boolean,
    val appClient: String = ""
)

data class LlibTrack(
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

data class LlibPublicPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val ownerId: String,
    val ownerName: String,
    val ownerUsername: String,
    val ownerBadges: List<String>,
    val tracks: List<LlibTrack>,
    val trackCount: Int
)

data class LlibNewsEntry(
    val id: String,
    val title: String,
    val body: String,
    val dateIso: String,
    val images: List<String>
)

data class LlibCommentReader(
    val userId: String,
    val nickname: String,
    val username: String,
    val avatarUrl: String = "",
    val identiconId: Int = 1,
    val readAt: Long = 0L
)

data class LlibComment(
    val id: String,
    val postId: String,
    val userId: String,
    val nickname: String,
    val username: String,
    val badges: List<String>,
    val nickColorStart: String = "",
    val nickColorMid: String = "",
    val nickColorEnd: String = "",
    val text: String,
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
    val editedAt: Long = 0L,
    val readBy: List<LlibCommentReader> = emptyList()
)

data class LlibEmojiPack(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val downloadUrl: String
)

enum class LlibReasoningLevel(val id: String, val maxTokens: Int) {
    LOW("low", 900),
    MEDIUM("medium", 1800),
    HIGH("high", 3200)
}

enum class LlibServerModel(val id: String) {
    GPT_OSS("gpt-oss-120b"),
    GEMMA_2_9B("gemma-2-9b")
}

data class LlibChatMessage(
    val role: String, // strictly "user" or "assistant"
    val content: String
)

data class LlibFriendUser(
    val id: String,
    val publicId: Int,
    val nickname: String,
    val username: String,
    val avatarUrl: String = "",
    val identiconId: Int = 1,
    val badges: List<String> = emptyList(),
    val nickColorStart: String = "",
    val nickColorMid: String = "",
    val nickColorEnd: String = "",
    val unreadCount: Int = 0,
    val lastMessage: String = "",
    val lastMessageAt: Long = 0L
)

data class LlibFriendsBundle(
    val friends: List<LlibFriendUser> = emptyList(),
    val incoming: List<LlibFriendUser> = emptyList(),
    val outgoing: List<LlibFriendUser> = emptyList()
)

data class LlibDirectMessage(
    val id: String,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val payloadType: String = "text",
    val payloadJson: String = "",
    val createdAt: Long = 0L,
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

data class LlibNotification(
    val id: String,
    val kind: String,
    val fromUserId: String,
    val fromNickname: String,
    val fromUsername: String,
    val fromAvatarUrl: String = "",
    val postId: String = "",
    val commentId: String = "",
    val text: String = "",
    val createdAt: Long = 0L,
    val isRead: Boolean = false
)
