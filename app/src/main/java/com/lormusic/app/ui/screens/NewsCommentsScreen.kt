package com.lormusic.app.ui.screens

import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import com.lormusic.app.ui.components.beneathFullscreen
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Videocam

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.lormusic.app.ui.components.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as playerLayerBackdrop
import com.lormusic.app.LorraineMarkdown
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.blur
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.data.LorAccountManager
import com.lormusic.app.data.NewsComment
import com.lormusic.app.model.betaText
import com.lormusic.app.ui.components.ColoredNicknameText
import com.lormusic.app.ui.components.IosBackChevron
import com.lormusic.app.ui.components.LorUserBadgesRow
import com.lormusic.app.ui.components.liquidGlassBubble
import com.lormusic.app.ui.components.topBackdropBlur
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun NewsCommentsFullScreen(
    entry: NewsEntry,
    appLanguageCode: String = "ru",
    enableBlur: Boolean,
    useLiquidGlass: Boolean,
    onOpenUserProfile: (String) -> Unit,
    onOpenImage: (List<String>, Int) -> Unit,
    currentPlayingSongId: String? = null,
    isCurrentlyPlaying: Boolean = false,
    onPlayFavTrack: (com.lormusic.app.data.LorFavTrack) -> Unit = {},
    onPauseMusic: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val haze = remember { HazeState() }
    val listState = rememberLazyListState()

    var comments by remember(entry.id) { mutableStateOf<List<NewsComment>>(emptyList()) }
    var loading by remember(entry.id) { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<NewsComment?>(null) }
    var editingComment by remember { mutableStateOf<NewsComment?>(null) }
    var contextMenuComment by remember { mutableStateOf<NewsComment?>(null) }
    var lastMenuComment by remember { mutableStateOf<NewsComment?>(null) }
    if (contextMenuComment != null) lastMenuComment = contextMenuComment
    var pendingDeleteComment by remember { mutableStateOf<NewsComment?>(null) }
    val commentsModernBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val commentsGlassBackdrops = remember(commentsModernBackdrop) {
        val source = com.lormusic.app.ui.components.NtBackdropAdapter(commentsModernBackdrop)
        io.github.ntvien.liquidglass.GlassBackdrops(source, source, samplesContent = true)
    }
    val commentsBackdrop = com.lormusic.app.ui.components.backdrop.backdrops.rememberLayerBackdrop(onDraw = {
        drawRect(colors.background)
        drawContent()
    })
    val animatedMenuBlur by animateDpAsState(
        targetValue = if (contextMenuComment != null) 26.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "commentMenuBlur"
    )
    // Auto-translation state for pinned post and comments
    var postTitleTranslated by remember(entry.id, appLanguageCode) { mutableStateOf<String?>(null) }
    var postBodyTranslated by remember(entry.id, appLanguageCode) { mutableStateOf<String?>(null) }
    val translatedComments = remember(entry.id, appLanguageCode) { mutableStateMapOf<String, String>() }
    val showOriginalIds = remember(entry.id) { mutableStateMapOf<String, Boolean>() }

    fun needsTranslation(text: String, targetLang: String): Boolean {
        val clean = text.trim()
        if (clean.length < 3) return false
        val cyr = clean.count { it in '\u0400'..'\u04FF' }
        val lat = clean.count { it in 'a'..'z' || it in 'A'..'Z' }
        val detected = when {
            cyr >= lat && cyr > 2 -> when {
                clean.any { it in "әғқңөұүһӘҒҚҢӨҰҮҺ" } -> "kk"
                clean.any { it in "єїґЄЇҐ" } -> "uk"
                else -> "ru"
            }
            lat > 2 -> when {
                clean.any { it in "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ" } -> "pl"
                clean.any { it in "äöüßÄÖÜ" } -> "de"
                else -> "en"
            }
            else -> targetLang
        }
        return detected != targetLang
    }

    LaunchedEffect(entry.id, appLanguageCode) {
        if (needsTranslation(entry.title + " " + entry.body, appLanguageCode)) {
            val tt = runCatching { NewsRepository.translateText(entry.title, appLanguageCode) }.getOrNull()
            val tb = if (entry.body.isNotBlank()) runCatching { NewsRepository.translateText(entry.body, appLanguageCode) }.getOrNull() else null
            if (!tt.isNullOrBlank()) postTitleTranslated = tt
            if (!tb.isNullOrBlank()) postBodyTranslated = tb
        }
    }

    LaunchedEffect(comments, appLanguageCode) {
        comments.forEach { c ->
            if (c.text.isNotBlank() && !translatedComments.containsKey(c.id) && needsTranslation(c.text, appLanguageCode)) {
                val tr = runCatching { NewsRepository.translateText(c.text, appLanguageCode) }.getOrNull()
                if (!tr.isNullOrBlank() && !tr.equals(c.text, ignoreCase = true)) {
                    translatedComments[c.id] = tr
                }
            }
        }
    }
    var viewingProfileUid by remember { mutableStateOf<String?>(null) }
    var profileBackProgress by remember { mutableFloatStateOf(0f) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachedFileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachedFileName by remember { mutableStateOf("") }
    var showBuiltInPhotoPicker by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var liquidAttachOpen by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var isVoiceLocked by remember { mutableStateOf(false) }
    var voiceDragUpPx by remember { mutableFloatStateOf(0f) }
    var voiceAudioFocusReq by remember { mutableStateOf<android.media.AudioFocusRequest?>(null) }
    var recordElapsedSec by remember { mutableIntStateOf(0) }
    var voiceRecorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var voiceTempFile by remember { mutableStateOf<java.io.File?>(null) }
    var recordStartMs by remember { mutableLongStateOf(0L) }
    val liveWaveform = remember { mutableStateListOf<Float>() }
    val recordedSamples = remember { mutableListOf<Int>() }
    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var voiceMediaPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var mediaGalleryState by remember { mutableStateOf<Pair<List<com.lormusic.app.ui.components.LorMediaItem>, Int>?>(null) }
    val allCommentMedia = remember(comments, entry.images, entry.title) {
        val origin = LorAccountManager.serverOrigin()
        val list = mutableListOf<com.lormusic.app.ui.components.LorMediaItem>()
        entry.images.forEach { img ->
            val u = if (img.startsWith("http")) img else "$origin$img"
            list.add(com.lormusic.app.ui.components.LorMediaItem(u, isVideo = false, senderName = entry.title.ifBlank { "LorMusic" }))
        }
        comments.forEach { c ->
            val sender = c.nickname.ifBlank { c.username.ifBlank { "LorMusic" } }
            if (c.imageUrl.isNotBlank()) {
                val u = if (c.imageUrl.startsWith("http")) c.imageUrl else "$origin${c.imageUrl}"
                list.add(com.lormusic.app.ui.components.LorMediaItem(u, isVideo = false, senderName = sender))
            }
            if (c.fileUrl.isNotBlank()) {
                val fl = c.fileName.lowercase()
                if (fl.endsWith(".mp4") || fl.endsWith(".webm") || fl.endsWith(".mkv") || fl.endsWith(".mov")) {
                    val u = if (c.fileUrl.startsWith("http")) c.fileUrl else "$origin${c.fileUrl}"
                    list.add(com.lormusic.app.ui.components.LorMediaItem(u, isVideo = true, senderName = sender))
                }
            }
        }
        list
    }
    fun openMediaUrl(url: String, isVideo: Boolean, senderName: String) {
        val idx = allCommentMedia.indexOfFirst { it.url == url }
        if (idx >= 0) {
            mediaGalleryState = allCommentMedia to idx
        } else {
            mediaGalleryState = listOf(com.lormusic.app.ui.components.LorMediaItem(url, isVideo, senderName)) to 0
        }
    }
    var contextMenuAnchorTopPx by remember { mutableFloatStateOf(-1f) }
    var contextMenuAnchorHeightPx by remember { mutableFloatStateOf(0f) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    fun releaseVoiceAudioFocus() {
        runCatching {
            val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                voiceAudioFocusReq?.let { am?.abandonAudioFocusRequest(it) }
                voiceAudioFocusReq = null
            } else {
                @Suppress("DEPRECATION")
                am?.abandonAudioFocus(null)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { voiceMediaPlayer?.stop() }
            runCatching { voiceMediaPlayer?.release() }
            runCatching { voiceRecorder?.stop() }
            runCatching { voiceRecorder?.release() }
            releaseVoiceAudioFocus()
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (!isRecordingVoice) {
            recordElapsedSec = 0
            liveWaveform.clear()
            return@LaunchedEffect
        }
        while (isRecordingVoice) {
            recordElapsedSec = ((System.currentTimeMillis() - recordStartMs) / 1000L).toInt().coerceAtLeast(0)
            val amp = runCatching { voiceRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            val norm = (amp / 24000f).coerceIn(0.08f, 1f)
            liveWaveform.add(norm)
            if (liveWaveform.size > 18) liveWaveform.removeAt(0)
            recordedSamples.add((norm * 100f).toInt().coerceIn(8, 100))
            kotlinx.coroutines.delay(85)
        }
    }

    fun startVoiceRecording() {
        runCatching {
            // Pause any playing music & voice previews before recording
            onPauseMusic()
            runCatching { voiceMediaPlayer?.stop() }
            runCatching { voiceMediaPlayer?.release() }
            voiceMediaPlayer = null
            playingVoiceId = null
            runCatching {
                val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    val req = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                        .setAudioAttributes(
                            android.media.AudioAttributes.Builder()
                                .setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        .build()
                    am?.requestAudioFocus(req)
                    voiceAudioFocusReq = req
                } else {
                    @Suppress("DEPRECATION")
                    am?.requestAudioFocus(null, android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                }
            }
            recordedSamples.clear()
            liveWaveform.clear()
            isVoiceLocked = false
            voiceDragUpPx = 0f
            val outFile = java.io.File(context.cacheDir, "lor_voice_${System.currentTimeMillis()}.m4a")
            val rec = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                android.media.MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                android.media.MediaRecorder()
            }
            rec.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(64_000)
            rec.setAudioSamplingRate(22_050)
            rec.setOutputFile(outFile.absolutePath)
            rec.prepare()
            rec.start()
            voiceRecorder = rec
            voiceTempFile = outFile
            recordStartMs = System.currentTimeMillis()
            isRecordingVoice = true
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }.onFailure {
            releaseVoiceAudioFocus()
            Toast.makeText(context, it.message ?: "Mic error", Toast.LENGTH_SHORT).show()
        }
    }

    fun cancelVoiceRecording() {
        runCatching { voiceRecorder?.stop() }
        runCatching { voiceRecorder?.release() }
        voiceRecorder = null
        runCatching { voiceTempFile?.delete() }
        voiceTempFile = null
        recordedSamples.clear()
        liveWaveform.clear()
        isRecordingVoice = false
        isVoiceLocked = false
        voiceDragUpPx = 0f
        releaseVoiceAudioFocus()
    }

    fun stopAndSendVoiceRecording() {
        if (!isRecordingVoice) return
        val durMs = (System.currentTimeMillis() - recordStartMs).coerceAtLeast(500L)
        val f = voiceTempFile
        val rawSamples = recordedSamples.toList()
        runCatching { voiceRecorder?.stop() }
        runCatching { voiceRecorder?.release() }
        voiceRecorder = null
        isRecordingVoice = false
        isVoiceLocked = false
        voiceDragUpPx = 0f
        recordedSamples.clear()
        liveWaveform.clear()
        releaseVoiceAudioFocus()
        if (f == null || !f.exists() || durMs < 400L) {
            runCatching { f?.delete() }
            return
        }
        val barsCount = 20
        val downsampled = if (rawSamples.isEmpty()) {
            List(barsCount) { 25 }
        } else {
            List(barsCount) { i ->
                val startIdx = (i * rawSamples.size) / barsCount
                val endIdx = (((i + 1) * rawSamples.size) / barsCount).coerceAtLeast(startIdx + 1).coerceAtMost(rawSamples.size)
                rawSamples.subList(startIdx, endIdx).average().toInt().coerceIn(8, 100)
            }
        }
        val wfString = downsampled.joinToString(",")
        sending = true
        val rt = replyTarget
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { f.readBytes() }.getOrNull().also { runCatching { f.delete() } }
            }
            if (bytes != null && bytes.isNotEmpty()) {
                LorAccountManager.postNewsComment(
                    postId = entry.id,
                    text = "",
                    replyToId = rt?.id.orEmpty(),
                    replyToAuthor = rt?.nickname?.ifBlank { rt.username }.orEmpty(),
                    replyToText = rt?.let { c ->
                        val t = c.text.trim()
                        val isFb = t.equals("This message is not available in your version", ignoreCase = true) ||
                            t == "𝘛𝘩𝘪𝘴 𝘮𝘦𝘴𝘴𝘢𝘨𝘦 𝘪𝘴 𝘯𝘰𝘵 𝘢𝘷𝘢𝘪𝘭𝘢𝘣𝘭𝘦 𝘪𝘯 𝘺𝘰𝘶𝘳 𝘷𝘦𝘳𝘴𝘪𝘰𝘯"
                        when {
                            t.isNotBlank() && !isFb -> t
                            c.voiceUrl.isNotBlank() -> "Голосовое сообщение"
                            c.fileUrl.isNotBlank() -> c.fileName.ifBlank { "Файл" }
                            c.imageUrl.isNotBlank() -> "Фото"
                            else -> ""
                        }
                    }.orEmpty(),
                    voiceBytes = bytes,
                    voiceDurationMs = durMs,
                    voiceWaveform = wfString
                ).onSuccess { created ->
                    comments = comments + created
                    replyTarget = null
                    scope.launch { listState.animateScrollToItem(comments.size) }
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                }
            }
            sending = false
        }
    }

    val voiceLabel = betaText("Голосовое сообщение", "Voice message", "Голосове повідомлення", "Sprachnachricht", "Wiadomość głosowa")
    val videoLabel = betaText("Видео", "Video", "Відео", "Video", "Wideo")
    val audioLabel = betaText("Аудио", "Audio", "Аудіо", "Audio", "Audio")
    val photoLabel = betaText("Фото", "Photo", "Фото", "Foto", "Zdjęcie")
    val fileLabelPrefix = betaText("Файл", "File", "Файл", "Datei", "Plik")
    val editedShortLabel = betaText("ред.", "edited", "ред.", "bearb.", "edyt.")

    fun isServiceFallbackText(txt: String): Boolean {
        val t = txt.trim()
        return t.equals("This message is not available in your version", ignoreCase = true) ||
            t == "𝘛𝘩𝘪𝘴 𝘮𝘦𝘴𝘴𝘢𝘨𝘦 𝘪𝘴 𝘯𝘰𝘵 𝘢𝘷𝘢𝘪𝘭𝘢𝘣𝘭𝘦 𝘪𝘯 𝘺𝘰𝘶𝘳 𝘷𝘦𝘳𝘴𝘪𝘰𝘯"
    }

    fun replyPreviewFor(c: NewsComment): String {
        val t = c.text.trim()
        if (t.isNotBlank() && !isServiceFallbackText(t)) return t
        if (c.voiceUrl.isNotBlank()) return voiceLabel
        if (c.fileUrl.isNotBlank()) {
            val fl = c.fileName.lowercase()
            return when {
                fl.endsWith(".mp4") || fl.endsWith(".webm") || fl.endsWith(".mkv") || fl.endsWith(".mov") -> videoLabel
                fl.endsWith(".mp3") || fl.endsWith(".m4a") || fl.endsWith(".ogg") || fl.endsWith(".wav") || fl.endsWith(".flac") -> audioLabel
                else -> if (c.fileName.isNotBlank()) "$fileLabelPrefix: ${c.fileName}" else fileLabelPrefix
            }
        }
        if (c.imageUrl.isNotBlank()) return photoLabel
        return t
    }

    val micPermMsg = betaText("Нужен доступ к микрофону", "Microphone permission required", "Потрібен доступ до мікрофона", "Mikrofonberechtigung erforderlich", "Wymagany dostęp do mikrofonu")
    val fileTooLargeMsg = betaText("Файл слишком большой (макс. 15 МБ)", "File too large (max 15 MB)", "Файл занадто великий (макс. 15 МБ)", "Datei zu groß (max. 15 MB)", "Plik za duży (maks. 15 MB)")
    val downloadingPrefix = betaText("Скачивание", "Downloading", "Завантаження", "Wird heruntergeladen", "Pobieranie")

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecording()
        else Toast.makeText(context, micPermMsg, Toast.LENGTH_SHORT).show()
    }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    var fname = "file"
                    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) fname = c.getString(0).orEmpty().ifBlank { "file" }
                    }
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    withContext(Dispatchers.Main) {
                        if (bytes != null && bytes.size <= 15_500_000) {
                            attachedFileBytes = bytes
                            attachedFileName = fname
                        } else {
                            Toast.makeText(context, fileTooLargeMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    val pickGif = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    var fname = "animation.gif"
                    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) fname = c.getString(0).orEmpty().ifBlank { "animation.gif" }
                    }
                    if (!fname.endsWith(".gif", ignoreCase = true)) fname = "$fname.gif"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    withContext(Dispatchers.Main) {
                        if (bytes != null && bytes.size <= 15_500_000) {
                            attachedFileBytes = bytes
                            attachedFileName = fname
                        } else {
                            Toast.makeText(context, fileTooLargeMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    fun handlePickedMediaUri(uri: android.net.Uri, name: String) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                if (mime.contains("gif") || name.endsWith(".gif", true)) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    withContext(Dispatchers.Main) {
                        if (bytes != null && bytes.size <= 15_500_000) {
                            attachedFileBytes = bytes
                            attachedFileName = name.ifBlank { "animation.gif" }.let { if (it.endsWith(".gif", true)) it else "$it.gif" }
                        } else {
                            Toast.makeText(context, fileTooLargeMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    return@runCatching
                }
                if (mime.startsWith("video/") || name.endsWith(".mp4", true) || name.endsWith(".webm", true)) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    withContext(Dispatchers.Main) {
                        if (bytes != null && bytes.size <= 15_500_000) {
                            attachedFileBytes = bytes
                            attachedFileName = name.ifBlank { "video.mp4" }
                        } else {
                            Toast.makeText(context, fileTooLargeMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    return@runCatching
                }
                context.contentResolver.openInputStream(uri)?.use { ins ->
                    val orig = BitmapFactory.decodeStream(ins) ?: return@use
                    val maxDim = 1280
                    val scale = minOf(1f, maxDim.toFloat() / maxOf(orig.width, orig.height).coerceAtLeast(1))
                    val scaled = if (scale < 1f) {
                        Bitmap.createScaledBitmap(orig, (orig.width * scale).toInt().coerceAtLeast(1), (orig.height * scale).toInt().coerceAtLeast(1), true)
                    } else orig
                    val baos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 84, baos)
                    val bytes = baos.toByteArray()
                    withContext(Dispatchers.Main) {
                        attachedBitmap = scaled
                        attachedBytes = bytes
                    }
                }
            }
        }
    }

    if (showBuiltInPhotoPicker) {
        com.lormusic.app.ImagePicker(
            language = betaText("ru", "en", "uk", "de", "pl"),
            allowVideo = true,
            close = { showBuiltInPhotoPicker = false },
            choose = { uri, name ->
                showBuiltInPhotoPicker = false
                handlePickedMediaUri(uri, name)
            }
        )
    }

    mediaGalleryState?.let { (items, idx) ->
        com.lormusic.app.ui.components.IosMediaGalleryDialog(
            items = items,
            initialIndex = idx,
            onDismiss = { mediaGalleryState = null }
        )
    }

    PredictiveBackHandler(enabled = viewingProfileUid == null) { progressFlow ->
        try {
            progressFlow.collect { ev ->
                backProgress = ev.progress.coerceIn(0f, 1f)
            }
            onClose()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val imeBottomPx = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && comments.isNotEmpty()) {
            runCatching { listState.scrollToItem(comments.size) }
        }
    }

    LaunchedEffect(entry.id) {
        loading = true
        comments = LorAccountManager.fetchNewsComments(entry.id)
        loading = false
        LorAccountManager.markNewsCommentsRead(entry.id)
    }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    CompositionLocalProvider(
        io.github.ntvien.liquidglass.LocalGlassBackdrops provides commentsGlassBackdrops,
        com.lormusic.app.ui.components.LocalModernBackdrop provides commentsModernBackdrop,
        com.lormusic.app.ui.components.LocalAppBackdrop provides commentsBackdrop,
        com.lormusic.app.ui.components.LocalAppHazeState provides haze,
        com.lormusic.app.ui.components.LocalLiquidGlassEnabled provides useLiquidGlass
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = backProgress
                scaleX = 1f - 0.08f * p
                scaleY = 1f - 0.08f * p
                translationX = size.width * 0.14f * p
                alpha = (1f - 0.35f * p).coerceIn(0.4f, 1f)
                shape = RoundedCornerShape((32f * p).dp)
                clip = p > 0.01f
            }
            .background(colors.background)
    ) {
        val wpMode by remember(context) { com.lormusic.app.ui.components.chatWallpaperModePreference(context) }
        val wpRev by remember(context) { com.lormusic.app.ui.components.chatWallpaperRevisionPreference(context) }
        val isDarkChatBg = colors.background.luminance() < 0.5f
        val customWpBitmap = remember(wpMode, wpRev) {
            if (wpMode == "custom") {
                val f = com.lormusic.app.ui.components.customChatWallpaperFile(context)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
            } else null
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .beneathFullscreen(viewingProfileUid != null && profileBackProgress == 0f)
                .then(
                    if (animatedMenuBlur > 0.5.dp && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        Modifier.blur(animatedMenuBlur)
                    } else {
                        Modifier
                    }
                )
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(haze)
                .layerBackdrop(commentsBackdrop)
                .playerLayerBackdrop(commentsModernBackdrop)
        ) {
            when {
                wpMode == "custom" && customWpBitmap != null -> {
                    androidx.compose.foundation.Image(
                        bitmap = customWpBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpMode != "none" -> {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(
                            id = if (isDarkChatBg) com.lormusic.app.R.drawable.bg_chat_dark else com.lormusic.app.R.drawable.bg_chat_light
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize().background(colors.background))
                }
            }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(
                top = statusTop + 74.dp,
                bottom = 112.dp,
                start = 14.dp,
                end = 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Post itself pinned at the very top of the discussion chat
            item(key = "pinned_post_header") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerLow,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.primaryContainer,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("L", fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer, fontSize = 13.sp)
                                }
                            }
                            Text(
                                text = (postTitleTranslated ?: entry.title).ifBlank { "LorMusic" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (entry.images.isNotEmpty()) {
                            RemoteUrlImage(
                                url = entry.images.first(),
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { openMediaUrl(entry.images.first(), isVideo = false, senderName = entry.title.ifBlank { "LorMusic" }) }
                            )
                        }
                        val displayPostBody = postBodyTranslated ?: entry.body
                        if (displayPostBody.isNotBlank()) {
                            LorraineMarkdown(
                                text = displayPostBody,
                                copy = {},
                                save = { _, _ -> }
                            )
                        }
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.22f))
                        Text(
                            text = betaText(
                                "Обсуждение поста • Свайп влево по сообщению для ответа",
                                "Post discussion • Swipe left on a comment to reply",
                                "Обговорення поста • Свайп вліво по повідомленню для відповіді",
                                "Beitragsdiskussion • Nach links wischen zum Antworten",
                                "Dyskusja • Przesuń w lewo, aby odpowiedzieć"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            if (loading) {
                item(key = "comments_loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                }
            } else if (comments.isEmpty()) {
                item(key = "comments_empty") {
                    Text(
                        text = betaText("Пока нет комментариев. Напиши первым!", "No comments yet. Be the first!", "Поки немає коментарів. Напиши першим!", "Noch keine Kommentare. Schreib den ersten!", "Brak komentarzy. Napisz pierwszy!"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    )
                }
            } else {
                val dayKeyFmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
                val dayLabelFmt = SimpleDateFormat("d MMMM", Locale.getDefault())
                itemsIndexed(comments, key = { _, c -> c.id }) { idx, comment ->
                    val isMine = LorAccountManager.currentUser?.id == comment.userId
                    val prev = comments.getOrNull(idx - 1)
                    val next = comments.getOrNull(idx + 1)
                    val curDay = if (comment.createdAt > 0L) dayKeyFmt.format(Date(comment.createdAt * 1000L)) else ""
                    val prevDay = if (prev != null && prev.createdAt > 0L) dayKeyFmt.format(Date(prev.createdAt * 1000L)) else ""
                    val nextDay = if (next != null && next.createdAt > 0L) dayKeyFmt.format(Date(next.createdAt * 1000L)) else ""
                    val showDatePill = curDay.isNotBlank() && curDay != prevDay
                    val samePrevGroup = prev != null && !showDatePill && prev.userId == comment.userId && kotlin.math.abs(comment.createdAt - prev.createdAt) <= 300L
                    val sameNextGroup = next != null && curDay == nextDay && next.userId == comment.userId && kotlin.math.abs(next.createdAt - comment.createdAt) <= 300L
                    val showAuthorHeader = !isMine && !samePrevGroup
                    val showAvatar = !isMine && !sameNextGroup
                    val dragOffset = remember(comment.id) { Animatable(0f) }
                    var triggered by remember(comment.id) { mutableStateOf(false) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (showDatePill) 4.dp else if (samePrevGroup) 2.dp else 10.dp)
                    ) {
                        if (showDatePill) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceContainerHigh.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = dayLabelFmt.format(Date(comment.createdAt * 1000L)),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Reply indicator revealed on swipe-left
                        if (dragOffset.value < -12f) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = colors.primary.copy(alpha = ((-dragOffset.value) / 96f).coerceIn(0.2f, 1f)),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 10.dp)
                                    .size(22.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                                .pointerInput(comment.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (triggered) {
                                                replyTarget = comment
                                            }
                                            triggered = false
                                            scope.launch {
                                                dragOffset.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium))
                                            }
                                        },
                                        onDragCancel = {
                                            triggered = false
                                            scope.launch { dragOffset.animateTo(0f) }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            val next = (dragOffset.value + dragAmount).coerceIn(-120f, 0f)
                                            if (next < -64f && !triggered) {
                                                triggered = true
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            if (dragAmount < 0f || dragOffset.value < 0f) {
                                                change.consume()
                                                scope.launch { dragOffset.snapTo(next) }
                                            }
                                        }
                                    )
                                },
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            if (!isMine) {
                                if (showAvatar) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable { viewingProfileUid = comment.userId }
                                    ) {
                                        if (comment.avatarUrl.isNotBlank()) {
                                            val avLow = comment.avatarUrl.lowercase()
                                            if (avLow.endsWith(".mp4") || avLow.endsWith(".webm") || avLow.endsWith(".gif")) {
                                                com.lormusic.app.ui.components.LorBannerMediaView(
                                                    bannerUrl = comment.avatarUrl,
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                )
                                            } else {
                                                RemoteUrlImage(
                                                    url = comment.avatarUrl,
                                                    contentDescription = comment.nickname,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                )
                                            }
                                        } else {
                                            IdenticonAvatar(identiconId = comment.identiconId, size = 34.dp)
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.width(34.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                            }

                            val isDarkTheme = colors.background.luminance() < 0.5f
                            val ownBubbleBg = if (isDarkTheme && colors.primaryContainer.luminance() > 0.42f) {
                                Color(0xFF2D313A)
                            } else if (!isDarkTheme && colors.primaryContainer.luminance() < 0.35f) {
                                Color(0xFFE3E7EE)
                            } else {
                                colors.primaryContainer.copy(alpha = 0.88f)
                            }
                            val bubbleBg = if (isMine) ownBubbleBg else colors.surfaceContainerHigh
                            val bubbleTextColor = if (bubbleBg.luminance() > 0.55f) Color(0xFF14161A) else Color(0xFFF3F5F8)

                            var bubbleTopPx by remember { mutableFloatStateOf(0f) }
                            var bubbleHeightPx by remember { mutableFloatStateOf(0f) }
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = if (!isMine && samePrevGroup) 10.dp else 20.dp,
                                    topEnd = if (isMine && samePrevGroup) 10.dp else 20.dp,
                                    bottomStart = if (isMine) 20.dp else if (sameNextGroup) 10.dp else 6.dp,
                                    bottomEnd = if (!isMine) 20.dp else if (sameNextGroup) 10.dp else 6.dp
                                ),
                                color = bubbleBg,
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .onGloballyPositioned { coords ->
                                        val b = coords.boundsInRoot()
                                        bubbleTopPx = b.top
                                        bubbleHeightPx = b.height
                                    }
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = if (!isMine && samePrevGroup) 10.dp else 20.dp,
                                            topEnd = if (isMine && samePrevGroup) 10.dp else 20.dp,
                                            bottomStart = if (isMine) 20.dp else if (sameNextGroup) 10.dp else 6.dp,
                                            bottomEnd = if (!isMine) 20.dp else if (sameNextGroup) 10.dp else 6.dp
                                        )
                                    )
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            contextMenuAnchorTopPx = bubbleTopPx
                                            contextMenuAnchorHeightPx = bubbleHeightPx
                                            contextMenuComment = comment
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (showAuthorHeader) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.clickable { viewingProfileUid = comment.userId }
                                        ) {
                                            ColoredNicknameText(
                                                name = comment.nickname.ifBlank { comment.username.ifBlank { "LorMusic" } },
                                                colorStart = comment.nickColorStart,
                                                colorMid = comment.nickColorMid,
                                                colorEnd = comment.nickColorEnd,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                defaultColor = bubbleTextColor
                                            )
                                            if (comment.badges.isNotEmpty()) {
                                                LorUserBadgesRow(badges = comment.badges, compact = true, centered = false, emblemSize = 13.dp)
                                            }
                                        }
                                    }

                                    // Reply quote block (wraps tightly without stretching short replies)
                                    if (comment.replyToAuthor.isNotBlank() || comment.replyToText.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .widthIn(max = 250.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.background.copy(alpha = 0.35f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(colors.primary)
                                            )
                                            Column {
                                                Text(
                                                    text = comment.replyToAuthor.ifBlank { com.lormusic.app.model.lText("Ответ", "Reply", "Відповідь", "Antwort", "Odpowiedź") },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val cleanReplyTxt = if (isServiceFallbackText(comment.replyToText)) {
                                                    val orig = comments.firstOrNull { it.id == comment.replyToId }
                                                    if (orig != null) replyPreviewFor(orig) else betaText("Вложение", "Attachment", "Вкладення", "Anhang", "Załącznik")
                                                } else comment.replyToText
                                                Text(
                                                    text = cleanReplyTxt.ifBlank { photoLabel },
                                                    fontSize = 11.sp,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    if (comment.imageUrl.isNotBlank()) {
                                        val fullUrl = if (comment.imageUrl.startsWith("http")) comment.imageUrl else "${LorAccountManager.serverOrigin()}${comment.imageUrl}"
                                        if (fullUrl.lowercase().substringBefore('?').endsWith(".gif")) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(200.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color.Black.copy(alpha = 0.15f))
                                                    .clickable { openMediaUrl(fullUrl, isVideo = false, senderName = comment.nickname.ifBlank { comment.username }) }
                                            ) {
                                                com.lormusic.app.ui.components.LorBannerMediaView(
                                                    bannerUrl = fullUrl,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        } else {
                                            RemoteUrlImage(
                                                url = fullUrl,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 220.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { openMediaUrl(fullUrl, isVideo = false, senderName = comment.nickname.ifBlank { comment.username }) }
                                            )
                                        }
                                    }

                                    if (comment.voiceUrl.isNotBlank()) {
                                        val fullVoice = if (comment.voiceUrl.startsWith("http")) comment.voiceUrl else "${LorAccountManager.serverOrigin()}${comment.voiceUrl}"
                                        val isPlayingThis = playingVoiceId == comment.id
                                        val durSec = (comment.voiceDurationMs / 1000L).coerceAtLeast(1L)
                                        val durLabel = "%d:%02d".format(durSec / 60L, durSec % 60L)
                                        Row(
                                            modifier = Modifier
                                                .width(220.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.background.copy(alpha = 0.25f))
                                                .clickable {
                                                    if (isPlayingThis) {
                                                        runCatching { voiceMediaPlayer?.stop() }
                                                        runCatching { voiceMediaPlayer?.release() }
                                                        voiceMediaPlayer = null
                                                        playingVoiceId = null
                                                    } else {
                                                        runCatching { voiceMediaPlayer?.stop() }
                                                        runCatching { voiceMediaPlayer?.release() }
                                                        val mp = android.media.MediaPlayer()
                                                        voiceMediaPlayer = mp
                                                        playingVoiceId = comment.id
                                                        runCatching {
                                                            mp.setDataSource(fullVoice)
                                                            mp.setOnPreparedListener { it.start() }
                                                            mp.setOnCompletionListener {
                                                                playingVoiceId = null
                                                                runCatching { it.release() }
                                                                if (voiceMediaPlayer === it) voiceMediaPlayer = null
                                                            }
                                                            mp.setOnErrorListener { player, _, _ ->
                                                                playingVoiceId = null
                                                                runCatching { player.release() }
                                                                if (voiceMediaPlayer === player) voiceMediaPlayer = null
                                                                true
                                                            }
                                                            mp.prepareAsync()
                                                        }.onFailure {
                                                            playingVoiceId = null
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.primary,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                        contentDescription = null,
                                                        tint = colors.onPrimary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val bars = if (comment.voiceWaveform.isNotEmpty()) {
                                                    comment.voiceWaveform.take(20).map { ((it / 100f) * 20f).toInt().coerceIn(4, 22) }
                                                } else {
                                                    listOf(8, 13, 17, 11, 20, 15, 9, 16, 19, 12, 14, 9, 16, 11)
                                                }
                                                bars.forEach { h ->
                                                    Box(
                                                        modifier = Modifier
                                                            .width(3.dp)
                                                            .height(h.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isPlayingThis) colors.primary else bubbleTextColor.copy(alpha = 0.55f))
                                                    )
                                                }
                                            }
                                            Text(
                                                text = durLabel,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = bubbleTextColor.copy(alpha = 0.8f)
                                            )
                                        }
                                    }

                                    if (comment.fileUrl.isNotBlank()) {
                                        val fullFile = if (comment.fileUrl.startsWith("http")) comment.fileUrl else "${LorAccountManager.serverOrigin()}${comment.fileUrl}"
                                        val fName = comment.fileName.ifBlank { "file" }
                                        val fLow = fName.lowercase()
                                        val isGifFile = fLow.endsWith(".gif") || fullFile.lowercase().substringBefore('?').endsWith(".gif")
                                        val isVideoFile = fLow.endsWith(".mp4") || fLow.endsWith(".webm") || fLow.endsWith(".mkv") || fLow.endsWith(".mov")
                                        val isAudioFile = fLow.endsWith(".mp3") || fLow.endsWith(".m4a") || fLow.endsWith(".ogg") || fLow.endsWith(".wav") || fLow.endsWith(".flac") || fLow.endsWith(".aac") || fLow.endsWith(".opus")
                                        val fSizeLabel = when {
                                            comment.fileSize >= 1024L * 1024L -> String.format("%.1f MB", comment.fileSize / (1024f * 1024f))
                                            comment.fileSize >= 1024L -> "${comment.fileSize / 1024L} KB"
                                            comment.fileSize > 0L -> "${comment.fileSize} B"
                                            else -> ""
                                        }
                                        fun downloadThisFile() {
                                            runCatching {
                                                val dm = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
                                                val req = android.app.DownloadManager.Request(android.net.Uri.parse(fullFile))
                                                    .setTitle(fName)
                                                    .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                                    .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, fName)
                                                dm.enqueue(req)
                                                Toast.makeText(context, "$downloadingPrefix: $fName", Toast.LENGTH_SHORT).show()
                                            }.onFailure {
                                                Toast.makeText(context, it.message ?: "Error", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        when {
                                            isGifFile -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(200.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color.Black.copy(alpha = 0.15f))
                                                        .clickable { openMediaUrl(fullFile, isVideo = false, senderName = comment.nickname.ifBlank { comment.username }) }
                                                ) {
                                                    com.lormusic.app.ui.components.LorBannerMediaView(
                                                        bannerUrl = fullFile,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            isVideoFile -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(180.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color.Black)
                                                        .clickable { openMediaUrl(fullFile, isVideo = true, senderName = comment.nickname.ifBlank { comment.username }) }
                                                ) {
                                                    com.lormusic.app.ui.components.LorBannerMediaView(
                                                        bannerUrl = fullFile,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.Center)
                                                            .size(46.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.58f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
                                                    }
                                                    Surface(
                                                        onClick = { downloadThisFile() },
                                                        shape = CircleShape,
                                                        color = Color.Black.copy(alpha = 0.55f),
                                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(30.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                            isAudioFile -> {
                                                val audioKey = "audio_${comment.id}"
                                                val isPlayingAudio = playingVoiceId == audioKey
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(colors.background.copy(alpha = 0.25f))
                                                        .clickable {
                                                            if (isPlayingAudio) {
                                                                runCatching { voiceMediaPlayer?.stop() }
                                                                runCatching { voiceMediaPlayer?.release() }
                                                                voiceMediaPlayer = null
                                                                playingVoiceId = null
                                                            } else {
                                                                runCatching { voiceMediaPlayer?.stop() }
                                                                runCatching { voiceMediaPlayer?.release() }
                                                                val mp = android.media.MediaPlayer()
                                                                voiceMediaPlayer = mp
                                                                playingVoiceId = audioKey
                                                                runCatching {
                                                                    mp.setDataSource(fullFile)
                                                                    mp.setOnPreparedListener { it.start() }
                                                                    mp.setOnCompletionListener {
                                                                        playingVoiceId = null
                                                                        runCatching { it.release() }
                                                                        if (voiceMediaPlayer === it) voiceMediaPlayer = null
                                                                    }
                                                                    mp.setOnErrorListener { player, _, _ ->
                                                                        playingVoiceId = null
                                                                        runCatching { player.release() }
                                                                        if (voiceMediaPlayer === player) voiceMediaPlayer = null
                                                                        true
                                                                    }
                                                                    mp.prepareAsync()
                                                                }.onFailure { playingVoiceId = null }
                                                            }
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = colors.primary,
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                                contentDescription = null,
                                                                tint = colors.onPrimary,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(fName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = bubbleTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        if (fSizeLabel.isNotBlank()) {
                                                            Text(fSizeLabel, fontSize = 11.sp, color = bubbleTextColor.copy(alpha = 0.65f))
                                                        }
                                                    }
                                                    IconButton(onClick = { downloadThisFile() }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Filled.Download, null, tint = bubbleTextColor.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            else -> {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(colors.background.copy(alpha = 0.25f))
                                                        .clickable { downloadThisFile() }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = colors.primary.copy(alpha = 0.2f),
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Filled.Description, null, tint = colors.primary, modifier = Modifier.size(19.dp))
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(fName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = bubbleTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        if (fSizeLabel.isNotBlank()) {
                                                            Text(fSizeLabel, fontSize = 11.sp, color = bubbleTextColor.copy(alpha = 0.65f))
                                                        }
                                                    }
                                                    Icon(Icons.Filled.Download, null, tint = bubbleTextColor.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }

                                    val isServiceFallback = comment.text.equals("This message is not available in your version", ignoreCase = true) ||
                                        comment.text == "𝘛𝘩𝘪𝘴 𝘮𝘦𝘴𝘴𝘢𝘨𝘦 𝘪𝘴 𝘯𝘰𝘵 𝘢𝘷𝘢𝘪𝘭𝘢𝘣𝘭𝘦 𝘪𝘯 𝘺𝘰𝘶𝘳 𝘷𝘦𝘳𝘴𝘪𝘰𝘯"
                                    val hideFallback = (comment.voiceUrl.isNotBlank() || comment.fileUrl.isNotBlank()) && isServiceFallback
                                    if (comment.text.isNotBlank() && !hideFallback) {
                                        val translated = translatedComments[comment.id]
                                        val showOrig = showOriginalIds[comment.id] == true
                                        val displayTxt = if (translated != null && !showOrig) translated else comment.text
                                        val mentionRegex = remember { Regex("@([a-zA-Z0-9_]{3,32})") }
                                        val mentionColor = colors.primary
                                        val annotatedMsg = remember(displayTxt, isServiceFallback, bubbleTextColor, mentionColor) {
                                            androidx.compose.ui.text.buildAnnotatedString {
                                                if (isServiceFallback) {
                                                    append(displayTxt)
                                                } else {
                                                    var last = 0
                                                    mentionRegex.findAll(displayTxt).forEach { m ->
                                                        if (m.range.first > last) append(displayTxt.substring(last, m.range.first))
                                                        val handle = m.groupValues[1]
                                                        pushLink(
                                                            androidx.compose.ui.text.LinkAnnotation.Clickable(
                                                                tag = "mention_$handle",
                                                                styles = androidx.compose.ui.text.TextLinkStyles(
                                                                    style = androidx.compose.ui.text.SpanStyle(
                                                                        color = mentionColor,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                )
                                                            ) {
                                                                scope.launch {
                                                                    val found = LorAccountManager.searchUsers(handle)
                                                                        .firstOrNull { it.username.equals(handle, ignoreCase = true) }
                                                                    if (found != null) {
                                                                        viewingProfileUid = found.id
                                                                    } else {
                                                                        Toast.makeText(context, "@$handle", Toast.LENGTH_SHORT).show()
                                                                    }
                                                                }
                                                            }
                                                        )
                                                        append(m.value)
                                                        pop()
                                                        last = m.range.last + 1
                                                    }
                                                    if (last < displayTxt.length) append(displayTxt.substring(last))
                                                }
                                            }
                                        }
                                        Text(
                                            text = annotatedMsg,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = if (isServiceFallback) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                                            color = if (isServiceFallback) bubbleTextColor.copy(alpha = 0.65f) else bubbleTextColor
                                        )
                                        if (translated != null) {
                                            Text(
                                                text = if (showOrig) {
                                                    betaText("Показать перевод", "Show translation", "Показати переклад", "Übersetzung anzeigen", "Pokaż tłumaczenie")
                                                } else {
                                                    betaText("Переведено • Показать оригинал", "Translated • Show original", "Перекладено • Показати оригінал", "Übersetzt • Original anzeigen", "Przetłumaczono • Pokaż oryginał")
                                                },
                                                fontSize = 10.sp,
                                                color = bubbleTextColor.copy(alpha = 0.58f),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { showOriginalIds[comment.id] = !showOrig }
                                                    .padding(vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (comment.createdAt > 0L) {
                                        Row(
                                            modifier = Modifier.align(Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (comment.editedAt > 0L) {
                                                Text(
                                                    text = editedShortLabel,
                                                    fontSize = 10.sp,
                                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                                    color = bubbleTextColor.copy(alpha = 0.56f)
                                                )
                                            }
                                            Text(
                                                text = timeFmt.format(Date(comment.createdAt * 1000L)),
                                                fontSize = 10.sp,
                                                color = bubbleTextColor.copy(alpha = 0.56f)
                                            )
                                            if (isMine) {
                                                val hasReaders = comment.readBy.isNotEmpty()
                                                Icon(
                                                    imageVector = if (hasReaders) Icons.Filled.DoneAll else Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = if (hasReaders) colors.primary else bubbleTextColor.copy(alpha = 0.56f),
                                                    modifier = Modifier.size(if (hasReaders) 14.dp else 13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
        } // end LazyColumn + wallpaper backdrop Box

        // Top blur scrim + floating Lorraine-style header
        if (enableBlur) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusTop + 82.dp)
                    .topBackdropBlur(haze, colors.background)
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                IosBackChevron(color = colors.onSurface)
            }
            Box(
                modifier = Modifier
                    .height(46.dp)
                    .liquidGlassBubble(RoundedCornerShape(23.dp), haze, enableBlur, useLiquidGlass)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (comments.isEmpty()) betaText("Комментарии", "Comments", "Коментарі", "Kommentare", "Komentarze")
                    else "${betaText("Комментарии", "Comments", "Коментарі", "Kommentare", "Komentarze")} (${comments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
            Spacer(Modifier.size(46.dp))
        }

        // Bottom Lorraine-style floating input bar with reply banner + photo attachment
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedVisibility(
                visible = replyTarget != null || editingComment != null,
                enter = fadeIn(tween(150)) + expandVertically(),
                exit = fadeOut(tween(120)) + shrinkVertically()
            ) {
                val ed = editingComment
                val rt = replyTarget
                if (ed != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainerHigh.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Edit, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(betaText("Редактирование", "Editing", "Редагування", "Bearbeiten", "Edycja"), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.primary, maxLines = 1)
                                Text(ed.text, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { editingComment = null; input = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else if (rt != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainerHigh.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Reply, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rt.nickname.ifBlank { rt.username }, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.primary, maxLines = 1)
                                Text(replyPreviewFor(rt), fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = attachedBitmap != null,
                enter = fadeIn(tween(150)) + expandVertically(),
                exit = fadeOut(tween(120)) + shrinkVertically()
            ) {
                attachedBitmap?.let { bmp ->
                    Box(modifier = Modifier.padding(start = 4.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
                        )
                        Surface(
                            onClick = {
                                attachedBitmap = null
                                attachedBytes = null
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = attachedFileBytes != null,
                enter = fadeIn(tween(150)) + expandVertically(),
                exit = fadeOut(tween(120)) + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerHigh.copy(alpha = 0.94f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AttachFile, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Text(attachedFileName.ifBlank { "file" }, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { attachedFileBytes = null; attachedFileName = "" }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 1:1 Lorraine-style bottom composer: separate round "+" bubble (LiquidMenuButton + 45° rotation) + glass pill with hold-to-record mic / ↑ send button
            val photoVideoLabel = betaText("Фото / Видео", "Photo / Video", "Фото / Відео", "Foto / Video", "Zdjęcie / Wideo")
            val fileLabel = betaText("Файл", "File", "Файл", "Datei", "Plik")
            val plusRotation by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (showAttachMenu || liquidAttachOpen) 45f else 0f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "commentsPlusRot"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                        .clip(CircleShape)
                        .clickable(enabled = !sending && !isRecordingVoice) {
                            if (LorAccountManager.isLoggedIn) {
                                showAttachMenu = !showAttachMenu
                            } else {
                                Toast.makeText(context, "Sign in to LorMusic", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add,
                        null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = plusRotation }
                    )
                }

                val pillShape = RoundedCornerShape(26.dp)
                val canSend = LorAccountManager.isLoggedIn && !sending && (input.isNotBlank() || attachedBytes != null || attachedFileBytes != null)
                val showMic = (!canSend && editingComment == null && LorAccountManager.isLoggedIn && !sending) || isRecordingVoice
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .liquidGlassBubble(pillShape, haze, enableBlur, useLiquidGlass)
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isRecordingVoice) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF4D4F))
                        )
                        Text(
                            text = "%d:%02d".format(recordElapsedSec / 60, recordElapsedSec % 60),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bars = if (liveWaveform.isEmpty()) List(14) { 0.15f } else liveWaveform.toList()
                            bars.forEach { norm ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((4f + norm * 20f).dp)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                )
                            }
                        }
                        if (isVoiceLocked) {
                            IconButton(
                                onClick = { cancelVoiceRecording() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, null, tint = colors.error, modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Text(
                                text = "←",
                                color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (input.isEmpty()) {
                                Text(
                                    text = if (LorAccountManager.isLoggedIn) betaText("Написать комментарий...", "Write a comment...", "Написати коментар...", "Kommentar schreiben...", "Napisz komentarz...")
                                    else betaText("Войдите, чтобы комментировать", "Sign in to comment", "Увійдіть, щоб коментувати", "Zum Kommentieren anmelden", "Zaloguj się, aby komentować"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                enabled = LorAccountManager.isLoggedIn && !sending,
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                        }
                    }

                    if (isRecordingVoice && isVoiceLocked) {
                        Surface(
                            onClick = { stopAndSendVoiceRecording() },
                            shape = CircleShape,
                            color = colors.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.ArrowUpward, null, tint = colors.onPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                    } else if (showMic) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isRecordingVoice) colors.error else colors.onSurface.copy(alpha = 0.14f))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown()
                                        val hasPerm = androidx.core.content.ContextCompat.checkSelfPermission(
                                            context, android.Manifest.permission.RECORD_AUDIO
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                        if (!hasPerm) {
                                            micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                            return@awaitEachGesture
                                        }
                                        startVoiceRecording()
                                        var canceled = false
                                        var locked = false
                                        val startX = down.position.x
                                        val startY = down.position.y
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!ch.pressed) break
                                            val dyUp = (startY - ch.position.y).coerceAtLeast(0f)
                                            voiceDragUpPx = dyUp.coerceAtMost(130f)
                                            if (startX - ch.position.x > 110f) {
                                                canceled = true
                                                cancelVoiceRecording()
                                                break
                                            }
                                            if (dyUp > 95f) {
                                                locked = true
                                                isVoiceLocked = true
                                                voiceDragUpPx = 0f
                                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                                break
                                            }
                                        }
                                        voiceDragUpPx = 0f
                                        if (!canceled && !locked) {
                                            stopAndSendVoiceRecording()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Mic,
                                null,
                                tint = if (isRecordingVoice) Color.White else colors.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {
                    Surface(
                        onClick = {
                            val txt = input.trim()
                            val ed = editingComment
                            if (ed != null) {
                                if (txt.isBlank()) return@Surface
                                sending = true
                                scope.launch {
                                    LorAccountManager.editNewsComment(ed.id, txt).onSuccess { newTxt ->
                                        val nowSec = System.currentTimeMillis() / 1000L
                                        comments = comments.map { if (it.id == ed.id) it.copy(text = newTxt, editedAt = nowSec) else it }
                                        editingComment = null
                                        input = ""
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                                    }
                                    sending = false
                                }
                                return@Surface
                            }
                            val img = attachedBytes
                            val fBytes = attachedFileBytes
                            val fName = attachedFileName
                            val rt = replyTarget
                            if (txt.isBlank() && img == null && fBytes == null) return@Surface
                            sending = true
                            scope.launch {
                                LorAccountManager.postNewsComment(
                                    postId = entry.id,
                                    text = txt,
                                    replyToId = rt?.id.orEmpty(),
                                    replyToAuthor = rt?.nickname?.ifBlank { rt.username }.orEmpty(),
                                    replyToText = rt?.let { c ->
                        val t = c.text.trim()
                        val isFb = t.equals("This message is not available in your version", ignoreCase = true) ||
                            t == "𝘛𝘩𝘪𝘴 𝘮𝘦𝘴𝘴𝘢𝘨𝘦 𝘪𝘴 𝘯𝘰𝘵 𝘢𝘷𝘢𝘪𝘭𝘢𝘣𝘭𝘦 𝘪𝘯 𝘺𝘰𝘶𝘳 𝘷𝘦𝘳𝘴𝘪𝘰𝘯"
                        when {
                            t.isNotBlank() && !isFb -> t
                            c.voiceUrl.isNotBlank() -> "Голосовое сообщение"
                            c.fileUrl.isNotBlank() -> c.fileName.ifBlank { "Файл" }
                            c.imageUrl.isNotBlank() -> "Фото"
                            else -> ""
                        }
                    }.orEmpty(),
                                    imageBytes = img,
                                    fileBytes = fBytes,
                                    fileName = fName
                                ).onSuccess { created ->
                                    comments = comments + created
                                    input = ""
                                    replyTarget = null
                                    attachedBitmap = null
                                    attachedBytes = null
                                    attachedFileBytes = null
                                    attachedFileName = ""
                                    scope.launch {
                                        listState.animateScrollToItem(comments.size)
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                                }
                                sending = false
                            }
                        },
                        enabled = canSend,
                        shape = CircleShape,
                        color = if (canSend) colors.primary else colors.onSurface.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (sending) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                            } else {
                                Icon(
                                    Icons.Filled.ArrowUpward,
                                    null,
                                    tint = if (canSend) colors.onPrimary else colors.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
        // Floating Liquid Glass attach menu right above '+' button
        if (showAttachMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { showAttachMenu = false }
            )
        }
        AnimatedVisibility(
            visible = showAttachMenu,
            enter = fadeIn(tween(150)) + scaleIn(
                spring(dampingRatio = 0.8f, stiffness = 560f),
                initialScale = 0.72f,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                tween(120),
                targetScale = 0.82f,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f)
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 12.dp, bottom = 70.dp)
        ) {
            val attachPhotoLabel = betaText("Галерея", "Gallery", "Галерея", "Galerie", "Galeria")
            val attachFileLabel = betaText("Файл", "File", "Файл", "Datei", "Plik")
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .liquidGlassBubble(RoundedCornerShape(22.dp), haze, enableBlur, useLiquidGlass)
                    .clip(RoundedCornerShape(22.dp))
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachMenu = false
                            showBuiltInPhotoPicker = true
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    Text(attachPhotoLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
                }
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(horizontal = 12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachMenu = false
                            pickGif.launch(arrayOf("image/gif"))
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Gif, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                    Text("GIF", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
                }
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(horizontal = 12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachMenu = false
                            pickFile.launch(arrayOf("*/*"))
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.AttachFile, null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    Text(attachFileLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
                }
            }
        }
        // Floating '@' mention jump button + Scroll-to-Bottom down arrow
        val myHandle = LorAccountManager.currentUser?.username.orEmpty()
        val mentionPrefs = remember(context) { context.getSharedPreferences("lormusic_read_mentions", android.content.Context.MODE_PRIVATE) }
        var readMentionIds by remember(entry.id) {
            mutableStateOf(mentionPrefs.getStringSet("read_${entry.id}", emptySet())?.toSet() ?: emptySet())
        }
        fun markMentionRead(commentId: String) {
            if (commentId in readMentionIds) return
            val next = readMentionIds + commentId
            readMentionIds = next
            mentionPrefs.edit().putStringSet("read_${entry.id}", next).apply()
            scope.launch { com.lormusic.app.data.LorSocialManager.markNotificationsRead() }
        }
        val unreadMentionPairs = remember(comments, myHandle, readMentionIds) {
            if (myHandle.isBlank()) emptyList()
            else comments.mapIndexedNotNull { idx, c ->
                if (c.text.contains("@$myHandle", ignoreCase = true) && c.id !in readMentionIds) (idx + 1) to c.id else null
            }
        }
        val visibleItemIndices by remember {
            derivedStateOf { listState.layoutInfo.visibleItemsInfo.map { it.index }.toSet() }
        }
        LaunchedEffect(visibleItemIndices, unreadMentionPairs) {
            unreadMentionPairs.forEach { (listIdx, cid) ->
                if (listIdx in visibleItemIndices) markMentionRead(cid)
            }
        }
        val showScrollDown by remember {
            derivedStateOf {
                val total = listState.layoutInfo.totalItemsCount
                val lastVis = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 3 && lastVis < total - 2
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .imePadding()
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = 74.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = unreadMentionPairs.isNotEmpty() && !isRecordingVoice,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.75f),
                exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.75f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                        .clip(CircleShape)
                        .clickable {
                            val firstUnread = unreadMentionPairs.firstOrNull()
                            if (firstUnread != null) {
                                markMentionRead(firstUnread.second)
                                scope.launch { listState.animateScrollToItem(firstUnread.first) }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "@",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.primary
                    )
                }
            }
            AnimatedVisibility(
                visible = showScrollDown && !isRecordingVoice,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.75f),
                exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.75f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                        .clip(CircleShape)
                        .clickable {
                            val total = listState.layoutInfo.totalItemsCount
                            if (total > 0) scope.launch { listState.animateScrollToItem(total - 1) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, null, tint = colors.onSurface, modifier = Modifier.size(24.dp))
                }
            }
        }

        // Floating slide-up-to-lock indicator above mic button while holding
        AnimatedVisibility(
            visible = isRecordingVoice && !isVoiceLocked,
            enter = fadeIn(tween(140)) + slideInVertically(tween(160)) { it / 2 },
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .imePadding()
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 74.dp)
        ) {
            val lockLiftDp = (voiceDragUpPx / 3.5f).coerceIn(0f, 34f).dp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .offset(y = -lockLiftDp)
                    .liquidGlassBubble(RoundedCornerShape(20.dp), haze, enableBlur, useLiquidGlass)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = if (voiceDragUpPx > 60f) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = null,
                    tint = if (voiceDragUpPx > 60f) colors.primary else colors.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        } // end blurred content Box

        // Smooth animated long-press context menu overlay anchored right where the message is!
        AnimatedVisibility(
            visible = contextMenuComment != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(170))
        ) {
        val focused = contextMenuComment ?: lastMenuComment
        if (focused != null) {
            val isMine = LorAccountManager.currentUser?.id == focused.userId
            var overlayHeightPx by remember { mutableIntStateOf(0) }
            var stackHeightPx by remember { mutableIntStateOf(0) }
            val density = androidx.compose.ui.platform.LocalDensity.current
            val topSafePx = with(density) { (statusTop + 16.dp).roundToPx() }
            val bottomSafePx = with(density) { 24.dp.roundToPx() }
            val approxMenuHeightPx = with(density) { (if (isMine) 216.dp else 112.dp).roundToPx() }
            val placeMenuBelow = if (overlayHeightPx > 0 && contextMenuAnchorTopPx >= 0f) {
                (contextMenuAnchorTopPx + contextMenuAnchorHeightPx + approxMenuHeightPx + bottomSafePx) <= overlayHeightPx
            } else true
            val targetTopPx = if (overlayHeightPx > 0 && stackHeightPx > 0 && contextMenuAnchorTopPx >= 0f) {
                val rawY = if (placeMenuBelow) {
                    contextMenuAnchorTopPx.toInt()
                } else {
                    (contextMenuAnchorTopPx + contextMenuAnchorHeightPx - stackHeightPx).toInt()
                }
                rawY.coerceIn(topSafePx, (overlayHeightPx - stackHeightPx - bottomSafePx).coerceAtLeast(topSafePx))
            } else {
                topSafePx + with(density) { 80.dp.roundToPx() }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { overlayHeightPx = it.height }
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { contextMenuComment = null }
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isMine) Alignment.TopEnd else Alignment.TopStart
            ) {
                val focusedServiceFallback = focused.text.equals("This message is not available in your version", ignoreCase = true) ||
                    focused.text == "𝘛𝘩𝘪𝘴 𝘮𝘦𝘴𝘴𝘢𝘨𝘦 𝘪𝘴 𝘯𝘰𝘵 𝘢𝘷𝘢𝘪𝘭𝘢𝘣𝘭𝘦 𝘪𝘯 𝘺𝘰𝘶𝘳 𝘷𝘦𝘳𝘴𝘪𝘰𝘯"
                val focusedHasMedia = focused.imageUrl.isNotBlank() || focused.voiceUrl.isNotBlank() || focused.fileUrl.isNotBlank()
                val focusedVisibleText = if (focusedHasMedia && focusedServiceFallback) "" else focused.text

                @Composable
                fun FocusedBubbleCard() {
                    val fBubbleText = if (isMine) Color.White else colors.onSurface
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isMine) 20.dp else 6.dp,
                            bottomEnd = if (isMine) 6.dp else 20.dp
                        ),
                        color = if (isMine) Color(0xFF282B33) else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!isMine) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    ColoredNicknameText(
                                        name = focused.nickname.ifBlank { focused.username.ifBlank { "LorMusic" } },
                                        colorStart = focused.nickColorStart,
                                        colorMid = focused.nickColorMid,
                                        colorEnd = focused.nickColorEnd,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        defaultColor = fBubbleText
                                    )
                                    if (focused.badges.isNotEmpty()) {
                                        LorUserBadgesRow(badges = focused.badges, compact = true, centered = false, emblemSize = 13.dp)
                                    }
                                }
                            }
                            if (focused.imageUrl.isNotBlank()) {
                                val fullUrl = if (focused.imageUrl.startsWith("http")) focused.imageUrl else "${LorAccountManager.serverOrigin()}${focused.imageUrl}"
                                RemoteUrlImage(
                                    url = fullUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 200.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                            if (focused.voiceUrl.isNotBlank()) {
                                val durSec = (focused.voiceDurationMs / 1000L).coerceAtLeast(1L)
                                val durLabel = "%d:%02d".format(durSec / 60L, durSec % 60L)
                                Row(
                                    modifier = Modifier
                                        .width(220.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.background.copy(alpha = 0.28f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(32.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.PlayArrow, null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val bars = if (focused.voiceWaveform.isNotEmpty()) {
                                            focused.voiceWaveform.take(18).map { ((it / 100f) * 18f).toInt().coerceIn(4, 20) }
                                        } else {
                                            listOf(8, 13, 17, 11, 18, 14, 9, 15, 17, 12, 14, 9)
                                        }
                                        bars.forEach { h ->
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(h.dp)
                                                    .clip(CircleShape)
                                                    .background(fBubbleText.copy(alpha = 0.58f))
                                            )
                                        }
                                    }
                                    Text(durLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fBubbleText.copy(alpha = 0.85f))
                                }
                            }
                            if (focused.fileUrl.isNotBlank()) {
                                val fName = focused.fileName.ifBlank { "file" }
                                val fLow = fName.lowercase()
                                val isVid = fLow.endsWith(".mp4") || fLow.endsWith(".webm") || fLow.endsWith(".mkv") || fLow.endsWith(".mov")
                                val isAud = fLow.endsWith(".mp3") || fLow.endsWith(".m4a") || fLow.endsWith(".ogg") || fLow.endsWith(".wav") || fLow.endsWith(".flac")
                                Row(
                                    modifier = Modifier
                                        .widthIn(min = 180.dp, max = 266.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.background.copy(alpha = 0.28f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(shape = CircleShape, color = colors.primary.copy(alpha = 0.2f), modifier = Modifier.size(34.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when {
                                                    isVid -> Icons.Filled.Videocam
                                                    isAud -> Icons.Filled.AudioFile
                                                    else -> Icons.Filled.Description
                                                },
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = fName,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = fBubbleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                            if (focusedVisibleText.isNotBlank()) {
                                Text(
                                    text = focusedVisibleText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = fBubbleText
                                )
                            }
                            if (focused.createdAt > 0L) {
                                Text(
                                    text = timeFmt.format(Date(focused.createdAt * 1000L)),
                                    fontSize = 10.sp,
                                    color = fBubbleText.copy(alpha = 0.6f),
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }
                }

                @Composable
                fun ContextActionsCard() {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF1D1E22).copy(alpha = 0.94f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        tonalElevation = 10.dp,
                        modifier = Modifier.width(230.dp)
                    ) {
                        Column {
                            if (focused.readBy.isNotEmpty()) {
                                val readers = focused.readBy
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.DoneAll, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = betaText(
                                                "Прочитали (${readers.size})",
                                                "Read by (${readers.size})",
                                                "Прочитали (${readers.size})",
                                                "Gelesen (${readers.size})",
                                                "Przeczytali (${readers.size})"
                                            ),
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    readers.take(5).forEach { r ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    contextMenuComment = null
                                                    viewingProfileUid = r.userId
                                                }
                                                .padding(vertical = 2.dp)
                                        ) {
                                            if (r.avatarUrl.isNotBlank()) {
                                                val avUrl = if (r.avatarUrl.startsWith("http")) r.avatarUrl else "${LorAccountManager.serverOrigin()}${r.avatarUrl}"
                                                RemoteUrlImage(url = avUrl, contentDescription = r.nickname, contentScale = ContentScale.Crop, modifier = Modifier.size(22.dp).clip(CircleShape))
                                            } else {
                                                IdenticonAvatar(identiconId = r.identiconId, size = 22.dp)
                                            }
                                            Text(
                                                text = r.nickname,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (r.readAt > 0L) {
                                                Text(
                                                    text = timeFmt.format(Date(r.readAt * 1000L)),
                                                    color = Color.White.copy(alpha = 0.55f),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            }
                            // Ответить
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        replyTarget = focused
                                        editingComment = null
                                        contextMenuComment = null
                                    }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(betaText("Ответить", "Reply", "Відповісти", "Antworten", "Odpowiedz"), color = Color.White, fontSize = 15.sp)
                                Icon(Icons.AutoMirrored.Filled.Reply, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                            }
                            if (focusedVisibleText.isNotBlank()) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                // Копировать
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("comment", focusedVisibleText))
                                            Toast.makeText(context, com.lormusic.app.model.lText("Скопировано", "Copied", "Скопійовано", "Kopiert", "Skopiowano"), Toast.LENGTH_SHORT).show()
                                            contextMenuComment = null
                                        }
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(betaText("Копировать", "Copy", "Копіювати", "Kopieren", "Kopiuj"), color = Color.White, fontSize = 15.sp)
                                    Icon(Icons.Filled.ContentCopy, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                }
                            }
                            if (isMine) {
                                if (focusedVisibleText.isNotBlank()) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    // Редактировать
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                editingComment = focused
                                                replyTarget = null
                                                input = focusedVisibleText
                                                contextMenuComment = null
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(betaText("Редактировать", "Edit", "Редагувати", "Bearbeiten", "Edytuj"), color = Color.White, fontSize = 15.sp)
                                        Icon(Icons.Filled.Edit, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                // Удалить
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            pendingDeleteComment = focused
                                            contextMenuComment = null
                                        }
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(betaText("Удалить", "Delete", "Видалити", "Löschen", "Usuń"), color = Color(0xFFFF5A5F), fontSize = 15.sp)
                                    Icon(Icons.Filled.DeleteOutline, null, tint = Color(0xFFFF5A5F), modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .offset { androidx.compose.ui.unit.IntOffset(0, targetTopPx) }
                        .onSizeChanged { stackHeightPx = it.height }
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.90f,
                                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                            ),
                            exit = scaleOut(targetScale = 0.92f, animationSpec = tween(140))
                        )
                ) {
                    if (placeMenuBelow) {
                        FocusedBubbleCard()
                        ContextActionsCard()
                    } else {
                        ContextActionsCard()
                        FocusedBubbleCard()
                    }
                }
            }
        }
        }

        // Commenter public profile overlay directly above Comments so predictive-back reveals Comments!
        viewingProfileUid?.let { uid ->
            PredictiveBackHandler(enabled = true) { progressFlow ->
                try {
                    progressFlow.collect { ev -> profileBackProgress = ev.progress.coerceIn(0f, 1f) }
                    profileBackProgress = 0f
                    viewingProfileUid = null
                } catch (_: CancellationException) {
                    profileBackProgress = 0f
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = profileBackProgress
                        scaleX = 1f - 0.08f * p
                        scaleY = 1f - 0.08f * p
                        translationX = size.width * 0.14f * p
                        alpha = (1f - 0.35f * p).coerceIn(0.4f, 1f)
                        shape = RoundedCornerShape((32f * p).dp)
                        clip = p > 0.01f
                    }
            ) {
                LorPublicProfileScreen(
                    userId = uid,
                    enableBlur = enableBlur,
                    useLiquidGlass = useLiquidGlass,
                    currentPlayingSongId = currentPlayingSongId,
                    isCurrentlyPlaying = isCurrentlyPlaying,
                    onPlayFavTrack = onPlayFavTrack,
                    onBack = {
                        profileBackProgress = 0f
                        viewingProfileUid = null
                    }
                )
            }
        }

        // Delete confirmation overlay rendered directly in this Dialog window so it is never hidden behind it
        pendingDeleteComment?.let { target ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { pendingDeleteComment = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surfaceContainerHigh,
                    tonalElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .padding(horizontal = 28.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = betaText("Удалить комментарий?", "Delete comment?", "Видалити коментар?", "Kommentar löschen?", "Usunąć komentarz?"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = betaText(
                                "Это действие нельзя отменить.",
                                "This action cannot be undone.",
                                "Цю дію неможливо скасувати.",
                                "Diese Aktion kann nicht rückgängig gemacht werden.",
                                "Tej czynności nie można cofnąć."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { pendingDeleteComment = null }) {
                                Text(betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"))
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    val delId = target.id
                                    pendingDeleteComment = null
                                    scope.launch {
                                        if (LorAccountManager.deleteNewsComment(delId)) {
                                            comments = comments.filterNot { it.id == delId }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.error,
                                    contentColor = colors.onError
                                )
                            ) {
                                Text(
                                    betaText("Удалить", "Delete", "Видалити", "Löschen", "Usuń"),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    } // end CompositionLocalProvider
}
