package com.lormusic.app.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.lormusic.app.model.LocalStrings
import com.lormusic.app.model.Song
import com.lormusic.app.model.betaText
import com.lormusic.app.ui.components.LocalBottomControlsHeight
import com.lormusic.app.ui.components.SongActionAnchor
import com.lormusic.app.ui.components.SongArtwork
import com.lormusic.app.ui.components.appBackdropSource
import com.lormusic.app.ui.components.formatDurationShort
import com.lormusic.app.ui.components.rememberSmoothFlingBehavior
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.roundToInt

@Composable
fun LocalSearchScreen(
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    hazeState: HazeState,
    enableBlur: Boolean,
    useLiquidGlass: Boolean,
    onPlaySong: (List<Song>, Int) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val strings = LocalStrings.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(songs, query) {
        val q = query.trim()
        if (q.isEmpty()) songs
        else songs.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .hazeSource(state = hazeState)
            .appBackdropSource()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = betaText(
                "Поиск локальных треков",
                "Search local tracks",
                "Пошук локальних треків",
                "Lokale Titel suchen",
                "Szukaj lokalnych utworów"
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colors.onBackground
        )
        Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = colors.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurface)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center) {
                            if (query.isEmpty()) {
                                Text(
                                    text = strings.ytSearchPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    }
                )
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = strings.clear)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            flingBehavior = rememberSmoothFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = LocalBottomControlsHeight.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = betaText(
                                "Локальные треки не найдены",
                                "No local tracks found",
                                "Локальні треки не знайдено",
                                "Keine lokalen Titel gefunden",
                                "Nie znaleziono lokalnych utworów"
                            ),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                itemsIndexed(filtered, key = { idx, s -> "loc_s_${s.id}_$idx" }) { idx, song ->
                    val isCurrent = currentSong?.id == song.id
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isCurrent) {
                            colors.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            colors.surfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                onPlaySong(filtered, idx)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SongArtwork(
                                seed = song.coverColorSeed,
                                albumArtUri = song.albumArtUri,
                                songUri = song.uri,
                                cornerRadius = 14.dp,
                                showEqualizerOverlay = isCurrent,
                                isPlaying = isCurrent && isPlaying,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) colors.primary else colors.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${song.artist} • ${formatDurationShort(song.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurface.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            var moreBounds by remember { mutableStateOf<IntRect?>(null) }
                            IconButton(
                                onClick = {
                                    SongActionAnchor.bounds = moreBounds
                                    onSongMoreClick(song)
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .onGloballyPositioned {
                                        val r = it.boundsInRoot()
                                        moreBounds = IntRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreHoriz,
                                    contentDescription = strings.more,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
