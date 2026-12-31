package com.lormusic.app.ui.components

import android.app.DownloadManager
import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.model.betaText
import kotlinx.coroutines.delay

data class LorMediaItem(
    val url: String,
    val isVideo: Boolean,
    val senderName: String
)

@Composable
fun IosMediaGalleryDialog(
    items: List<LorMediaItem>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    if (items.isEmpty()) {
        onDismiss()
        return
    }
    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })
    val context = LocalContext.current
    var showChrome by remember { mutableStateOf(true) }
    var isCurrentZoomed by remember { mutableStateOf(false) }

    val currentItem = items.getOrElse(pagerState.currentPage) { items.first() }
    val dlPrefix = betaText("Скачивание", "Downloading", "Завантаження", "Wird heruntergeladen", "Pobieranie")

    LaunchedEffect(pagerState.currentPage) {
        isCurrentZoomed = false
    }

    fun downloadMedia(item: LorMediaItem) {
        runCatching {
            val defaultExt = if (item.isVideo) "mp4" else "jpg"
            val fName = item.url.substringAfterLast('/').substringBefore('?').ifBlank {
                "lormusic_${System.currentTimeMillis()}.$defaultExt"
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(item.url))
                .setTitle(fName)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fName)
            dm.enqueue(req)
            Toast.makeText(context, "$dlPrefix: $fName", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, it.message ?: "Error", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentZoomed,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val media = items[page]
                val isPageActive = pagerState.currentPage == page
                if (media.isVideo) {
                    IosZoomableVideoPage(
                        url = media.url,
                        isActive = isPageActive,
                        showChrome = showChrome,
                        onToggleChrome = { showChrome = !showChrome },
                        onZoomChanged = { zoomed ->
                            if (isPageActive) isCurrentZoomed = zoomed
                        }
                    )
                } else {
                    IosZoomablePhotoPage(
                        url = media.url,
                        onToggleChrome = { showChrome = !showChrome },
                        onZoomChanged = { zoomed ->
                            if (isPageActive) isCurrentZoomed = zoomed
                        }
                    )
                }
            }

            // iOS frosted top bar: Back arrow + Sender nickname + counter + Download
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(220)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color(0xFF1C1C1E).copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                IosBackChevron(color = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF1C1C1E).copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = currentItem.senderName.ifBlank { "LorMusic" },
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (items.size > 1) {
                                    Text(
                                        text = "${pagerState.currentPage + 1} / ${items.size}",
                                        color = Color.White.copy(alpha = 0.68f),
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { downloadMedia(currentItem) },
                            shape = CircleShape,
                            color = Color(0xFF1C1C1E).copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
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
private fun IosZoomablePhotoPage(
    url: String,
    onToggleChrome: () -> Unit,
    onZoomChanged: (Boolean) -> Unit
) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.05f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(url) {
                detectTapGestures(
                    onTap = { onToggleChrome() },
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(url, containerSize) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        if (pressedCount >= 2 || scale > 1.02f) {
                            val newScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                            if (newScale <= 1.02f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                val maxX = (containerSize.width * (newScale - 1f)) / 2f
                                val maxY = (containerSize.height * (newScale - 1f)) / 2f
                                scale = newScale
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            }
                            if (pressedCount >= 2 || scale > 1.02f) {
                                event.changes.forEach { if (it.pressed) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        RemoteUrlImage(
            url = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

@Composable
private fun IosZoomableVideoPage(
    url: String,
    isActive: Boolean,
    showChrome: Boolean,
    onToggleChrome: () -> Unit,
    onZoomChanged: (Boolean) -> Unit
) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    var mediaPlayer by remember(url) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(url) { mutableStateOf(false) }
    var isPlaying by remember(url) { mutableStateOf(false) }
    var isBuffering by remember(url) { mutableStateOf(true) }
    var isMuted by remember(url) { mutableStateOf(false) }
    var currentPosMs by remember(url) { mutableLongStateOf(0L) }
    var totalDurMs by remember(url) { mutableLongStateOf(1L) }
    var isScrubbing by remember(url) { mutableStateOf(false) }
    var scrubFraction by remember(url) { mutableFloatStateOf(0f) }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.05f)
    }

    // Pause video automatically if user swipes to another page
    LaunchedEffect(isActive, isPrepared) {
        val mp = mediaPlayer ?: return@LaunchedEffect
        if (!isActive && isPrepared) {
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    isPlaying = false
                }
            }
        }
    }

    // Auto-hide controls after 3.2s while playing
    LaunchedEffect(showChrome, isPlaying, isScrubbing) {
        if (showChrome && isPlaying && !isScrubbing) {
            delay(3200)
            if (isPlaying && !isScrubbing) {
                onToggleChrome()
            }
        }
    }

    // Progress poll
    LaunchedEffect(mediaPlayer, isPrepared, isScrubbing) {
        while (true) {
            val mp = mediaPlayer
            if (mp != null && isPrepared && !isScrubbing) {
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                if (dur > 0L) totalDurMs = dur
                currentPosMs = pos.coerceIn(0L, totalDurMs.coerceAtLeast(1L))
                isPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
            }
            delay(180)
        }
    }

    DisposableEffect(url) {
        onDispose {
            runCatching { mediaPlayer?.stop() }
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
        }
    }

    fun fmtTime(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(0L)
        return "%d:%02d".format(sec / 60L, sec % 60L)
    }

    fun applyAspectTransform(tv: TextureView, vw: Int, vh: Int) {
        if (vw <= 0 || vh <= 0 || tv.width <= 0 || tv.height <= 0) return
        val viewW = tv.width.toFloat()
        val viewH = tv.height.toFloat()
        val videoRatio = vw.toFloat() / vh.toFloat()
        val viewRatio = viewW / viewH
        val sx: Float
        val sy: Float
        if (videoRatio > viewRatio) {
            sx = 1f
            sy = viewRatio / videoRatio
        } else {
            sx = videoRatio / viewRatio
            sy = 1f
        }
        val m = Matrix()
        m.setScale(sx, sy, viewW / 2f, viewH / 2f)
        tv.setTransform(m)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(url) {
                detectTapGestures(
                    onTap = { onToggleChrome() },
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                        }
                    }
                )
            }
            .pointerInput(url, containerSize) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        if (pressedCount >= 2 || scale > 1.02f) {
                            val newScale = (scale * zoomChange).coerceIn(1f, 4.0f)
                            if (newScale <= 1.02f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                val maxX = (containerSize.width * (newScale - 1f)) / 2f
                                val maxY = (containerSize.height * (newScale - 1f)) / 2f
                                scale = newScale
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            }
                            if (pressedCount >= 2 || scale > 1.02f) {
                                event.changes.forEach { if (it.pressed) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            val surface = Surface(st)
                            val mp = MediaPlayer()
                            mediaPlayer = mp
                            runCatching {
                                mp.setDataSource(ctx, Uri.parse(url))
                                mp.setSurface(surface)
                                mp.setOnPreparedListener { player ->
                                    isPrepared = true
                                    isBuffering = false
                                    totalDurMs = player.duration.toLong().coerceAtLeast(1L)
                                    applyAspectTransform(this@apply, player.videoWidth, player.videoHeight)
                                    if (isMuted) player.setVolume(0f, 0f) else player.setVolume(1f, 1f)
                                    if (isActive) {
                                        player.start()
                                        isPlaying = true
                                    }
                                }
                                mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                    applyAspectTransform(this@apply, vw, vh)
                                }
                                mp.setOnCompletionListener {
                                    isPlaying = false
                                }
                                mp.setOnErrorListener { _, _, _ ->
                                    isBuffering = false
                                    isPlaying = false
                                    true
                                }
                                mp.prepareAsync()
                            }.onFailure {
                                isBuffering = false
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                            mediaPlayer?.let { mp ->
                                if (isPrepared) applyAspectTransform(this@apply, mp.videoWidth, mp.videoHeight)
                            }
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            runCatching { mediaPlayer?.stop() }
                            runCatching { mediaPlayer?.release() }
                            mediaPlayer = null
                            isPrepared = false
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )

        if (isBuffering) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.align(Alignment.Center).size(38.dp)
            )
        }

        // iOS AVPlayer center + bottom frosted glass controls
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Center iOS controls: -10s, Play/Pause, +10s
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            val mp = mediaPlayer ?: return@Surface
                            if (isPrepared) {
                                val next = (currentPosMs - 10_000L).coerceAtLeast(0L)
                                runCatching { mp.seekTo(next.toInt()) }
                                currentPosMs = next
                            }
                        },
                        shape = CircleShape,
                        color = Color(0xFF1C1C1E).copy(alpha = 0.62f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Replay10, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }

                    Surface(
                        onClick = {
                            val mp = mediaPlayer ?: return@Surface
                            if (isPrepared) {
                                if (isPlaying) {
                                    runCatching { mp.pause() }
                                    isPlaying = false
                                } else {
                                    runCatching { mp.start() }
                                    isPlaying = true
                                }
                            }
                        },
                        shape = CircleShape,
                        color = Color(0xFF1C1C1E).copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.size(66.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            val mp = mediaPlayer ?: return@Surface
                            if (isPrepared) {
                                val next = (currentPosMs + 10_000L).coerceAtMost(totalDurMs)
                                runCatching { mp.seekTo(next.toInt()) }
                                currentPosMs = next
                            }
                        },
                        shape = CircleShape,
                        color = Color(0xFF1C1C1E).copy(alpha = 0.62f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Forward10, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                }

                // Bottom iOS floating glass scrub pill
                val progress = if (isScrubbing) scrubFraction else (currentPosMs.toFloat() / totalDurMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                val shownMs = (progress * totalDurMs).toLong()
                val remainingMs = (totalDurMs - shownMs).coerceAtLeast(0L)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF1C1C1E).copy(alpha = 0.74f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                mediaPlayer?.let { mp ->
                                    if (isPrepared) {
                                        if (isMuted) mp.setVolume(0f, 0f) else mp.setVolume(1f, 1f)
                                    }
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Slider(
                                value = progress,
                                onValueChange = { frac ->
                                    isScrubbing = true
                                    scrubFraction = frac.coerceIn(0f, 1f)
                                },
                                onValueChangeFinished = {
                                    val target = (scrubFraction * totalDurMs).toLong().coerceIn(0L, totalDurMs)
                                    if (isPrepared) {
                                        runCatching { mediaPlayer?.seekTo(target.toInt()) }
                                    }
                                    currentPosMs = target
                                    isScrubbing = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier.fillMaxWidth().height(26.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = fmtTime(shownMs),
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "-${fmtTime(remainingMs)}",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
