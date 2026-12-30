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
    val fileSize: Long = 0L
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

data class LlibChatMessage(
    val role: String, // strictly "user" or "assistant"
    val content: String
)
