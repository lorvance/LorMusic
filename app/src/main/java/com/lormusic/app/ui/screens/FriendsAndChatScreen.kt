package com.lormusic.app.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.util.Base64
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.draw.blur
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.lormusic.app.R
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.data.*
import com.lormusic.app.model.Song
import com.lormusic.app.model.betaText
import com.lormusic.app.ui.components.*
import com.lormusic.app.ui.components.backdrop.backdrops.layerBackdrop
import com.lormusic.app.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as playerLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FriendsScreen(
    enableBlur: Boolean,
    useLiquidGlass: Boolean,
    onOpenUserProfile: (String) -> Unit,
    onPlaySharedTrack: (Song) -> Unit,
    onOpenSharedArtist: (String) -> Unit,
    onClose: () -> Unit,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onOpenPlayer: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val haze = remember { HazeState() }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    var bundle by remember { mutableStateOf(LorFriendsBundle()) }
    var loading by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Friends, 1 = Requests
    var activeChatPeer by remember { mutableStateOf<LorFriendUser?>(null) }
    var showUserSearch by remember { mutableStateOf(false) }
    var viewingProfileUid by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch {
            loading = true
            bundle = LorSocialManager.fetchFriends()
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    val modernBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val glassBackdrops = remember(modernBackdrop) {
        val src = NtBackdropAdapter(modernBackdrop)
        io.github.ntvien.liquidglass.GlassBackdrops(src, src, samplesContent = true)
    }
    val appBackdrop = rememberLayerBackdrop(onDraw = {
        drawRect(colors.background)
        drawContent()
    })

    Box(modifier = Modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = activeChatPeer,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(260)) { it } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(240)) { it } + fadeOut(tween(180)))
            }
        },
        label = "friendChatTransition"
    ) { curPeer ->
    if (curPeer != null) {
        FriendChatScreen(
            peer = curPeer,
            enableBlur = enableBlur,
            useLiquidGlass = useLiquidGlass,
            onOpenProfile = { viewingProfileUid = curPeer.id },
            onPlaySharedTrack = onPlaySharedTrack,
            onOpenSharedArtist = onOpenSharedArtist,
            onClose = {
                activeChatPeer = null
                reload()
            },
            currentSong = currentSong,
            isPlaying = isPlaying,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onOpenPlayer = onOpenPlayer
        )
    } else {
    CompositionLocalProvider(
        io.github.ntvien.liquidglass.LocalGlassBackdrops provides glassBackdrops,
        LocalModernBackdrop provides modernBackdrop,
        LocalAppBackdrop provides appBackdrop,
        LocalAppHazeState provides haze
    ) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(haze)
                    .then(
                        if (useLiquidGlass && isLiquidGlassSupported()) {
                            Modifier.layerBackdrop(appBackdrop).playerLayerBackdrop(modernBackdrop)
                        } else Modifier
                    ),
                contentPadding = PaddingValues(
                    top = statusTop + 126.dp,
                    bottom = 32.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp)
                        }
                    }
                } else if (selectedTab == 0) {
                    if (bundle.friends.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.PeopleOutline, null, tint = colors.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(48.dp))
                                Text(
                                    text = betaText("У вас пока нет друзей", "No friends yet", "У вас поки немає друзів", "Noch keine Freunde", "Nie masz jeszcze znajomych"),
                                    color = colors.onSurfaceVariant
                                )
                                FilledTonalButton(onClick = { showUserSearch = true }) {
                                    Icon(Icons.Filled.PersonSearch, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(betaText("Найти пользователей", "Find users", "Знайти користувачів", "Nutzer suchen", "Szukaj użytkowników"))
                                }
                            }
                        }
                    } else {
                        items(bundle.friends, key = { it.id }) { friend ->
                            Surface(
                                onClick = { activeChatPeer = friend },
                                shape = RoundedCornerShape(20.dp),
                                color = colors.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { viewingProfileUid = friend.id }
                                    ) {
                                        if (friend.avatarUrl.isNotBlank()) {
                                            RemoteUrlImage(
                                                url = friend.avatarUrl,
                                                contentDescription = friend.nickname,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        } else {
                                            IdenticonAvatar(identiconId = friend.identiconId, size = 48.dp)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            ColoredNicknameText(
                                                name = friend.nickname,
                                                colorStart = friend.nickColorStart,
                                                colorMid = friend.nickColorMid,
                                                colorEnd = friend.nickColorEnd,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (friend.badges.isNotEmpty()) {
                                                LorUserBadgesRow(badges = friend.badges, compact = true, centered = false, emblemSize = 13.dp)
                                            }
                                        }
                                        val localizedLastMsg = when (friend.lastMessage.trim()) {
                                            "🎵 Трек", "Трек" -> betaText("🎵 Трек", "🎵 Track", "🎵 Трек", "🎵 Titel", "🎵 Utwór")
                                            "👤 Артист", "Артист" -> betaText("👤 Артист", "👤 Artist", "👤 Виконавець", "👤 Künstler", "👤 Wykonawca")
                                            "📷 Фото", "Фото" -> betaText("📷 Фото", "📷 Photo", "📷 Фото", "📷 Foto", "📷 Zdjęcie")
                                            "🎤 Голосовое сообщение", "Голосовое сообщение" -> betaText("🎤 Голосовое сообщение", "🎤 Voice message", "🎤 Голосове повідомлення", "🎤 Sprachnachricht", "🎤 Wiadomość głosowa")
                                            "📎 Файл", "Файл" -> betaText("📎 Файл", "📎 File", "📎 Файл", "📎 Datei", "📎 Plik")
                                            "" -> "@${friend.username}"
                                            else -> friend.lastMessage
                                        }
                                        Text(
                                            text = localizedLastMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (friend.unreadCount > 0) {
                                        Surface(shape = CircleShape, color = colors.primary) {
                                            Text(
                                                text = friend.unreadCount.toString(),
                                                color = colors.onPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Icon(Icons.Filled.ChatBubbleOutline, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (bundle.incoming.isEmpty() && bundle.outgoing.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 56.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = betaText("Нет активных заявок", "No pending requests", "Немає активних заявок", "Keine offenen Anfragen", "Brak oczekujących zaproszeń"),
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        if (bundle.incoming.isNotEmpty()) {
                            item {
                                Text(
                                    text = betaText("Входящие заявки", "Incoming requests", "Вхідні заявки", "Eingehende Anfragen", "Przychodzące zaproszenia"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            items(bundle.incoming, key = { "in_${it.id}" }) { req ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp).clip(CircleShape).clickable { viewingProfileUid = req.id }
                                        ) {
                                            if (req.avatarUrl.isNotBlank()) {
                                                RemoteUrlImage(url = req.avatarUrl, contentDescription = req.nickname, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                                            } else {
                                                IdenticonAvatar(identiconId = req.identiconId, size = 44.dp)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f).clickable { viewingProfileUid = req.id }) {
                                            Text(req.nickname, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("@${req.username}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        }
                                        FilledIconButton(
                                            onClick = {
                                                scope.launch {
                                                    LorSocialManager.respondFriendRequest(req.id, accept = true).onSuccess { reload() }
                                                }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Filled.Check, null, modifier = Modifier.size(19.dp))
                                        }
                                        OutlinedIconButton(
                                            onClick = {
                                                scope.launch {
                                                    LorSocialManager.respondFriendRequest(req.id, accept = false).onSuccess { reload() }
                                                }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, null, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }
                        }
                        if (bundle.outgoing.isNotEmpty()) {
                            item {
                                Text(
                                    text = betaText("Исходящие заявки", "Outgoing requests", "Вихідні заявки", "Ausgehende Anfragen", "Wysłane zaproszenia"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                            items(bundle.outgoing, key = { "out_${it.id}" }) { req ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { viewingProfileUid = req.id }) {
                                            if (req.avatarUrl.isNotBlank()) {
                                                RemoteUrlImage(url = req.avatarUrl, contentDescription = req.nickname, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                                            } else {
                                                IdenticonAvatar(identiconId = req.identiconId, size = 40.dp)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.nickname, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("@${req.username}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        }
                                        TextButton(onClick = {
                                            scope.launch {
                                                LorSocialManager.removeFriend(req.id).onSuccess { reload() }
                                            }
                                        }) {
                                            Text(betaText("Отменить", "Cancel", "Скасувати", "Abbrechen", "Anuluj"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating header + tabs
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
                            .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                            .clip(CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        IosBackChevron(color = colors.onSurface)
                    }
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .liquidGlassBubble(RoundedCornerShape(22.dp), haze, enableBlur, useLiquidGlass)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = betaText("Друзья", "Friends", "Друзі", "Freunde", "Znajomi"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                            .clip(CircleShape)
                            .clickable { showUserSearch = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PersonAdd, null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val friendsTitle = betaText("Друзья (${bundle.friends.size})", "Friends (${bundle.friends.size})", "Друзі (${bundle.friends.size})", "Freunde (${bundle.friends.size})", "Znajomi (${bundle.friends.size})")
                    val reqTitle = betaText("Заявки (${bundle.incoming.size})", "Requests (${bundle.incoming.size})", "Заявки (${bundle.incoming.size})", "Anfragen (${bundle.incoming.size})", "Zaproszenia (${bundle.incoming.size})")
                    listOf(0 to friendsTitle, 1 to reqTitle).forEach { (idx, label) ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = CircleShape,
                            color = if (active) colors.primary else colors.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) colors.onPrimary else colors.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // In-box User Search overlay so Liquid Glass refracts FriendsScreen (not Settings behind it)
            if (showUserSearch) {
                var searchQuery by remember { mutableStateOf("") }
                var searchResults by remember { mutableStateOf<List<LorPublicUser>>(emptyList()) }
                var searchingUsers by remember { mutableStateOf(false) }
                LaunchedEffect(searchQuery) {
                    val q = searchQuery.trim().removePrefix("@")
                    if (q.length < 2) {
                        searchResults = emptyList()
                        searchingUsers = false
                        return@LaunchedEffect
                    }
                    searchingUsers = true
                    delay(240)
                    searchResults = LorAccountManager.searchUsers(q)
                    searchingUsers = false
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.50f))
                        .clickable { showUserSearch = false },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .liquidGlassBubble(RoundedCornerShape(26.dp), haze, enableBlur, useLiquidGlass)
                            .clickable(enabled = false) {}
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = betaText("Поиск пользователей", "Search users", "Пошук користувачів", "Benutzer suchen", "Szukaj użytkowników"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(betaText("@username, ник или #ID", "@username, nickname or #ID", "@username, нік або #ID", "@username, Spitzname oder #ID", "@username, nick lub #ID")) },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Filled.Search, null) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (searchingUsers) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            } else if (searchQuery.trim().removePrefix("@").length >= 2 && searchResults.isEmpty()) {
                                Text(
                                    betaText("Пользователи не найдены", "No users found", "Користувачів не знайдено", "Keine Benutzer gefunden", "Nie znaleziono użytkowników"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            } else if (searchResults.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    searchResults.take(5).forEach { u ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.surfaceContainerHigh.copy(alpha = 0.7f))
                                                .clickable {
                                                    showUserSearch = false
                                                    viewingProfileUid = u.id
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (u.avatarUrl.isNotBlank()) {
                                                RemoteUrlImage(url = u.avatarUrl, contentDescription = u.nickname, contentScale = ContentScale.Crop, modifier = Modifier.size(34.dp).clip(CircleShape))
                                            } else {
                                                IdenticonAvatar(identiconId = u.identiconId, size = 34.dp)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(u.nickname, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("@${u.username}", fontSize = 12.sp, color = colors.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = { showUserSearch = false },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text(betaText("Закрыть", "Close", "Закрити", "Schließen", "Zamknij"))
                            }
                        }
                    }
                }
            }
        }
    }
    } // end else (FriendsScreen list)
    } // end AnimatedContent(activeChatPeer)

    viewingProfileUid?.let { uid ->
        var profileBackProgress by remember(uid) { mutableFloatStateOf(0f) }
        PredictiveBackHandler(enabled = true) { progressFlow ->
            try {
                progressFlow.collect { ev -> profileBackProgress = ev.progress.coerceIn(0f, 1f) }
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
                onBack = { viewingProfileUid = null }
            )
        }
    }
    } // end outer FriendsScreen Box
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FriendChatScreen(
    peer: LorFriendUser,
    enableBlur: Boolean,
    useLiquidGlass: Boolean,
    onOpenProfile: () -> Unit,
    onPlaySharedTrack: (Song) -> Unit,
    onOpenSharedArtist: (String) -> Unit,
    onClose: () -> Unit,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onOpenPlayer: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val haze = remember { HazeState() }
    val listState = rememberLazyListState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val myId = LorAccountManager.currentUser?.id.orEmpty()
    val myNick = LorAccountManager.currentUser?.nickname?.ifBlank { LorAccountManager.currentUser?.username.orEmpty() } ?: "You"
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("d MMMM", Locale.getDefault()) }
    val dayShortFmt = remember { SimpleDateFormat("dd.MM", Locale.getDefault()) }
    val editedShortLabel = betaText("ред.", "edited", "ред.", "bearb.", "edyt.")

    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = true) { progressFlow ->
        try {
            progressFlow.collect { ev -> backProgress = ev.progress.coerceIn(0f, 1f) }
            onClose()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }
    val downloadingPrefix = betaText("Скачивание", "Downloading", "Завантаження", "Wird heruntergeladen", "Pobieranie")
    val fileTooLargeMsg = betaText("Файл слишком большой (макс 15 МБ)", "File is too large (max 15 MB)", "Файл завеликий (макс 15 МБ)", "Datei zu groß (max 15 MB)", "Plik za duży (maks 15 MB)")
    val copiedMsg = betaText("Скопировано", "Copied", "Скопійовано", "Kopiert", "Skopiowano")

    var messages by remember(peer.id) { mutableStateOf<List<LorDirectMessage>>(emptyList()) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    // Rich chat state (parity with NewsCommentsScreen)
    var replyTarget by remember { mutableStateOf<LorDirectMessage?>(null) }
    var editingMsg by remember { mutableStateOf<LorDirectMessage?>(null) }
    var contextMenuMsg by remember { mutableStateOf<LorDirectMessage?>(null) }
    var deleteConfirmMsg by remember { mutableStateOf<LorDirectMessage?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showBuiltInPhotoPicker by remember { mutableStateOf(false) }

    var attachedImageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachedImageMime by remember { mutableStateOf("image/jpeg") }
    var attachedFileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var attachedFileName by remember { mutableStateOf<String?>(null) }

    // Voice recording state
    var isRecordingVoice by remember { mutableStateOf(false) }
    var isVoiceLocked by remember { mutableStateOf(false) }
    var voiceRecSeconds by remember { mutableIntStateOf(0) }
    var voiceRecFile by remember { mutableStateOf<File?>(null) }
    var mediaRecorderRef by remember { mutableStateOf<MediaRecorder?>(null) }
    var voiceStartMs by remember { mutableLongStateOf(0L) }
    var liveAmps by remember { mutableStateOf<List<Int>>(emptyList()) }
    var voiceSlideLeftPx by remember { mutableFloatStateOf(0f) }
    var voiceSlideUpPx by remember { mutableFloatStateOf(0f) }
    var voiceAudioFocusReq by remember { mutableStateOf<AudioFocusRequest?>(null) }

    // Inline voice / audio playback
    var playingAudioId by remember { mutableStateOf<String?>(null) }
    var inlineAudioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    // iOS Swipeable & Zoomable media gallery
    var mediaGalleryState by remember { mutableStateOf<Pair<List<LorMediaItem>, Int>?>(null) }
    val allChatMedia = remember(messages, peer.nickname, myNick) {
        val origin = LorAccountManager.serverOrigin()
        val list = mutableListOf<LorMediaItem>()
        messages.forEach { m ->
            val sender = if (m.senderId == myId) myNick else peer.nickname
            if (m.imageUrl.isNotBlank()) {
                val u = if (m.imageUrl.startsWith("http")) m.imageUrl else "$origin${m.imageUrl}"
                list.add(LorMediaItem(u, isVideo = false, senderName = sender))
            }
            if (m.fileUrl.isNotBlank()) {
                val fl = m.fileName.lowercase()
                if (fl.endsWith(".mp4") || fl.endsWith(".webm") || fl.endsWith(".mkv") || fl.endsWith(".mov")) {
                    val u = if (m.fileUrl.startsWith("http")) m.fileUrl else "$origin${m.fileUrl}"
                    list.add(LorMediaItem(u, isVideo = true, senderName = sender))
                }
            }
        }
        list
    }
    fun openMediaUrl(url: String, isVideo: Boolean, senderName: String) {
        val idx = allChatMedia.indexOfFirst { it.url == url }
        mediaGalleryState = if (idx >= 0) allChatMedia to idx else listOf(LorMediaItem(url, isVideo, senderName)) to 0
    }

    fun releaseVoiceAudioFocus() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            voiceAudioFocusReq?.let { runCatching { am.abandonAudioFocusRequest(it) } }
            voiceAudioFocusReq = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(null) }
        }
    }

    fun requestVoiceAudioFocus() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            voiceAudioFocusReq = req
            runCatching { am.requestAudioFocus(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT) }
        }
    }

    fun stopAndSendVoice(cancel: Boolean) {
        val rec = mediaRecorderRef
        val outFile = voiceRecFile
        val durMs = (System.currentTimeMillis() - voiceStartMs).coerceAtLeast(500L)
        val capturedAmps = liveAmps.takeLast(24)
        mediaRecorderRef = null
        voiceRecFile = null
        isRecordingVoice = false
        isVoiceLocked = false
        voiceSlideLeftPx = 0f
        voiceSlideUpPx = 0f
        liveAmps = emptyList()
        releaseVoiceAudioFocus()
        runCatching { rec?.stop() }
        runCatching { rec?.release() }
        if (cancel || outFile == null || !outFile.exists()) {
            runCatching { outFile?.delete() }
            return
        }
        val bytes = runCatching { outFile.readBytes() }.getOrNull()
        runCatching { outFile.delete() }
        if (bytes == null || bytes.isEmpty()) return
        sending = true
        val replyId = replyTarget?.id.orEmpty()
        scope.launch {
            val b64 = withContext(Dispatchers.IO) { Base64.encodeToString(bytes, Base64.NO_WRAP) }
            LorSocialManager.sendDmRich(
                peerId = peer.id,
                text = "",
                replyToId = replyId,
                voiceBase64 = b64,
                voiceDurationMs = durMs,
                voiceWaveform = capturedAmps
            ).onSuccess { sent ->
                messages = messages + sent
                replyTarget = null
                runCatching { listState.animateScrollToItem(messages.lastIndex) }
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
            }
            sending = false
        }
    }

    fun startVoiceRecording() {
        if (isRecordingVoice) return
        requestVoiceAudioFocus()
        runCatching { inlineAudioPlayer?.stop(); inlineAudioPlayer?.release(); inlineAudioPlayer = null; playingAudioId = null }
        val f = File(context.cacheDir, "dm_voice_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        runCatching {
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(64000)
            rec.setAudioSamplingRate(44100)
            rec.setOutputFile(f.absolutePath)
            rec.prepare()
            rec.start()
            mediaRecorderRef = rec
            voiceRecFile = f
            voiceStartMs = System.currentTimeMillis()
            voiceRecSeconds = 0
            liveAmps = emptyList()
            isRecordingVoice = true
            isVoiceLocked = false
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }.onFailure {
            runCatching { rec.release() }
            releaseVoiceAudioFocus()
            Toast.makeText(context, it.message ?: "Mic error", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecording()
    }

    fun handlePickedMediaUri(uri: Uri, name: String) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                withContext(Dispatchers.Main) {
                    if (bytes.size > 15_500_000) {
                        Toast.makeText(context, fileTooLargeMsg, Toast.LENGTH_SHORT).show()
                        return@withContext
                    }
                    if (mime.contains("gif") || name.endsWith(".gif", ignoreCase = true)) {
                        if (bytes.size <= 10_000_000) {
                            attachedImageBytes = bytes
                            attachedImageMime = "image/gif"
                            attachedFileBytes = null
                            attachedFileName = null
                        } else {
                            attachedFileBytes = bytes
                            attachedFileName = name.ifBlank { "animation.gif" }.let { if (it.endsWith(".gif", true)) it else "$it.gif" }
                            attachedImageBytes = null
                        }
                    } else if (mime.startsWith("image/")) {
                        attachedImageBytes = bytes
                        attachedImageMime = mime.ifBlank { "image/jpeg" }
                        attachedFileBytes = null
                        attachedFileName = null
                    } else {
                        attachedFileBytes = bytes
                        attachedFileName = name.ifBlank {
                            if (mime.startsWith("video/")) "video.mp4" else "file_${System.currentTimeMillis()}"
                        }
                        attachedImageBytes = null
                    }
                }
            }
        }
    }

    val gifPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var dispName = "animation.gif"
            runCatching {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) dispName = c.getString(0) ?: "animation.gif"
                }
            }
            if (!dispName.endsWith(".gif", ignoreCase = true)) dispName = "$dispName.gif"
            handlePickedMediaUri(uri, dispName)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var dispName = "file"
            runCatching {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) dispName = c.getString(0) ?: "file"
                }
            }
            handlePickedMediaUri(uri, dispName)
        }
    }

    LaunchedEffect(isRecordingVoice) {
        while (isRecordingVoice) {
            voiceRecSeconds = ((System.currentTimeMillis() - voiceStartMs) / 1000L).toInt().coerceAtLeast(0)
            val amp = runCatching { mediaRecorderRef?.maxAmplitude ?: 0 }.getOrDefault(0)
            val norm = ((amp / 32767f) * 100f).toInt().coerceIn(8, 100)
            liveAmps = (liveAmps + norm).takeLast(24)
            if (voiceRecSeconds >= 120) {
                stopAndSendVoice(cancel = false)
                break
            }
            delay(120)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { mediaRecorderRef?.stop(); mediaRecorderRef?.release() }
            runCatching { inlineAudioPlayer?.stop(); inlineAudioPlayer?.release() }
            releaseVoiceAudioFocus()
        }
    }

    val modernBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val glassBackdrops = remember(modernBackdrop) {
        val src = NtBackdropAdapter(modernBackdrop)
        io.github.ntvien.liquidglass.GlassBackdrops(src, src, samplesContent = true)
    }
    val appBackdrop = rememberLayerBackdrop(onDraw = {
        drawRect(colors.background)
        drawContent()
    })

    // IME lift: raise messages cleanly when keyboard opens
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && messages.isNotEmpty()) {
            runCatching { listState.scrollToItem(messages.lastIndex) }
        }
    }

    // Live poll every 4 seconds (preserve local messages on transient empty responses)
    LaunchedEffect(peer.id) {
        var first = true
        while (true) {
            LorSocialManager.fetchDmMessages(peer.id).onSuccess { loaded ->
                if (loaded.isNotEmpty() || messages.isEmpty()) {
                    val grew = loaded.size > messages.size
                    messages = loaded
                    if ((first || grew) && loaded.isNotEmpty()) {
                        runCatching { listState.scrollToItem(loaded.lastIndex) }
                    }
                }
                first = false
            }
            delay(4000)
        }
    }

    val showScrollDownBtn by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVis = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 4 && lastVis < total - 2
        }
    }

    val wpMode by remember(context) { chatWallpaperModePreference(context) }
    val wpRev by remember(context) { chatWallpaperRevisionPreference(context) }
    val isDarkBg = colors.background.luminance() < 0.5f
    val customWpBmp = remember(wpMode, wpRev) {
        if (wpMode == "custom") {
            val f = customChatWallpaperFile(context)
            if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
        } else null
    }

    if (showBuiltInPhotoPicker) {
        com.lormusic.app.ImagePicker(
            language = betaText("ru", "en", "uk", "de", "pl"),
            allowVideo = true,
            close = { showBuiltInPhotoPicker = false },
            choose = { uri, name ->
                showBuiltInPhotoPicker = false
                handlePickedMediaUri(uri, name)
            }
        )
    }

    mediaGalleryState?.let { (items, idx) ->
        IosMediaGalleryDialog(
            items = items,
            initialIndex = idx,
            onDismiss = { mediaGalleryState = null }
        )
    }

    deleteConfirmMsg?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmMsg = null },
            title = { Text(betaText("Удалить сообщение?", "Delete message?", "Видалити повідомлення?", "Nachricht löschen?", "Usunąć wiadomość?")) },
            text = { Text(betaText("Сообщение будет удалено у обоих собеседников.", "The message will be deleted for both participants.", "Повідомлення буде видалено в обох співрозмовників.", "Die Nachricht wird für beide Teilnehmer gelöscht.", "Wiadomość zostanie usunięta dla obu stron.")) },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    deleteConfirmMsg = null
                    scope.launch {
                        LorSocialManager.deleteDmMessage(id).onSuccess {
                            messages = messages.filterNot { it.id == id }
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
                    Text(betaText("Удалить", "Delete", "Видалити", "Löschen", "Usuń"), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmMsg = null }) {
                    Text(betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"))
                }
            }
        )
    }

    val animatedMenuBlur by animateDpAsState(
        targetValue = if (contextMenuMsg != null && enableBlur) 18.dp else 0.dp,
        animationSpec = tween(180),
        label = "dmMenuBlur"
    )

    CompositionLocalProvider(
        io.github.ntvien.liquidglass.LocalGlassBackdrops provides glassBackdrops,
        LocalModernBackdrop provides modernBackdrop,
        LocalAppBackdrop provides appBackdrop,
        LocalAppHazeState provides haze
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
                        if (animatedMenuBlur > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(animatedMenuBlur)
                        } else Modifier
                    )
                    .hazeSource(haze)
                    .layerBackdrop(appBackdrop)
                    .playerLayerBackdrop(modernBackdrop)
            ) {
                when {
                    wpMode == "custom" && customWpBmp != null -> {
                        Image(bitmap = customWpBmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    wpMode != "none" -> {
                        Image(
                            painter = painterResource(if (isDarkBg) R.drawable.bg_chat_dark else R.drawable.bg_chat_light),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> Box(Modifier.fillMaxSize().background(colors.background))
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(top = statusTop + if (currentSong != null) 128.dp else 74.dp, bottom = 104.dp, start = 14.dp, end = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                        val prev = messages.getOrNull(index - 1)
                        val next = messages.getOrNull(index + 1)
                        val curDay = if (msg.createdAt > 0L) dateFmt.format(Date(msg.createdAt * 1000L)) else ""
                        val prevDay = if (prev != null && prev.createdAt > 0L) dateFmt.format(Date(prev.createdAt * 1000L)) else ""
                        val isMine = msg.senderId == myId
                        val groupedWithPrev = prev != null && prev.senderId == msg.senderId && curDay == prevDay &&
                            kotlin.math.abs(msg.createdAt - prev.createdAt) <= 300L
                        val groupedWithNext = next != null && next.senderId == msg.senderId &&
                            kotlin.math.abs(next.createdAt - msg.createdAt) <= 300L
                        val topGap = if (groupedWithPrev) 2.dp else 8.dp
                        val senderDisplay = if (isMine) myNick else peer.nickname
                        val bubbleBg = if (isMine) {
                            if (isDarkBg) Color(0xFF2D313A) else colors.primaryContainer
                        } else colors.surfaceContainerHigh
                        val bubbleTxt = if (bubbleBg.luminance() > 0.55f) Color(0xFF14161A) else Color(0xFFF3F5F8)

                        if (curDay.isNotBlank() && curDay != prevDay) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceContainerHigh.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = curDay,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        var swipeX by remember(msg.id) { mutableFloatStateOf(0f) }
                        val animSwipeX by animateFloatAsState(targetValue = swipeX, label = "dmSwipe")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = topGap)
                                .offset { IntOffset(animSwipeX.roundToInt(), 0) }
                                .pointerInput(msg.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (swipeX <= -72f) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                                replyTarget = msg
                                            }
                                            swipeX = 0f
                                        },
                                        onDragCancel = { swipeX = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            swipeX = (swipeX + dragAmount).coerceIn(-110f, 0f)
                                        }
                                    )
                                },
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            if (!isMine) {
                                if (!groupedWithNext) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onOpenProfile)
                                    ) {
                                        if (peer.avatarUrl.isNotBlank()) {
                                            RemoteUrlImage(url = peer.avatarUrl, contentDescription = peer.nickname, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                                        } else {
                                            IdenticonAvatar(identiconId = peer.identiconId, size = 30.dp)
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.size(30.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomStart = if (isMine) 20.dp else 6.dp,
                                    bottomEnd = if (isMine) 6.dp else 20.dp
                                ),
                                color = bubbleBg,
                                modifier = Modifier
                                    .widthIn(max = 286.dp)
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            contextMenuMsg = msg
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    // Reply quote block
                                    if (msg.replyToId.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.primary.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(26.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.primary)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = msg.replyToAuthor.ifBlank { "Reply" },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = msg.replyToText.ifBlank { betaText("Вложение", "Attachment", "Вкладення", "Anhang", "Załącznik") },
                                                    fontSize = 11.sp,
                                                    color = bubbleTxt.copy(alpha = 0.72f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Shared Track / Artist cards
                                    if (msg.payloadType == "track") {
                                        val sharedSong = remember(msg.payloadJson) { LorSocialManager.parseSharedTrack(msg.payloadJson) }
                                        if (sharedSong != null) {
                                            Row(
                                                modifier = Modifier
                                                    .width(236.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.background.copy(alpha = 0.28f))
                                                    .clickable { onPlaySharedTrack(sharedSong) }
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                SongArtwork(
                                                    seed = sharedSong.coverColorSeed,
                                                    albumArtUri = sharedSong.albumArtUri,
                                                    songUri = sharedSong.uri,
                                                    cornerRadius = 10.dp,
                                                    modifier = Modifier.size(44.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(sharedSong.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = bubbleTxt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(sharedSong.artist, fontSize = 11.sp, color = bubbleTxt.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(32.dp)) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Filled.PlayArrow, null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    } else if (msg.payloadType == "artist") {
                                        val sharedArtist = remember(msg.payloadJson) { LorSocialManager.parseSharedArtist(msg.payloadJson) }
                                        if (sharedArtist != null) {
                                            val (artistName, artistArt) = sharedArtist
                                            Row(
                                                modifier = Modifier
                                                    .width(230.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.background.copy(alpha = 0.28f))
                                                    .clickable { onOpenSharedArtist(artistName) }
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (!artistArt.isNullOrBlank()) {
                                                    RemoteUrlImage(url = artistArt, contentDescription = artistName, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(CircleShape))
                                                } else {
                                                    Surface(shape = CircleShape, color = colors.primary.copy(alpha = 0.2f), modifier = Modifier.size(40.dp)) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Filled.Person, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                                                        }
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(artistName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = bubbleTxt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        betaText("Артист • Открыть", "Artist • Open", "Виконавець • Відкрити", "Künstler • Öffnen", "Wykonawca • Otwórz"),
                                                        fontSize = 11.sp,
                                                        color = colors.primary
                                                    )
                                                }
                                                Icon(Icons.Filled.ChevronRight, null, tint = bubbleTxt.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    // Photo / GIF attachment
                                    if (msg.imageUrl.isNotBlank()) {
                                        val fullUrl = if (msg.imageUrl.startsWith("http")) msg.imageUrl else "${LorAccountManager.serverOrigin()}${msg.imageUrl}"
                                        if (fullUrl.lowercase().substringBefore('?').endsWith(".gif")) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(200.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color.Black.copy(alpha = 0.15f))
                                                    .clickable { openMediaUrl(fullUrl, isVideo = false, senderName = senderDisplay) }
                                            ) {
                                                LorBannerMediaView(bannerUrl = fullUrl, modifier = Modifier.fillMaxSize())
                                            }
                                        } else {
                                            RemoteUrlImage(
                                                url = fullUrl,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 220.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { openMediaUrl(fullUrl, isVideo = false, senderName = senderDisplay) }
                                            )
                                        }
                                    }

                                    // Voice message
                                    if (msg.voiceUrl.isNotBlank()) {
                                        val fullVoice = if (msg.voiceUrl.startsWith("http")) msg.voiceUrl else "${LorAccountManager.serverOrigin()}${msg.voiceUrl}"
                                        val isPlayingThis = playingAudioId == msg.id
                                        val durSec = (msg.voiceDurationMs / 1000L).coerceAtLeast(1L)
                                        val durLabel = "%d:%02d".format(durSec / 60L, durSec % 60L)
                                        Row(
                                            modifier = Modifier
                                                .width(220.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.background.copy(alpha = 0.25f))
                                                .clickable {
                                                    if (isPlayingThis) {
                                                        runCatching { inlineAudioPlayer?.stop(); inlineAudioPlayer?.release() }
                                                        inlineAudioPlayer = null
                                                        playingAudioId = null
                                                    } else {
                                                        runCatching { inlineAudioPlayer?.stop(); inlineAudioPlayer?.release() }
                                                        val mp = MediaPlayer()
                                                        inlineAudioPlayer = mp
                                                        playingAudioId = msg.id
                                                        runCatching {
                                                            mp.setDataSource(fullVoice)
                                                            mp.setOnPreparedListener { it.start() }
                                                            mp.setOnCompletionListener {
                                                                playingAudioId = null
                                                                runCatching { it.release() }
                                                                if (inlineAudioPlayer === it) inlineAudioPlayer = null
                                                            }
                                                            mp.setOnErrorListener { p, _, _ ->
                                                                playingAudioId = null
                                                                runCatching { p.release() }
                                                                if (inlineAudioPlayer === p) inlineAudioPlayer = null
                                                                true
                                                            }
                                                            mp.prepareAsync()
                                                        }.onFailure { playingAudioId = null }
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(34.dp)) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val bars = if (msg.voiceWaveform.isNotEmpty()) {
                                                    msg.voiceWaveform.take(20).map { ((it / 100f) * 20f).toInt().coerceIn(4, 22) }
                                                } else {
                                                    listOf(8, 13, 17, 11, 20, 15, 9, 16, 19, 12, 14, 9, 16, 11)
                                                }
                                                bars.forEach { h ->
                                                    Box(
                                                        modifier = Modifier
                                                            .width(3.dp)
                                                            .height(h.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isPlayingThis) colors.primary else bubbleTxt.copy(alpha = 0.55f))
                                                    )
                                                }
                                            }
                                            Text(durLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = bubbleTxt.copy(alpha = 0.8f))
                                        }
                                    }

                                    // File / Video / Audio attachment
                                    if (msg.fileUrl.isNotBlank()) {
                                        val fullFile = if (msg.fileUrl.startsWith("http")) msg.fileUrl else "${LorAccountManager.serverOrigin()}${msg.fileUrl}"
                                        val fName = msg.fileName.ifBlank { "file" }
                                        val fLow = fName.lowercase()
                                        val isGifFile = fLow.endsWith(".gif") || fullFile.lowercase().substringBefore('?').endsWith(".gif")
                                        val isVideoFile = fLow.endsWith(".mp4") || fLow.endsWith(".webm") || fLow.endsWith(".mkv") || fLow.endsWith(".mov")
                                        val isAudioFile = fLow.endsWith(".mp3") || fLow.endsWith(".m4a") || fLow.endsWith(".ogg") || fLow.endsWith(".wav") || fLow.endsWith(".flac") || fLow.endsWith(".aac") || fLow.endsWith(".opus")
                                        val fSizeLabel = when {
                                            msg.fileSize >= 1024L * 1024L -> String.format("%.1f MB", msg.fileSize / (1024f * 1024f))
                                            msg.fileSize >= 1024L -> "${msg.fileSize / 1024L} KB"
                                            msg.fileSize > 0L -> "${msg.fileSize} B"
                                            else -> ""
                                        }
                                        fun downloadThisFile() {
                                            runCatching {
                                                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
                                                val req = android.app.DownloadManager.Request(Uri.parse(fullFile))
                                                    .setTitle(fName)
                                                    .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fName)
                                                dm.enqueue(req)
                                                Toast.makeText(context, "$downloadingPrefix: $fName", Toast.LENGTH_SHORT).show()
                                            }.onFailure { Toast.makeText(context, it.message ?: "Error", Toast.LENGTH_SHORT).show() }
                                        }
                                        when {
                                            isGifFile -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(200.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color.Black.copy(alpha = 0.15f))
                                                        .clickable { openMediaUrl(fullFile, isVideo = false, senderName = senderDisplay) }
                                                ) {
                                                    LorBannerMediaView(bannerUrl = fullFile, modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                            isVideoFile -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(180.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color.Black)
                                                        .clickable { openMediaUrl(fullFile, isVideo = true, senderName = senderDisplay) }
                                                ) {
                                                    LorBannerMediaView(bannerUrl = fullFile, modifier = Modifier.fillMaxSize())
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.Center)
                                                            .size(46.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.58f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
                                                    }
                                                    Surface(
                                                        onClick = { downloadThisFile() },
                                                        shape = CircleShape,
                                                        color = Color.Black.copy(alpha = 0.55f),
                                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(30.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                            isAudioFile -> {
                                                val isPlayingAudio = playingAudioId == "audio_${msg.id}"
                                                Row(
                                                    modifier = Modifier
                                                        .widthIn(min = 210.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(colors.background.copy(alpha = 0.25f))
                                                        .clickable {
                                                            if (isPlayingAudio) {
                                                                runCatching { inlineAudioPlayer?.stop(); inlineAudioPlayer?.release() }
                                                                inlineAudioPlayer = null
                                                                playingAudioId = null
                                                            } else {
                                                                runCatching { inlineAudioPlayer?.stop(); inlineAudioPlayer?.release() }
                                                                val mp = MediaPlayer()
                                                                inlineAudioPlayer = mp
                                                                playingAudioId = "audio_${msg.id}"
                                                                runCatching {
                                                                    mp.setDataSource(fullFile)
                                                                    mp.setOnPreparedListener { it.start() }
                                                                    mp.setOnCompletionListener {
                                                                        playingAudioId = null
                                                                        runCatching { it.release() }
                                                                        if (inlineAudioPlayer === it) inlineAudioPlayer = null
                                                                    }
                                                                    mp.prepareAsync()
                                                                }.onFailure { playingAudioId = null }
                                                            }
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(34.dp)) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(fName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = bubbleTxt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        if (fSizeLabel.isNotBlank()) Text(fSizeLabel, fontSize = 10.sp, color = bubbleTxt.copy(alpha = 0.65f))
                                                    }
                                                    IconButton(onClick = { downloadThisFile() }, modifier = Modifier.size(28.dp)) {
                                                        Icon(Icons.Filled.Download, null, tint = bubbleTxt.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            else -> {
                                                Row(
                                                    modifier = Modifier
                                                        .widthIn(min = 190.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(colors.background.copy(alpha = 0.25f))
                                                        .clickable { downloadThisFile() }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Surface(shape = CircleShape, color = colors.primary.copy(alpha = 0.22f), modifier = Modifier.size(34.dp)) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Filled.InsertDriveFile, null, tint = colors.primary, modifier = Modifier.size(19.dp))
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(fName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = bubbleTxt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        if (fSizeLabel.isNotBlank()) Text(fSizeLabel, fontSize = 10.sp, color = bubbleTxt.copy(alpha = 0.65f))
                                                    }
                                                    Icon(Icons.Filled.Download, null, tint = bubbleTxt.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }

                                    if (msg.text.isNotBlank()) {
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = bubbleTxt)
                                    }
                                    if (msg.createdAt > 0L) {
                                        Row(
                                            modifier = Modifier.align(Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (msg.editedAt > 0L) {
                                                Text(
                                                    text = editedShortLabel,
                                                    fontSize = 10.sp,
                                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                                    color = bubbleTxt.copy(alpha = 0.58f)
                                                )
                                            }
                                            Text(
                                                text = timeFmt.format(Date(msg.createdAt * 1000L)),
                                                fontSize = 10.sp,
                                                color = bubbleTxt.copy(alpha = 0.58f)
                                            )
                                            if (isMine) {
                                                Icon(
                                                    imageVector = if (msg.isRead) Icons.Filled.DoneAll else Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = if (msg.isRead) colors.primary else bubbleTxt.copy(alpha = 0.58f),
                                                    modifier = Modifier.size(if (msg.isRead) 14.dp else 13.dp)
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

            // Floating top header + compact mini-player
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                            .clip(CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        IosBackChevron(color = colors.onSurface)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 10.dp)
                            .height(44.dp)
                            .liquidGlassBubble(RoundedCornerShape(22.dp), haze, enableBlur, useLiquidGlass)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenProfile)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (peer.avatarUrl.isNotBlank()) {
                            RemoteUrlImage(url = peer.avatarUrl, contentDescription = peer.nickname, contentScale = ContentScale.Crop, modifier = Modifier.size(28.dp).clip(CircleShape))
                        } else {
                            IdenticonAvatar(identiconId = peer.identiconId, size = 28.dp)
                        }
                        ColoredNicknameText(
                            name = peer.nickname,
                            colorStart = peer.nickColorStart,
                            colorMid = peer.nickColorMid,
                            colorEnd = peer.nickColorEnd,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.size(44.dp))
                }

                if (currentSong != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .liquidGlassBubble(RoundedCornerShape(23.dp), haze, enableBlur, useLiquidGlass)
                            .clip(RoundedCornerShape(23.dp))
                            .clickable(onClick = onOpenPlayer)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        SongArtwork(
                            seed = currentSong.coverColorSeed,
                            albumArtUri = currentSong.albumArtUri,
                            songUri = currentSong.uri,
                            cornerRadius = 8.dp,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentSong.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = colors.onSurface,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                            Text(
                                text = currentSong.artist,
                                fontSize = 10.5.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onTogglePlay, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Scroll-to-bottom down arrow
            AnimatedVisibility(
                visible = showScrollDownBtn,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.7f),
                exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(end = 16.dp, bottom = 74.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                        .clip(CircleShape)
                        .clickable {
                            scope.launch {
                                if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, null, tint = colors.onSurface, modifier = Modifier.size(24.dp))
                }
            }

            // Long-press context menu (1-to-1 NewsCommentsScreen style: blurred chat + focused bubble + sleek dark glass card)
            contextMenuMsg?.let { target ->
                val isMine = target.senderId == myId
                val fBubbleBg = if (isMine) {
                    if (isDarkBg) Color(0xFF2D313A) else colors.primaryContainer
                } else colors.surfaceContainerHigh
                val fBubbleTxt = if (fBubbleBg.luminance() > 0.55f) Color(0xFF14161A) else Color(0xFFF3F5F8)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable { contextMenuMsg = null }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Focused unblurred message preview bubble
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (isMine) 20.dp else 6.dp,
                                bottomEnd = if (isMine) 6.dp else 20.dp
                            ),
                            color = fBubbleBg,
                            tonalElevation = 8.dp,
                            modifier = Modifier.widthIn(max = 286.dp).clickable(enabled = false) {}
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val previewText = target.text.ifBlank {
                                    when {
                                        target.voiceUrl.isNotBlank() -> betaText("Голосовое сообщение", "Voice message", "Голосове повідомлення", "Sprachnachricht", "Wiadomość głosowa")
                                        target.imageUrl.isNotBlank() -> betaText("Фото", "Photo", "Фото", "Foto", "Zdjęcie")
                                        target.fileUrl.isNotBlank() -> target.fileName.ifBlank { betaText("Файл", "File", "Файл", "Datei", "Plik") }
                                        target.payloadType == "track" -> betaText("Трек", "Track", "Трек", "Titel", "Utwór")
                                        target.payloadType == "artist" -> betaText("Артист", "Artist", "Виконавець", "Künstler", "Wykonawca")
                                        else -> ""
                                    }
                                }
                                if (previewText.isNotBlank()) {
                                    Text(previewText, style = MaterialTheme.typography.bodyMedium, color = fBubbleTxt, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                }
                                if (target.createdAt > 0L) {
                                    Text(
                                        text = timeFmt.format(Date(target.createdAt * 1000L)),
                                        fontSize = 10.sp,
                                        color = fBubbleTxt.copy(alpha = 0.6f),
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }

                        // Sleek dark glass action card (matching NewsCommentsScreen)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1D1E22).copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            tonalElevation = 10.dp,
                            modifier = Modifier.width(236.dp).clickable(enabled = false) {}
                        ) {
                            Column {
                                if (isMine && target.isRead && target.readAt > 0L) {
                                    val readDate = Date(target.readAt * 1000L)
                                    val todayStr = dayShortFmt.format(Date())
                                    val readDayStr = dayShortFmt.format(readDate)
                                    val readTimeStr = if (todayStr == readDayStr) timeFmt.format(readDate) else "$readDayStr ${timeFmt.format(readDate)}"
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.DoneAll, null, tint = colors.primary, modifier = Modifier.size(17.dp))
                                        Text(
                                            text = betaText(
                                                "Прочитано в $readTimeStr",
                                                "Read at $readTimeStr",
                                                "Прочитано о $readTimeStr",
                                                "Gelesen um $readTimeStr",
                                                "Przeczytano o $readTimeStr"
                                            ),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            replyTarget = target
                                            contextMenuMsg = null
                                        }
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(betaText("Ответить", "Reply", "Відповісти", "Antworten", "Odpowiedz"), color = Color.White, fontSize = 15.sp)
                                    Icon(Icons.Filled.Reply, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                                }
                                if (target.text.isNotBlank()) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("msg", target.text))
                                                Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                                                contextMenuMsg = null
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(betaText("Копировать", "Copy", "Копіювати", "Kopieren", "Kopiuj"), color = Color.White, fontSize = 15.sp)
                                        Icon(Icons.Filled.ContentCopy, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (isMine && target.payloadType == "text") {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                editingMsg = target
                                                input = target.text
                                                contextMenuMsg = null
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(betaText("Изменить", "Edit", "Редагувати", "Bearbeiten", "Edytuj"), color = Color.White, fontSize = 15.sp)
                                        Icon(Icons.Filled.Edit, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (isMine) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                deleteConfirmMsg = target
                                                contextMenuMsg = null
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(betaText("Удалить", "Delete", "Видалити", "Löschen", "Usuń"), color = Color(0xFFFF6B6B), fontSize = 15.sp)
                                        Icon(Icons.Filled.Delete, null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom floating input column (Attach popup + Reply/Edit/Media preview + Input bar)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Liquid Glass attach popup (+ -> Gallery / File)
                AnimatedVisibility(
                    visible = showAttachMenu,
                    enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.78f, stiffness = 460f), initialScale = 0.75f),
                    exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.78f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(196.dp)
                            .liquidGlassBubble(RoundedCornerShape(22.dp), haze, enableBlur, useLiquidGlass)
                            .padding(vertical = 4.dp)
                    ) {
                        Column {
                            DropdownMenuItem(
                                text = { Text(betaText("Галерея", "Gallery", "Галерея", "Galerie", "Galeria")) },
                                leadingIcon = { Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(20.dp)) },
                                onClick = {
                                    showAttachMenu = false
                                    showBuiltInPhotoPicker = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("GIF") },
                                leadingIcon = { Icon(Icons.Filled.Gif, null, modifier = Modifier.size(22.dp)) },
                                onClick = {
                                    showAttachMenu = false
                                    gifPickerLauncher.launch(arrayOf("image/gif"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(betaText("Файл", "File", "Файл", "Datei", "Plik")) },
                                leadingIcon = { Icon(Icons.Filled.AttachFile, null, modifier = Modifier.size(20.dp)) },
                                onClick = {
                                    showAttachMenu = false
                                    filePickerLauncher.launch(arrayOf("*/*"))
                                }
                            )
                        }
                    }
                }

                // Reply / Edit / Pending attachment preview pill
                val hasPreview = replyTarget != null || editingMsg != null || attachedImageBytes != null || attachedFileBytes != null
                if (hasPreview) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassBubble(RoundedCornerShape(18.dp), haze, enableBlur, useLiquidGlass)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                editingMsg != null -> Icons.Filled.Edit
                                replyTarget != null -> Icons.Filled.Reply
                                attachedImageBytes != null -> Icons.Filled.Image
                                else -> Icons.Filled.AttachFile
                            },
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val titleTxt = when {
                                editingMsg != null -> betaText("Редактирование", "Editing", "Редагування", "Bearbeiten", "Edycja")
                                replyTarget != null -> if (replyTarget?.senderId == myId) myNick else peer.nickname
                                attachedImageBytes != null -> if (attachedImageMime == "image/gif") "GIF" else betaText("Фото прикреплено", "Photo attached", "Фото прикріплено", "Foto angehängt", "Dodano zdjęcie")
                                else -> attachedFileName ?: "file"
                            }
                            val subTxt = when {
                                editingMsg != null -> editingMsg?.text.orEmpty()
                                replyTarget != null -> replyTarget?.text?.ifBlank { betaText("Вложение", "Attachment", "Вкладення", "Anhang", "Załącznik") }.orEmpty()
                                else -> ""
                            }
                            Text(titleTxt, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (subTxt.isNotBlank()) {
                                Text(subTxt, fontSize = 11.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(
                            onClick = {
                                replyTarget = null
                                editingMsg = null
                                attachedImageBytes = null
                                attachedFileBytes = null
                                attachedFileName = null
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Filled.Close, null, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                // Input bar or Locked Voice recording bar (keep Mic button mounted while holding!)
                val replyVoiceLabel = betaText("Голосовое сообщение", "Voice message", "Голосове повідомлення", "Sprachnachricht", "Wiadomość głosowa")
                val replyPhotoLabel = betaText("Фото", "Photo", "Фото", "Foto", "Zdjęcie")
                val replyFileLabel = betaText("Файл", "File", "Файл", "Datei", "Plik")
                val replyTrackLabel = betaText("Трек", "Track", "Трек", "Titel", "Utwór")

                if (isRecordingVoice && isVoiceLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .liquidGlassBubble(RoundedCornerShape(26.dp), haze, enableBlur, useLiquidGlass)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFEF5350)))
                        Text(
                            text = "%d:%02d".format(voiceRecSeconds / 60, voiceRecSeconds % 60),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            liveAmps.takeLast(18).forEach { v ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(((v / 100f) * 20f).toInt().coerceIn(4, 22).dp)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                )
                            }
                        }
                        IconButton(onClick = { stopAndSendVoice(cancel = true) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Delete, null, tint = colors.error, modifier = Modifier.size(20.dp))
                        }
                        Surface(
                            onClick = { stopAndSendVoice(cancel = false) },
                            shape = CircleShape,
                            color = colors.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.ArrowUpward, null, tint = colors.onPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                } else {
                    val plusRotation by animateFloatAsState(
                        targetValue = if (showAttachMenu) 45f else 0f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                        label = "dmPlusRot"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isRecordingVoice) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                                    .clip(CircleShape)
                                    .clickable { showAttachMenu = !showAttachMenu },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = plusRotation }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .liquidGlassBubble(RoundedCornerShape(26.dp), haze, enableBlur, useLiquidGlass)
                                .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                        if (isRecordingVoice) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFEF5350)))
                            Text(
                                text = "%d:%02d".format(voiceRecSeconds / 60, voiceRecSeconds % 60),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colors.onSurface
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                liveAmps.takeLast(14).forEach { v ->
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(((v / 100f) * 18f).toInt().coerceIn(4, 20).dp)
                                            .clip(CircleShape)
                                            .background(colors.primary)
                                    )
                                }
                            }
                            Text(
                                text = betaText("< Отмена  ^ Закрепить", "< Cancel  ^ Lock", "< Скасувати ^ Закріпити", "< Abbrechen ^ Sperren", "< Anuluj ^ Zablokuj"),
                                fontSize = 10.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        } else {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) {
                                    Text(
                                        text = betaText("Сообщение...", "Message...", "Повідомлення...", "Nachricht...", "Wiadomość..."),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                                BasicTextField(
                                    value = input,
                                    onValueChange = { input = it },
                                    enabled = !sending,
                                    maxLines = 4,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                    cursorBrush = SolidColor(colors.primary),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                            }
                        }

                        val hasPayload = !isRecordingVoice && (input.isNotBlank() || attachedImageBytes != null || attachedFileBytes != null)
                        if (hasPayload) {
                            Surface(
                                onClick = {
                                    if (sending) return@Surface
                                    val txt = input.trim()
                                    val editObj = editingMsg
                                    if (editObj != null) {
                                        if (txt.isBlank()) return@Surface
                                        sending = true
                                        scope.launch {
                                            LorSocialManager.editDmMessage(editObj.id, txt).onSuccess { updated ->
                                                messages = messages.map { if (it.id == updated.id) updated else it }
                                                editingMsg = null
                                                input = ""
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                                            }
                                            sending = false
                                        }
                                        return@Surface
                                    }
                                    sending = true
                                    val imgBytes = attachedImageBytes
                                    val imgMime = attachedImageMime
                                    val fBytes = attachedFileBytes
                                    val fName = attachedFileName
                                    val rId = replyTarget?.id.orEmpty()
                                    scope.launch {
                                        val imgB64 = if (imgBytes != null) withContext(Dispatchers.IO) { Base64.encodeToString(imgBytes, Base64.NO_WRAP) } else null
                                        val fileB64 = if (fBytes != null) withContext(Dispatchers.IO) { Base64.encodeToString(fBytes, Base64.NO_WRAP) } else null
                                        val rt = replyTarget
                                        val rAuthor = rt?.let { if (it.senderId == myId) myNick else peer.nickname }.orEmpty()
                                        val rText = rt?.text?.ifBlank {
                                            when {
                                                rt.voiceUrl.isNotBlank() -> replyVoiceLabel
                                                rt.imageUrl.isNotBlank() -> if (rt.imageUrl.lowercase().endsWith(".gif")) "GIF" else replyPhotoLabel
                                                rt.fileUrl.isNotBlank() -> rt.fileName.ifBlank { replyFileLabel }
                                                rt.payloadType == "track" -> replyTrackLabel
                                                else -> ""
                                            }
                                        }.orEmpty()
                                        LorSocialManager.sendDmRich(
                                            peerId = peer.id,
                                            text = txt,
                                            replyToId = rId,
                                            replyToAuthor = rAuthor,
                                            replyToText = rText,
                                            imageBase64 = imgB64,
                                            imageMime = imgMime,
                                            fileBase64 = fileB64,
                                            fileName = fName
                                        ).onSuccess { sent ->
                                            messages = messages + sent
                                            input = ""
                                            replyTarget = null
                                            attachedImageBytes = null
                                            attachedFileBytes = null
                                            attachedFileName = null
                                            runCatching { listState.animateScrollToItem(messages.lastIndex) }
                                        }.onFailure { err ->
                                            Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                                        }
                                        sending = false
                                    }
                                },
                                enabled = !sending,
                                shape = CircleShape,
                                color = colors.primary,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (editingMsg != null) Icons.Filled.Check else Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        } else {
                            // Hold-to-record Mic button (stays mounted while holding; slide LEFT to cancel, slide UP to lock)
                            Box(
                                modifier = Modifier
                                    .size(if (isRecordingVoice) 42.dp else 36.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecordingVoice) Color(0xFFEF5350) else colors.onSurface.copy(alpha = 0.14f))
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (!hasPerm) {
                                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                return@awaitEachGesture
                                            }
                                            startVoiceRecording()
                                            val startPos = down.position
                                            var cancelled = false
                                            var locked = false
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                                if (ch == null || !ch.pressed) {
                                                    if (!locked) stopAndSendVoice(cancel = cancelled)
                                                    break
                                                }
                                                val dx = ch.position.x - startPos.x
                                                val dy = ch.position.y - startPos.y
                                                voiceSlideLeftPx = dx
                                                voiceSlideUpPx = dy
                                                if (dx < -130f) {
                                                    cancelled = true
                                                    stopAndSendVoice(cancel = true)
                                                    break
                                                }
                                                if (dy < -110f) {
                                                    locked = true
                                                    isVoiceLocked = true
                                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                                    break
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Mic,
                                    null,
                                    tint = if (isRecordingVoice) Color.White else colors.onSurface,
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
}
