package com.lormusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.BuildConfig
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.ui.theme.EmojiFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class EmojiStoreItem(
    val id: String,
    val name: String,
    val filename: String,
    val size: Long,
    val downloadPath: String,
    val previewPath: String
)

private fun emojiStoreOrigin(): String {
    val ep = BuildConfig.LORRAINE_ENDPOINT.trim()
    if (ep.isBlank()) return ""
    return runCatching {
        val u = URL(ep)
        "${u.protocol}://${u.authority}"
    }.getOrDefault("")
}

private fun formatEmojiSize(bytes: Long, lang: String): String {
    val mb = bytes / (1024.0 * 1024.0)
    val unit = when (lang) {
        "ru", "uk", "kk" -> "МБ"
        else -> "MB"
    }
    return String.format(Locale.US, "%.1f %s", mb, unit)
}

@Composable
fun EmojiStoreContent(language: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val origin = remember { emojiStoreOrigin() }
    val cacheDir = remember { File(context.filesDir, "emoji_store_cache").apply { mkdirs() } }

    var items by remember { mutableStateOf<List<EmojiStoreItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val downloadProgress = remember { mutableStateMapOf<String, Float>() }
    val applyingId = remember { mutableStateOf<String?>(null) }
    var downloadedTick by remember { mutableIntStateOf(0) }

    fun t(ru: String, en: String, uk: String = ru, de: String = en, pl: String = en, kk: String = ru): String =
        when (language) {
            "ru" -> ru
            "uk" -> uk
            "de" -> de
            "pl" -> pl
            "kk" -> kk
            else -> en
        }

    LaunchedEffect(origin, refreshKey) {
        loading = true
        error = null
        if (origin.isBlank()) {
            error = t("Сервер не настроен", "Server not configured", "Сервер не налаштовано", "Server nicht konfiguriert", "Serwer nie skonfigurowany", "Сервер бапталмаған")
            loading = false
            return@LaunchedEffect
        }
        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL("$origin/emojis").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000
                    readTimeout = 12000
                    setRequestProperty("User-Agent", "LorMusic-Android")
                }
                try {
                    if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    val arr = JSONObject(raw).optJSONArray("items")
                    buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                add(
                                    EmojiStoreItem(
                                        id = obj.optString("id"),
                                        name = obj.optString("name"),
                                        filename = obj.optString("filename"),
                                        size = obj.optLong("size"),
                                        downloadPath = obj.optString("download_path"),
                                        previewPath = obj.optString("preview_path")
                                    )
                                )
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }
        fetched.onSuccess { items = it }
            .onFailure {
                error = t(
                    "Не удалось загрузить магазин эмодзи",
                    "Failed to load Emoji Store",
                    "Не вдалося завантажити магазин емодзі",
                    "Emoji-Store konnte nicht geladen werden",
                    "Nie udało się wczytać sklepu emoji",
                    "Эмодзи дүкенін жүктеу мүмкін болмады"
                )
            }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // System Emoji card (always visible with live system preview)
        val isSystemActive = EmojiFont.file == null
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Системные эмодзи", "System Emoji", "Системні емодзі", "System-Emojis", "Emoji systemowe", "Жүйелік эмодзи"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = t("Встроенные в Android", "Built into Android", "Вбудовані в Android", "In Android integriert", "Wbudowane w Android", "Android жүйесіне орнатылған"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSystemActive) {
                        AssistChip(
                            onClick = {},
                            enabled = false,
                            label = { Text(t("Активно", "Active", "Активно", "Aktiv", "Aktywne", "Белсенді")) },
                            leadingIcon = { Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "😀  🎧  🔥  ❤️  🎵  ✨",
                        fontSize = 26.sp,
                        fontFamily = FontFamily.Default
                    )
                }
                if (!isSystemActive) {
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = { EmojiFont.reset(context) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("Вернуть системные эмодзи", "Restore system emoji", "Повернути системні емодзі", "System-Emojis wiederherstellen", "Przywróć emoji systemowe", "Жүйелік эмодзиді қайтару"))
                    }
                }
            }
        }

        if (loading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                contentAlignment = Alignment.Center
            ) {
                IosSpinner()
            }
        } else if (error != null) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer)
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { refreshKey++ }) {
                        Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("Повторить", "Retry", "Повторити", "Erneut versuchen", "Ponów", "Қайталау"))
                    }
                }
            }
        } else {
            items.forEach { item ->
                @Suppress("UNUSED_VARIABLE")
                val tick = downloadedTick
                val cachedFile = remember(item.filename, tick) { File(cacheDir, item.filename) }
                val isDownloaded = cachedFile.isFile && cachedFile.length() >= (item.size * 0.95).toLong()
                val progress = downloadProgress[item.id]
                val isApplying = applyingId.value == item.id
                val isApplied = EmojiFont.file != null && EmojiFont.activeId == item.id

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = formatEmojiSize(item.size, language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isApplied) {
                                AssistChip(
                                    onClick = {},
                                    enabled = false,
                                    label = { Text(t("Применено", "Applied", "Застосовано", "Aktiv", "Zastosowano", "Қолданылды")) },
                                    leadingIcon = { Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            RemoteUrlImage(
                                url = "$origin${item.previewPath}",
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        if (progress != null) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                WavyLinearProgressIndicator(
                                    progress = progress,
                                    modifier = Modifier.fillMaxWidth().height(16.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${(progress * 100).toInt()}% · ${formatEmojiSize((item.size * progress).toLong(), language)} / ${formatEmojiSize(item.size, language)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (isDownloaded) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        applyingId.value = item.id
                                        val ok = try {
                                            EmojiFont.installFile(context, cachedFile, item.id)
                                        } finally {
                                            applyingId.value = null
                                        }
                                        if (!ok) {
                                            android.widget.Toast.makeText(
                                                context,
                                                t("Не удалось применить шрифт", "Failed to apply font", "Не вдалося застосувати шрифт", "Schrift konnte nicht angewendet werden", "Nie udało się zastosować czcionki", "Қаріпті қолдану мүмкін болмады"),
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                enabled = !isApplying && !isApplied,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (isApplying) {
                                    IosSpinner()
                                } else {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (isApplied) t("Применено", "Applied", "Застосовано", "Aktiv", "Zastosowano", "Қолданылды")
                                        else t("Применить", "Apply", "Застосувати", "Anwenden", "Zastosuj", "Қолдану")
                                    )
                                }
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        downloadProgress[item.id] = 0f
                                        val ok = withContext(Dispatchers.IO) {
                                            val tmp = File(cacheDir, "${item.filename}.part")
                                            runCatching {
                                                val conn = (URL("$origin${item.downloadPath}").openConnection() as HttpURLConnection).apply {
                                                    connectTimeout = 12000
                                                    readTimeout = 30000
                                                    setRequestProperty("User-Agent", "LorMusic-Android")
                                                }
                                                try {
                                                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                                                    val total = conn.contentLengthLong.takeIf { it > 0 } ?: item.size.coerceAtLeast(1L)
                                                    conn.inputStream.use { input ->
                                                        tmp.outputStream().use { output ->
                                                            val buf = ByteArray(65536)
                                                            var done = 0L
                                                            var lastReport = 0L
                                                            while (true) {
                                                                val r = input.read(buf)
                                                                if (r < 0) break
                                                                output.write(buf, 0, r)
                                                                done += r
                                                                val now = android.os.SystemClock.elapsedRealtime()
                                                                if (now - lastReport >= 90L || done >= total) {
                                                                    lastReport = now
                                                                    val p = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                                                    withContext(Dispatchers.Main) {
                                                                        downloadProgress[item.id] = p
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    conn.disconnect()
                                                }
                                                if (cachedFile.exists()) cachedFile.delete()
                                                tmp.renameTo(cachedFile)
                                            }.onFailure { tmp.delete() }.getOrDefault(false)
                                        }
                                        downloadProgress.remove(item.id)
                                        if (ok) {
                                            downloadedTick++
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                t("Ошибка скачивания", "Download failed", "Помилка завантаження", "Download fehlgeschlagen", "Błąd pobierania", "Жүктеу қатесі"),
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(t("Скачать", "Download", "Завантажити", "Herunterladen", "Pobierz", "Жүктеу"))
                            }
                        }
                    }
                }
            }
        }
    }
}
