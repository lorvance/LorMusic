package com.lormusic.app

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private data class GalleryMediaItem(
    val uri: Uri,
    val name: String,
    val dateAdded: Long = 0L,
    val isVideo: Boolean = false,
    val durationMs: Long = 0L
)

internal suspend fun decodeThumbnailBitmap(context: Context, uri: Uri, maxSide: Int = 256): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }

internal suspend fun encodeImageToDataUri(context: Context, uri: Uri, maxSide: Int = 1024): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching null
            val scale = minOf(1f, maxSide.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            val bmp = if (scale < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1), true)
                    .also { if (it !== raw) raw.recycle() }
            } else raw
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bmp.recycle()
            "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImagePicker(
    language: String,
    allowVideo: Boolean = false,
    close: () -> Unit,
    choose: (Uri, String) -> Unit
) {
    val context = LocalContext.current
    val permissions = remember(allowVideo) {
        when {
            Build.VERSION.SDK_INT >= 34 -> if (allowVideo) {
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            } else {
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            }
            Build.VERSION.SDK_INT >= 33 -> if (allowVideo) {
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
            } else {
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
            }
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    var granted by remember(allowVideo) {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= 33) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                    (allowVideo && ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED)
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        )
    }
    var reloadTick by remember { mutableIntStateOf(0) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res.values.any { it }
        reloadTick++
    }
    val systemPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) choose(uri, "media")
    }
    var mediaItems by remember { mutableStateOf(emptyList<GalleryMediaItem>()) }
    LaunchedEffect(granted, reloadTick, allowVideo) {
        if (!granted) return@LaunchedEffect
        mediaItems = withContext(Dispatchers.IO) {
            val combined = mutableListOf<GalleryMediaItem>()
            runCatching {
                val imgCol = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                context.contentResolver.query(imgCol, arrayOf("_id", "_display_name", "date_added"), null, null, "date_added DESC")?.use { cursor ->
                    var count = 0
                    while (cursor.moveToNext() && count < 180) {
                        combined.add(
                            GalleryMediaItem(
                                uri = ContentUris.withAppendedId(imgCol, cursor.getLong(0)),
                                name = cursor.getString(1).orEmpty().ifBlank { "photo.jpg" },
                                dateAdded = cursor.getLong(2),
                                isVideo = false
                            )
                        )
                        count++
                    }
                }
            }
            if (allowVideo) {
                runCatching {
                    val vidCol = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    context.contentResolver.query(vidCol, arrayOf("_id", "_display_name", "date_added", "duration"), null, null, "date_added DESC")?.use { cursor ->
                        var count = 0
                        while (cursor.moveToNext() && count < 100) {
                            combined.add(
                                GalleryMediaItem(
                                    uri = ContentUris.withAppendedId(vidCol, cursor.getLong(0)),
                                    name = cursor.getString(1).orEmpty().ifBlank { "video.mp4" },
                                    dateAdded = cursor.getLong(2),
                                    isVideo = true,
                                    durationMs = cursor.getLong(3).coerceAtLeast(0L)
                                )
                            )
                            count++
                        }
                    }
                }
            }
            combined.sortedByDescending { it.dateAdded }.take(220)
        }
    }

    val titleText = if (allowVideo) {
        when (language) {
            "ru" -> "Фото и видео"
            "kk" -> "Фото және видео"
            "uk" -> "Фото та відео"
            "de" -> "Fotos & Videos"
            "pl" -> "Zdjęcia i wideo"
            else -> "Photos & Videos"
        }
    } else {
        when (language) {
            "ru" -> "Фотографии"
            "kk" -> "Фотосуреттер"
            "uk" -> "Фотографії"
            "de" -> "Fotos"
            "pl" -> "Zdjęcia"
            else -> "Photos"
        }
    }
    val allowText = when (language) {
        "ru" -> "Разрешить доступ"
        "kk" -> "Рұқсат беру"
        "uk" -> "Дозволити доступ"
        "de" -> "Zugriff erlauben"
        "pl" -> "Zezwól na dostęp"
        else -> "Allow access"
    }
    val galleryText = when (language) {
        "ru" -> "Галерея"
        "kk" -> "Галерея"
        "uk" -> "Галерея"
        "de" -> "Galerie"
        "pl" -> "Galeria"
        else -> "Gallery"
    }
    val emptyText = if (allowVideo) {
        when (language) {
            "ru" -> "Медиафайлы не найдены"
            "kk" -> "Медиафайлдар табылмады"
            "uk" -> "Медіафайлів не знайдено"
            "de" -> "Keine Medien gefunden"
            "pl" -> "Nie znaleziono mediów"
            else -> "No media found"
        }
    } else {
        when (language) {
            "ru" -> "Фотографии не найдены"
            "kk" -> "Фотосуреттер табылмады"
            "uk" -> "Фотографій не знайдено"
            "de" -> "Keine Fotos gefunden"
            "pl" -> "Nie znaleziono zdjęć"
            else -> "No photos found"
        }
    }
    val systemMimes = remember(allowVideo) { if (allowVideo) arrayOf("image/*", "video/*") else arrayOf("image/*") }

    ModalBottomSheet(onDismissRequest = close) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .navigationBarsPadding()
                .padding(horizontal = 8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(titleText, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { systemPicker.launch(systemMimes) }) {
                    Text(galleryText)
                }
            }
            if (!granted) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { request.launch(permissions) }) {
                            Text(allowText)
                        }
                        TextButton(onClick = { systemPicker.launch(systemMimes) }) {
                            Text(galleryText)
                        }
                    }
                }
            } else if (mediaItems.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = { request.launch(permissions) }) {
                            Text(allowText)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                ) {
                    items(mediaItems, key = { it.uri.toString() }) { item ->
                        val thumbnail by produceState<Bitmap?>(null, item.uri) {
                            value = withContext(Dispatchers.IO) {
                                runCatching {
                                    if (Build.VERSION.SDK_INT >= 29) {
                                        context.contentResolver.loadThumbnail(item.uri, android.util.Size(256, 256), null)
                                    } else if (item.isVideo) {
                                        val mmr = android.media.MediaMetadataRetriever()
                                        try {
                                            mmr.setDataSource(context, item.uri)
                                            mmr.getFrameAtTime(0)
                                        } finally {
                                            runCatching { mmr.release() }
                                        }
                                    } else {
                                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                        context.contentResolver.openInputStream(item.uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                                    }
                                }.getOrNull()
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { choose(item.uri, item.name) },
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                thumbnail?.let {
                                    Image(it.asImageBitmap(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                                if (item.isVideo) {
                                    val totalSec = (item.durationMs / 1000L).coerceAtLeast(0L)
                                    val durStr = "%d:%02d".format(totalSec / 60L, totalSec % 60L)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.68f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(durStr, color = Color.White, fontSize = 10.sp)
                                    }
                                } else if (item.name.endsWith(".gif", ignoreCase = true)) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.68f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text("GIF", color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
