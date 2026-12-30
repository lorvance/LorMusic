package com.lormusic.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaScannerConnection
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import java.io.File
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lormusic.app.BuildConfig
import com.lormusic.app.LorraineMarkdown
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.model.AppLanguage
import com.lormusic.app.ui.components.LegacyScreenHeader
import com.lormusic.app.ui.components.LocalBottomControlsHeight
import com.lormusic.app.ui.components.appBackdropSource
import com.lormusic.app.ui.components.beneathFullscreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

data class NewsTrack(
    val title: String,
    val artist: String,
    val durationSec: Int = 0,
    val url: String,
    val filename: String,
    val coverUrl: String? = null
)

data class NewsEntry(
    val id: String,
    val title: String,
    val body: String,
    val dateIso: String,
    val source: String, // "telegram" or "github"
    val badge: String,
    val images: List<String> = emptyList(),
    val tracks: List<NewsTrack> = emptyList(),
    val linkUrl: String? = null
)

private fun detectPostLanguage(text: String): String {
    val clean = text.lowercase()
    if (clean.isBlank()) return "en"
    val cyrillicCount = clean.count { it in '\u0400'..'\u04FF' }
    val latinCount = clean.count { it in 'a'..'z' }
    if (cyrillicCount >= latinCount && cyrillicCount > 2) {
        if (clean.any { it in "әғқңөұүһ" }) return "kk"
        if (clean.any { it in "єїґ" } || Regex("\\b(що|також|більше|пісня|треків|додаток)\\b").containsMatchIn(clean)) return "uk"
        return "ru"
    }
    if (clean.any { it in "ąćęłńóśźż" }) return "pl"
    if (clean.any { it in "äöüß" } || Regex("\\b(und|der|die|das|mit|für|nicht|ist)\\b").containsMatchIn(clean)) return "de"
    return "en"
}

object NewsRepository {
    private const val GITHUB_RELEASES_URL = "https://api.github.com/repos/lorvance/LorMusic/releases?per_page=15"

    private fun newsOrigin(): String {
        val ep = BuildConfig.LORRAINE_ENDPOINT
        if (ep.startsWith("https://")) {
            val u = runCatching { URL(ep) }.getOrNull()
            if (u != null) return "${u.protocol}://${u.host}" + if (u.port > 0) ":${u.port}" else ""
        }
        return ""
    }

    suspend fun fetchAll(): List<NewsEntry> = withContext(Dispatchers.IO) {
        val origin = newsOrigin()
        val combined = mutableListOf<NewsEntry>()

        // 1. Custom news published via Telegram bot
        if (origin.isNotBlank()) runCatching {
            val conn = (URL("$origin/news").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", "LorMusic/${BuildConfig.VERSION_NAME}")
            }
            val raw = try {
                if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            } finally {
                conn.disconnect()
            }
            if (raw.isNotBlank()) {
                val arr = JSONObject(raw).optJSONArray("items") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { "tg_$i" }
                    val title = obj.optString("title").ifBlank { "LorMusic News" }
                    val body = obj.optString("body")
                    val date = obj.optString("date")
                    val imgsArr = obj.optJSONArray("images")
                    val parsedImages = buildList {
                        if (imgsArr != null) {
                            for (j in 0 until imgsArr.length().coerceAtMost(5)) {
                                val u = imgsArr.optString(j).takeIf { it.isNotBlank() && it != "null" } ?: continue
                                add(if (u.startsWith("http")) u else "$origin$u")
                            }
                        }
                        if (isEmpty()) {
                            obj.optString("image").takeIf { it.isNotBlank() && it != "null" }?.let {
                                add(if (it.startsWith("http")) it else "$origin$it")
                            }
                        }
                    }
                    val tracksArr = obj.optJSONArray("tracks")
                    val parsedTracks = buildList {
                        if (tracksArr != null) {
                            for (j in 0 until tracksArr.length().coerceAtMost(5)) {
                                val t = tracksArr.optJSONObject(j) ?: continue
                                val rawUrl = t.optString("url").takeIf { it.isNotBlank() && it != "null" } ?: continue
                                val fullUrl = if (rawUrl.startsWith("http")) rawUrl else "$origin$rawUrl"
                                val tTitle = t.optString("title").ifBlank { "Track ${j + 1}" }
                                val tArtist = t.optString("artist").ifBlank { "LorMusic" }
                                val tDur = t.optInt("duration", 0)
                                val tFile = t.optString("filename").ifBlank { "${tTitle.replace(Regex("[^a-zA-Z0-9а-яА-Я _-]"), "_")}.mp3" }
                                val rawCover = t.optString("cover").takeIf { it.isNotBlank() && it != "null" }
                                val fullCover = rawCover?.let { if (it.startsWith("http")) it else "$origin$it" }
                                add(NewsTrack(title = tTitle, artist = tArtist, durationSec = tDur, url = fullUrl, filename = tFile, coverUrl = fullCover))
                            }
                        }
                    }
                    combined += NewsEntry(
                        id = "tg_$id",
                        title = title,
                        body = body,
                        dateIso = date,
                        source = "telegram",
                        badge = "NEWS",
                        images = parsedImages,
                        tracks = parsedTracks
                    )
                }
            }
        }

        // 2. GitHub Releases
        runCatching {
            val conn = (URL(GITHUB_RELEASES_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 12000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "LorMusic/${BuildConfig.VERSION_NAME}")
            }
            val raw = try {
                if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            } finally {
                conn.disconnect()
            }
            if (raw.isNotBlank()) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft")) continue
                    val tag = obj.optString("tag_name")
                    val name = obj.optString("name").ifBlank { tag.ifBlank { "Release" } }
                    val body = obj.optString("body").trim()
                    val date = obj.optString("published_at").ifBlank { obj.optString("created_at") }
                    val htmlUrl = obj.optString("html_url").takeIf { it.startsWith("http") }
                    val isPre = obj.optBoolean("prerelease")
                    combined += NewsEntry(
                        id = "gh_${obj.optLong("id", i.toLong())}",
                        title = name,
                        body = body,
                        dateIso = date,
                        source = "github",
                        badge = if (isPre) "BETA" else "RELEASE",
                        linkUrl = htmlUrl
                    )
                }
            }
        }

        combined.sortedByDescending { parseEpoch(it.dateIso) }
    }

    private fun parseEpoch(iso: String): Long =
        runCatching { Instant.parse(iso).toEpochMilli() }.getOrDefault(0L)

    suspend fun downloadTrackLocally(context: Context, track: NewsTrack): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(track.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 60000
                setRequestProperty("User-Agent", "LorMusic/${BuildConfig.VERSION_NAME}")
            }
            val bytes = try {
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                conn.inputStream.use { it.readBytes() }
            } finally {
                conn.disconnect()
            }
            val safeName = track.filename.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "track_${System.currentTimeMillis()}.mp3" }
            val lower = safeName.lowercase()
            val mime = when {
                lower.endsWith(".m4a") || lower.endsWith(".aac") -> "audio/mp4"
                lower.endsWith(".flac") -> "audio/flac"
                lower.endsWith(".ogg") || lower.endsWith(".opus") -> "audio/ogg"
                lower.endsWith(".wav") -> "audio/wav"
                else -> "audio/mpeg"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Audio.Media.TITLE, track.title)
                    put(MediaStore.Audio.Media.ARTIST, track.artist)
                    put(MediaStore.Audio.Media.MIME_TYPE, mime)
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/LorMusic")
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("MediaStore insert failed")
                resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Cannot open output stream")
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "LorMusic").apply { mkdirs() }
                val out = File(dir, safeName)
                out.writeBytes(bytes)
                MediaScannerConnection.scanFile(context, arrayOf(out.absolutePath), arrayOf(mime), null)
            }
            safeName
        }
    }

    suspend fun translateText(text: String, targetLang: String): String = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext clean
        val tl = when (targetLang) {
            "ru", "kk", "uk", "de", "pl", "en" -> targetLang
            else -> "en"
        }
        runCatching {
            val enc = java.net.URLEncoder.encode(clean.take(3500), "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$tl&dt=t&q=$enc"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val raw = try {
                if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            } finally {
                conn.disconnect()
            }
            if (raw.isBlank()) return@runCatching clean
            val outer = JSONArray(raw).optJSONArray(0) ?: return@runCatching clean
            buildString {
                for (i in 0 until outer.length()) {
                    val seg = outer.optJSONArray(i)?.optString(0).orEmpty()
                    append(seg)
                }
            }.ifBlank { clean }
        }.getOrDefault(clean)
    }
}

@Composable
fun NewsScreen(
    appLanguage: AppLanguage,
    hazeState: HazeState,
    enableBlur: Boolean,
    useLiquidGlass: Boolean,
    onBackToLibrary: () -> Unit,
    onOpenNavigationSettings: () -> Unit,
    onOpenUserProfile: (String) -> Unit = {},
    currentPlayingSongId: String? = null,
    isCurrentlyPlaying: Boolean = false,
    onPlayFavTrack: (com.lormusic.app.data.LorFavTrack) -> Unit = {},
    onPauseMusic: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = appLanguage.contentLanguageCode
    val density = LocalDensity.current
    var headerHeightDp by remember { mutableStateOf(68.dp) }

    var entries by remember { mutableStateOf<List<NewsEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var viewerImages by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var openCommentsEntry by remember { mutableStateOf<NewsEntry?>(null) }
    var showUserSearch by remember { mutableStateOf(false) }

    fun refresh() {
        loading = true
        failed = false
        scope.launch {
            val loaded = NewsRepository.fetchAll()
            entries = loaded
            failed = loaded.isEmpty()
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val screenTitle = when (lang) {
        "ru" -> "Новости"
        "kk" -> "Жаңалықтар"
        "uk" -> "Новини"
        "de" -> "Neuigkeiten"
        "pl" -> "Aktualności"
        else -> "News"
    }

    Box(modifier = Modifier.fillMaxSize().beneathFullscreen(openCommentsEntry != null)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .hazeSource(state = hazeState)
                .appBackdropSource()
        ) {
            if (loading && entries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (failed && entries.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Newspaper, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = when (lang) {
                            "ru" -> "Не удалось загрузить новости"
                            "kk" -> "Жаңалықтарды жүктеу мүмкін болмады"
                            "uk" -> "Не вдалося завантажити новини"
                            "de" -> "Neuigkeiten konnten nicht geladen werden"
                            "pl" -> "Nie udało się załadować aktualności"
                            else -> "Could not load news"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FilledTonalButton(onClick = ::refresh, shape = CircleShape) {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when (lang) {
                                "ru" -> "Повторить"
                                "kk" -> "Қайталау"
                                "uk" -> "Повторити"
                                "de" -> "Erneut versuchen"
                                "pl" -> "Ponów"
                                else -> "Retry"
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = headerHeightDp + 12.dp,
                        bottom = LocalBottomControlsHeight.current + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "user_search_shortcut") {
                        Surface(
                            onClick = { showUserSearch = true },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.PersonSearch, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = com.lormusic.app.model.betaText(
                                        "Найти пользователя по @username",
                                        "Search user by @username",
                                        "Знайти користувача за @username",
                                        "Benutzer nach @username suchen",
                                        "Szukaj użytkownika po @username"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(entries, key = { it.id }) { entry ->
                        NewsCard(
                            onOpenUserProfile = onOpenUserProfile,
                            entry = entry,
                            lang = lang,
                            onCopy = { txt ->
                                context.getSystemService(ClipboardManager::class.java)
                                    .setPrimaryClip(ClipData.newPlainText("LorMusic News", txt))
                            },
                            onOpenLink = { url ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            onOpenImage = { images, idx ->
                                viewerImages = images to idx
                            },
                            onOpenComments = { openCommentsEntry = entry }
                        )
                    }
                    item(key = "news_hide_hint") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(onClick = onOpenNavigationSettings) {
                                Icon(Icons.Filled.Navigation, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when (lang) {
                                        "ru" -> "Настройки навигации"
                                        "kk" -> "Навигация баптаулары"
                                        "uk" -> "Налаштування навігації"
                                        "de" -> "Navigationseinstellungen"
                                        "pl" -> "Ustawienia nawigacji"
                                        else -> "Navigation settings"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeightDp = with(density) { it.height.toDp() } }
        ) {
            LegacyScreenHeader(
                title = screenTitle,
                onBack = onBackToLibrary,
                onAction = ::refresh,
                hazeState = hazeState,
                enableBlur = enableBlur,
                useLiquidGlass = useLiquidGlass,
                actionIcon = Icons.Filled.Refresh
            )
        }
    }

    if (showUserSearch) {
        LorUserSearchDialog(
            onOpenUser = onOpenUserProfile,
            onDismiss = { showUserSearch = false }
        )
    }

    openCommentsEntry?.let { activeEntry ->
        Dialog(
            onDismissRequest = { openCommentsEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            NewsCommentsFullScreen(
                entry = activeEntry,
                appLanguageCode = lang,
                enableBlur = enableBlur,
                useLiquidGlass = useLiquidGlass,
                onOpenUserProfile = { uid ->
                    openCommentsEntry = null
                    onOpenUserProfile(uid)
                },
                onOpenImage = { images, idx -> viewerImages = images to idx },
                currentPlayingSongId = currentPlayingSongId,
                isCurrentlyPlaying = isCurrentlyPlaying,
                onPlayFavTrack = onPlayFavTrack,
                onPauseMusic = onPauseMusic,
                onClose = { openCommentsEntry = null }
            )
        }
    }

    viewerImages?.let { (images, initialIndex) ->
        var currentIndex by remember(images, initialIndex) { mutableIntStateOf(initialIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))) }
        Dialog(
            onDismissRequest = { viewerImages = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .clickable { viewerImages = null }
            ) {
                RemoteUrlImage(
                    url = images[currentIndex],
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 56.dp, horizontal = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (images.size > 1) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                            Text(
                                text = "${currentIndex + 1} / ${images.size}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.size(1.dp))
                    }
                    Surface(
                        onClick = { viewerImages = null },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.padding(10.dp).size(22.dp)
                        )
                    }
                }
                if (images.size > 1) {
                    if (currentIndex > 0) {
                        Surface(
                            onClick = { currentIndex-- },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.padding(10.dp).size(26.dp)
                            )
                        }
                    }
                    if (currentIndex < images.lastIndex) {
                        Surface(
                            onClick = { currentIndex++ },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.padding(10.dp).size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsCard(
    onOpenUserProfile: (String) -> Unit = {},
    entry: NewsEntry,
    lang: String,
    onCopy: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenImage: (List<String>, Int) -> Unit,
    onOpenComments: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dateLabel = entry.dateIso.take(10)
    val isSameLanguage = remember(entry.id, lang) {
        detectPostLanguage("${entry.title} ${entry.body}") == lang
    }
    var translatedTitle by remember(entry.id, lang) { mutableStateOf<String?>(null) }
    var translatedBody by remember(entry.id, lang) { mutableStateOf<String?>(null) }
    var showTranslated by remember(entry.id, lang) { mutableStateOf(!isSameLanguage) }
    var translating by remember(entry.id, lang) { mutableStateOf(false) }

    LaunchedEffect(entry.id, lang, isSameLanguage) {
        if (!isSameLanguage && translatedTitle == null && translatedBody == null) {
            translating = true
            val tTitle = NewsRepository.translateText(entry.title, lang)
            val tBody = if (entry.body.isNotBlank()) NewsRepository.translateText(entry.body, lang) else ""
            translatedTitle = tTitle
            translatedBody = tBody
            translating = false
        }
    }

    val translateLabel = if (showTranslated) {
        when (lang) {
            "ru" -> "Показать оригинал"
            "kk" -> "Түпнұсқаны көрсету"
            "uk" -> "Показати оригінал"
            "de" -> "Original anzeigen"
            "pl" -> "Pokaż oryginał"
            else -> "Show original"
        }
    } else {
        when (lang) {
            "ru" -> "Перевод"
            "kk" -> "Аударма"
            "uk" -> "Переклад"
            "de" -> "Übersetzung"
            "pl" -> "Tłumaczenie"
            else -> "Translation"
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (entry.source == "telegram") colors.primary.copy(alpha = 0.2f) else colors.secondaryContainer
                ) {
                    Text(
                        text = entry.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (entry.source == "telegram") colors.primary else colors.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!isSameLanguage) {
                Surface(
                    onClick = {
                        if (translating) return@Surface
                        if (showTranslated) {
                            showTranslated = false
                        } else if (translatedTitle != null || translatedBody != null) {
                            showTranslated = true
                        } else {
                            translating = true
                            scope.launch {
                                val tTitle = NewsRepository.translateText(entry.title, lang)
                                val tBody = if (entry.body.isNotBlank()) NewsRepository.translateText(entry.body, lang) else ""
                                translatedTitle = tTitle
                                translatedBody = tBody
                                showTranslated = true
                                translating = false
                            }
                        }
                    },
                    shape = CircleShape,
                    color = if (showTranslated) colors.primary.copy(alpha = 0.2f) else colors.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (translating) {
                            CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 1.8.dp)
                        } else {
                            Icon(
                                Icons.Filled.Translate,
                                contentDescription = null,
                                tint = if (showTranslated) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = translateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showTranslated) colors.primary else colors.onSurfaceVariant
                        )
                    }
                }
                }
                if (entry.linkUrl != null) {
                    IconButton(
                        onClick = { onOpenLink(entry.linkUrl) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "GitHub",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = if (showTranslated) (translatedTitle ?: entry.title) else entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            if (entry.images.size == 1) {
                RemoteUrlImage(
                    url = entry.images.first(),
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 230.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenImage(entry.images, 0) }
                )
            } else if (entry.images.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(entry.images) { idx, imgUrl ->
                        RemoteUrlImage(
                            url = imgUrl,
                            contentDescription = entry.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 240.dp, height = 180.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenImage(entry.images, idx) }
                        )
                    }
                }
            }
            val displayBody = if (showTranslated) (translatedBody ?: entry.body) else entry.body
            if (displayBody.isNotBlank()) {
                LorraineMarkdown(
                    text = displayBody,
                    copy = onCopy,
                    save = { _, _ -> }
                )
            }
            if (entry.tracks.isNotEmpty()) {
                var playingUrl by remember(entry.id) { mutableStateOf<String?>(null) }
                var bufferingUrl by remember(entry.id) { mutableStateOf<String?>(null) }
                var previewPlayer by remember(entry.id) { mutableStateOf<MediaPlayer?>(null) }
                val downloadingUrls = remember(entry.id) { mutableStateMapOf<String, Boolean>() }
                val downloadedUrls = remember(entry.id) { mutableStateMapOf<String, Boolean>() }
                val embeddedCovers = remember(entry.id) { mutableStateMapOf<String, androidx.compose.ui.graphics.ImageBitmap?>() }
                DisposableEffect(entry.id) {
                    onDispose {
                        runCatching { previewPlayer?.release() }
                        previewPlayer = null
                    }
                }
                val savedToast = when (lang) {
                    "ru" -> "Трек сохранён в Music/LorMusic"
                    "kk" -> "Трек Music/LorMusic қалтасына сақталды"
                    "uk" -> "Трек збережено в Music/LorMusic"
                    "de" -> "Titel in Music/LorMusic gespeichert"
                    "pl" -> "Utwór zapisany w Music/LorMusic"
                    else -> "Track saved to Music/LorMusic"
                }
                val failToast = when (lang) {
                    "ru" -> "Не удалось скачать трек"
                    "kk" -> "Тректі жүктеу мүмкін болмады"
                    "uk" -> "Не вдалося завантажити трек"
                    "de" -> "Download fehlgeschlagen"
                    "pl" -> "Nie udało się pobrać utworu"
                    else -> "Failed to download track"
                }
                val playFailToast = when (lang) {
                    "ru" -> "Не удалось воспроизвести трек"
                    "kk" -> "Тректі ойнату мүмкін болмады"
                    "uk" -> "Не вдалося відтворити трек"
                    "de" -> "Wiedergabe fehlgeschlagen"
                    "pl" -> "Nie udało się odtworzyć utworu"
                    else -> "Failed to play track"
                }
                fun togglePlayTrack(track: NewsTrack) {
                    if (playingUrl == track.url || bufferingUrl == track.url) {
                        runCatching { previewPlayer?.stop(); previewPlayer?.release() }
                        previewPlayer = null
                        playingUrl = null
                        bufferingUrl = null
                        return
                    }
                    runCatching { previewPlayer?.stop(); previewPlayer?.release() }
                    previewPlayer = null
                    playingUrl = null
                    bufferingUrl = track.url
                    scope.launch(Dispatchers.IO) {
                        val cached = runCatching {
                            val dir = File(context.cacheDir, "news_audio").apply { mkdirs() }
                            val ext = track.filename.substringAfterLast('.', "mp3").take(5)
                            val file = File(dir, "t_${track.url.hashCode().toUInt().toString(16)}.$ext")
                            if (!file.exists() || file.length() < 1024L) {
                                val conn = (URL(track.url).openConnection() as HttpURLConnection).apply {
                                    connectTimeout = 15000
                                    readTimeout = 45000
                                    setRequestProperty("User-Agent", "LorMusic/${BuildConfig.VERSION_NAME}")
                                }
                                try {
                                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                                    conn.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
                                } finally {
                                    conn.disconnect()
                                }
                            }
                            if (track.coverUrl == null && !embeddedCovers.containsKey(track.url)) {
                                runCatching {
                                    val mmr = MediaMetadataRetriever()
                                    mmr.setDataSource(file.absolutePath)
                                    val pic = mmr.embeddedPicture
                                    mmr.release()
                                    val bmp = pic?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                                    withContext(Dispatchers.Main) { embeddedCovers[track.url] = bmp }
                                }
                            }
                            file
                        }
                        val file = cached.getOrNull()
                        if (file == null) {
                            withContext(Dispatchers.Main) {
                                if (bufferingUrl == track.url) bufferingUrl = null
                                Toast.makeText(context, playFailToast, Toast.LENGTH_SHORT).show()
                            }
                            return@launch
                        }
                        withContext(Dispatchers.Main) {
                            if (bufferingUrl != track.url) return@withContext
                            runCatching {
                                val mp = MediaPlayer().apply {
                                    setAudioAttributes(
                                        AudioAttributes.Builder()
                                            .setUsage(AudioAttributes.USAGE_MEDIA)
                                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                            .build()
                                    )
                                    setDataSource(file.absolutePath)
                                    setOnCompletionListener {
                                        playingUrl = null
                                        runCatching { it.release() }
                                    }
                                    prepare()
                                    start()
                                }
                                previewPlayer = mp
                                bufferingUrl = null
                                playingUrl = track.url
                            }.onFailure {
                                bufferingUrl = null
                                playingUrl = null
                                Toast.makeText(context, playFailToast, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.tracks.forEach { track ->
                        val isTrackPlaying = playingUrl == track.url
                        val isBuffering = bufferingUrl == track.url
                        val isDownloading = downloadingUrls[track.url] == true
                        val isDownloaded = downloadedUrls[track.url] == true
                        val embeddedBmp = embeddedCovers[track.url]
                        val durStr = if (track.durationSec > 0) "%d:%02d".format(track.durationSec / 60, track.durationSec % 60) else null
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceContainerHigh.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { togglePlayTrack(track) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.primaryContainer.copy(alpha = 0.75f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        track.coverUrl != null -> {
                                            RemoteUrlImage(
                                                url = track.coverUrl,
                                                contentDescription = track.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        embeddedBmp != null -> {
                                            Image(
                                                bitmap = embeddedBmp,
                                                contentDescription = track.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                tint = colors.onPrimaryContainer.copy(alpha = 0.55f),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = if (isTrackPlaying || isBuffering) 0.52f else 0.34f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isBuffering -> CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            isTrackPlaying -> Icon(
                                                imageVector = Icons.Filled.Stop,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            else -> Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isTrackPlaying) colors.primary else colors.onSurface
                                    )
                                    Text(
                                        text = if (durStr != null) "${track.artist} · $durStr" else track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    enabled = !isDownloading,
                                    onClick = {
                                        downloadingUrls[track.url] = true
                                        scope.launch {
                                            val res = NewsRepository.downloadTrackLocally(context, track)
                                            downloadingUrls[track.url] = false
                                            if (res.isSuccess) {
                                                downloadedUrls[track.url] = true
                                                Toast.makeText(context, savedToast, Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, failToast, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    when {
                                        isDownloading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        isDownloaded -> Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                                        else -> Icon(Icons.Filled.Download, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Comments section
            var commentsExpanded by remember(entry.id) { mutableStateOf(false) }
            var comments by remember(entry.id) { mutableStateOf<List<com.lormusic.app.data.NewsComment>>(emptyList()) }
            var loadingComments by remember(entry.id) { mutableStateOf(false) }
            var commentInput by remember(entry.id) { mutableStateOf("") }
            var postingComment by remember(entry.id) { mutableStateOf(false) }

            LaunchedEffect(entry.id) {
                comments = com.lormusic.app.data.LorAccountManager.fetchNewsComments(entry.id)
            }

            HorizontalDivider(
                color = colors.outlineVariant.copy(alpha = 0.25f),
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onOpenComments()
                    }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ChatBubbleOutline,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (comments.isEmpty()) com.lormusic.app.model.lText("Комментарии", "Comments", "Коментарі", "Kommentare", "Komentarze") else com.lormusic.app.model.lText("Комментарии (${comments.size})", "Comments (${comments.size})", "Коментарі (${comments.size})", "Kommentare (${comments.size})", "Komentarze (${comments.size})"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = if (commentsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (commentsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (loadingComments && comments.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    } else if (comments.isEmpty()) {
                        Text(
                            text = com.lormusic.app.model.lText("Пока нет комментариев. Будьте первым!", "No comments yet. Be the first!", "Поки немає коментарів. Будьте першим!", "Noch keine Kommentare. Sei der Erste!", "Brak komentarzy. Bądź pierwszy!"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        val myUserId = com.lormusic.app.data.LorAccountManager.currentUser?.id
                        comments.forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { onOpenUserProfile(c.userId) }
                                ) {
                                    if (c.avatarUrl.isNotBlank()) {
                                        RemoteUrlImage(
                                            url = c.avatarUrl,
                                            contentDescription = c.nickname,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        IdenticonAvatar(identiconId = c.identiconId, size = 32.dp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.clickable { onOpenUserProfile(c.userId) }
                                    ) {
                                        com.lormusic.app.ui.components.ColoredNicknameText(
                                            name = c.nickname.ifBlank { c.username.ifBlank { "LorMusic" } },
                                            colorStart = c.nickColorStart,
                                            colorEnd = c.nickColorEnd,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        com.lormusic.app.ui.components.LorUserBadgesRow(
                                            badges = c.badges,
                                            compact = true,
                                            centered = false
                                        )
                                        if (c.username.isNotBlank()) {
                                            Text(
                                                text = "@${c.username}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = c.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurface.copy(alpha = 0.9f)
                                    )
                                }
                                if (myUserId != null && myUserId == c.userId) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                if (com.lormusic.app.data.LorAccountManager.deleteNewsComment(c.id)) {
                                                    comments = comments.filterNot { it.id == c.id }
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (com.lormusic.app.data.LorAccountManager.isLoggedIn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commentInput,
                                onValueChange = { commentInput = it.take(500) },
                                placeholder = { Text(com.lormusic.app.model.lText("Написать комментарий...", "Write a comment...", "Написати коментар...", "Kommentar schreiben...", "Napisz komentarz..."), style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilledIconButton(
                                enabled = !postingComment && commentInput.trim().isNotEmpty(),
                                onClick = {
                                    val txt = commentInput.trim()
                                    if (txt.isEmpty()) return@FilledIconButton
                                    postingComment = true
                                    scope.launch {
                                        val res = com.lormusic.app.data.LorAccountManager.postNewsComment(entry.id, txt)
                                        postingComment = false
                                        res.onSuccess { added ->
                                            comments = comments + added
                                            commentInput = ""
                                        }.onFailure {
                                            val refreshed = com.lormusic.app.data.LorAccountManager.fetchNewsComments(entry.id)
                                            if (refreshed.isNotEmpty()) {
                                                comments = refreshed
                                                commentInput = ""
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.size(42.dp)
                            ) {
                                if (postingComment) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                } else {
                                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        Text(
                            text = com.lormusic.app.model.lText("Войдите в аккаунт LorMusic, чтобы оставлять комментарии", "Sign in to your LorMusic account to comment", "Увійдіть в акаунт LorMusic, щоб залишати коментарі", "Melde dich bei LorMusic an, um zu kommentieren", "Zaloguj się do LorMusic, aby komentować"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
