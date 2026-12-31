package com.lormusic.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import android.view.HapticFeedbackConstants
import com.lormusic.app.model.betaText
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.*

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lormusic.app.data.SoundCloudRepository
import com.lormusic.app.data.YouTubeMusicRepository
import kotlinx.coroutines.launch
import com.lormusic.app.model.LocalStrings
import com.lormusic.app.model.Playlist
import com.lormusic.app.model.Song

import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

internal object SongActionAnchor {
    var bounds: IntRect? = null
    var playerHaze: HazeState? = null
    var playerModernBackdrop: com.kyant.backdrop.backdrops.LayerBackdrop? = null
    var playerAppBackdrop: com.lormusic.app.ui.components.backdrop.Backdrop? = null
    var playerGlassBackdrops: io.github.ntvien.liquidglass.GlassBackdrops? = null
}

@Composable
fun SongRow(
    song: Song,
    isCurrentSong: Boolean = false,
    isPlaying: Boolean = false,
    isFavorite: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null
) {
    val view = LocalView.current
    val strings = LocalStrings.current
    val containerColor = if (isCurrentSong) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onClick()
            },
        color = containerColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SongArtwork(
                seed = song.coverColorSeed,
                albumArtUri = song.albumArtUri,
                songUri = song.uri,
                cornerRadius = 14.dp,
                showEqualizerOverlay = isCurrentSong,
                isPlaying = isCurrentSong && isPlaying,
                modifier = Modifier.size(50.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrentSong) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrentSong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 2000,
                        repeatDelayMillis = 2500,
                        velocity = 35.dp
                    )
                )
                Text(
                    text = "${song.artist} • ${song.album} • ${formatDurationShort(song.durationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onToggleFavorite != null) {
                IconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        onToggleFavorite()
                    }
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = strings.favorites,
                        tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    )
                }
            }
            if (onMoreClick != null) {
                var moreBounds by remember { mutableStateOf<IntRect?>(null) }
                IconButton(
                    onClick = {
                        SongActionAnchor.bounds = moreBounds
                        onMoreClick()
                    },
                    modifier = Modifier.onGloballyPositioned {
                        val r = it.boundsInRoot()
                        moreBounds = IntRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = strings.more,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsBottomSheet(
    song: Song,
    isFavorite: Boolean,
    isHidden: Boolean = false,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onCreateNewPlaylistWithSong: (String) -> Unit,
    onCreateUnifiedPlaylistWithSong: ((String) -> Unit)? = null,
    onOpenTagEditor: (() -> Unit)? = null,
    onDownloadSong: (() -> Unit)? = null,
    onToggleHidden: (() -> Unit)? = null,
    onDeleteFromDevice: (() -> Unit)? = null,
    onOpenArtistProfile: ((String) -> Unit)? = null,
    onOpenEqualizer: (() -> Unit)? = null,
    onOpenSpeedDialog: (() -> Unit)? = null,
    onSetAsProfileTrack: (() -> Unit)? = null
) {
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCustomShare by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    val strings = LocalStrings.current
    val context = LocalContext.current
    val ytShareUrl = remember(song) { YouTubeMusicRepository.getShareUrl(song) }
    val scShareUrl = remember(song) { SoundCloudRepository.getShareUrl(song) }
    val shareUrl = ytShareUrl ?: scShareUrl
    val isRemote = song.isRemoteYt || song.isRemoteSc || song.uri.startsWith("http") || song.uri.startsWith("yt://") || song.uri.startsWith("sc://")

    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val isPureMy = LocalPureMaterialYou.current
    val useGlass = LocalLiquidGlassEnabled.current && !isPureMy && isLiquidGlassSupported()
    val appHaze = LocalAppHazeState.current
    val appBlur = LocalAppBlurEnabled.current
    val neutralIcon = scheme.onSurface
    val dividerColor = scheme.outlineVariant.copy(alpha = 0.28f)
    val deleteRed = Color(0xFFE57373)

    val activeHaze = SongActionAnchor.playerHaze ?: appHaze
    val activeModernBackdrop = SongActionAnchor.playerModernBackdrop ?: LocalModernBackdrop.current
    val activeAppBackdrop = SongActionAnchor.playerAppBackdrop ?: LocalAppBackdrop.current
    val activeGlassBackdrops = SongActionAnchor.playerGlassBackdrops ?: io.github.ntvien.liquidglass.LocalGlassBackdrops.current
    val menuSurfaceMod = when {
        useGlass -> Modifier
            .liquidGlassBubble(
                shape = shape,
                hazeState = activeHaze,
                enableBlur = appBlur,
                isLiquidGlass = true
            )
        !isPureMy && appBlur && activeHaze != null -> Modifier
            .clip(shape)
            .hazeEffect(
                state = activeHaze,
                style = HazeStyle(
                    backgroundColor = scheme.surfaceContainerHigh,
                    blurRadius = 32.dp,
                    tint = HazeTint(scheme.surfaceContainerHigh.copy(alpha = 0.80f))
                )
            )
            .border(
                width = 1.dp,
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            )
        else -> Modifier
            .clip(shape)
            .background(scheme.surfaceContainerHigh, shape)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.30f), shape)
    }

    val density = LocalDensity.current
    val gap = with(density) { 8.dp.roundToPx() }
    val anchorRect = remember(song.id) { SongActionAnchor.bounds }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    var dismissRequested by remember { mutableStateOf(false) }
    val morphAnim = remember(song.id) { androidx.compose.animation.core.Animatable(0f) }

    val menuOffset = remember(containerSize, menuSize, anchorRect, gap) {
        if (containerSize.width == 0 || menuSize.width == 0) {
            IntOffset(0, 0)
        } else {
            val ref = anchorRect ?: IntRect(
                containerSize.width - gap * 6,
                containerSize.height / 3,
                containerSize.width - gap * 2,
                containerSize.height / 3 + gap * 4
            )
            val rightAligned = ref.center.x > containerSize.width / 2
            val candidateX = if (rightAligned) ref.right - menuSize.width else ref.left
            val x = candidateX.coerceIn(gap, (containerSize.width - menuSize.width - gap).coerceAtLeast(gap))
            val below = ref.bottom + gap
            val y = (if (below + menuSize.height <= containerSize.height - gap) below
                else ref.top - menuSize.height - gap)
                .coerceIn(gap, (containerSize.height - menuSize.height - gap).coerceAtLeast(gap))
            IntOffset(x, y)
        }
    }

    val morphScope = rememberCoroutineScope()
    fun triggerDismiss() {
        if (dismissRequested) return
        dismissRequested = true
        morphScope.launch {
            morphAnim.animateTo(0f, tween(durationMillis = 190))
            onDismiss()
        }
    }

    LaunchedEffect(menuSize.width > 0 && containerSize.width > 0) {
        if (menuSize.width > 0 && containerSize.width > 0 && !dismissRequested) {
            morphAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)
            )
        }
    }

    BackHandler(enabled = true) { triggerDismiss() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = { triggerDismiss() }
            )
    ) {
        val p = morphAnim.value.coerceIn(0f, 1.06f)
        val measured = menuSize.width > 0 && containerSize.width > 0
        val startRect = anchorRect ?: IntRect(
            (containerSize.width - gap * 6).coerceAtLeast(0),
            (containerSize.height / 3).coerceAtLeast(0),
            (containerSize.width - gap * 2).coerceAtLeast(40),
            (containerSize.height / 3 + gap * 4).coerceAtLeast(40)
        )
        val curX = if (showDeleteConfirm && measured) {
            ((containerSize.width - menuSize.width) / 2).coerceAtLeast(gap)
        } else if (measured) {
            (startRect.left + (menuOffset.x - startRect.left) * p).roundToInt()
        } else menuOffset.x
        val curY = if (showDeleteConfirm && measured) {
            ((containerSize.height - menuSize.height) / 2).coerceAtLeast(gap)
        } else if (measured) {
            (startRect.top + (menuOffset.y - startRect.top) * p).roundToInt()
        } else menuOffset.y
        val minScaleX = if (measured) (startRect.width.coerceAtLeast(36).toFloat() / menuSize.width.coerceAtLeast(1)).coerceIn(0.12f, 0.45f) else 0.15f
        val minScaleY = if (measured) (startRect.height.coerceAtLeast(36).toFloat() / menuSize.height.coerceAtLeast(1)).coerceIn(0.08f, 0.35f) else 0.10f
        val curScaleX = minScaleX + (1f - minScaleX) * p
        val curScaleY = minScaleY + (1f - minScaleY) * p
        val contentAlpha = ((p - 0.18f) / 0.72f).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .offset { IntOffset(curX, curY) }
                .onSizeChanged { menuSize = it }
                .graphicsLayer {
                    scaleX = curScaleX
                    scaleY = curScaleY
                    transformOrigin = TransformOrigin(0f, 0f)
                    alpha = if (measured) (p * 4f).coerceIn(0f, 1f) else 0f
                }
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                io.github.ntvien.liquidglass.LocalGlassBackdrops provides activeGlassBackdrops,
                LocalAppBackdrop provides activeAppBackdrop,
                LocalModernBackdrop provides activeModernBackdrop,
                LocalContentColor provides scheme.onSurface
            ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 286.dp, max = 330.dp)
                    .then(
                        if (useGlass) {
                            Modifier.liquidGlassBubble(
                                shape = shape,
                                hazeState = activeHaze,
                                enableBlur = appBlur,
                                isLiquidGlass = true
                            )
                        } else menuSurfaceMod
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = contentAlpha }
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    when {
                        showDeleteConfirm -> {
                            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                                Text(
                                    text = strings.deleteSongDialogTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = deleteRed
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "«${song.title}»: ${strings.deleteFromDeviceSubtitle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurface.copy(alpha = 0.80f)
                                )
                                Spacer(Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showDeleteConfirm = false },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.cancel)
                                    }
                                    Button(
                                        onClick = {
                                            onDeleteFromDevice?.invoke()
                                            onDismiss()
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = scheme.error,
                                            contentColor = scheme.onError
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.delete)
                                    }
                                }
                            }
                        }

                        showPlaylistPicker -> {
                            val pickerScope = androidx.compose.runtime.rememberCoroutineScope()
                            var myPublicPlaylists by remember { mutableStateOf<List<com.lormusic.app.data.LorPublicPlaylist>>(emptyList()) }
                            var loadingPublicPl by remember { mutableStateOf(false) }
                            androidx.compose.runtime.LaunchedEffect(showPlaylistPicker) {
                                val uid = com.lormusic.app.data.LorAccountManager.currentUser?.id.orEmpty()
                                if (com.lormusic.app.data.LorAccountManager.isLoggedIn && uid.isNotBlank()) {
                                    loadingPublicPl = true
                                    myPublicPlaylists = com.lormusic.app.data.LorAccountManager.fetchPublicPlaylists(ownerId = uid)
                                    loadingPublicPl = false
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { showPlaylistPicker = false }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Filled.ArrowBack, contentDescription = strings.back, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.selectPlaylist,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface
                                )
                            }
                            HorizontalDivider(color = dividerColor, modifier = Modifier.padding(vertical = 4.dp))
                            var createAsUnified by remember { mutableStateOf(song.isRemoteYt || song.isRemoteSc) }
                            val availablePlaylists = remember(playlists) {
                                val unifiedFav = playlists.find { it.id == "sys_unified_favorites" }
                                val others = playlists.filter { !it.isSystem }
                                if (unifiedFav != null) listOf(unifiedFav) + others else others
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                availablePlaylists.take(12).forEach { pl ->
                                    val isUniFav = pl.id == "sys_unified_favorites"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onAddToPlaylist(pl.id)
                                                onDismiss()
                                            }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (isUniFav) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = neutralIcon, modifier = Modifier.size(22.dp))
                                        } else {
                                            SongArtwork(seed = pl.coverColorSeed, cornerRadius = 8.dp, modifier = Modifier.size(32.dp))
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (isUniFav) strings.unifiedFavorites else pl.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${pl.songs.size} ${strings.tracksCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (myPublicPlaylists.isNotEmpty() || loadingPublicPl) {
                                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                                    Text(
                                        text = com.lormusic.app.model.betaText(
                                            "Публичные плейлисты",
                                            "Public playlists",
                                            "Публічні плейлисти",
                                            "Öffentliche Playlists",
                                            "Publiczne playlisty"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.primary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                    )
                                    val onlineOnlyPubMsg = com.lormusic.app.model.betaText(
                                        "В публичные плейлисты можно добавлять онлайн-треки (YT / SC)",
                                        "Only online tracks (YT / SC) can be added to public playlists",
                                        "До публічних плейлистів можна додавати онлайн-треки (YT / SC)",
                                        "Nur Online-Titel (YT / SC) können hinzugefügt werden",
                                        "Tylko utwory online (YT / SC) można dodać"
                                    )
                                    val addedToPubPrefix = com.lormusic.app.model.betaText(
                                        "Добавлено в",
                                        "Added to",
                                        "Додано до",
                                        "Hinzugefügt zu",
                                        "Dodano do"
                                    )
                                    myPublicPlaylists.take(10).forEach { ppl ->
                                        val alreadyIn = ppl.tracks.any { it.id == song.id }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (!isRemote) {
                                                        android.widget.Toast.makeText(
                                                            context,
                                                            onlineOnlyPubMsg,
                                                            android.widget.Toast.LENGTH_SHORT
                                                        ).show()
                                                    } else {
                                                        pickerScope.launch {
                                                            com.lormusic.app.data.LorAccountManager.addTrackToPublicPlaylist(ppl.id, song)
                                                                .onSuccess {
                                                                    android.widget.Toast.makeText(
                                                                        context,
                                                                        "$addedToPubPrefix «${ppl.name}»",
                                                                        android.widget.Toast.LENGTH_SHORT
                                                                    ).show()
                                                                    onDismiss()
                                                                }
                                                                .onFailure { err ->
                                                                    android.widget.Toast.makeText(
                                                                        context,
                                                                        err.message ?: "Error",
                                                                        android.widget.Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(scheme.primary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.Public, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = ppl.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = scheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${ppl.tracks.size} ${strings.tracksCount}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = scheme.onSurfaceVariant
                                                )
                                            }
                                            if (alreadyIn) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newPlaylistName,
                                    onValueChange = { newPlaylistName = it },
                                    placeholder = { Text(if (createAsUnified) strings.unifiedPlaylist else strings.newPlaylistPlaceholder, maxLines = 1) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalIconButton(
                                    enabled = newPlaylistName.isNotBlank(),
                                    onClick = {
                                        if (createAsUnified && onCreateUnifiedPlaylistWithSong != null) {
                                            onCreateUnifiedPlaylistWithSong(newPlaylistName.trim())
                                        } else {
                                            onCreateNewPlaylistWithSong(newPlaylistName.trim())
                                        }
                                        onDismiss()
                                    }
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = strings.create)
                                }
                            }
                        }

                        else -> {
                            val isInUnifiedFav = playlists.find { it.id == "sys_unified_favorites" }
                                ?.songs?.any { it.id == song.id } == true
                            val quickItems = listOf(
                                Triple(Icons.Outlined.QueuePlayNext, strings.betaText("songQueue"), { onPlayNext(); onDismiss() }),
                                Triple(Icons.AutoMirrored.Filled.PlaylistAdd, strings.betaText("songPlaylist"), { showPlaylistPicker = true }),
                                Triple(
                                    if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    strings.betaText(if (isFavorite) "songUnlike" else "songLike"),
                                    { onToggleFavorite(); onDismiss() }
                                ),
                                Triple(
                                    Icons.Outlined.AutoAwesome,
                                    strings.betaText(if (isInUnifiedFav) "songUnifiedRemove" else "songUnified"),
                                    { onAddToPlaylist("sys_unified_favorites"); onDismiss() }
                                )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Top
                            ) {
                                quickItems.forEach { (icon, label, action) ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(onClick = action)
                                            .padding(vertical = 8.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (icon == Icons.Filled.Favorite) scheme.primary else neutralIcon,
                                            modifier = Modifier.size(23.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurface.copy(alpha = 0.85f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = dividerColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )

                            @Composable
                            fun PopupMenuRow(
                                icon: ImageVector,
                                label: String,
                                tint: Color = neutralIcon,
                                onClick: () -> Unit
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onClick)
                                        .padding(horizontal = 18.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = tint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (onSetAsProfileTrack != null && com.lormusic.app.data.LorAccountManager.isLoggedIn) {
                                PopupMenuRow(
                                    Icons.Outlined.PersonPin,
                                    com.lormusic.app.model.betaText("Добавить в профиль", "Add to profile", "Додати в профіль", "Zum Profil hinzufügen", "Dodaj do profilu")
                                ) {
                                    onSetAsProfileTrack()
                                    onDismiss()
                                }
                            }
                            if (onOpenTagEditor != null) {
                                PopupMenuRow(Icons.Outlined.Edit, strings.editTagsAndCover) {
                                    onDismiss()
                                    onOpenTagEditor()
                                }
                            }
                            if (onToggleHidden != null) {
                                PopupMenuRow(
                                    if (isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    if (isHidden) strings.unhideFromStream else strings.hideFromStream
                                ) {
                                    onToggleHidden()
                                    onDismiss()
                                }
                            }
                            if (onOpenEqualizer != null) {
                                PopupMenuRow(Icons.Outlined.GraphicEq, strings.equalizerTitle) {
                                    onDismiss()
                                    onOpenEqualizer()
                                }
                            }
                            if (onOpenSpeedDialog != null) {
                                PopupMenuRow(Icons.Outlined.Speed, strings.playbackSpeedTitle) {
                                    onDismiss()
                                    onOpenSpeedDialog()
                                }
                            }
                            if (onDownloadSong != null && isRemote) {
                                PopupMenuRow(Icons.Outlined.Download, strings.downloadToPhone) {
                                    onDownloadSong()
                                    onDismiss()
                                }
                            }
                            PopupMenuRow(com.lormusic.app.ui.components.LorIcons.Share, strings.shareSong) {
                                showCustomShare = true
                            }
                            if (onDeleteFromDevice != null && !isRemote) {
                                PopupMenuRow(Icons.Outlined.DeleteOutline, strings.deleteFromDevice, tint = deleteRed) {
                                    showDeleteConfirm = true
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
    if (showCustomShare) {
        LorShareBottomSheet(
            target = LorShareTarget.Track(song, shareUrl),
            onDismiss = {
                showCustomShare = false
                onDismiss()
            }
        )
    }
}

@Composable
private fun SongActionCard(color: Color, outline: Color, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = color,
        border = androidx.compose.foundation.BorderStroke(1.dp, outline), modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

@Composable
private fun SongActionDivider(color: Color) {
    HorizontalDivider(Modifier.padding(start = 64.dp, end = 18.dp), color = color)
}

@Composable
private fun SongActionRow(title: String, subtitle: String? = null, icon: ImageVector,
    tint: Color, chevron: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp)
        .padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(26.dp), tint = tint)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge,
                color = if (icon == Icons.Outlined.Delete) tint else LocalContentColor.current)
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (chevron) {
            Spacer(Modifier.width(10.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(24.dp), tint = tint.copy(alpha = .65f))
        }
    }
}

fun formatDurationShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
