package com.lormusic.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.view.TextureView
import android.widget.ImageView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.data.LorFavTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer

/**
 * Trims any video longer than 30 seconds down to the first 30 seconds using native MediaExtractor + MediaMuxer.
 */
fun trimVideoTo30Seconds(context: Context, uri: Uri): ByteArray? {
    val maxUs = 30_000_000L
    val durationMs = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            mmr.release()
        }
    }.getOrDefault(0L)

    if (durationMs in 1..30_500L) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
        if (raw != null && raw.size <= 15_500_000) return raw
    }

    val outFile = File(context.cacheDir, "banner_trim_${System.currentTimeMillis()}.mp4")
    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    return try {
        extractor.setDataSource(context, uri, null)
        muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var videoTrackSrc = -1
        var videoTrackDst = -1
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("video/")) {
                videoTrackSrc = i
                videoTrackDst = muxer.addTrack(fmt)
                break
            }
        }
        if (videoTrackSrc < 0) return null
        extractor.selectTrack(videoTrackSrc)
        muxer.start()
        val buf = ByteBuffer.allocate(512 * 1024)
        val info = MediaCodec.BufferInfo()
        while (true) {
            info.offset = 0
            info.size = extractor.readSampleData(buf, 0)
            if (info.size < 0) break
            val pts = extractor.sampleTime
            if (pts > maxUs) break
            info.presentationTimeUs = pts
            info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
            muxer.writeSampleData(videoTrackDst, buf, info)
            extractor.advance()
        }
        muxer.stop()
        val bytes = outFile.readBytes()
        if (bytes.size <= 15_500_000) bytes else null
    } catch (_: Exception) {
        null
    } finally {
        runCatching { muxer?.release() }
        runCatching { extractor.release() }
        runCatching { outFile.delete() }
    }
}

@Composable
fun LorBannerMediaView(
    bannerUrl: String,
    localBitmap: Bitmap? = null,
    localMediaBytes: ByteArray? = null,
    localMediaExt: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lowerUrl = bannerUrl.lowercase()
    val isVideo = localMediaExt == "mp4" || (localMediaBytes == null && localBitmap == null && lowerUrl.endsWith(".mp4"))
    val isGif = localMediaExt == "gif" || (localMediaBytes == null && localBitmap == null && lowerUrl.endsWith(".gif"))

    when {
        localBitmap != null -> {
            Image(
                bitmap = localBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        isVideo -> {
            val videoUri by produceState<Uri?>(null, bannerUrl, localMediaBytes) {
                value = withContext(Dispatchers.IO) {
                    if (localMediaBytes != null) {
                        val f = File(context.cacheDir, "banner_local_${localMediaBytes.size}.mp4")
                        f.writeBytes(localMediaBytes)
                        Uri.fromFile(f)
                    } else if (bannerUrl.isNotBlank()) {
                        Uri.parse(bannerUrl)
                    } else null
                }
            }
            if (videoUri != null) {
                val player = remember(videoUri) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(videoUri!!))
                        repeatMode = Player.REPEAT_MODE_ONE
                        volume = 0f
                        videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                        playWhenReady = true
                        prepare()
                    }
                }
                DisposableEffect(player) {
                    onDispose { runCatching { player.release() } }
                }
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).also { tv -> player.setVideoTextureView(tv) }
                    },
                    update = { tv -> player.setVideoTextureView(tv) },
                    modifier = modifier
                )
            }
        }
        isGif -> {
            val gifFile by produceState<File?>(null, bannerUrl, localMediaBytes) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        val f = File(context.cacheDir, "banner_gif_${bannerUrl.hashCode()}_${localMediaBytes?.size ?: 0}.gif")
                        if (localMediaBytes != null) {
                            f.writeBytes(localMediaBytes)
                            f
                        } else if (bannerUrl.isNotBlank()) {
                            if (!f.exists() || f.length() == 0L) {
                                val conn = URL(bannerUrl).openConnection() as HttpURLConnection
                                conn.connectTimeout = 8000
                                conn.readTimeout = 15000
                                if (conn.responseCode in 200..299) {
                                    conn.inputStream.use { ins -> f.outputStream().use { ins.copyTo(it) } }
                                }
                                conn.disconnect()
                            }
                            if (f.exists() && f.length() > 0L) f else null
                        } else null
                    }.getOrNull()
                }
            }
            if (gifFile != null && Build.VERSION.SDK_INT >= 28) {
                AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
                    },
                    update = { iv ->
                        runCatching {
                            val src = ImageDecoder.createSource(gifFile!!)
                            val drawable = ImageDecoder.decodeDrawable(src)
                            iv.setImageDrawable(drawable)
                            if (drawable is AnimatedImageDrawable) drawable.start()
                        }
                    },
                    modifier = modifier
                )
            } else if (bannerUrl.isNotBlank()) {
                RemoteUrlImage(url = bannerUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
            }
        }
        bannerUrl.isNotBlank() -> {
            RemoteUrlImage(url = bannerUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
        }
    }
}

@Composable
fun ImageAreaCropDialog(
    sourceBitmap: Bitmap,
    isCircle: Boolean,
    aspectRatio: Float, // 1f for avatar, ~2.6f for banner
    onConfirm: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0A0D)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(com.lormusic.app.model.betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"), color = Color.White)
                    }
                    Text(
                        text = if (isCircle) {
                            com.lormusic.app.model.betaText("Область аватара", "Crop avatar", "Область аватара", "Avatar zuschneiden", "Przytnij awatar")
                        } else {
                            com.lormusic.app.model.betaText("Область баннера", "Crop banner", "Область банера", "Banner zuschneiden", "Przytnij baner")
                        },
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Button(
                        onClick = {
                            val outW = if (isCircle) 512 else 1040
                            val outH = (outW / aspectRatio).toInt().coerceAtLeast(120)
                            val bw = boxSize.width.toFloat().coerceAtLeast(1f)
                            val bh = boxSize.height.toFloat().coerceAtLeast(1f)
                            val frameW = bw * 0.86f
                            val frameH = (frameW / aspectRatio).coerceAtMost(bh * 0.72f)
                            val finalFrameW = frameH * aspectRatio
                            val frameLeft = (bw - finalFrameW) / 2f
                            val frameTop = (bh - frameH) / 2f

                            val imgW = sourceBitmap.width.toFloat()
                            val imgH = sourceBitmap.height.toFloat()
                            val baseScale = maxOf(finalFrameW / imgW, frameH / imgH)
                            val totalScale = baseScale * scale
                            val drawnW = imgW * totalScale
                            val drawnH = imgH * totalScale
                            val imgLeft = (bw - drawnW) / 2f + offset.x
                            val imgTop = (bh - drawnH) / 2f + offset.y

                            val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                            val canvas = AndroidCanvas(result)
                            val matrix = Matrix().apply {
                                val ratioX = outW / finalFrameW
                                val ratioY = outH / frameH
                                postScale(totalScale * ratioX, totalScale * ratioY)
                                postTranslate((imgLeft - frameLeft) * ratioX, (imgTop - frameTop) * ratioY)
                            }
                            canvas.drawBitmap(sourceBitmap, matrix, null)
                            onConfirm(result)
                        },
                        shape = CircleShape
                    ) {
                        Text(com.lormusic.app.model.betaText("Готово", "Done", "Готово", "Fertig", "Gotowe"), fontWeight = FontWeight.SemiBold)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { boxSize = it }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                offset += pan
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bw = boxSize.width.toFloat().coerceAtLeast(1f)
                    val bh = boxSize.height.toFloat().coerceAtLeast(1f)
                    val frameW = bw * 0.86f
                    val frameH = (frameW / aspectRatio).coerceAtMost(bh * 0.72f)
                    val finalFrameW = frameH * aspectRatio
                    val baseScale = maxOf(finalFrameW / sourceBitmap.width.toFloat(), frameH / sourceBitmap.height.toFloat())
                    val totalScale = baseScale * scale

                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val fitScale = minOf(bw / sourceBitmap.width.toFloat(), bh / sourceBitmap.height.toFloat())
                                val rel = if (fitScale > 0f) totalScale / fitScale else scale
                                scaleX = rel
                                scaleY = rel
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )

                    // Dimmed mask with transparent cutout
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    ) {
                        val cw = size.width
                        val ch = size.height
                        val fw = cw * 0.86f
                        val fh = (fw / aspectRatio).coerceAtMost(ch * 0.72f)
                        val realFw = fh * aspectRatio
                        val left = (cw - realFw) / 2f
                        val top = (ch - fh) / 2f

                        drawRect(Color.Black.copy(alpha = 0.62f))
                        if (isCircle) {
                            val r = minOf(realFw, fh) / 2f
                            drawCircle(
                                color = Color.Transparent,
                                radius = r,
                                center = Offset(cw / 2f, ch / 2f),
                                blendMode = BlendMode.Clear
                            )
                            drawCircle(
                                color = Color.White,
                                radius = r,
                                center = Offset(cw / 2f, ch / 2f),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        } else {
                            drawRoundRect(
                                color = Color.Transparent,
                                topLeft = Offset(left, top),
                                size = Size(realFw, fh),
                                cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                                blendMode = BlendMode.Clear
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(left, top),
                                size = Size(realFw, fh),
                                cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }

                Text(
                    text = com.lormusic.app.model.betaText(
                        "Передвигайте и масштабируйте двумя пальцами",
                        "Drag and pinch to zoom with two fingers",
                        "Пересувайте та масштабуйте двома пальцями",
                        "Mit zwei Fingern verschieben und zoomen",
                        "Przesuwaj i powiększaj dwoma palcami"
                    ),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
fun ProfileFavTrackPill(
    track: LorFavTrack,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.surfaceContainerHigh,
        modifier = modifier
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onPlayClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!track.albumArtUri.isNullOrBlank()) {
                    RemoteUrlImage(
                        url = track.albumArtUri,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Icon(Icons.Filled.MusicNote, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (track.artist.isNotBlank()) {
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = colors.primary,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (onRemoveClick != null) {
                IconButton(onClick = onRemoveClick, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Filled.Close, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
