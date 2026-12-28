package com.lormusic.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lormusic.app.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image as SkiaImage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

data class DesktopNewsTrack(
    val title: String,
    val artist: String,
    val durationSec: Int = 0,
    val url: String,
    val filename: String,
    val coverUrl: String? = null
)

data class DesktopNewsEntry(
    val id: String,
    val title: String,
    val body: String,
    val dateIso: String,
    val source: String,
    val badge: String,
    val images: List<String> = emptyList(),
    val tracks: List<DesktopNewsTrack> = emptyList(),
    val linkUrl: String? = null
)

private val newsBitmapCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

private fun detectNewsLanguage(text: String): String {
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

private fun newsOrigin(): String = resolveServerOrigin()

private suspend fun fetchDesktopNews(): List<DesktopNewsEntry> = withContext(Dispatchers.IO) {
    val origin = newsOrigin()
    val combined = mutableListOf<DesktopNewsEntry>()

    if (origin.isNotBlank()) runCatching {
        val conn = (URL("$origin/news").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 10000
            setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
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
                            add(DesktopNewsTrack(tTitle, tArtist, tDur, fullUrl, tFile, fullCover))
                        }
                    }
                }
                combined += DesktopNewsEntry(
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

    if (origin.isNotBlank()) runCatching {
        val conn = (URL("https://api.github.com/repos/lorvance/LorMusic/releases?per_page=15").openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 12000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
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
                combined += DesktopNewsEntry(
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

    combined.sortedByDescending { runCatching { Instant.parse(it.dateIso).toEpochMilli() }.getOrDefault(0L) }
}

private suspend fun translateNewsDesktop(text: String, targetLang: String): String = withContext(Dispatchers.IO) {
    val clean = text.trim()
    if (clean.isEmpty()) return@withContext clean
    val tl = targetLang.lowercase().take(2).ifBlank { "ru" }
    runCatching {
        val encoded = URLEncoder.encode(clean.take(4000), "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$tl&dt=t&q=$encoded"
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
        val arr = JSONArray(raw).getJSONArray(0)
        buildString {
            for (i in 0 until arr.length()) {
                append(arr.getJSONArray(i).optString(0))
            }
        }.ifBlank { clean }
    }.getOrDefault(clean)
}

private suspend fun downloadNewsTrackToDesktop(track: DesktopNewsTrack, targetDir: File): File = withContext(Dispatchers.IO) {
    targetDir.mkdirs()
    val safeName = track.filename.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "track_${System.currentTimeMillis()}.mp3" }
    val out = File(targetDir, safeName)
    val conn = (URL(track.url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 60000
        setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
    }
    try {
        if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
        conn.inputStream.use { input -> out.outputStream().use { input.copyTo(it) } }
    } finally {
        conn.disconnect()
    }
    out
}

@Composable
private fun NewsRemoteImage(url: String, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val bmp by produceState<ImageBitmap?>(newsBitmapCache[url], url) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 15000
                        setRequestProperty("User-Agent", "LorMusic-Desktop/$DESKTOP_VERSION")
                    }
                    val bytes = try {
                        if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
                    } finally {
                        conn.disconnect()
                    }
                    bytes?.let { SkiaImage.makeFromEncoded(it).toComposeImageBitmap() }?.also {
                        newsBitmapCache[url] = it
                    }
                }.getOrNull()
            }
        }
    }
    if (bmp != null) {
        Image(bitmap = bmp!!, contentDescription = null, contentScale = contentScale, modifier = modifier)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
internal fun DesktopNewsScreen(actions: Actions, language: String) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val lang = when (language.lowercase()) {
        "ru", "kk", "uk", "de", "pl", "en" -> language.lowercase()
        else -> "ru"
    }
    var entries by remember { mutableStateOf<List<DesktopNewsEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var viewer by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }

    fun refresh() {
        loading = true
        scope.launch {
            entries = fetchDesktopNews()
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(t("Новости"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            FilledTonalButton(onClick = ::refresh) {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(t("Обновить"))
            }
        }

        if (loading && entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    DesktopNewsCard(
                        entry = entry,
                        lang = lang,
                        actions = actions,
                        onCopy = { clipboard.setText(AnnotatedString(it)) },
                        onOpenImage = { imgs, idx -> viewer = imgs to idx }
                    )
                }
            }
        }
    }

    viewer?.let { (imgs, initialIdx) ->
        var idx by remember(imgs, initialIdx) { mutableIntStateOf(initialIdx.coerceIn(0, (imgs.size - 1).coerceAtLeast(0))) }
        Dialog(onDismissRequest = { viewer = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)).clickable { viewer = null },
                contentAlignment = Alignment.Center
            ) {
                NewsRemoteImage(imgs[idx], Modifier.fillMaxSize(0.88f), ContentScale.Fit)
                IconButton(
                    onClick = { viewer = null },
                    modifier = Modifier.align(Alignment.TopEnd).padding(20.dp)
                ) {
                    Icon(Icons.Rounded.Close, null, tint = Color.White)
                }
                if (imgs.size > 1) {
                    if (idx > 0) {
                        IconButton(
                            onClick = { idx-- },
                            modifier = Modifier.align(Alignment.CenterStart).padding(16.dp)
                        ) { Icon(Icons.Rounded.ChevronLeft, null, tint = Color.White, modifier = Modifier.size(36.dp)) }
                    }
                    if (idx < imgs.lastIndex) {
                        IconButton(
                            onClick = { idx++ },
                            modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp)
                        ) { Icon(Icons.Rounded.ChevronRight, null, tint = Color.White, modifier = Modifier.size(36.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopNewsCard(
    entry: DesktopNewsEntry,
    lang: String,
    actions: Actions,
    onCopy: (String) -> Unit,
    onOpenImage: (List<String>, Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val isSameLang = remember(entry.id, lang) { detectNewsLanguage("${entry.title} ${entry.body}") == lang }
    var tTitle by remember(entry.id, lang) { mutableStateOf<String?>(null) }
    var tBody by remember(entry.id, lang) { mutableStateOf<String?>(null) }
    var showTranslated by remember(entry.id, lang) { mutableStateOf(!isSameLang) }
    var translating by remember(entry.id, lang) { mutableStateOf(false) }
    val downloadingMap = remember(entry.id) { mutableStateMapOf<String, Boolean>() }
    val downloadedMap = remember(entry.id) { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(entry.id, lang, isSameLang) {
        if (!isSameLang && tTitle == null && tBody == null) {
            translating = true
            tTitle = translateNewsDesktop(entry.title, lang)
            tBody = if (entry.body.isNotBlank()) translateNewsDesktop(entry.body, lang) else ""
            translating = false
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = if (entry.source == "telegram") colors.primary.copy(alpha = 0.2f) else colors.secondaryContainer) {
                    Text(entry.badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                        color = if (entry.source == "telegram") colors.primary else colors.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                }
                if (entry.dateIso.length >= 10) {
                    Text(entry.dateIso.take(10), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                if (!isSameLang) {
                    TextButton(onClick = { if (!translating) showTranslated = !showTranslated }) {
                        Text(if (showTranslated) t("Показать оригинал") else t("Перевод"))
                    }
                }
                if (entry.linkUrl != null) {
                    IconButton(onClick = { browse(entry.linkUrl) }) {
                        Icon(Icons.Rounded.OpenInNew, null, Modifier.size(18.dp))
                    }
                }
            }
            Text(
                text = if (showTranslated) (tTitle ?: entry.title) else entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (entry.images.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(entry.images) { idx, imgUrl ->
                        NewsRemoteImage(
                            url = imgUrl,
                            modifier = Modifier
                                .size(width = 240.dp, height = 160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenImage(entry.images, idx) }
                        )
                    }
                }
            }
            val displayBody = if (showTranslated) (tBody ?: entry.body) else entry.body
            if (displayBody.isNotBlank()) {
                LorraineMarkdown(displayBody, copy = onCopy, save = { _, _ -> })
            }
            if (entry.tracks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.tracks.forEach { track ->
                        val isDl = downloadingMap[track.url] == true
                        val isDone = downloadedMap[track.url] == true
                        val durStr = if (track.durationSec > 0) "%d:%02d".format(track.durationSec / 60, track.durationSec % 60) else null
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceContainerHigh.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                scope.launch {
                                    val cached = runCatching {
                                        downloadNewsTrackToDesktop(track, File(dataDir, "news_audio_cache"))
                                    }.getOrNull()
                                    if (cached != null) {
                                        val song = Song(
                                            id = "news_${track.url.hashCode()}",
                                            title = track.title,
                                            artist = track.artist,
                                            album = "LorMusic News",
                                            durationMs = track.durationSec * 1000L,
                                            uri = cached.toURI().toString(),
                                            albumArtUri = track.coverUrl,
                                            filePath = cached.absolutePath,
                                            coverColorSeed = track.title.hashCode()
                                        )
                                        actions.player.play(song, listOf(song))
                                    }
                                }
                            }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                                    if (track.coverUrl != null) {
                                        NewsRemoteImage(track.coverUrl, Modifier.fillMaxSize())
                                    } else {
                                        Icon(Icons.Rounded.MusicNote, null, tint = colors.onPrimaryContainer)
                                    }
                                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (durStr != null) "${track.artist} · $durStr" else track.artist, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    enabled = !isDl,
                                    onClick = {
                                        downloadingMap[track.url] = true
                                        scope.launch {
                                            val musicDir = File(System.getProperty("user.home"), "Music/LorMusic")
                                            val ok = runCatching { downloadNewsTrackToDesktop(track, musicDir) }.isSuccess
                                            downloadingMap[track.url] = false
                                            if (ok) {
                                                downloadedMap[track.url] = true
                                                actions.notify("Сохранено: ${musicDir.absolutePath}")
                                            }
                                        }
                                    }
                                ) {
                                    when {
                                        isDl -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        isDone -> Icon(Icons.Rounded.CheckCircle, null, tint = colors.primary)
                                        else -> Icon(Icons.Rounded.Download, null)
                                    }
                                }
                            }
                        }
                    }
                }
                var showComments by remember(entry.id) { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showComments = true }) {
                        Icon(Icons.Rounded.ChatBubbleOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Комментарии")
                    }
                }
                if (showComments) {
                    DesktopNewsCommentsDialog(postId = entry.id, postTitle = entry.title, onDismiss = { showComments = false })
                }
            }
        }
    }
}

@Composable
private fun DesktopNewsCommentsDialog(postId: String, postTitle: String, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var comments by remember(postId) { mutableStateOf<List<DesktopNewsComment>>(emptyList()) }
    var loading by remember(postId) { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<DesktopNewsComment?>(null) }

    LaunchedEffect(postId) {
        loading = true
        comments = DesktopLorAccount.fetchNewsComments(postId)
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Комментарии (${comments.size})", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.widthIn(min = 400.dp, max = 500.dp).heightIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(postTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                HorizontalDivider()
                if (loading) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (comments.isEmpty()) {
                    Text("Пока нет комментариев. Будьте первым!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(comments, key = { it.id }) { c ->
                            val isMine = DesktopLorAccount.currentUser?.id == c.userId
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(c.nickname.ifBlank { c.username.ifBlank { "LorMusic" } }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        DesktopBadgesRow(c.badges)
                                        Spacer(Modifier.weight(1f))
                                        if (isMine) {
                                            IconButton(onClick = { pendingDelete = c }, modifier = Modifier.size(24.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Text(c.text, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                if (DesktopLorAccount.isLoggedIn) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(input, { input = it.take(500) }, placeholder = { Text("Написать комментарий...") }, singleLine = true, modifier = Modifier.weight(1f))
                        FilledIconButton(
                            enabled = input.trim().isNotEmpty(),
                            onClick = {
                                val txt = input.trim()
                                scope.launch {
                                    DesktopLorAccount.postNewsComment(postId, txt).onSuccess { created ->
                                        comments = comments + created
                                        input = ""
                                    }
                                }
                            }
                        ) { Icon(Icons.Rounded.Send, null) }
                    }
                } else {
                    Text("Войдите в аккаунт LorMusic, чтобы оставлять комментарии.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Закрыть") } }
    )

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить комментарий?") },
            text = { Text("Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    pendingDelete = null
                    scope.launch {
                        if (DesktopLorAccount.deleteNewsComment(id)) {
                            comments = comments.filterNot { it.id == id }
                        }
                    }
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ pendingDelete = null }) { Text("Отмена") } }
        )
    }
}
