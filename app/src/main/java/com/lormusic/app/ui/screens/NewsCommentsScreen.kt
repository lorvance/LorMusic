package com.lormusic.app.ui.screens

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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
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
    var backProgress by remember { mutableFloatStateOf(0f) }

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

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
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
    }

    LaunchedEffect(entry.id) {
        loading = true
        comments = LorAccountManager.fetchNewsComments(entry.id)
        loading = false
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (animatedMenuBlur > 0.5.dp && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        Modifier.blur(animatedMenuBlur)
                    } else {
                        Modifier
                    }
                )
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .hazeSource(haze)
                .layerBackdrop(commentsBackdrop)
                .playerLayerBackdrop(commentsModernBackdrop)
                .imePadding(),
            contentPadding = PaddingValues(
                top = statusTop + 74.dp,
                bottom = 112.dp,
                start = 14.dp,
                end = 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    .clickable { onOpenImage(entry.images, 0) }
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
                items(comments, key = { it.id }) { comment ->
                    val isMine = LorAccountManager.currentUser?.id == comment.userId
                    val dragOffset = remember(comment.id) { Animatable(0f) }
                    var triggered by remember(comment.id) { mutableStateOf(false) }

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
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { viewingProfileUid = comment.userId }
                                ) {
                                    if (comment.avatarUrl.isNotBlank()) {
                                        RemoteUrlImage(
                                            url = comment.avatarUrl,
                                            contentDescription = comment.nickname,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        IdenticonAvatar(identiconId = comment.identiconId, size = 34.dp)
                                    }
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

                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomStart = if (isMine) 20.dp else 6.dp,
                                    bottomEnd = if (isMine) 6.dp else 20.dp
                                ),
                                color = bubbleBg,
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 20.dp,
                                            topEnd = 20.dp,
                                            bottomStart = if (isMine) 20.dp else 6.dp,
                                            bottomEnd = if (isMine) 6.dp else 20.dp
                                        )
                                    )
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            contextMenuComment = comment
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clickable { viewingProfileUid = comment.userId }
                                        ) {
                                            ColoredNicknameText(
                                                name = comment.nickname.ifBlank { comment.username.ifBlank { "LorMusic" } },
                                                colorStart = comment.nickColorStart,
                                                colorEnd = comment.nickColorEnd,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                defaultColor = bubbleTextColor
                                            )
                                            if (comment.badges.isNotEmpty()) {
                                                LorUserBadgesRow(badges = comment.badges, compact = true, centered = false, emblemSize = 13.dp)
                                            }
                                        }
                                        if (comment.createdAt > 0L) {
                                            Text(
                                                text = timeFmt.format(Date(comment.createdAt * 1000L)),
                                                fontSize = 10.sp,
                                                color = bubbleTextColor.copy(alpha = 0.62f)
                                            )
                                        }
                                    }

                                    // Reply quote block
                                    if (comment.replyToAuthor.isNotBlank() || comment.replyToText.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.background.copy(alpha = 0.35f))
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(colors.primary)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = comment.replyToAuthor.ifBlank { com.lormusic.app.model.lText("Ответ", "Reply", "Відповідь", "Antwort", "Odpowiedź") },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = comment.replyToText.ifBlank { com.lormusic.app.model.lText("Фото", "Photo", "Фото", "Foto", "Zdjęcie") },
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
                                        RemoteUrlImage(
                                            url = fullUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 220.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onOpenImage(listOf(fullUrl), 0) }
                                        )
                                    }

                                    if (comment.text.isNotBlank()) {
                                        val translated = translatedComments[comment.id]
                                        val showOrig = showOriginalIds[comment.id] == true
                                        Text(
                                            text = if (translated != null && !showOrig) translated else comment.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = bubbleTextColor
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
                                }
                            }
                        }
                    }
                }
            }
        }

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
                                Text(rt.text.ifBlank { com.lormusic.app.model.lText("Фото", "Photo", "Фото", "Foto", "Zdjęcie") }, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

            // 1:1 Lorraine-style bottom composer: separate round "+" bubble + glass pill with ↑ send button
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
                        .clickable(enabled = !sending) {
                            if (LorAccountManager.isLoggedIn) pickPhoto.launch("image/*")
                            else Toast.makeText(context, "Sign in to LorMusic", Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                }

                val pillShape = RoundedCornerShape(26.dp)
                val canSend = LorAccountManager.isLoggedIn && !sending && (input.isNotBlank() || attachedBytes != null)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .liquidGlassBubble(pillShape, haze, enableBlur, useLiquidGlass)
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                    Surface(
                        onClick = {
                            val txt = input.trim()
                            val ed = editingComment
                            if (ed != null) {
                                if (txt.isBlank()) return@Surface
                                sending = true
                                scope.launch {
                                    LorAccountManager.editNewsComment(ed.id, txt).onSuccess { newTxt ->
                                        comments = comments.map { if (it.id == ed.id) it.copy(text = newTxt) else it }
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
                            val rt = replyTarget
                            if (txt.isBlank() && img == null) return@Surface
                            sending = true
                            scope.launch {
                                LorAccountManager.postNewsComment(
                                    postId = entry.id,
                                    text = txt,
                                    replyToId = rt?.id.orEmpty(),
                                    replyToAuthor = rt?.nickname?.ifBlank { rt.username }.orEmpty(),
                                    replyToText = rt?.text.orEmpty(),
                                    imageBytes = img
                                ).onSuccess { created ->
                                    comments = comments + created
                                    input = ""
                                    replyTarget = null
                                    attachedBitmap = null
                                    attachedBytes = null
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
        } // end blurred content Box

        // Smooth animated long-press context menu overlay (Photo 5)
        AnimatedVisibility(
            visible = contextMenuComment != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(170))
        ) {
        val focused = contextMenuComment ?: lastMenuComment
        if (focused != null) {
            val isMine = LorAccountManager.currentUser?.id == focused.userId
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { contextMenuComment = null }
                    .padding(horizontal = 20.dp, vertical = 32.dp),
                contentAlignment = if (isMine) Alignment.BottomEnd else Alignment.BottomStart
            ) {
                Column(
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.86f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                            ) + slideInVertically(tween(220)) { it / 6 },
                            exit = scaleOut(targetScale = 0.9f, animationSpec = tween(150))
                        )
                        .padding(bottom = 84.dp)
                ) {
                    // Context menu card (Photo 5)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF1D1E22).copy(alpha = 0.94f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        tonalElevation = 10.dp,
                        modifier = Modifier.width(230.dp)
                    ) {
                        Column {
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
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            // Копировать
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("comment", focused.text))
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
                            if (isMine) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                // Редактировать
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingComment = focused
                                            replyTarget = null
                                            input = focused.text
                                            contextMenuComment = null
                                        }
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(betaText("Редактировать", "Edit", "Редагувати", "Bearbeiten", "Edytuj"), color = Color.White, fontSize = 15.sp)
                                    Icon(Icons.Filled.Edit, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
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

                    // Crisp unblurred focused message bubble (Photo 5)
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                ColoredNicknameText(
                                    name = focused.nickname.ifBlank { focused.username.ifBlank { "LorMusic" } },
                                    colorStart = focused.nickColorStart,
                                    colorEnd = focused.nickColorEnd,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    defaultColor = Color.White
                                )
                                if (focused.badges.isNotEmpty()) {
                                    LorUserBadgesRow(badges = focused.badges, compact = true, centered = false, emblemSize = 13.dp)
                                }
                                if (focused.createdAt > 0L) {
                                    Text(
                                        text = timeFmt.format(Date(focused.createdAt * 1000L)),
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            if (focused.text.isNotBlank()) {
                                Text(
                                    text = focused.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                        }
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
