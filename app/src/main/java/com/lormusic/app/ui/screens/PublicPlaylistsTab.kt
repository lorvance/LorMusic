package com.lormusic.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.lormusic.app.model.LocalStrings
import com.lormusic.app.model.Playlist
import com.lormusic.app.ui.components.LiquidWindow
import com.lormusic.app.ui.components.beneath
import com.lormusic.app.ui.components.backdrop.backdrops.layerBackdrop
import com.lormusic.app.ui.components.isLiquidGlassSupported
import com.kyant.backdrop.backdrops.layerBackdrop as playerLayerBackdrop
import com.lormusic.app.ui.components.rememberLiquidWindowState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.data.LorAccountManager
import com.lormusic.app.data.LorPublicPlaylist
import com.lormusic.app.data.SoundCloudRepository
import com.lormusic.app.data.YouTubeMusicRepository
import com.lormusic.app.model.PlaybackContext
import com.lormusic.app.model.PlaybackContextType
import com.lormusic.app.model.Song
import com.lormusic.app.model.betaText
import com.lormusic.app.ui.components.BlurredAlertDialog
import com.lormusic.app.ui.components.ColoredNicknameText
import com.lormusic.app.ui.components.IosBackChevron
import com.lormusic.app.ui.components.LocalBottomControlsHeight
import com.lormusic.app.ui.components.LorUserBadgesRow
import com.lormusic.app.ui.components.SongArtwork
import com.lormusic.app.ui.components.appBackdropSource
import com.lormusic.app.ui.components.liquidGlassBubble
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun YtPublicPlaylistsTab(
    currentSong: Song?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    downloadingSongIds: Set<String>,
    hazeState: HazeState,
    enableBlur: Boolean = true,
    useLiquidGlass: Boolean = false,
    onPlayQueue: (List<Song>, Int, Boolean, PlaybackContext?) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    var playlists by remember { mutableStateOf<List<LorPublicPlaylist>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectedPlaylist by remember { mutableStateOf<LorPublicPlaylist?>(null) }
    var lastSelectedPlaylist by remember { mutableStateOf<LorPublicPlaylist?>(null) }
    if (selectedPlaylist != null) lastSelectedPlaylist = selectedPlaylist
    var tappedCardBounds by remember { mutableStateOf<Rect?>(null) }
    val plWindow = rememberLiquidWindowState(selectedPlaylist != null)
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAddTrackDialog by remember { mutableStateOf(false) }
    var showUserSearch by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            loading = true
            val list = LorAccountManager.fetchPublicPlaylists()
            playlists = list
            selectedPlaylist = selectedPlaylist?.let { cur -> list.firstOrNull { it.id == cur.id } }
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    if (showUserSearch) {
        LorUserSearchDialog(
            onOpenUser = onOpenUserProfile,
            onDismiss = { showUserSearch = false }
        )
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        BlurredAlertDialog(
            onDismissRequest = { if (!busy) showCreateDialog = false },
            title = { Text(betaText("Новый публичный плейлист", "New public playlist", "Новий публічний плейлист", "Neue öffentliche Playlist", "Nowa publiczna playlista"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(betaText("Название", "Title", "Назва", "Titel", "Nazwa")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(betaText("Описание (необязательно)", "Description (optional)", "Опис (необов'язково)", "Beschreibung (optional)", "Opis (opcjonalnie)")) },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && name.isNotBlank(),
                    onClick = {
                        busy = true
                        scope.launch {
                            LorAccountManager.createPublicPlaylist(name, desc).onSuccess { created ->
                                playlists = listOf(created) + playlists
                                selectedPlaylist = created
                                showCreateDialog = false
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: com.lormusic.app.model.lText("Ошибка", "Error", "Помилка", "Fehler", "Błąd"), Toast.LENGTH_SHORT).show()
                            }
                            busy = false
                        }
                    }
                ) {
                    Text(betaText("Создать", "Create", "Створити", "Erstellen", "Utwórz"), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { showCreateDialog = false }) {
                    Text(betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"))
                }
            }
        )
    }

    if (showAddTrackDialog && selectedPlaylist != null) {
        val targetPl = selectedPlaylist!!
        var searchQuery by remember { mutableStateOf("") }
        var searchResults by remember { mutableStateOf<List<Song>>(emptyList()) }
        var searching by remember { mutableStateOf(false) }
        val searchHaze = remember { HazeState() }
        val searchModernBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
        val searchGlassBackdrops = remember(searchModernBackdrop) {
            val source = com.lormusic.app.ui.components.NtBackdropAdapter(searchModernBackdrop)
            io.github.ntvien.liquidglass.GlassBackdrops(source, source, samplesContent = true)
        }
        val searchAppBackdrop = com.lormusic.app.ui.components.backdrop.backdrops.rememberLayerBackdrop(onDraw = {
            drawRect(colors.background)
            drawContent()
        })

        LaunchedEffect(searchQuery) {
            val q = searchQuery.trim()
            if (q.length < 2) {
                searchResults = emptyList()
                return@LaunchedEffect
            }
            searching = true
            kotlinx.coroutines.delay(300)
            searchResults = withContext(Dispatchers.IO) {
                val yt = async { runCatching { YouTubeMusicRepository.searchYtMusic(q, 16) }.getOrDefault(emptyList()) }
                val sc = async { runCatching { SoundCloudRepository.searchSoundCloud(q, 12) }.getOrDefault(emptyList()) }
                val a = yt.await()
                val b = sc.await()
                val merged = mutableListOf<Song>()
                val maxLen = maxOf(a.size, b.size)
                for (i in 0 until maxLen) {
                    if (i < a.size) merged.add(a[i])
                    if (i < b.size) merged.add(b[i])
                }
                merged.distinctBy { it.id }
            }
            searching = false
        }

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showAddTrackDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            CompositionLocalProvider(
                io.github.ntvien.liquidglass.LocalGlassBackdrops provides searchGlassBackdrops,
                com.lormusic.app.ui.components.LocalModernBackdrop provides searchModernBackdrop,
                com.lormusic.app.ui.components.LocalAppBackdrop provides searchAppBackdrop,
                com.lormusic.app.ui.components.LocalAppHazeState provides searchHaze
            ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = colors.background
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .hazeSource(searchHaze)
                            .then(
                                if (useLiquidGlass && isLiquidGlassSupported()) {
                                    Modifier.layerBackdrop(searchAppBackdrop).playerLayerBackdrop(searchModernBackdrop)
                                } else Modifier
                            ),
                        contentPadding = PaddingValues(
                            top = statusBarTop + 132.dp,
                            bottom = 32.dp,
                            start = 16.dp,
                            end = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (searching) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                }
                            }
                        } else if (searchQuery.trim().length < 2) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Search, null, tint = colors.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(44.dp))
                                        Text(
                                            text = betaText(
                                                "Введите название трека или артиста",
                                                "Enter a song or artist name",
                                                "Введіть назву треку або виконавця",
                                                "Titel oder Künstler eingeben",
                                                "Wpisz tytuł utworu lub wykonawcę"
                                            ),
                                            color = colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        } else if (searchResults.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = betaText("Ничего не найдено", "Nothing found", "Нічого не знайдено", "Nichts gefunden", "Nic nie znaleziono"),
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(searchResults, key = { it.id }) { s ->
                                val already = targetPl.tracks.any { it.id == s.id }
                                val isThisPlaying = currentSong?.id == s.id && isPlaying
                                val isThisCurrent = currentSong?.id == s.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isThisCurrent) colors.primaryContainer.copy(alpha = 0.35f) else colors.surfaceContainerHigh)
                                        .clickable {
                                            // Tap track row to preview-play before adding!
                                            onPlayQueue(listOf(s), 0, false, null)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.size(48.dp)) {
                                        SongArtwork(
                                            seed = s.coverColorSeed,
                                            albumArtUri = s.albumArtUri,
                                            songUri = s.uri,
                                            cornerRadius = 11.dp,
                                            showEqualizerOverlay = isThisCurrent,
                                            isPlaying = isThisPlaying,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (isThisCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isThisCurrent) colors.primary else colors.onSurface,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${if (s.isRemoteSc || s.id.startsWith("sc_")) "SoundCloud" else "YouTube"} • ${s.artist}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    // Preview play button
                                    IconButton(
                                        onClick = {
                                            onPlayQueue(listOf(s), 0, false, null)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isThisPlaying) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = if (isThisCurrent) colors.primary else colors.onSurfaceVariant
                                        )
                                    }
                                    // Add to playlist button
                                    FilledTonalIconButton(
                                        enabled = !already,
                                        onClick = {
                                            scope.launch {
                                                LorAccountManager.addTrackToPublicPlaylist(targetPl.id, s).onSuccess { updated ->
                                                    selectedPlaylist = updated
                                                    playlists = playlists.map { if (it.id == updated.id) updated else it }
                                                    Toast.makeText(context, com.lormusic.app.model.lText("Добавлено: ${s.title}", "Added: ${s.title}", "Додано: ${s.title}", "Hinzugefügt: ${s.title}", "Dodano: ${s.title}"), Toast.LENGTH_SHORT).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(context, err.message ?: com.lormusic.app.model.lText("Ошибка", "Error", "Помилка", "Fehler", "Błąd"), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (already) Icons.Filled.Check else Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = if (already) colors.primary else colors.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating top bar with back + search field
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .liquidGlassBubble(CircleShape, searchHaze, enableBlur, useLiquidGlass)
                                    .clip(CircleShape)
                                    .clickable { showAddTrackDialog = false },
                                contentAlignment = Alignment.Center
                            ) {
                                IosBackChevron(color = colors.onSurface)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(horizontal = 10.dp)
                                    .height(44.dp)
                                    .liquidGlassBubble(RoundedCornerShape(22.dp), searchHaze, enableBlur, useLiquidGlass)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = betaText("Добавить трек", "Add track", "Додати трек", "Titel hinzufügen", "Dodaj utwór"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = colors.onSurface
                                )
                            }
                            Spacer(Modifier.size(44.dp))
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(betaText("Поиск песен (YouTube / SoundCloud)...", "Search songs (YouTube / SoundCloud)...", "Пошук пісень (YouTube / SoundCloud)...", "Songs suchen (YouTube / SoundCloud)...", "Szukaj utworów (YouTube / SoundCloud)...")) },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, null)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surfaceContainerHigh,
                                unfocusedContainerColor = colors.surfaceContainerHigh
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .beneath(plWindow)
                .background(colors.background)
                .hazeSource(hazeState)
                .appBackdropSource()
        ) {
            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (playlists.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(top = statusBarTop + 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Public, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(44.dp))
                    Text(
                        text = betaText("Публичных плейлистов пока нет", "No public playlists yet", "Публічних плейлистів поки немає", "Noch keine öffentlichen Playlists", "Brak publicznych playlist"),
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = statusBarTop + 76.dp,
                        bottom = LocalBottomControlsHeight.current + 20.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        var coverBounds by remember(pl.id) { mutableStateOf<Rect?>(null) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    tappedCardBounds = coverBounds
                                    selectedPlaylist = pl
                                }
                                .padding(bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .onGloballyPositioned { coverBounds = it.boundsInRoot() }
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(colors.surfaceContainerHigh)
                            ) {
                                if (pl.coverUrl.isNotBlank()) {
                                    RemoteUrlImage(
                                        url = pl.coverUrl,
                                        contentDescription = pl.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(colors.primaryContainer.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.QueueMusic, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(44.dp))
                                    }
                                }
                                if (pl.tracks.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            onPlayQueue(pl.tracks, 0, false, PlaybackContext(PlaybackContextType.PLAYLIST, pl.name))
                                        },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.56f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                            .size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = colors.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable { onOpenUserProfile(pl.ownerId) }
                                ) {
                                    ColoredNicknameText(
                                        name = pl.authorNickname,
                                        colorStart = pl.authorNickColorStart,
                                        colorEnd = pl.authorNickColorEnd,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (pl.authorBadges.isNotEmpty()) {
                                        LorUserBadgesRow(badges = pl.authorBadges, compact = true, centered = false, emblemSize = 13.dp)
                                    }
                                }
                                Text(
                                    text = "${pl.trackCount} ${betaText("треков", "tracks", "треків", "Titel", "utworów")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top header for grid
        if (selectedPlaylist == null) {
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
                        .liquidGlassBubble(CircleShape, hazeState, enableBlur, useLiquidGlass)
                        .clip(CircleShape)
                        .clickable { showUserSearch = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PersonSearch, null, tint = colors.onSurface)
                }
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .liquidGlassBubble(RoundedCornerShape(23.dp), hazeState, enableBlur, useLiquidGlass)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = betaText("Публичные плейлисты", "Public Playlists", "Публічні плейлисти", "Öffentliche Playlists", "Publiczne playlisty"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .liquidGlassBubble(CircleShape, hazeState, enableBlur, useLiquidGlass)
                        .clip(CircleShape)
                        .clickable {
                            if (LorAccountManager.isLoggedIn) {
                                showCreateDialog = true
                            } else {
                                Toast.makeText(context, "Sign in to LorMusic", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = colors.onSurface)
                }
            }
        }

        // 1:1 local-playlist LiquidWindow expanding from tapped card
        LiquidWindow(
            state = plWindow,
            open = selectedPlaylist != null,
            origin = tappedCardBounds,
            onBack = { selectedPlaylist = null },
            originCorner = 24.dp,
            cover = {
                val cov = (selectedPlaylist ?: lastSelectedPlaylist)?.coverUrl.orEmpty()
                val firstSong = (selectedPlaylist ?: lastSelectedPlaylist)?.tracks?.firstOrNull()
                if (cov.isNotBlank()) {
                    RemoteUrlImage(
                        url = cov,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                    )
                } else {
                    SongArtwork(
                        seed = (selectedPlaylist ?: lastSelectedPlaylist)?.id?.hashCode() ?: 0,
                        albumArtUri = firstSong?.albumArtUri,
                        songUri = firstSong?.uri,
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        ) {
            val active = selectedPlaylist ?: lastSelectedPlaylist ?: return@LiquidWindow
            val isOwner = LorAccountManager.currentUser?.id == active.ownerId
            var confirmDeletePublicPl by remember(active.id) { mutableStateOf(false) }
            var showEditPublicPl by remember(active.id) { mutableStateOf(false) }
            if (showEditPublicPl) {
                var editName by remember(active.id, showEditPublicPl) { mutableStateOf(active.name) }
                var editDesc by remember(active.id, showEditPublicPl) { mutableStateOf(active.description) }
                var savingEdit by remember { mutableStateOf(false) }
                BlurredAlertDialog(
                    onDismissRequest = { if (!savingEdit) showEditPublicPl = false },
                    title = {
                        Text(
                            betaText("Редактировать плейлист", "Edit playlist", "Редагувати плейлист", "Playlist bearbeiten", "Edytuj playlistę"),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = editName,
                                onValueChange = { if (it.length <= 60) editName = it },
                                label = { Text(betaText("Название", "Name", "Назва", "Name", "Nazwa")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = editDesc,
                                onValueChange = { if (it.length <= 240) editDesc = it },
                                label = { Text(betaText("Описание", "Description", "Опис", "Beschreibung", "Opis")) },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !savingEdit && editName.trim().isNotBlank(),
                            onClick = {
                                savingEdit = true
                                scope.launch {
                                    LorAccountManager.updatePublicPlaylist(active.id, editName.trim(), editDesc.trim())
                                        .onSuccess { updated ->
                                            selectedPlaylist = updated
                                            playlists = playlists.map { if (it.id == updated.id) updated else it }
                                            showEditPublicPl = false
                                        }
                                        .onFailure { err ->
                                            Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                                        }
                                    savingEdit = false
                                }
                            }
                        ) {
                            Text(betaText("Сохранить", "Save", "Зберегти", "Speichern", "Zapisz"), fontWeight = FontWeight.SemiBold)
                        }
                    },
                    dismissButton = {
                        TextButton(enabled = !savingEdit, onClick = { showEditPublicPl = false }) {
                            Text(betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"))
                        }
                    }
                )
            }
            if (confirmDeletePublicPl) {
                BlurredAlertDialog(
                    onDismissRequest = { confirmDeletePublicPl = false },
                    title = { Text(betaText("Удалить публичный плейлист?", "Delete public playlist?", "Видалити публічний плейлист?", "Öffentliche Playlist löschen?", "Usunąć publiczną playlistę?"), fontWeight = FontWeight.Bold) },
                    text = { Text(betaText("Плейлист «${active.name}» будет удалён для всех пользователей.", "Playlist \"${active.name}\" will be deleted for all users.", "Плейлист «${active.name}» буде видалено для всіх користувачів.", "Playlist „${active.name}“ wird für alle Benutzer gelöscht.", "Playlista „${active.name}” zostanie usunięta dla wszystkich użytkowników.")) },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmDeletePublicPl = false
                            scope.launch {
                                if (LorAccountManager.deletePublicPlaylist(active.id)) {
                                    playlists = playlists.filterNot { it.id == active.id }
                                    selectedPlaylist = null
                                }
                            }
                        }) {
                            Text(betaText("Удалить", "Delete", "Видалити", "Löschen", "Usuń"), color = colors.error, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDeletePublicPl = false }) {
                            Text(betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"))
                        }
                    }
                )
            }
            val strings = LocalStrings.current
            val detailHaze = remember { HazeState() }
            val detailListState = rememberLazyListState()
            val headerTitleAlpha by remember { derivedStateOf { com.lormusic.app.ui.components.albumTitleShown(detailListState) } }
            val contentBubbleModifier: @Composable (CornerBasedShape) -> Modifier = { shape ->
                Modifier.liquidGlassBubble(shape, null, enableBlur, false)
            }
            val asPlaylist = remember(active) {
                Playlist(
                    id = active.id,
                    name = active.name,
                    songs = active.tracks,
                    coverColorSeed = active.id.hashCode(),
                    isSystem = false
                )
            }
            val mixed = remember(active.tracks) { active.tracks.map { it.artist }.distinct().size > 1 }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = detailListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .hazeSource(detailHaze)
                        .hazeSource(hazeState)
                        .then(if (plWindow.settled) Modifier.appBackdropSource() else Modifier),
                    contentPadding = PaddingValues(bottom = LocalBottomControlsHeight.current + 20.dp)
                ) {
                    item(key = "album_hero") {
                        com.lormusic.app.ui.components.AlbumHero(
                            playlist = asPlaylist,
                            list = detailListState,
                            shuffleOn = false,
                            moving = plWindow.settled && active.tracks.isNotEmpty(),
                            buttonGlass = contentBubbleModifier,
                            onPlay = {
                                if (active.tracks.isNotEmpty()) {
                                    onPlayQueue(active.tracks, 0, false, PlaybackContext(PlaybackContextType.PLAYLIST, active.name))
                                }
                            },
                            onShuffle = {
                                if (active.tracks.isNotEmpty()) {
                                    onPlayQueue(active.tracks, 0, true, PlaybackContext(PlaybackContextType.PLAYLIST, active.name))
                                }
                            }
                        )
                    }

                    item(key = "pub_pl_author") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenUserProfile(active.ownerId) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            ) {
                                if (active.authorAvatarUrl.isNotBlank()) {
                                    RemoteUrlImage(
                                        url = active.authorAvatarUrl,
                                        contentDescription = active.authorNickname,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(30.dp).clip(CircleShape)
                                    )
                                } else {
                                    IdenticonAvatar(identiconId = active.authorIdenticonId, size = 30.dp)
                                }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        ColoredNicknameText(
                                            name = active.authorNickname,
                                            colorStart = active.authorNickColorStart,
                                            colorEnd = active.authorNickColorEnd,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (active.authorBadges.isNotEmpty()) {
                                            LorUserBadgesRow(badges = active.authorBadges, compact = true, centered = false, emblemSize = 14.dp)
                                        }
                                    }
                                    if (active.authorUsername.isNotBlank()) {
                                        Text("@${active.authorUsername}", fontSize = 11.sp, color = colors.onSurfaceVariant)
                                    }
                                }
                            }
                            if (active.description.isNotBlank()) {
                                Text(
                                    text = active.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (active.tracks.isEmpty()) {
                        item(key = "pub_pl_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = betaText("В этом плейлисте пока нет треков", "No tracks in this playlist yet", "У цьому плейлисті поки немає треків", "Noch keine Titel in dieser Playlist", "Brak utworów w tej playliście"),
                                        color = colors.onSurfaceVariant
                                    )
                                    if (isOwner) {
                                        Box(
                                            modifier = Modifier
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .then(contentBubbleModifier(RoundedCornerShape(22.dp)))
                                                .clickable { showAddTrackDialog = true }
                                                .padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.primary)
                                                Spacer(Modifier.width(6.dp))
                                                Text(betaText("Добавить трек", "Add track", "Додати трек", "Titel hinzufügen", "Dodaj utwór"), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(active.tracks, key = { idx, s -> "${s.id}_$idx" }) { idx, s ->
                            val isFav = favoriteIds.contains(s.id)
                            com.lormusic.app.ui.components.AlbumTrackRow(
                                number = idx + 1,
                                song = s,
                                showArtist = mixed,
                                current = currentSong?.id == s.id,
                                playing = isPlaying,
                                actions = buildList {
                                    add(
                                        com.lormusic.app.ui.components.AlbumAction(
                                            if (isFav) strings.removeFromFavorites else strings.addToFavorites,
                                            if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder
                                        ) { onToggleFavorite(s) }
                                    )
                                    add(
                                        com.lormusic.app.ui.components.AlbumAction(
                                            betaText("Скачать", "Download", "Завантажити", "Herunterladen", "Pobierz"),
                                            Icons.Filled.Download
                                        ) { onDownloadSong(s) }
                                    )
                                    add(
                                        com.lormusic.app.ui.components.AlbumAction(
                                            betaText("Ещё...", "More...", "Ще...", "Mehr...", "Więcej..."),
                                            Icons.Filled.MoreHoriz
                                        ) { onSongMoreClick(s) }
                                    )
                                    if (isOwner) {
                                        add(
                                            com.lormusic.app.ui.components.AlbumAction(
                                                strings.removeFromPlaylist,
                                                Icons.Filled.RemoveCircleOutline
                                            ) {
                                                scope.launch {
                                                    LorAccountManager.removeTrackFromPublicPlaylist(active.id, s.id).onSuccess { updated ->
                                                        selectedPlaylist = updated
                                                        playlists = playlists.map { if (it.id == updated.id) updated else it }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                },
                                onClick = {
                                    onPlayQueue(active.tracks, idx, false, PlaybackContext(PlaybackContextType.PLAYLIST, active.name))
                                }
                            )
                        }
                    }
                }

                // Detail floating header matching local PlaylistDetailContent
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
                            .liquidGlassBubble(CircleShape, detailHaze, enableBlur, useLiquidGlass)
                            .clip(CircleShape)
                            .clickable { selectedPlaylist = null },
                        contentAlignment = Alignment.Center
                    ) {
                        IosBackChevron(color = colors.onSurface)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 10.dp)
                            .graphicsLayer { alpha = headerTitleAlpha }
                            .height(46.dp)
                            .liquidGlassBubble(RoundedCornerShape(23.dp), detailHaze, enableBlur, useLiquidGlass)
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = active.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = colors.onSurface
                        )
                    }
                    if (isOwner) {
                        Row(
                            modifier = Modifier
                                .height(46.dp)
                                .liquidGlassBubble(RoundedCornerShape(23.dp), detailHaze, enableBlur, useLiquidGlass)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { showEditPublicPl = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { showAddTrackDialog = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.onSurface)
                            }
                            IconButton(
                                onClick = { confirmDeletePublicPl = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = colors.error)
                            }
                        }
                    } else {
                        Spacer(Modifier.size(46.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CraftPlaylistProgressDialog(
    seedSongs: List<Song>,
    onCrafted: (String, List<Song>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var progress by remember { mutableFloatStateOf(0.08f) }
    val statusLabel = betaText("Крафтим плейлист...", "Crafting playlist...", "Крафтимо плейлист...", "Erstelle Playlist...", "Tworzenie playlisty...")
    val fallbackYou = betaText("тебя", "you", "тебе", "dich", "Ciebie")
    val playlistPrefix = betaText("Плейлист для", "Playlist for", "Плейлист для", "Playlist für", "Playlista dla")

    LaunchedEffect(Unit) {
        val nick = LorAccountManager.currentUser?.displayName?.ifBlank { fallbackYou } ?: fallbackYou
        val playlistName = "$playlistPrefix \"$nick\""
        val crafted = withContext(Dispatchers.IO) {
            val result = mutableListOf<Song>()
            val seen = mutableSetOf<String>()
            val seeds = seedSongs.filter { !it.isLocal }.distinctBy { it.id }
            val artists = seeds.map { it.artist.trim() }
                .filter { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                .distinct()
                .shuffled()
                .take(5)
            val queries = if (artists.isNotEmpty()) {
                artists.map { "$it top songs" }
            } else {
                listOf("popular music hits", "chill electronic mix", "indie pop mix", "best tracks")
            }
            // Start with up to 6 recent/recommended favorites so taste matches immediately
            seeds.shuffled().take(6).forEach { s ->
                if (seen.add(s.id)) result.add(s)
            }
            queries.forEachIndexed { idx, q ->
                withContext(Dispatchers.Main) {
                    progress = (0.18f + 0.72f * ((idx + 1).toFloat() / queries.size)).coerceIn(0.1f, 0.92f)
                }
                val yt = runCatching { YouTubeMusicRepository.searchYtMusic(q, 8) }.getOrDefault(emptyList())
                val sc = runCatching { SoundCloudRepository.searchSoundCloud(q, 4) }.getOrDefault(emptyList())
                (yt + sc).shuffled().forEach { s ->
                    if (result.size < 25 && seen.add(s.id)) {
                        result.add(s)
                    }
                }
            }
            if (result.size < 25) {
                seeds.forEach { s ->
                    if (result.size < 25 && seen.add(s.id)) result.add(s)
                }
            }
            result.take(25)
        }
        progress = 1f
        kotlinx.coroutines.delay(220)
        onCrafted(playlistName, crafted)
    }

    BlurredAlertDialog(
        onDismissRequest = {},
        title = { Text(statusLabel, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = betaText(
                        "Подбираем 25 треков на основе твоих прослушиваний и рекомендаций...",
                        "Picking 25 tracks based on your listening history and recommendations...",
                        "Підбираємо 25 треків на основі твоїх прослуховувань і рекомендацій...",
                        "Wir wählen 25 Titel basierend auf deinem Hörverlauf...",
                        "Dobieramy 25 utworów na podstawie Twoich odsłuchań..."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        },
        confirmButton = {}
    )
}
