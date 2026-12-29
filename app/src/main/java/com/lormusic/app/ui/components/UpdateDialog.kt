package com.lormusic.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lormusic.app.data.AppUpdateInfo
import com.lormusic.app.data.UpdateState
import com.lormusic.app.model.AppAccentColor
import com.lormusic.app.model.AppLanguage
import com.lormusic.app.model.LocalStrings
import com.lormusic.app.model.ThemeMode
import com.lormusic.app.model.betaText
import com.lormusic.app.ui.theme.deepToneColor
import com.lormusic.app.ui.theme.lightToneColor
import com.lormusic.app.ui.theme.seedColor
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

internal suspend fun translateChangelog(text: String, targetLang: String): String = withContext(Dispatchers.IO) {
    if (text.isBlank()) return@withContext text
    try {
        val token = "___LORMUSIC_BRAND___"
        val preprocessed = text.replace("LorMusic", token, ignoreCase = false).replace("LorMuisc", token, ignoreCase = false)
        val encoded = URLEncoder.encode(preprocessed, "UTF-8")
        val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")

            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        conn.outputStream.use { it.write("q=$encoded".toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode in 200..299) {
            val resp = conn.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(resp)
            val sentences = jsonArray.optJSONArray(0) ?: return@withContext text
            val sb = StringBuilder()
            for (i in 0 until sentences.length()) {
                val item = sentences.optJSONArray(i)
                if (item != null) {
                    sb.append(item.optString(0))
                }
            }
            val res = sb.toString()
            if (res.isNotBlank()) {
                res.replace(token, "LorMusic")
                    .replace("___ LORMUSIC_BRAND ___", "LorMusic")
                    .replace("___LORMUSIC_BRAND___", "LorMusic")
                    .replace("ЛорМьюзик", "LorMusic", ignoreCase = true)
                    .replace("Лормьюзик", "LorMusic", ignoreCase = true)
                    .replace("Лормузик", "LorMusic", ignoreCase = true)
                    .replace("Лор Музыка", "LorMusic", ignoreCase = true)
                    .replace("ЛорМузік", "LorMusic", ignoreCase = true)
                    .replace("Лормузік", "LorMusic", ignoreCase = true)
            } else text
        } else {
            text
        }
    } catch (_: Exception) {
        text
    }
}

@Composable
private fun ScallopedUpdateIcon(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = Color(0xFF9AC5F4)
    val deepBg = Color(0xFF5A95E5)
    Box(modifier = modifier.size(62.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.42f
            val amp = size.minDimension * 0.055f
            val lobes = 8
            val steps = 96
            val path = androidx.compose.ui.graphics.Path()
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2.0 * Math.PI)
                val r = baseR + amp * kotlin.math.cos(lobes * theta).toFloat()
                val x = cx + r * kotlin.math.cos(theta).toFloat()
                val y = cy + r * kotlin.math.sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = deepBg.copy(alpha = 0.55f))
            drawPath(
                path = path,
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(
                        androidx.compose.ui.graphics.lerp(primary, primaryContainer, 0.55f),
                        primaryContainer
                    )
                )
            )
            val barW = size.width * 0.085f
            val gap = size.width * 0.075f
            val heights = listOf(size.height * 0.20f, size.height * 0.36f, size.height * 0.24f)
            val startX = cx - barW * 1.5f - gap
            heights.forEachIndexed { idx, h ->
                val x = startX + idx * (barW + gap)
                drawRoundRect(
                    color = Color(0xFF0E1B2A),
                    topLeft = androidx.compose.ui.geometry.Offset(x, cy - h / 2f),
                    size = androidx.compose.ui.geometry.Size(barW, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f)
                )
            }
        }
    }
}

@Composable
fun UpdateDialog(
    updateInfo: AppUpdateInfo,
    updateState: UpdateState,
    onDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onDismiss: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.RU,
    hazeState: HazeState? = null,
    enableBlur: Boolean = true
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val lang = appLanguage.contentLanguageCode
    val targetLang = when (appLanguage) {
        AppLanguage.KK -> "kk"
        AppLanguage.UK -> "uk"
        AppLanguage.PL -> "pl"
        AppLanguage.DE -> "de"
        AppLanguage.RU, AppLanguage.RANDOM -> "ru"
        AppLanguage.EN -> null
        AppLanguage.SYSTEM -> {
            val loc = java.util.Locale.getDefault().language.lowercase()
            when {
                loc.startsWith("uk") -> "uk"
                loc.startsWith("pl") -> "pl"
                loc.startsWith("de") -> "de"
                loc.startsWith("kk") -> "kk"
                loc.startsWith("ru") || loc.startsWith("be") -> "ru"
                else -> null
            }
        }
    }
    val displayedChangelog by produceState(initialValue = updateInfo.changelog, updateInfo.changelog, targetLang) {
        if (targetLang != null) {
            val hasCyrillic = updateInfo.changelog.any { it in 'а'..'я' || it in 'А'..'Я' }
            if (!(targetLang == "ru" && hasCyrillic)) {
                value = runCatching { translateChangelog(updateInfo.changelog, targetLang) }.getOrDefault(updateInfo.changelog)
            }
        }
    }

    val sizeLabel = remember(updateInfo.size) {
        val bytes = if (updateInfo.size > 0L) updateInfo.size else 23_400_000L
        android.text.format.Formatter.formatShortFileSize(context, bytes)
    }
    val versionClean = updateInfo.versionName.removePrefix("v").removePrefix("V")
    val newBadgeText = when (lang) {
        "ru" -> "Новая"
        "kk" -> "Жаңа"
        "uk" -> "Нова"
        "de" -> "Neu"
        "pl" -> "Nowa"
        else -> "New"
    }
    val changelogTitle = when (lang) {
        "ru" -> "Список изменений"
        "kk" -> "Өзгерістер тізімі"
        "uk" -> "Список змін"
        "de" -> "Änderungsprotokoll"
        "pl" -> "Lista zmian"
        else -> "Changelog"
    }
    val whatsNewLabel = when (lang) {
        "ru" -> "Что нового в $versionClean:"
        "kk" -> "$versionClean нұсқасындағы жаңалықтар:"
        "uk" -> "Що нового у $versionClean:"
        "de" -> "Neu in $versionClean:"
        "pl" -> "Co nowego w $versionClean:"
        else -> "What's new in $versionClean:"
    }
    val downloadAndInstallLabel = when (lang) {
        "ru" -> "Скачать и установить ($sizeLabel)"
        "kk" -> "Жүктеу және орнату ($sizeLabel)"
        "uk" -> "Завантажити та встановити ($sizeLabel)"
        "de" -> "Laden & installieren ($sizeLabel)"
        "pl" -> "Pobierz i zainstaluj ($sizeLabel)"
        else -> "Download & install ($sizeLabel)"
    }

    FullWindowDialog(
        onDismissRequest = {
            if (updateState !is UpdateState.Downloading) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = updateState !is UpdateState.Downloading,
            dismissOnClickOutside = false
        )
    ) {
        val colors = MaterialTheme.colorScheme
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        val sheetBg = if (enableBlur) colors.surfaceContainerLow.copy(alpha = 0.96f) else colors.surfaceContainerLow
        val cardBg = colors.surfaceContainerHigh.copy(alpha = 0.72f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (enableBlur) 0.56f else 0.76f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (updateState !is UpdateState.Downloading) onDismiss()
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                shape = sheetShape,
                color = sheetBg,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = colors.outlineVariant.copy(alpha = 0.25f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.onSurfaceVariant.copy(alpha = 0.38f))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AppIconVectorPreview(
                            option = com.lormusic.app.model.AppIconOption.REGULAR,
                            size = 62.dp,
                            cornerRadius = 16.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.updateAvailable,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = "LorMusic",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = com.lormusic.app.BuildConfig.VERSION_NAME,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    ),
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = "→",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = "v$versionClean",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.onSurface.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = newBadgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.onSurface.copy(alpha = 0.10f)
                            ) {
                                Text(
                                    text = sizeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = changelogTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = whatsNewLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp, max = 240.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                MarkdownText(
                                    markdown = displayedChangelog,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    when (updateState) {
                        is UpdateState.Downloading -> {
                            val pct = (updateState.progress * 100f).toInt().coerceIn(0, 100)
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { updateState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                    color = colors.primary,
                                    trackColor = colors.onSurface.copy(alpha = 0.12f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.downloadingUpdate} $pct%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    if (updateState.totalBytes > 0L) {
                                        Text(
                                            text = "${android.text.format.Formatter.formatShortFileSize(context, updateState.downloadedBytes)} / ${android.text.format.Formatter.formatShortFileSize(context, updateState.totalBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        is UpdateState.ReadyToInstall -> {
                            Button(
                                onClick = { onInstall(updateState.apkFile) },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.installUpdate, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(strings.remindLater, color = colors.onSurfaceVariant)
                            }
                        }
                        else -> {
                            if (updateState is UpdateState.Error) {
                                Text(
                                    text = updateState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.error,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Button(
                                onClick = onDownload,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(downloadAndInstallLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(strings.remindLater, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun SleepTimerAutoUpdaterDialog(
    currentRemainingSec: Int? = null,
    enableBlur: Boolean = true,
    onSelectMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val initTotalMins = ((currentRemainingSec ?: (45 * 60)) + 59) / 60
    val initHours = (initTotalMins / 60).coerceIn(0, 12)
    val initMins = (initTotalMins % 60).coerceIn(0, 59)

    val hoursState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = initHours)
    val minsState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = initMins)
    val hoursSnap = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(lazyListState = hoursState)
    val minsSnap = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(lazyListState = minsState)

    val selectedHour by remember { derivedStateOf { hoursState.firstVisibleItemIndex.coerceIn(0, 12) } }
    val selectedMinute by remember { derivedStateOf { minsState.firstVisibleItemIndex.coerceIn(0, 59) } }

    FullWindowDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val cardBg = Color(0xFF1F1F22)
        val backdropColor = if (enableBlur) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.75f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .padding(bottom = LocalDialogBottomInset.current)
                    .clip(RoundedCornerShape(30.dp))
                    .background(cardBg.copy(alpha = if (enableBlur) 0.96f else 1f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(30.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val itemH = 40.dp
                    val visibleRows = 5
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemH * visibleRows),
                        contentAlignment = Alignment.Center
                    ) {
                        // Center translucent highlight capsule (Photo 3 right)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemH)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.11f))
                        )

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Hours wheel (0..12)
                            androidx.compose.foundation.lazy.LazyColumn(
                                state = hoursState,
                                flingBehavior = hoursSnap,
                                contentPadding = PaddingValues(vertical = itemH * 2),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(86.dp)
                                    .fillMaxHeight()
                            ) {
                                items(13) { h ->
                                    val dist = kotlin.math.abs(h - selectedHour)
                                    val alpha = when (dist) {
                                        0 -> 1f
                                        1 -> 0.52f
                                        else -> 0.24f
                                    }
                                    val spSize = when (dist) {
                                        0 -> 24.sp
                                        1 -> 18.sp
                                        else -> 14.sp
                                    }
                                    Box(
                                        modifier = Modifier.height(itemH).fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$h",
                                            color = Color.White.copy(alpha = alpha),
                                            fontSize = spSize,
                                            fontWeight = if (dist == 0) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(10.dp))

                            // Minutes wheel (0..59)
                            androidx.compose.foundation.lazy.LazyColumn(
                                state = minsState,
                                flingBehavior = minsSnap,
                                contentPadding = PaddingValues(vertical = itemH * 2),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(86.dp)
                                    .fillMaxHeight()
                            ) {
                                items(60) { m ->
                                    val dist = kotlin.math.abs(m - selectedMinute)
                                    val alpha = when (dist) {
                                        0 -> 1f
                                        1 -> 0.52f
                                        else -> 0.24f
                                    }
                                    val spSize = when (dist) {
                                        0 -> 24.sp
                                        1 -> 18.sp
                                        else -> 14.sp
                                    }
                                    Box(
                                        modifier = Modifier.height(itemH).fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "%02d".format(m),
                                            color = Color.White.copy(alpha = alpha),
                                            fontSize = spSize,
                                            fontWeight = if (dist == 0) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                onSelectMinutes(null)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = com.lormusic.app.model.betaText("Сбросить", "Reset", "Скинути", "Zurücksetzen", "Resetuj"),
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                val totalMins = selectedHour * 60 + selectedMinute
                                onSelectMinutes(if (totalMins > 0) totalMins else null)
                                onDismiss()
                            },
                            shape = CircleShape,
                            color = Color(0xFF1A8CFF),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeAutoUpdaterDialog(
    currentTheme: ThemeMode,
    enableBlur: Boolean = true,
    onSelectTheme: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    FullWindowDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
        val outlineVariant = MaterialTheme.colorScheme.outlineVariant
        val backdropColor = if (enableBlur) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.75f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .padding(bottom = LocalDialogBottomInset.current)
                    .heightIn(max = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp - 64.dp)
                    .height(400.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f)
                        else surfaceContainerHigh
                    )
                    .border(
                        1.dp,
                        if (enableBlur) Color.White.copy(alpha = 0.18f)
                        else outlineVariant.copy(alpha = 0.35f),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.themeModeTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val isSelected = currentTheme == mode
                            Button(
                                onClick = {
                                    onSelectTheme(mode)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = if (isSelected) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = mode.getDisplayName(strings),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(strings.close, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AccentColorSwatchPreview(
    accent: AppAccentColor,
    modifier: Modifier = Modifier
) {
    val main = accent.seedColor
    val light = accent.lightToneColor
    val deep = accent.deepToneColor
    ThreeToneSwatch(main, light, deep, modifier)
}

@Composable
fun DynamicWallpaperSwatchPreview(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        MaterialTheme.colorScheme
    }
    val main = scheme.primary
    val light = scheme.primaryContainer
    val deep = scheme.tertiary
    ThreeToneSwatch(main, light, deep, modifier)
}

@Composable
private fun ThreeToneSwatch(main: Color, light: Color, deep: Color, modifier: Modifier) {
    Canvas(modifier.size(28.dp)) {
        drawArc(main, 180f, 180f, useCenter = true)
        drawArc(deep, 90f, 90f, useCenter = true)
        drawArc(light, 0f, 90f, useCenter = true)
    }
}

@Composable
fun AccentColorAutoUpdaterDialog(
    currentAccent: AppAccentColor,
    useDynamicColor: Boolean = false,
    enableBlur: Boolean = true,
    onSelectDynamicColor: () -> Unit = {},
    onSelectAccent: (AppAccentColor) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    FullWindowDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
        val outlineVariant = MaterialTheme.colorScheme.outlineVariant
        val backdropColor = if (enableBlur) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.75f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .padding(bottom = LocalDialogBottomInset.current)
                    .heightIn(max = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp - 64.dp)
                    .height(560.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f)
                        else surfaceContainerHigh
                    )
                    .border(
                        1.dp,
                        if (enableBlur) Color.White.copy(alpha = 0.18f)
                        else outlineVariant.copy(alpha = 0.35f),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ColorLens,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.betaText("accentColor"),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val dynContext = LocalContext.current
                            val dynScheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(dynContext) else dynamicLightColorScheme(dynContext)
                            Button(
                                onClick = {
                                    onSelectDynamicColor()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = if (useDynamicColor) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = dynScheme.primary,
                                        contentColor = dynScheme.onPrimary
                                    )
                                } else {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        DynamicWallpaperSwatchPreview()
                                        Text(
                                            text = strings.materialYouTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (useDynamicColor) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (useDynamicColor) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        AppAccentColor.entries.forEach { accent ->
                            val isSelected = !useDynamicColor && currentAccent == accent
                            Button(
                                onClick = {
                                    onSelectAccent(accent)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = if (isSelected) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = accent.seedColor,
                                        contentColor = Color(0xFF0A101D)
                                    )
                                } else {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AccentColorSwatchPreview(accent = accent)
                                        Text(
                                            text = accent.getDisplayName(strings),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(strings.close, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun PlaybackSpeedAutoUpdaterDialog(
    currentSpeed: Float,
    enableBlur: Boolean = true,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    FullWindowDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
        val outlineVariant = MaterialTheme.colorScheme.outlineVariant
        val backdropColor = if (enableBlur) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.75f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .padding(bottom = LocalDialogBottomInset.current)
                    .heightIn(max = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp - 64.dp)
                    .height(340.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f)
                        else surfaceContainerHigh
                    )
                    .border(
                        1.dp,
                        if (enableBlur) Color.White.copy(alpha = 0.18f)
                        else outlineVariant.copy(alpha = 0.35f),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.playbackSpeedTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        speeds.forEach { sp ->
                            val isSelected = currentSpeed == sp
                            Button(
                                onClick = {
                                    onSelectSpeed(sp)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = if (isSelected) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${sp}x",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(strings.close, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun BackupAutoUpdaterDialog(
    enableBlur: Boolean = true,
    onExport: () -> Unit,
    onOpenRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    FullWindowDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
        val outlineVariant = MaterialTheme.colorScheme.outlineVariant
        val backdropColor = if (enableBlur) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.75f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .padding(bottom = LocalDialogBottomInset.current)
                    .heightIn(max = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp - 64.dp)
                    .height(360.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f)
                        else surfaceContainerHigh
                    )
                    .border(
                        1.dp,
                        if (enableBlur) Color.White.copy(alpha = 0.18f)
                        else outlineVariant.copy(alpha = 0.35f),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Filled.Backup,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.backupTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.backupDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onExport,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(androidx.compose.material.icons.Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.createBackup, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FilledTonalButton(
                        onClick = onOpenRestore,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(androidx.compose.material.icons.Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.restoreBackup, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.cancel, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun RestoreAutoUpdaterDialog(
    enableBlur: Boolean = true,
    restoreText: String,
    onTextChange: (String) -> Unit,
    onPaste: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    FullWindowDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
        val outlineVariant = MaterialTheme.colorScheme.outlineVariant
        val backdropColor = if (enableBlur) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.75f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .padding(bottom = LocalDialogBottomInset.current)
                    .heightIn(max = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp - 64.dp)
                    .height(470.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f)
                        else surfaceContainerHigh
                    )
                    .border(
                        1.dp,
                        if (enableBlur) Color.White.copy(alpha = 0.18f)
                        else outlineVariant.copy(alpha = 0.35f),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Filled.Restore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.restoreBackup,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.backupDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = restoreText,
                        onValueChange = onTextChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        placeholder = { Text(strings.pasteBackupHint, style = MaterialTheme.typography.bodySmall) },
                        shape = RoundedCornerShape(18.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = onPaste,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(androidx.compose.material.icons.Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pasteFromClipboard, style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onRestore,
                        enabled = restoreText.isNotBlank(),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(strings.restore, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.cancel, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

