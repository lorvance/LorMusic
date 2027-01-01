@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.lormusic.app

import com.lormusic.app.ui.components.beneathFullscreen
import androidx.compose.foundation.border

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.lormusic.app.ui.components.BlurredAlertDialog as AlertDialog
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.lormusic.app.ui.components.backPreviewTransform
import com.lormusic.app.ui.components.PreviewBackHandler as BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.lormusic.app.ui.components.miniPlayerBar
import com.lormusic.app.ui.components.miniPlayerCover
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.lormusic.app.model.betaText
import com.lormusic.app.model.AppLanguage
import com.lormusic.app.model.LocalStrings
import com.lormusic.app.model.Song
import com.lormusic.app.model.ThemeMode
import com.lormusic.app.model.resolveStrings
import com.lormusic.app.ui.components.LocalPureMaterialYou
import com.lormusic.app.ui.components.*
import com.lormusic.app.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.lormusic.app.ui.screens.*
import com.lormusic.app.ui.theme.LorMusicTheme
import com.lormusic.app.viewmodel.PlayerViewModel
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

class MainActivity : ComponentActivity() {

    private val playerViewModel: PlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.lormusic.app.data.LorAccountManager.load(this)
        com.lormusic.app.data.ExplicitLyricsDetector.load(this)
        com.lormusic.app.ui.components.PlayerButtonStyleStore.ensureLoaded(this)
        handleAccountDeepLink(intent)
        if (com.lormusic.app.data.LorAccountManager.isLoggedIn) {
            lifecycleScope.launch {
                com.lormusic.app.data.LorAccountManager.refreshMe(this@MainActivity)
                com.lormusic.app.data.LorCloudSync.pullAchievements(this@MainActivity)
                if (com.lormusic.app.data.LorCloudSync.pullLibrary(this@MainActivity)) {
                    playerViewModel.reloadSyncedLibrary()
                }
            }
        }
        com.lormusic.app.data.AppUpdateNotifier.schedule(this)
        com.lormusic.app.data.NewsUpdateNotifier.schedule(this)
        if (intent?.getBooleanExtra(com.lormusic.app.data.AppUpdateNotifier.EXTRA_OPEN_UPDATE, false) == true) {
            playerViewModel.checkForUpdates(silent = false)
        }
        setContent {
            val themeMode by playerViewModel.themeMode
            val accentColor by playerViewModel.accentColor
            val useDynamicColor by playerViewModel.useDynamicColor
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LorMusicTheme(
                darkTheme = darkTheme,
                dynamicColor = useDynamicColor,
                accentColor = accentColor
            ) {
                com.lormusic.app.ui.components.ParallaxHost {
                    LorMusicMainContent(playerViewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAccountDeepLink(intent)
        if (intent.getBooleanExtra(com.lormusic.app.data.AppUpdateNotifier.EXTRA_OPEN_UPDATE, false)) {
            playerViewModel.checkForUpdates(silent = false)
        }
    }

    private fun handleAccountDeepLink(intent: android.content.Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "lormusic" && uri.host == "auth") {
            lifecycleScope.launch {
                val ok = com.lormusic.app.data.LorAccountManager.handleOAuthCallback(this@MainActivity, uri)
                if (ok) {
                    com.lormusic.app.data.LorCloudSync.pullAchievements(this@MainActivity)
                    if (com.lormusic.app.data.LorCloudSync.pullLibrary(this@MainActivity)) {
                        playerViewModel.reloadSyncedLibrary()
                    }
                }
            }
        }
    }
}

@Composable
fun LorMusicMainContent(playerViewModel: PlayerViewModel) {
    val context = LocalContext.current
    val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasStoragePermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasStoragePermission = granted
        if (granted) {
            playerViewModel.rescanLocalMusic()
        }
    }

    val deleteIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        playerViewModel.onDeviceDeletePermissionResult(result.resultCode == Activity.RESULT_OK)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val bottomDensity = LocalDensity.current
    var bottomControlsHeight by remember { mutableStateOf(0.dp) }
    var settingsCategoryOpen by remember { mutableStateOf(false) }
    com.lormusic.app.ui.components.PlayerBetaPreferences()
    var showLorraine by rememberSaveable { mutableStateOf(false) }
    var lorraineButton by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var ytMusicButton by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var catalogBackProgress by remember { mutableFloatStateOf(0f) }
    var showUpdaterPreview by rememberSaveable { mutableStateOf(false) }
    var replayOnboardingPreview by rememberSaveable { mutableStateOf(false) }
    var showV110Welcome by remember { mutableStateOf(com.lormusic.app.data.LorAccountManager.shouldShowV110Welcome(context)) }
    var showAccountAuthModal by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var showDevicesScreen by remember { mutableStateOf(false) }
    var showFriendsScreen by remember { mutableStateOf(false) }
    LaunchedEffect(com.lormusic.app.data.LorAccountManager.isLoggedIn) {
        if (!com.lormusic.app.data.LorAccountManager.isLoggedIn) return@LaunchedEffect
        while (true) {
            runCatching {
                com.lormusic.app.data.LorSocialManager.pollAndNotify(context)
                com.lormusic.app.data.LorSocialManager.fetchFriends()
            }
            kotlinx.coroutines.delay(25_000)
        }
    }
    var publicProfileUserId by remember { mutableStateOf<String?>(null) }
    val accountSyncScope = rememberCoroutineScope()
    val lorraineWindow = com.lormusic.app.ui.components.rememberLiquidWindowState(showLorraine)
    val profileEditorWindow = com.lormusic.app.ui.components.rememberLiquidWindowState(showProfileEditor)
    val updatePreviewWindow = com.lormusic.app.ui.components.rememberLiquidWindowState(showUpdaterPreview)
    var systemDocument by rememberSaveable { mutableStateOf<com.lormusic.app.ui.components.SystemDocument?>(null) }
    var restoreSystemCategory by rememberSaveable { mutableStateOf(false) }
    var glassRequest by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(LorTab.LIBRARY) }
    var openNavigationRequest by remember { mutableStateOf(false) }
    var openLorraineSettingsRequest by remember { mutableStateOf(false) }
    var returnToLorraineFromSettings by remember { mutableStateOf(false) }
    val showNewsTab by remember(context) { com.lormusic.app.ui.components.newsTabPreference(context) }
    LaunchedEffect(showNewsTab) {
        if (!showNewsTab && selectedTab == LorTab.NEWS) {
            selectedTab = LorTab.LIBRARY
        }
    }
    var showNowPlaying by remember { mutableStateOf(false) }
    val playerWindow = com.lormusic.app.ui.components.rememberPlayerWindowState(showNowPlaying)
    var songForActionsSheet by remember { mutableStateOf<Song?>(null) }
    var pendingTrackVisibility by remember { mutableStateOf<Pair<Song, Boolean>?>(null) }
    var songForTagEditor by remember { mutableStateOf<Song?>(null) }
    var showTagFixSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var isBottomLocalSearchActive by remember { mutableStateOf(false) }


    val allSongs by playerViewModel.allSongs
    val localSongsCount by playerViewModel.localSongsCount
    val isScanningLocal by playerViewModel.isScanningLocal
    val favoriteIds by playerViewModel.favoriteIds
    val hiddenSongIds by playerViewModel.hiddenSongIds
    val selectedFilter by playerViewModel.selectedFilter
    val selectedSort by playerViewModel.selectedSort
    val selectedAppIcon by playerViewModel.selectedAppIcon
    val currentSong by playerViewModel.currentSong
    val isPlaying by playerViewModel.isPlaying
    val positionMs by playerViewModel.positionMs
    val durationMs by playerViewModel.durationMs
    val queue by playerViewModel.queue
    val shuffleOn by playerViewModel.shuffleOn
    val repeatMode by playerViewModel.repeatMode
    val playbackSpeed by playerViewModel.playbackSpeed
    val sleepTimerRemainingSec by playerViewModel.sleepTimerRemainingSec
    val themeMode by playerViewModel.themeMode
    val useDynamicColor by playerViewModel.useDynamicColor
    val useSquigglySlider by playerViewModel.useSquigglySlider
    val enableBlur by playerViewModel.enableBlur
    val pureMaterialYou by playerViewModel.pureMaterialYou
    val enablePlayerSwipe by playerViewModel.enablePlayerSwipe
    val hideDemoTracks by playerViewModel.hideDemoTracks
    val currentLyrics by playerViewModel.currentLyrics
    val isLoadingLyrics by playerViewModel.isLoadingLyrics
    val showUpdateDialog by playerViewModel.showUpdateDialog
    val availableUpdateInfo by playerViewModel.availableUpdateInfo
    val updateState by playerViewModel.updateState
    val statusMessage by playerViewModel.statusMessage

    val isYtMusicMode by playerViewModel.isYtMusicMode
    val isSoundCloudMode by playerViewModel.isSoundCloudMode
    val betaAutoHideNavBar by playerViewModel.betaAutoHideNavBar
    val navBarNestedScrollConnection = rememberFloatingDockScrollConnection(
        enabled = betaAutoHideNavBar,
        scrollThreshold = 50.dp
    )
    val isNavBarHidden = navBarNestedScrollConnection.isInline
    LaunchedEffect(betaAutoHideNavBar, selectedTab, isYtMusicMode, isSoundCloudMode, settingsCategoryOpen, playerViewModel.selectedArtistProfile.value) {
        navBarNestedScrollConnection.expand()
    }
    val activeYtTab by playerViewModel.activeYtTab
    val activeScTab by playerViewModel.activeScTab
    val ytRecommendations by playerViewModel.ytRecommendations
    val ytRadioMixes by playerViewModel.ytRadioMixes
    val ytMyWaveSongs by playerViewModel.ytMyWaveSongs
    val ytSearchResults by playerViewModel.ytSearchResults
    val isLoadingYtFeed by playerViewModel.isLoadingYtFeed
    val isSearchingYt by playerViewModel.isSearchingYt
    val downloadingSongIds by playerViewModel.downloadingSongIds
    val savedYtSongs by playerViewModel.savedYtSongs
    val googleAccount by playerViewModel.googleAccount

    val playlists = playerViewModel.getAllPlaylistsWithFavorites()

    var lastBackPressTime by remember { androidx.compose.runtime.mutableLongStateOf(0L) }

    var backProgress by remember { mutableFloatStateOf(0f) }
    var playlistBackdropKey by remember { mutableStateOf<String?>(null) }
    val selectedArtist = playerViewModel.selectedArtistProfile.value

    BackHandler(previewOverride = { backProgress = it }, enabled = (selectedArtist != null || isYtMusicMode || isSoundCloudMode) && !showNowPlaying) {
        if (selectedArtist != null) {
            playerViewModel.closeArtistProfile()
        } else if (isSoundCloudMode) {
            if (activeScTab != ScTab.HOME) {
                playerViewModel.selectScTab(ScTab.HOME)
            } else {
                playerViewModel.exitSoundCloudMode()
            }
        } else if (isYtMusicMode) {
            if (activeYtTab != YtMusicTab.HOME) {
                playerViewModel.selectYtTab(YtMusicTab.HOME)
            } else {
                playerViewModel.exitYtMusicMode()
            }
        }
    }

    val hazeState = remember { HazeState() }
    val windowBackground = MaterialTheme.colorScheme.background
    val paintBackdrop: ContentDrawScope.() -> Unit = remember(windowBackground) {
        {
            drawRect(windowBackground)
            drawContent()
        }
    }
    // A fresh page source prevents the previous section's retained layer
    // from being reused while switching to Settings.
    val appBackdrop = key(selectedTab, isYtMusicMode, isSoundCloudMode, selectedArtist, playlistBackdropKey, activeScTab, activeYtTab) {
        rememberLayerBackdrop(onDraw = paintBackdrop)
    }
    val useLiquidGlass = playerViewModel.useLiquidGlass.value
    val effectiveEnableBlur = enableBlur && !pureMaterialYou
    val effectiveUseLiquidGlass = useLiquidGlass && !pureMaterialYou
    val isGlassActive = effectiveUseLiquidGlass && isLiquidGlassSupported()
    val appLanguage by playerViewModel.appLanguage
    val currentStrings = remember(appLanguage) { resolveStrings(appLanguage) }

    val activity = context as? android.app.Activity

    BackHandler(enabled = selectedArtist == null && !isYtMusicMode && !isSoundCloudMode && !showNowPlaying) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressTime < 2000L) {
            activity?.finish()
        } else {
            lastBackPressTime = now
            android.widget.Toast.makeText(context, currentStrings.pressBackAgainToExit, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(playerViewModel) {
        for (message in playerViewModel.achievements.notifications) snackbarHostState.showSnackbar(playerViewModel.achievements.notification(message, appLanguage.contentLanguageCode), duration = SnackbarDuration.Short)
    }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            playerViewModel.clearStatusMessage()
        }
    }

    val dialogBlurCount = remember { mutableIntStateOf(0) }
    val dialogBlurRadius by animateDpAsState(
        targetValue = if (dialogBlurCount.intValue > 0 && effectiveEnableBlur) 14.dp else 0.dp,
        animationSpec = tween(180),
        label = "dialogBlur"
    )

    val newYearMode by remember(context) { com.lormusic.app.ui.components.newYearModePreference(context) }
    val snowMode by remember(context) { com.lormusic.app.ui.components.snowModePreference(context) }
    val legacyDesign by remember(context) { com.lormusic.app.ui.components.legacyDesignPreference(context) }
    val newLiquidGlassStyle by remember(context) { com.lormusic.app.ui.components.newLiquidGlassStylePreference(context) }
    val betaTabletMode by remember(context) { com.lormusic.app.ui.components.betaTabletModePreference(context) }
    val screenCfgRoot = androidx.compose.ui.platform.LocalConfiguration.current
    val isTabletLayout = betaTabletMode && (screenCfgRoot.screenWidthDp >= 600 || screenCfgRoot.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
    val dialogOverlayHost = remember { com.lormusic.app.ui.components.DialogOverlayHost() }

    com.lormusic.app.ui.components.ModernGlassProviders(sourceKey=appBackdrop) {
    SideEffect { com.lormusic.app.model.activeAppStrings = currentStrings }
    com.lormusic.app.model.activeAppStrings = currentStrings
    CompositionLocalProvider(
        com.lormusic.app.ui.components.LocalNewYearMode provides newYearMode,
        com.lormusic.app.ui.components.LocalSnowMode provides snowMode,
        com.lormusic.app.ui.components.LocalLegacyDesign provides legacyDesign,
        com.lormusic.app.ui.components.LocalNewLiquidGlassStyle provides newLiquidGlassStyle,
        com.lormusic.app.ui.components.LocalDialogOverlayHost provides dialogOverlayHost,
        com.lormusic.app.ui.components.LocalAppHazeState provides hazeState,
        com.lormusic.app.ui.components.LocalAppBlurEnabled provides effectiveEnableBlur,
        com.lormusic.app.ui.components.LocalDialogBlurCount provides dialogBlurCount,
        com.lormusic.app.ui.components.LocalBackPreview provides { backProgress = it },
        com.lormusic.app.ui.components.LocalPlayerWindow provides playerWindow,
        LocalAppBackdrop provides appBackdrop,
        LocalLiquidGlassEnabled provides isGlassActive,
        LocalBottomControlsHeight provides if (isTabletLayout) 16.dp else bottomControlsHeight,
        LocalLiquidGlassTransparency provides playerViewModel.glassTransparency.value,
        LocalPureMaterialYou provides pureMaterialYou,
        LocalMaterialArrows provides playerViewModel.materialArrows.value,
        LocalStrings provides currentStrings
    ) {
    Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .backPreviewTransform { backProgress }
                .nestedScroll(navBarNestedScrollConnection)
                .then(
                    if (showUpdateDialog && enableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(24.dp)
                    } else {
                        Modifier
                    }
                ),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val mainTabPaneContent: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .beneathFullscreen(playerWindow.settled || lorraineWindow.settled || profileEditorWindow.settled)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val topLevelMode = when {
                        selectedArtist != null -> 3
                        isYtMusicMode -> 1
                        isSoundCloudMode -> 2
                        else -> 0
                    }
                    androidx.activity.compose.PredictiveBackHandler(
                        enabled = isYtMusicMode && activeYtTab == YtMusicTab.HOME && !showProfileEditor && !showAccountAuthModal && publicProfileUserId == null
                    ) { progressFlow ->
                        try {
                            progressFlow.collect { ev ->
                                catalogBackProgress = ev.progress.coerceIn(0f, 1f)
                            }
                            catalogBackProgress = 0f
                            playerViewModel.exitYtMusicMode()
                            selectedTab = LorTab.LIBRARY
                        } catch (_: kotlinx.coroutines.CancellationException) {
                            catalogBackProgress = 0f
                        }
                    }
                    val screenCfg = androidx.compose.ui.platform.LocalConfiguration.current
                    val screenWPx = with(bottomDensity) { screenCfg.screenWidthDp.dp.toPx().coerceAtLeast(1f) }
                    val screenHPx = with(bottomDensity) { screenCfg.screenHeightDp.dp.toPx().coerceAtLeast(1f) }
                    val catalogOrigin = remember(ytMusicButton, screenWPx, screenHPx) {
                        val b = ytMusicButton
                        if (b != null) {
                            androidx.compose.ui.graphics.TransformOrigin(
                                (b.center.x / screenWPx).coerceIn(0.08f, 0.92f),
                                (b.center.y / screenHPx).coerceIn(0.04f, 0.45f)
                            )
                        } else {
                            androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.08f)
                        }
                    }
                    AnimatedContent(
                        targetState = topLevelMode,
                        transitionSpec = {
                            val expandSpec = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.84f, stiffness = 260f)
                            if (targetState == 1 || targetState == 2) {
                                (fadeIn(tween(240)) +
                                    scaleIn(initialScale = 0.22f, transformOrigin = catalogOrigin, animationSpec = expandSpec))
                                    .togetherWith(fadeOut(tween(200)) + scaleOut(targetScale = 1.04f, animationSpec = tween(260)))
                            } else {
                                (fadeIn(tween(220)) + scaleIn(initialScale = 1.04f, animationSpec = tween(260)))
                                    .togetherWith(
                                        fadeOut(tween(220)) +
                                            scaleOut(targetScale = 0.22f, transformOrigin = catalogOrigin, animationSpec = tween(280))
                                    )
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "modeSwitchTransition"
                    ) { mode ->
                        val catalogCorner by transition.animateDp(transitionSpec = { tween(320) }, label = "catalogCorner") {
                            if (it == androidx.compose.animation.EnterExitState.Visible) 0.dp else 40.dp
                        }
                        val isCatalogMode = mode == 1 || mode == 2
                        Box(
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                if (isCatalogMode) {
                                    val p = catalogBackProgress
                                    if (p > 0.005f) {
                                        transformOrigin = catalogOrigin
                                        val s = (1f - 0.65f * p).coerceAtLeast(0.22f)
                                        scaleX = s
                                        scaleY = s
                                        alpha = (1f - 0.45f * p).coerceIn(0.2f, 1f)
                                        shape = RoundedCornerShape((42f * p).dp)
                                        clip = true
                                    } else if (catalogCorner.value > 0.5f) {
                                        shape = RoundedCornerShape(catalogCorner)
                                        clip = true
                                    }
                                }
                            }
                        ) {
                        when (mode) {
                            1 -> {
                                YouTubeMusicScreen(
                                    expressiveHeader = playerViewModel.expressiveHeader.value,
                                    activeTab = activeYtTab,
                                    recentlyPlayed = playerViewModel.getRecentlyPlayedSongs(),
                                    recommendations = ytRecommendations,
                                    radioMixes = ytRadioMixes,
                                    myWaveSongs = ytMyWaveSongs,
                                    searchResults = ytSearchResults,
                                    isLoadingFeed = isLoadingYtFeed,
                                    isSearching = isSearchingYt,
                                    downloadingSongIds = downloadingSongIds,
                                    currentSong = currentSong,
                                    isPlaying = isPlaying,
                                    shuffleOn = shuffleOn,
                                    favoriteIds = playerViewModel.favoriteIds.value,
                                    playlists = playlists,
                                    savedYtSongs = (savedYtSongs + playerViewModel.savedScSongs.value).distinctBy { it.id },
                                    googleAccount = googleAccount,
                                    hazeState = hazeState,
                                    enableBlur = effectiveEnableBlur,
                                    useLiquidGlass = effectiveUseLiquidGlass,
                                    betaSeparateHeaderBubbles = playerViewModel.betaSeparateHeaderBubbles.value,
                                    useMyWaveCoverGradient = playerViewModel.useMyWaveCoverGradient.value,
                                    recentsViewMode = playerViewModel.recentsViewMode.value,
                                    onToggleRecentsViewMode = playerViewModel::setRecentsViewMode,
                                    onSelectTab = playerViewModel::selectYtTab,
                                    onPlayQueue = { list, idx, shuffle, ctx ->
                                        playerViewModel.setQueueAndPlay(list, idx, shuffle, ctx)
                                    },
                                    onTogglePlay = playerViewModel::togglePlayPause,
                                    onToggleFavorite = playerViewModel::toggleFavorite,
                                    onDownloadSongWithTags = playerViewModel::downloadYtSongWithTags,
                                    onSearchQuery = playerViewModel::searchYtMusic,
                                    onRefreshFeed = playerViewModel::refreshYtHomeFeed,
                                    onRefreshMyWave = playerViewModel::refreshYtMyWave,
                                    onSignInNativeAccount = { name, email -> playerViewModel.setGoogleAccount(name, email) },
                                    onSignInWithCookie = playerViewModel::signInWithCookie,
                                    onSignOutGoogle = playerViewModel::signOutGoogle,
                                    onSyncGoogleLibrary = playerViewModel::syncGoogleLibrary,
                                    onCreatePlaylist = playerViewModel::createPlaylist,
                                    onDeletePlaylist = playerViewModel::deletePlaylist,
                                    onSongMoreClick = { songForActionsSheet = it },
                                    onOpenLorProfile = {
                                        if (com.lormusic.app.data.LorAccountManager.isLoggedIn) {
                                            showProfileEditor = true
                                        } else {
                                            showAccountAuthModal = true
                                        }
                                    },
                                    onOpenUserProfile = { uid ->
                                        publicProfileUserId = uid
                                    },
                                    onSwitchToLocal = {
                                        playerViewModel.exitYtMusicMode()
                                        selectedTab = LorTab.LIBRARY
                                    }
                                )
                            }
                            2 -> {
                                SoundCloudScreen(
                                    expressiveHeader = playerViewModel.expressiveHeader.value,
                                    activeTab = activeScTab,
                                    onSelectTab = { playerViewModel.selectScTab(it) },
                                    charts = playerViewModel.soundCloudCharts.value,
                                    likes = playerViewModel.soundCloudLikes.value,
                                    searchResults = playerViewModel.soundCloudSearchResults.value,
                                    savedSongs = playerViewModel.savedScSongs.value,
                                    currentSong = currentSong,
                                    isPlaying = isPlaying,
                                    shuffleOn = shuffleOn,
                                    isFavorite = playerViewModel::isFavorite,
                                    onToggleFavorite = playerViewModel::toggleFavorite,
                                    onPlayQueue = { list, idx, shuffle, ctx ->
                                        playerViewModel.setQueueAndPlay(list, idx, shuffle, ctx)
                                    },
                                    onSearch = playerViewModel::searchSoundCloud,
                                    onRefreshCharts = playerViewModel::loadSoundCloudCharts,
                                    profile = playerViewModel.soundCloudProfile.value,
                                    onSignInSuccess = playerViewModel::onSoundCloudAuthSuccess,
                                    onSignOut = playerViewModel::signOutSoundCloud,
                                    playlists = playlists,
                                    onAddToPlaylist = playerViewModel::addSongToPlaylist,
                                    onCreateNewPlaylistWithSong = { name, song, isUnified ->
                                        playerViewModel.createPlaylist(name, listOf(song), isUnified = isUnified)
                                    },
                                    onSwitchToLocal = {
                                        playerViewModel.isSoundCloudMode.value = false
                                        selectedTab = LorTab.LIBRARY
                                    },
                                    isLoadingCharts = playerViewModel.isLoadingSoundCloud.value,
                                    isSearching = playerViewModel.isSearchingSoundCloud.value,
                                    hazeState = hazeState,
                                    enableBlur = effectiveEnableBlur,
                                    useLiquidGlass = effectiveUseLiquidGlass,
                                    betaSeparateHeaderBubbles = playerViewModel.betaSeparateHeaderBubbles.value
                                )
                            }
                            3 -> {
                                val currentArtist = selectedArtist
                                if (currentArtist != null) {
                                    val artistData = playerViewModel.currentArtistProfileData.value
                                    val artistSongs = playerViewModel.getArtistSongs(currentArtist)
                                    val topTracks = playerViewModel.getArtistTopTracks(currentArtist)
                                    val albums = playerViewModel.getArtistAlbums(currentArtist)
                                    val singles = playerViewModel.getArtistSingles(currentArtist)

                                    val effectiveDur = (if (durationMs > 0) durationMs else currentSong?.durationMs ?: 1L).coerceAtLeast(1L)
                                    val playerProgress = (positionMs.toFloat() / effectiveDur.toFloat()).coerceIn(0f, 1f)

                                    ArtistProfileDialog(
                                        miniPlayerHazeState = hazeState,
                                        artistName = currentArtist,
                                        allArtistSongs = artistSongs,
                                        topTracks = topTracks,
                                        albums = albums,
                                        singlesAndEPs = singles,
                                        currentSong = currentSong,
                                        isPlaying = isPlaying,
                                        shuffleOn = shuffleOn,
                                        isFavorite = playerViewModel::isFavorite,
                                        progress = playerProgress,
                                        initialAvatarUrl = artistData?.avatarUrl,
                                        enableBlur = effectiveEnableBlur,
                                        useLiquidGlass = effectiveUseLiquidGlass,
                                        onDismiss = playerViewModel::closeArtistProfile,
                                        onPlaySongAt = { list, idx -> playerViewModel.setQueueAndPlay(list, idx, false) },
                                        onPlayAll = { list, shuffle -> playerViewModel.setQueueAndPlay(list, 0, shuffle) },
                                        onToggleFavorite = playerViewModel::toggleFavorite,
                                        onSongMoreClick = { songForActionsSheet = it },
                                        onTogglePlay = playerViewModel::togglePlayPause,
                                        onPrevious = playerViewModel::skipPrevious,
                                        onNext = playerViewModel::skipNext,
                                        onOpenPlayer = {
                                            showNowPlaying = true
                                        }
                                    )
                                }
                            }
                            else -> {
                                AnimatedContent(
                                    targetState = selectedTab to (isBottomLocalSearchActive && selectedTab == LorTab.LIBRARY),
                                    transitionSpec = {
                                        val navOrder = playerViewModel.navTabOrder.value
                                        val initIdx = if (initialState.second) navOrder.size else navOrder.indexOf(initialState.first)
                                        val targetIdx = if (targetState.second) navOrder.size else navOrder.indexOf(targetState.first)
                                        val forward = targetIdx >= initIdx
                                        val enterSlide = slideInHorizontally(
                                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                                            initialOffsetX = { if (forward) it / 8 else -it / 8 }
                                        ) + fadeIn(tween(220))
                                        val exitSlide = slideOutHorizontally(
                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                            targetOffsetX = { if (forward) -it / 8 else it / 8 }
                                        ) + fadeOut(tween(180))
                                        enterSlide.togetherWith(exitSlide)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    label = "tabTransition"
                                ) { (tab, localSearchOn) ->
                                    when (tab) {
                                        LorTab.LIBRARY -> if (localSearchOn) {
                                            LocalSearchScreen(
                                                songs = allSongs.filter { !hiddenSongIds.contains(it.id) },
                                                currentSong = currentSong,
                                                isPlaying = isPlaying,
                                                favoriteIds = favoriteIds,
                                                hazeState = hazeState,
                                                enableBlur = effectiveEnableBlur,
                                                useLiquidGlass = effectiveUseLiquidGlass,
                                                onPlaySong = { list, idx ->
                                                    playerViewModel.setQueueAndPlay(list, idx, false)
                                                },
                                                onToggleFavorite = playerViewModel::toggleFavorite,
                                                onSongMoreClick = { songForActionsSheet = it },
                                                onClose = { isBottomLocalSearchActive = false }
                                            )
                                        } else LibraryScreen(
                                            expressiveHeader = playerViewModel.expressiveHeader.value,
                                            songs = allSongs,
                                            currentSong = currentSong,
                                            isPlaying = isPlaying,
                                            shuffleOn = shuffleOn,
                                            favoriteIds = favoriteIds,
                                            hiddenSongIds = hiddenSongIds,
                                            betaTesterJokes = playerViewModel.betaTesterJokes.value,
                                            hideDemoTracks = hideDemoTracks,
                                            enableBlur = effectiveEnableBlur,
                                            useLiquidGlass = effectiveUseLiquidGlass,
                                            betaExpandingSearch = playerViewModel.betaExpandingSearch.value,
                                            onCloseExternalSearch = { isBottomLocalSearchActive = false },
                                            showTopSearchBar = false,
                                            externalSearchActive = isBottomLocalSearchActive,
                                            selectedFilter = selectedFilter,
                                            selectedSort = selectedSort,
                                            hasStoragePermission = hasStoragePermission,
                                            isScanningLocal = isScanningLocal,
                                            hazeState = hazeState,
                                            onSelectFilter = playerViewModel::setLibraryFilter,
                                            onSelectSort = playerViewModel::setSortOption,
                                            onRequestPermissionAndScan = {
                                                if (hasStoragePermission) {
                                                    playerViewModel.rescanLocalMusic()
                                                } else {
                                                    permissionLauncher.launch(requiredPermission)
                                                }
                                            },
                                            onPlayQueue = { list, idx, shuffle, ctx ->
                                                playerViewModel.setQueueAndPlay(list, idx, shuffle, ctx)
                                            },
                                            onToggleFavorite = playerViewModel::toggleFavorite,
                                            onSongMoreClick = { songForActionsSheet = it },
                                            onOpenLorraine = { button -> lorraineButton = button; showLorraine = true },
                                            onOpenTagFix = { showTagFixSheet = true },
                                            onOpenYtMusic = { btn -> ytMusicButton = btn; playerViewModel.enterYtMusicMode() },
                                            onOpenSoundCloud = { playerViewModel.enterSoundCloudMode() }
                                        )

                                        LorTab.PLAYLISTS -> PlaylistsScreen(
                                            onBackdropPage = { playlistBackdropKey = it },
                                            expressiveHeader = playerViewModel.expressiveHeader.value,
                                            playlists = playlists + listOfNotNull(playerViewModel.hiddenTracksPlaylist()),
                                            onRestoreHiddenSong = { pendingTrackVisibility = it to false },
                                            allSongs = allSongs.filter { !hiddenSongIds.contains(it.id) },
                                            currentSong = currentSong,
                                            isPlaying = isPlaying,
                                            shuffleOn = shuffleOn,
                                            favoriteIds = favoriteIds,
                                            topPlayedSong = playerViewModel.topPlayedSong.value,
                                            totalListeningTimeMs = playerViewModel.totalListeningTimeMs.value,
                                            topAlbum = playerViewModel.topAlbum.value,
                                            onPlayQueue = { list, idx, shuffle, ctx ->
                                                playerViewModel.setQueueAndPlay(list, idx, shuffle, ctx)
                                            },
                                            onCreatePlaylist = playerViewModel::createPlaylist,
                                            onCreateUnifiedPlaylist = { name, songs ->
                                                playerViewModel.createPlaylist(name, songs, isUnified = true)
                                            },
                                            onDeletePlaylist = playerViewModel::deletePlaylist,
                                            onAddSongToPlaylist = playerViewModel::addSongToPlaylist,
                                            onAddSongsToPlaylist = playerViewModel::addSongsToPlaylist,
                                            onRemoveSongFromPlaylist = playerViewModel::removeSongFromPlaylist,
                                            onToggleFavorite = playerViewModel::toggleFavorite,
                                            hazeState = hazeState,
                                            enableBlur = effectiveEnableBlur,
                                            useLiquidGlass = effectiveUseLiquidGlass,
                                            onBackToLibrary = { selectedTab = LorTab.LIBRARY }
                                        )

                                        LorTab.NEWS -> {
                                            com.lormusic.app.ui.screens.NewsScreen(
                                                appLanguage = appLanguage,
                                                hazeState = hazeState,
                                                enableBlur = effectiveEnableBlur,
                                                useLiquidGlass = effectiveUseLiquidGlass,
                                                onPauseMusic = { if (isPlaying) playerViewModel.togglePlayPause() },
                                                onBackToLibrary = { selectedTab = LorTab.LIBRARY },
                                                onOpenNavigationSettings = {
                                                    openNavigationRequest = true
                                                    selectedTab = LorTab.SETTINGS
                                                },
                                                onOpenUserProfile = { uid -> publicProfileUserId = uid },
                                                currentPlayingSongId = currentSong?.id,
                                                isCurrentlyPlaying = isPlaying,
                                                onPlayFavTrack = { fav -> playerViewModel.playProfileTrack(fav) }
                                            )
                                        }

                                        LorTab.SETTINGS -> {
                                            val visibleTotalSongs = remember(allSongs, hideDemoTracks, hiddenSongIds) {
                                                allSongs.count {
                                                    (!hideDemoTracks || it.isLocal) && !hiddenSongIds.contains(it.id)
                                                }
                                            }
                                            ProfileScreen(
                                                restoreSystemCategory = restoreSystemCategory,
                                                onSystemCategoryRestored = { restoreSystemCategory = false },
                                                onOpenSystemDocument = { document ->
                                                    restoreSystemCategory = true
                                                    systemDocument = document
                                                },
                                                openLiquidGlass = glassRequest,
                                                onLiquidGlassOpened = { glassRequest = false },
                                                openNavigation = openNavigationRequest,
                                                onNavigationOpened = { openNavigationRequest = false },
                                                openLorraineSettings = openLorraineSettingsRequest,
                                                onLorraineSettingsOpened = { openLorraineSettingsRequest = false },
                                                returnToLorraineOnBack = returnToLorraineFromSettings,
                                                onReturnToLorraine = {
                                                    returnToLorraineFromSettings = false
                                                    showLorraine = true
                                                },
                                                expressiveHeader = playerViewModel.expressiveHeader.value,
                                                materialArrows = playerViewModel.materialArrows.value,
                                                onToggleExpressiveHeader = playerViewModel::setExpressiveHeader,
                                                onToggleMaterialArrows = playerViewModel::setMaterialArrows,
                                                expressiveNavigation = playerViewModel.expressiveNavigation.value,
                                                onToggleExpressiveNavigation = playerViewModel::setExpressiveNavigation,
                                                navTabOrder = playerViewModel.navTabOrder.value,
                                                ytNavTabOrder = playerViewModel.ytNavTabOrder.value,
                                                scNavTabOrder = playerViewModel.scNavTabOrder.value,
                                                onUpdateYtNavTabOrder = playerViewModel::setYtNavTabOrder,
                                                onUpdateScNavTabOrder = playerViewModel::setScNavTabOrder,
                                                onUpdateNavTabOrder = playerViewModel::setNavTabOrder,
                                                totalSongsCount = visibleTotalSongs,
                                                localSongsCount = localSongsCount,
                                                favoritesCount = favoriteIds.size,
                                                playlistsCount = playlists.size,
                                                themeMode = themeMode,
                                                accentColor = playerViewModel.accentColor.value,
                                                useDynamicColor = useDynamicColor,
                                                useSquigglySlider = useSquigglySlider,
                                                enableBlur = enableBlur,
                                                pureMaterialYou = pureMaterialYou,
                                                showNavBarLabels = playerViewModel.showNavBarLabels.value,
                                                useLiquidGlass = playerViewModel.useLiquidGlass.value,
                                                glassTransparency = playerViewModel.glassTransparency.value,
                                                onGlassTransparencyChange = playerViewModel::setGlassTransparency,
                                                hazeState = hazeState,
                                                useDynamicPlayerColors = playerViewModel.useDynamicPlayerColors.value,
                                                enableBetaUpdates = playerViewModel.enableBetaUpdates.value,
                                                betaExpandingSearch = playerViewModel.betaExpandingSearch.value,
                                                betaSeparateHeaderBubbles = playerViewModel.betaSeparateHeaderBubbles.value,
                                                betaDynamicPlaybackContext = playerViewModel.betaDynamicPlaybackContext.value,
                                                betaAutoHideNavBar = betaAutoHideNavBar,
                                                betaTesterJokes = playerViewModel.betaTesterJokes.value,
                                                betaTesterJokesUnlocked = playerViewModel.betaTesterJokesUnlocked.value,
                                                onUnlockBetaTesterJokes = playerViewModel::unlockBetaTesterJokes,
                                                onToggleBetaTesterJokes = playerViewModel::setBetaTesterJokes,
                                                onOpenUpdaterPreview = { showUpdaterPreview = true },
                                                onReplayOnboarding = { replayOnboardingPreview = true },
                                                onOpenAccountAuth = { showAccountAuthModal = true },
                                                onOpenProfileEditor = { showProfileEditor = true },
                                                onOpenDevices = { showDevicesScreen = true },
                                                onOpenFriends = { showFriendsScreen = true },
                                                onSyncLibraryNow = {
                                                    accountSyncScope.launch {
                                                        com.lormusic.app.data.LorCloudSync.pushLibrary(context)
                                                        if (com.lormusic.app.data.LorCloudSync.pullLibrary(context)) {
                                                            playerViewModel.reloadSyncedLibrary()
                                                        }
                                                    }
                                                },
                                                betaHideDividers = playerViewModel.betaHideDividers.value,
                                                useAlbumArtGradient = playerViewModel.useAlbumArtGradient.value,
                                                useMyWaveCoverGradient = playerViewModel.useMyWaveCoverGradient.value,
                                                autoTagFixEnabled = playerViewModel.autoTagFixEnabled.value,
                                                appLanguage = appLanguage,
                                                enablePlayerSwipe = enablePlayerSwipe,
                                                hideDemoTracks = hideDemoTracks,
                                                selectedAppIcon = selectedAppIcon,
                                                playbackSpeed = playbackSpeed,
                                                sleepTimerRemainingSec = sleepTimerRemainingSec,
                                                onChangeThemeMode = playerViewModel::setThemeMode,
                                                onChangeAccentColor = playerViewModel::setAccentColor,
                                                onToggleDynamicColor = playerViewModel::setUseDynamicColor,
                                                onToggleSquigglySlider = playerViewModel::setUseSquigglySlider,
                                                onToggleBlur = playerViewModel::setEnableBlur,
                                                onTogglePureMaterialYou = playerViewModel::setPureMaterialYou,
                                                onToggleShowNavBarLabels = playerViewModel::setShowNavBarLabels,
                                                onToggleLiquidGlass = playerViewModel::setUseLiquidGlass,
                                                onToggleDynamicPlayerColors = playerViewModel::setUseDynamicPlayerColors,
                                                onToggleBetaUpdates = playerViewModel::setEnableBetaUpdates,
                                                onToggleBetaExpandingSearch = playerViewModel::setBetaExpandingSearch,
                                                onToggleBetaSeparateHeaderBubbles = playerViewModel::setBetaSeparateHeaderBubbles,
                                                onToggleBetaDynamicPlaybackContext = playerViewModel::setBetaDynamicPlaybackContext,
                                                onToggleBetaAutoHideNavBar = playerViewModel::setBetaAutoHideNavBar,
                                                onToggleBetaHideDividers = playerViewModel::setBetaHideDividers,
                                                onToggleAlbumArtGradient = playerViewModel::setUseAlbumArtGradient,
                                                onToggleMyWaveCoverGradient = playerViewModel::setUseMyWaveCoverGradient,
                                                onToggleAutoTagFix = playerViewModel::setAutoTagFixEnabled,
                                                onSelectLanguage = playerViewModel::setAppLanguage,
                                                onTogglePlayerSwipe = playerViewModel::setEnablePlayerSwipe,
                                                onToggleHideDemoTracks = playerViewModel::setHideDemoTracks,
                                                onSelectAppIcon = playerViewModel::setAppIconOption,
                                                onChangePlaybackSpeed = playerViewModel::setPlaybackSpeed,
                                                onSetSleepTimer = playerViewModel::setSleepTimer,
                                                onRescanLocalMusic = {
                                                    if (hasStoragePermission) {
                                                        playerViewModel.rescanLocalMusic()
                                                    } else {
                                                        permissionLauncher.launch(requiredPermission)
                                                    }
                                                },
                                                onOpenTagFix = { showTagFixSheet = true },
                                                onExportBackup = playerViewModel::exportBackup,
                                                onImportBackup = playerViewModel::importBackup,
                                                onCheckForUpdates = { playerViewModel.checkForUpdates(silent = false) },
                                                onCategoryOpenChange = { settingsCategoryOpen = it },
                                                onBackToLibrary = { selectedTab = LorTab.LIBRARY }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = bottomControlsHeight + 8.dp)
                ) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(horizontal = 20.dp),
                        snackbar = { data ->
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                tonalElevation = 6.dp,
                                shadowElevation = 8.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (data.visuals.message.startsWith("Достижение открыто · ")) Icons.Filled.EmojiEvents else Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = data.visuals.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    data.visuals.actionLabel?.let { actionLabel ->
                                        TextButton(
                                            onClick = { data.performAction() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = actionLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clipToBounds()
                ) {
                    if (effectiveEnableBlur) {
                        val background = MaterialTheme.colorScheme.background
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp)
                            .bottomBackdropBlur(hazeState, background))
                    }

                    val inSettingsCategory = selectedTab == LorTab.SETTINGS && settingsCategoryOpen && !isYtMusicMode && !isSoundCloudMode
                    val dockAvailable = selectedArtist == null && !inSettingsCategory
                    val compactDock = dockAvailable && betaAutoHideNavBar && isNavBarHidden
                    val navBarBottomExtraPadding by animateDpAsState(
                        targetValue = if (!dockAvailable) 16.dp else 0.dp,
                        animationSpec = tween(360, easing = FastOutSlowInEasing),
                        label = "navBarBottomExtraPadding"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { size -> bottomControlsHeight = with(bottomDensity) { size.height.toDp() } }
                            .navigationBarsPadding()
                            .padding(bottom = if (selectedArtist != null) 6.dp else navBarBottomExtraPadding)
                    ) {
                        AnimatedVisibility(
                            visible = downloadingSongIds.isNotEmpty(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            val activeSongId = downloadingSongIds.firstOrNull()
                            val activeSong = activeSongId?.let { id ->
                                playerViewModel.downloadingSongs.value[id]
                                    ?: allSongs.firstOrNull { it.id == id }
                                    ?: savedYtSongs.firstOrNull { it.id == id }
                                    ?: ytSearchResults.firstOrNull { it.id == id }
                                    ?: ytRecommendations.firstOrNull { it.id == id }
                                    ?: currentSong?.takeIf { it.id == id }
                            }
                            val progressFrac = activeSongId?.let { playerViewModel.downloadProgress.value[it] } ?: 0f
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                tonalElevation = 6.dp,
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Download,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = activeSong?.let { "${currentStrings.downloadingSong}: ${it.title}" }
                                                ?: currentStrings.downloadingSong,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (progressFrac > 0f) {
                                            Text(
                                                text = "${(progressFrac * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    WavyLinearProgressIndicator(
                                        progress = if (progressFrac > 0f) progressFrac else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(16.dp),
                                        activeColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        // 1:1 collapse motion ported from BitChord's FloatingTabBar.
                        SharedTransitionLayout(Modifier.fillMaxWidth()) {
                            AnimatedContent(
                                targetState = compactDock,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                contentAlignment = Alignment.BottomCenter,
                                label = "floatingTabBar"
                            ) { inline ->
                                SideEffect { com.lormusic.app.model.activeAppStrings = currentStrings }
    com.lormusic.app.model.activeAppStrings = currentStrings
    CompositionLocalProvider(
                                    LocalDockSharedScope provides this@SharedTransitionLayout,
                                    LocalDockVisibilityScope provides this@AnimatedContent
                                ) {
                                    if (!isTabletLayout) {
                                    if (inline) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val circle = androidx.compose.foundation.shape.CircleShape
                                            IconButton(
                                                onClick = {
                                                    navBarNestedScrollConnection.expand()
                                                    when {
                                                        isYtMusicMode && activeYtTab == YtMusicTab.SEARCH -> playerViewModel.selectYtTab(YtMusicTab.HOME)
                                                        isSoundCloudMode && activeScTab == ScTab.SEARCH -> playerViewModel.selectScTab(ScTab.HOME)
                                                        !isYtMusicMode && !isSoundCloudMode && isBottomLocalSearchActive -> isBottomLocalSearchActive = false
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .dockSharedElement("tabGroup", zIndexInOverlay = 1f)
                                                    .liquidGlassBubble(circle, hazeState, effectiveEnableBlur, effectiveUseLiquidGlass)
                                            ) {
                                                val icon = when {
                                                    isYtMusicMode -> if (activeYtTab == YtMusicTab.SEARCH) Icons.Filled.Home else activeYtTab.filled
                                                    isSoundCloudMode -> if (activeScTab == ScTab.SEARCH) Icons.Filled.Home else activeScTab.filled
                                                    isBottomLocalSearchActive -> Icons.Filled.Home
                                                    else -> selectedTab.filled
                                                }
                                                Box(Modifier.dockSharedElement("activeTabIcon", zIndexInOverlay = 1f)) {
                                                    Icon(
                                                        icon,
                                                        if (icon == Icons.Filled.Home) YtMusicTab.HOME.getDisplayName(currentStrings)
                                                        else currentStrings.actions,
                                                        tint = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            if (currentSong != null) {
                                                Row(
                                                    Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .dockSharedElement("accessory")
                                                        .miniPlayerBar()
                                                        .liquidGlassBubble(
                                                            RoundedCornerShape(24.dp), hazeState, effectiveEnableBlur, effectiveUseLiquidGlass
                                                        )
                                                        .padding(start = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    currentSong?.let { song ->
                                                        SongArtwork(
                                                            song.coverColorSeed,
                                                            Modifier.size(34.dp).miniPlayerCover(),
                                                            song.albumArtUri,
                                                            song.uri,
                                                            cornerRadius = 7.dp
                                                        )
                                                        TextButton(
                                                            onClick = { showNowPlaying = true },
                                                            modifier = Modifier.weight(1f),
                                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                                        ) {
                                                            Column(Modifier.fillMaxWidth()) {
                                                                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                                                                Text(
                                                                    song.artist,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    style = MaterialTheme.typography.labelSmall
                                                                )
                                                            }
                                                        }
                                                        IconButton(playerViewModel::togglePlayPause, Modifier.size(40.dp)) {
                                                            Icon(
                                                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                                null,
                                                                tint = MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Spacer(Modifier.weight(1f))
                                            }
                                            IconButton(
                                                onClick = {
                                                    navBarNestedScrollConnection.expand()
                                                    when {
                                                        isYtMusicMode -> playerViewModel.selectYtTab(YtMusicTab.SEARCH)
                                                        isSoundCloudMode -> playerViewModel.selectScTab(ScTab.SEARCH)
                                                        else -> {
                                                            selectedTab = LorTab.LIBRARY
                                                            isBottomLocalSearchActive = true
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .dockSharedElement("standaloneTab", zIndexInOverlay = 1f)
                                                    .liquidGlassBubble(circle, hazeState, effectiveEnableBlur, effectiveUseLiquidGlass)
                                            ) {
                                                Icon(Icons.Filled.Search, currentStrings.searchTitle, tint = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    } else {
                                        Column {
                                            AnimatedVisibility(
                                                visible = currentSong != null,
                                                enter = fadeIn(tween(220)) + slideInVertically { it / 2 },
                                                exit = fadeOut(tween(180)) + slideOutVertically { it / 2 }
                                            ) {
                                                currentSong?.let { song ->
                                                    val effectiveDur = (if (durationMs > 0) durationMs else song.durationMs).coerceAtLeast(1L)
                                                    Box(Modifier.fillMaxWidth().dockSharedElement("accessory")) { MiniPlayer(
                                                        song = song,
                                                        isPlaying = isPlaying,
                                                        isFavorite = playerViewModel.isFavorite(song.id),
                                                        progress = (positionMs.toFloat() / effectiveDur.toFloat()).coerceIn(0f, 1f),
                                                        hazeState = hazeState,
                                                        enableBlur = effectiveEnableBlur,
                                                        useLiquidGlass = effectiveUseLiquidGlass,
                                                        enableSwipe = enablePlayerSwipe,
                                                        onTogglePlay = playerViewModel::togglePlayPause,
                                                        onPrevious = playerViewModel::skipPrevious,
                                                        onNext = playerViewModel::skipNext,
                                                        onToggleFavorite = { playerViewModel.toggleFavorite(song) },
                                                        onOpen = { showNowPlaying = true }
                                                    ) }
                                                }
                                            }

                                            AnimatedVisibility(
                                                visible = dockAvailable,
                                                enter = expandVertically(tween(360, easing = FastOutSlowInEasing), expandFrom = Alignment.Top, clip = false) +
                                                    slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(260)),
                                                exit = shrinkVertically(tween(360, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top, clip = false) +
                                                    slideOutVertically(tween(360, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(240))
                                            ) {
                                                if (isYtMusicMode) {
                                                    YtMusicBottomNavBar(
                                                        tabOrder = playerViewModel.ytNavTabOrder.value,
                                                        useExpressive = playerViewModel.expressiveNavigation.value,
                                                        selected = activeYtTab,
                                                        onSelect = { tab ->
                                                            playerViewModel.selectYtTab(tab)
                                                        },
                                                        hazeState = hazeState,
                                                        enableBlur = effectiveEnableBlur,
                                                        useLiquidGlass = effectiveUseLiquidGlass,
                                                        showBottomSearchButton = true,
                                                        showLabels = playerViewModel.showNavBarLabels.value
                                                    )
                                                } else if (isSoundCloudMode) {
                                                    ScMusicBottomNavBar(
                                                        tabOrder = playerViewModel.scNavTabOrder.value,
                                                        useExpressive = playerViewModel.expressiveNavigation.value,
                                                        selected = activeScTab,
                                                        onSelect = { tab: com.lormusic.app.ui.components.ScTab ->
                                                            playerViewModel.selectScTab(tab)
                                                        },
                                                        hazeState = hazeState,
                                                        enableBlur = effectiveEnableBlur,
                                                        useLiquidGlass = effectiveUseLiquidGlass,
                                                        showBottomSearchButton = true,
                                                        showLabels = playerViewModel.showNavBarLabels.value
                                                    )
                                                } else {
                                                    LorBottomNavBar(
                                                        useExpressive = playerViewModel.expressiveNavigation.value,
                                                        tabOrder = playerViewModel.navTabOrder.value,
                                                        selected = selectedTab,
                                                        onSelect = { tab ->
                                                            selectedTab = tab
                                                            isBottomLocalSearchActive = false
                                                        },
                                                        hazeState = hazeState,
                                                        enableBlur = effectiveEnableBlur,
                                                        useLiquidGlass = effectiveUseLiquidGlass,
                                                        showBottomSearchButton = true,
                                                        showLabels = playerViewModel.showNavBarLabels.value,
                                                        isLocalSearchActive = isBottomLocalSearchActive && selectedTab == LorTab.LIBRARY,
                                                        onToggleLocalSearch = {
                                                            if (selectedTab != LorTab.LIBRARY) {
                                                                selectedTab = LorTab.LIBRARY
                                                                isBottomLocalSearchActive = true
                                                            } else {
                                                                isBottomLocalSearchActive = !isBottomLocalSearchActive
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    } // end if (!isTabletLayout)
                                }
                            }
                        }
                    }
                }
                } // end mainTabPaneContent

                if (isTabletLayout) {
                    val paneShape = RoundedCornerShape(28.dp)
                    val paneBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.lormusic.app.ui.components.TabletSideNavRail(
                            tabOrder = playerViewModel.navTabOrder.value,
                            selected = selectedTab,
                            onSelect = { tab ->
                                if (isYtMusicMode) playerViewModel.exitYtMusicMode()
                                if (isSoundCloudMode) playerViewModel.exitSoundCloudMode()
                                isBottomLocalSearchActive = false
                                selectedTab = tab
                            },
                            isSearchActive = isBottomLocalSearchActive && selectedTab == LorTab.LIBRARY,
                            onToggleSearch = {
                                if (isYtMusicMode) playerViewModel.selectYtTab(YtMusicTab.SEARCH)
                                else if (isSoundCloudMode) playerViewModel.selectScTab(ScTab.SEARCH)
                                else {
                                    selectedTab = LorTab.LIBRARY
                                    isBottomLocalSearchActive = !isBottomLocalSearchActive
                                }
                            },
                            hazeState = hazeState,
                            enableBlur = effectiveEnableBlur,
                            useLiquidGlass = effectiveUseLiquidGlass
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(paneShape)
                                .border(1.dp, paneBorder, paneShape)
                        ) {
                            mainTabPaneContent()
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                                .clip(paneShape)
                                .border(1.dp, paneBorder, paneShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            val activeSong = currentSong
                            if (activeSong != null) {
                                NowPlayingScreen(
                                    song = activeSong,
                                    isPlaying = isPlaying,
                                    isFavorite = playerViewModel.isFavorite(activeSong.id),
                                    positionMs = positionMs,
                                    durationMs = durationMs,
                                    shuffleOn = shuffleOn,
                                    repeatMode = repeatMode,
                                    playbackSpeed = playbackSpeed,
                                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                                    queue = queue,
                                    lyrics = currentLyrics,
                                    isLoadingLyrics = isLoadingLyrics,
                                    useSquigglySlider = useSquigglySlider,
                                    useAlbumArtGradient = playerViewModel.useAlbumArtGradient.value,
                                    enableSwipe = enablePlayerSwipe,
                                    betaDynamicPlaybackContext = playerViewModel.betaDynamicPlaybackContext.value,
                                    playbackContext = playerViewModel.currentPlaybackContext.value,
                                    useDynamicPlayerColors = playerViewModel.useDynamicPlayerColors.value,
                                    enableBlur = effectiveEnableBlur,
                                    useLiquidGlass = effectiveUseLiquidGlass,
                                    playlists = playlists,
                                    isDownloading = downloadingSongIds.contains(activeSong.id),
                                    downloadProgressFraction = playerViewModel.downloadProgress.value[activeSong.id] ?: 0f,
                                    onAddToPlaylist = { plId, targetSong -> playerViewModel.addSongToPlaylist(plId, targetSong) },
                                    onRemoveFromPlaylist = { plId, songId -> playerViewModel.removeSongFromPlaylist(plId, songId) },
                                    onCreatePlaylist = { name -> playerViewModel.createPlaylist(name, listOf(activeSong)) },
                                    onDownloadTrack = {
                                        if (activeSong.isRemoteSc || activeSong.id.startsWith("sc_") || activeSong.uri.startsWith("sc://")) {
                                            playerViewModel.downloadScSongWithTags(activeSong)
                                        } else {
                                            playerViewModel.downloadYtSongWithTags(activeSong)
                                        }
                                    },
                                    onTogglePlay = playerViewModel::togglePlayPause,
                                    onNext = playerViewModel::skipNext,
                                    onPrevious = playerViewModel::skipPrevious,
                                    onSeek = playerViewModel::seekTo,
                                    onToggleShuffle = playerViewModel::toggleShuffle,
                                    onCycleRepeat = playerViewModel::cycleRepeatMode,
                                    onToggleFavorite = { playerViewModel.toggleFavorite(activeSong) },
                                    onCycleSpeed = {
                                        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                        val nextIdx = (speeds.indexOf(playbackSpeed) + 1) % speeds.size
                                        playerViewModel.setPlaybackSpeed(speeds[nextIdx])
                                    },
                                    onSelectSleepTimer = playerViewModel::setSleepTimer,
                                    onPlayFromQueue = { idx -> playerViewModel.setQueueAndPlay(queue, idx, false) },
                                    onRemoveFromQueue = playerViewModel::removeQueueItemAt,
                                    onRefreshLyrics = { playerViewModel.loadLyricsFor(activeSong) },
                                    onTranslateLyrics = {
                                        val target = when (appLanguage) {
                                            AppLanguage.KK -> "kk"
                                            AppLanguage.UK -> "uk"
                                            AppLanguage.EN -> "en"
                                            AppLanguage.PL -> "pl"
                                            AppLanguage.DE -> "de"
                                            AppLanguage.SYSTEM -> java.util.Locale.getDefault().language
                                                .takeIf { it in setOf("ru", "en", "uk", "pl", "de") } ?: "ru"
                                            else -> "ru"
                                        }
                                        playerViewModel.translateCurrentLyrics(target)
                                    },
                                    onOpenSongActions = { songForActionsSheet = activeSong },
                                    onOpenTagEditor = { songForTagEditor = activeSong },
                                    onOpenArtistProfile = { artist -> playerViewModel.openArtistProfile(artist) },
                                    onSelectAudioDevice = playerViewModel::setPreferredAudioDevice,
                                    onClose = {}
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = betaText(
                                            "Выберите трек для воспроизведения",
                                            "Select a track to play",
                                            "Виберіть трек для відтворення",
                                            "Wähle einen Titel zum Abspielen",
                                            "Wybierz utwór do odtworzenia"
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    mainTabPaneContent()
                }

                com.lormusic.app.ui.components.PlayerWindow(
                    state = playerWindow,
                    open = !isTabletLayout && showNowPlaying && currentSong != null,
                    song = currentSong,
                    onBack = { showNowPlaying = false }
                ) {
                    currentSong?.let { song ->
                        Surface(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            NowPlayingScreen(
                                song = song,
                                isPlaying = isPlaying,
                                isFavorite = playerViewModel.isFavorite(song.id),
                                positionMs = positionMs,
                                durationMs = durationMs,
                                shuffleOn = shuffleOn,
                                repeatMode = repeatMode,
                                playbackSpeed = playbackSpeed,
                                sleepTimerRemainingSec = sleepTimerRemainingSec,
                                queue = queue,
                                lyrics = currentLyrics,
                                isLoadingLyrics = isLoadingLyrics,
                                useSquigglySlider = useSquigglySlider,
                                useAlbumArtGradient = playerViewModel.useAlbumArtGradient.value,
                                enableSwipe = enablePlayerSwipe,
                                betaDynamicPlaybackContext = playerViewModel.betaDynamicPlaybackContext.value,
                                playbackContext = playerViewModel.currentPlaybackContext.value,
                                useDynamicPlayerColors = playerViewModel.useDynamicPlayerColors.value,
                                enableBlur = effectiveEnableBlur,
                                useLiquidGlass = effectiveUseLiquidGlass,
                                playlists = playlists,
                                isDownloading = downloadingSongIds.contains(song.id),
                                downloadProgressFraction = playerViewModel.downloadProgress.value[song.id] ?: 0f,
                                onAddToPlaylist = { plId, targetSong -> playerViewModel.addSongToPlaylist(plId, targetSong) },
                                onRemoveFromPlaylist = { plId, songId -> playerViewModel.removeSongFromPlaylist(plId, songId) },
                                onCreatePlaylist = { name -> playerViewModel.createPlaylist(name, listOf(song)) },
                                onDownloadTrack = {
                                    if (song.isRemoteSc || song.id.startsWith("sc_") || song.uri.startsWith("sc://")) {
                                        playerViewModel.downloadScSongWithTags(song)
                                    } else {
                                        playerViewModel.downloadYtSongWithTags(song)
                                    }
                                },
                                onTogglePlay = playerViewModel::togglePlayPause,
                                onNext = playerViewModel::skipNext,
                                onPrevious = playerViewModel::skipPrevious,
                                onSeek = playerViewModel::seekTo,
                                onToggleShuffle = playerViewModel::toggleShuffle,
                                onCycleRepeat = playerViewModel::cycleRepeatMode,
                                onToggleFavorite = { playerViewModel.toggleFavorite(song) },
                                onCycleSpeed = {
                                    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                    val nextIdx = (speeds.indexOf(playbackSpeed) + 1) % speeds.size
                                    playerViewModel.setPlaybackSpeed(speeds[nextIdx])
                                },
                                onSelectSleepTimer = playerViewModel::setSleepTimer,
                                onPlayFromQueue = { idx ->
                                    playerViewModel.setQueueAndPlay(queue, idx, false)
                                },
                                onRemoveFromQueue = playerViewModel::removeQueueItemAt,
                                onRefreshLyrics = { playerViewModel.loadLyricsFor(song) },
                                onTranslateLyrics = {
                                    val target = when (appLanguage) {
                                        AppLanguage.KK -> "kk"
                                        AppLanguage.UK -> "uk"
                                        AppLanguage.EN -> "en"
                                        AppLanguage.PL -> "pl"
                                        AppLanguage.DE -> "de"
                                        AppLanguage.SYSTEM -> java.util.Locale.getDefault().language
                                            .takeIf { it in setOf("ru", "en", "uk", "pl", "de") } ?: "ru"
                                        else -> "ru"
                                    }
                                    playerViewModel.translateCurrentLyrics(target)
                                },
                                onOpenSongActions = { songForActionsSheet = song },
                                onOpenTagEditor = { songForTagEditor = song },
                                onOpenArtistProfile = { artist -> showNowPlaying = false; playerViewModel.openArtistProfile(artist) },
                                onSelectAudioDevice = playerViewModel::setPreferredAudioDevice,
                                onClose = { showNowPlaying = false }
                            )
                        }
                    }
                }


            }
        }

        songForActionsSheet?.let { targetSong ->
            SongActionsBottomSheet(
                song = targetSong,
                isFavorite = playerViewModel.isFavorite(targetSong.id),
                isHidden = hiddenSongIds.contains(targetSong.id),
                playlists = playlists,
                onDismiss = { songForActionsSheet = null },
                onPlayNow = { playerViewModel.playSong(targetSong) },
                onPlayNext = { playerViewModel.playNextInQueue(targetSong) },
                onToggleFavorite = { playerViewModel.toggleFavorite(targetSong) },
                onOpenTagEditor = { songForTagEditor = targetSong },
                onOpenArtistProfile = { artist ->
                    songForActionsSheet = null
                    playerViewModel.openArtistProfile(artist)
                },
                onDownloadSong = {
                    if (targetSong.isRemoteSc || targetSong.id.startsWith("sc_") || targetSong.uri.startsWith("sc://")) {
                        playerViewModel.downloadScSongWithTags(targetSong)
                    } else {
                        playerViewModel.downloadYtSongWithTags(targetSong)
                    }
                },
                onToggleHidden = { pendingTrackVisibility = targetSong to (targetSong.id !in hiddenSongIds) },
                onDeleteFromDevice = {
                    playerViewModel.deleteSongFromDevice(targetSong) { intentSender ->
                        deleteIntentLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    }
                },
                onAddToPlaylist = { playlistId ->
                    playerViewModel.addSongToPlaylist(playlistId, targetSong)
                },
                onCreateNewPlaylistWithSong = { name ->
                    playerViewModel.createPlaylist(name, listOf(targetSong))
                },
                onCreateUnifiedPlaylistWithSong = { name ->
                    playerViewModel.createPlaylist(name, listOf(targetSong), isUnified = true)
                },
                onOpenEqualizer = {
                    songForActionsSheet = null
                    showEqualizerSheet = true
                },
                onOpenSpeedDialog = {
                    songForActionsSheet = null
                    showSpeedDialog = true
                },
                onSetAsProfileTrack = {
                    accountSyncScope.launch {
                        val fav = com.lormusic.app.data.LorFavTrack(
                            id = targetSong.id,
                            title = targetSong.title,
                            artist = targetSong.artist,
                            album = targetSong.album,
                            durationMs = targetSong.durationMs,
                            uri = targetSong.uri,
                            albumArtUri = targetSong.albumArtUri,
                            isRemoteYt = targetSong.isRemoteYt || targetSong.id.startsWith("yt_") || targetSong.uri.startsWith("yt://"),
                            isRemoteSc = targetSong.isRemoteSc || targetSong.id.startsWith("sc_") || targetSong.uri.startsWith("sc://")
                        )
                        com.lormusic.app.data.LorAccountManager.setFavoriteTrack(context, fav).onSuccess {
                            android.widget.Toast.makeText(
                                context,
                                com.lormusic.app.model.lText(
                                    "Трек «${targetSong.title}» добавлен в профиль",
                                    "Track \"${targetSong.title}\" added to profile",
                                    "Трек «${targetSong.title}» додано в профіль",
                                    "Titel \"${targetSong.title}\" zum Profil hinzugefügt",
                                    "Utwór \"${targetSong.title}\" dodany do profilu"
                                ),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }.onFailure {
                            android.widget.Toast.makeText(
                                context,
                                com.lormusic.app.model.lText(
                                    "Не удалось добавить трек в профиль",
                                    "Failed to add track to profile",
                                    "Не вдалося додати трек у профіль",
                                    "Titel konnte nicht zum Profil hinzugefügt werden",
                                    "Nie udało się dodać utworu do profilu"
                                ),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        }

        pendingTrackVisibility?.let { (song, hide) ->
            val strings = if (currentStrings === com.lormusic.app.model.StringsRandom) {
                com.lormusic.app.model.StringsRu
            } else {
                currentStrings
            }
            AlertDialog(
                onDismissRequest = { pendingTrackVisibility = null },
                title = { Text(strings.betaText(if (hide) "hideTrackTitle" else "restoreTrackTitle")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(song.title, style = MaterialTheme.typography.titleSmall)
                        Text(if (hide) strings.hideSubtitle else strings.unhideSubtitle)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingTrackVisibility = null
                        playerViewModel.setSongHidden(song, hide)
                    }) {
                        Text(strings.betaText(if (hide) "hide" else "restoreTrackAction"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingTrackVisibility = null }) { Text(strings.cancel) }
                },
            )
        }

        if (showEqualizerSheet) {
            com.lormusic.app.ui.components.EqualizerSheet(
                onDismiss = { showEqualizerSheet = false }
            )
        }

        if (showSpeedDialog) {
            com.lormusic.app.ui.components.PlaybackSpeedAutoUpdaterDialog(
                currentSpeed = playbackSpeed,
                enableBlur = enableBlur,
                onSelectSpeed = { playerViewModel.setPlaybackSpeed(it) },
                onDismiss = { showSpeedDialog = false }
            )
        }

        songForTagEditor?.let { editSong ->
            TagEditorSheet(
                song = editSong,
                onDismiss = { songForTagEditor = null },
                onSave = { override ->
                    playerViewModel.saveSongTagOverride(override)
                    songForTagEditor = null
                }
            )
        }

        if (showTagFixSheet) {
            TagFixModalSheet(
                songs = allSongs,
                onDismiss = { showTagFixSheet = false },
                onApplyProposals = { proposals ->
                    playerViewModel.applyTagFixProposals(proposals)
                    showTagFixSheet = false
                }
            )
        }

        if (playerViewModel.showAutoTagFixPrompt.value && playerViewModel.autoTagFixDetectedSongs.value.isNotEmpty()) {
            val brokenCount = playerViewModel.autoTagFixDetectedSongs.value.size
            AlertDialog(
                onDismissRequest = { playerViewModel.dismissAutoTagFixPrompt() },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.ElectricBolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        text = currentStrings.autoTagFixPromptTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = currentStrings.autoTagFixPromptMessage.format(brokenCount)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            playerViewModel.dismissAutoTagFixPrompt()
                            showTagFixSheet = true
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(currentStrings.fixNow)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { playerViewModel.dismissAutoTagFixPrompt() }) {
                        Text(currentStrings.remindLaterBtn)
                    }
                }
            )
        }

        val showClassicRemovedNotice by playerViewModel.showClassicRemovedNotice
        if (showClassicRemovedNotice) {
            AlertDialog(
                onDismissRequest = { playerViewModel.dismissClassicRemovedNotice() },
                title = {
                    Text(
                        text = currentStrings.classicRemovedTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = currentStrings.classicRemovedMessage,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { playerViewModel.dismissClassicRemovedNotice() },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(currentStrings.classicRemovedConfirm)
                    }
                }
            )
        }

        if (showUpdateDialog && availableUpdateInfo != null) {
            UpdateDialog(
                updateInfo = availableUpdateInfo!!,
                updateState = updateState,
                onDownload = {
                    playerViewModel.startDownloadingUpdate(availableUpdateInfo!!)
                },
                onInstall = { file ->
                    playerViewModel.installDownloadedUpdate(file)
                },
                onDismiss = {
                    playerViewModel.dismissUpdateDialog()
                },
                appLanguage = appLanguage,
                hazeState = hazeState,
                enableBlur = enableBlur
            )
        }

        val isOnboardingCompleted by playerViewModel.isOnboardingCompleted
        if (!isOnboardingCompleted || showV110Welcome || replayOnboardingPreview) {
            com.lormusic.app.ui.screens.OnboardingScreen(
                themeMode = themeMode,
                useDynamicColor = useDynamicColor,
                pureMaterialYou = pureMaterialYou,
                enableBlur = enableBlur,
                useLiquidGlass = playerViewModel.useLiquidGlass.value,
                showNavBarLabels = playerViewModel.showNavBarLabels.value,
                useAlbumArtGradient = playerViewModel.useAlbumArtGradient.value,
                useDynamicPlayerColors = playerViewModel.useDynamicPlayerColors.value,
                betaDynamicPlaybackContext = playerViewModel.betaDynamicPlaybackContext.value,
                onChangeThemeMode = playerViewModel::setThemeMode,
                onToggleDynamicColor = playerViewModel::setUseDynamicColor,
                onTogglePureMaterialYou = playerViewModel::setPureMaterialYou,
                onToggleBlur = playerViewModel::setEnableBlur,
                onToggleLiquidGlass = playerViewModel::setUseLiquidGlass,
                onToggleShowNavBarLabels = playerViewModel::setShowNavBarLabels,
                onToggleAlbumArtGradient = playerViewModel::setUseAlbumArtGradient,
                onToggleDynamicPlayerColors = playerViewModel::setUseDynamicPlayerColors,
                onToggleBetaDynamicPlaybackContext = playerViewModel::setBetaDynamicPlaybackContext,
                onOpenEqualizer = { showEqualizerSheet = true },
                fullSettingsContent = { finishOnboarding ->
                    ProfileScreen(
                        onboardingMode = true,
                        onFinishOnboarding = finishOnboarding,
                        restoreSystemCategory = restoreSystemCategory,
                        onSystemCategoryRestored = { restoreSystemCategory = false },
                        onOpenSystemDocument = { document ->
                            restoreSystemCategory = true
                            systemDocument = document
                        },
                        openLiquidGlass = glassRequest,
                        onLiquidGlassOpened = { glassRequest = false },
                        expressiveHeader = playerViewModel.expressiveHeader.value,
                        materialArrows = playerViewModel.materialArrows.value,
                        onToggleExpressiveHeader = playerViewModel::setExpressiveHeader,
                        onToggleMaterialArrows = playerViewModel::setMaterialArrows,
                        expressiveNavigation = playerViewModel.expressiveNavigation.value,
                        onToggleExpressiveNavigation = playerViewModel::setExpressiveNavigation,
                        navTabOrder = playerViewModel.navTabOrder.value,
                        ytNavTabOrder = playerViewModel.ytNavTabOrder.value,
                        scNavTabOrder = playerViewModel.scNavTabOrder.value,
                        onUpdateYtNavTabOrder = playerViewModel::setYtNavTabOrder,
                        onUpdateScNavTabOrder = playerViewModel::setScNavTabOrder,
                        onUpdateNavTabOrder = playerViewModel::setNavTabOrder,
                        totalSongsCount = playerViewModel.allSongs.value.size,
                        localSongsCount = playerViewModel.allSongs.value.size,
                        favoritesCount = favoriteIds.size,
                        playlistsCount = playlists.size,
                        themeMode = themeMode,
                        accentColor = playerViewModel.accentColor.value,
                        useDynamicColor = useDynamicColor,
                        useSquigglySlider = useSquigglySlider,
                        enableBlur = enableBlur,
                        pureMaterialYou = pureMaterialYou,
                        showNavBarLabels = playerViewModel.showNavBarLabels.value,
                        useLiquidGlass = playerViewModel.useLiquidGlass.value,
                        glassTransparency = playerViewModel.glassTransparency.value,
                        onGlassTransparencyChange = playerViewModel::setGlassTransparency,
                        hazeState = hazeState,
                        useDynamicPlayerColors = playerViewModel.useDynamicPlayerColors.value,
                        enableBetaUpdates = playerViewModel.enableBetaUpdates.value,
                        betaExpandingSearch = playerViewModel.betaExpandingSearch.value,
                        betaSeparateHeaderBubbles = playerViewModel.betaSeparateHeaderBubbles.value,
                        betaDynamicPlaybackContext = playerViewModel.betaDynamicPlaybackContext.value,
                        betaAutoHideNavBar = betaAutoHideNavBar,
                        betaTesterJokes = playerViewModel.betaTesterJokes.value,
                        betaTesterJokesUnlocked = playerViewModel.betaTesterJokesUnlocked.value,
                        onUnlockBetaTesterJokes = playerViewModel::unlockBetaTesterJokes,
                        onToggleBetaTesterJokes = playerViewModel::setBetaTesterJokes,
                        betaHideDividers = playerViewModel.betaHideDividers.value,
                        useAlbumArtGradient = playerViewModel.useAlbumArtGradient.value,
                        useMyWaveCoverGradient = playerViewModel.useMyWaveCoverGradient.value,
                        autoTagFixEnabled = playerViewModel.autoTagFixEnabled.value,
                        appLanguage = appLanguage,
                        enablePlayerSwipe = enablePlayerSwipe,
                        hideDemoTracks = hideDemoTracks,
                        selectedAppIcon = selectedAppIcon,
                        playbackSpeed = playbackSpeed,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        onChangeThemeMode = playerViewModel::setThemeMode,
                        onChangeAccentColor = playerViewModel::setAccentColor,
                        onToggleDynamicColor = playerViewModel::setUseDynamicColor,
                        onToggleSquigglySlider = playerViewModel::setUseSquigglySlider,
                        onToggleBlur = playerViewModel::setEnableBlur,
                        onTogglePureMaterialYou = playerViewModel::setPureMaterialYou,
                        onToggleShowNavBarLabels = playerViewModel::setShowNavBarLabels,
                        onToggleLiquidGlass = playerViewModel::setUseLiquidGlass,
                        onToggleDynamicPlayerColors = playerViewModel::setUseDynamicPlayerColors,
                        onToggleBetaUpdates = playerViewModel::setEnableBetaUpdates,
                        onToggleBetaExpandingSearch = playerViewModel::setBetaExpandingSearch,
                        onToggleBetaSeparateHeaderBubbles = playerViewModel::setBetaSeparateHeaderBubbles,
                        onToggleBetaDynamicPlaybackContext = playerViewModel::setBetaDynamicPlaybackContext,
                        onToggleBetaAutoHideNavBar = playerViewModel::setBetaAutoHideNavBar,
                        onToggleBetaHideDividers = playerViewModel::setBetaHideDividers,
                        onToggleAlbumArtGradient = playerViewModel::setUseAlbumArtGradient,
                        onToggleMyWaveCoverGradient = playerViewModel::setUseMyWaveCoverGradient,
                        onToggleAutoTagFix = playerViewModel::setAutoTagFixEnabled,
                        onSelectLanguage = playerViewModel::setAppLanguage,
                        onTogglePlayerSwipe = playerViewModel::setEnablePlayerSwipe,
                        onToggleHideDemoTracks = playerViewModel::setHideDemoTracks,
                        onSelectAppIcon = playerViewModel::setAppIconOption,
                        onChangePlaybackSpeed = playerViewModel::setPlaybackSpeed,
                        onSetSleepTimer = playerViewModel::setSleepTimer,
                        onRescanLocalMusic = {
                            if (hasStoragePermission) playerViewModel.rescanLocalMusic()
                            else permissionLauncher.launch(requiredPermission)
                        },
                        onOpenTagFix = { showTagFixSheet = true },
                        onExportBackup = playerViewModel::exportBackup,
                        onImportBackup = playerViewModel::importBackup,
                        onCheckForUpdates = { playerViewModel.checkForUpdates(silent = false) },
                        onCategoryOpenChange = { settingsCategoryOpen = it },
                        onBackToLibrary = finishOnboarding
                    )
                },
                onFinishOnboarding = { _ ->
                    showV110Welcome = false
                    replayOnboardingPreview = false
                    com.lormusic.app.data.LorAccountManager.markV110WelcomeShown(context)
                    playerViewModel.setOnboardingCompleted(true)
                    if (com.lormusic.app.data.LorAccountManager.isLoggedIn) {
                        accountSyncScope.launch {
                            if (com.lormusic.app.data.LorCloudSync.pullLibrary(context)) {
                                playerViewModel.reloadSyncedLibrary()
                            }
                        }
                    }
                }
            )
        }

        if (showAccountAuthModal) {
            BackHandler(enabled = true) { showAccountAuthModal = false }
            com.lormusic.app.ui.screens.LorAuthFlowScreen(
                initialStep = com.lormusic.app.ui.screens.LorAuthStep.RECOMMEND,
                allowSkip = true,
                onAuthenticated = {
                    showAccountAuthModal = false
                    accountSyncScope.launch {
                        com.lormusic.app.data.LorCloudSync.pullAchievements(context)
                        if (com.lormusic.app.data.LorCloudSync.pullLibrary(context)) {
                            playerViewModel.reloadSyncedLibrary()
                        }
                    }
                },
                onSkip = { showAccountAuthModal = false }
            )
        }

        run {
            val screenCfgProf = androidx.compose.ui.platform.LocalConfiguration.current
            val profDensity = LocalDensity.current
            val topRightOrigin = remember(screenCfgProf.screenWidthDp) {
                with(profDensity) {
                    val w = screenCfgProf.screenWidthDp.dp.toPx()
                    androidx.compose.ui.geometry.Rect(w - 62.dp.toPx(), 42.dp.toPx(), w - 16.dp.toPx(), 88.dp.toPx())
                }
            }
            com.lormusic.app.ui.components.LiquidWindow(
                state = profileEditorWindow,
                open = showProfileEditor,
                origin = topRightOrigin,
                onBack = { showProfileEditor = false }
            ) {
                com.lormusic.app.ui.screens.LorProfileEditScreen(
                    enableBlur = effectiveEnableBlur,
                    useLiquidGlass = effectiveUseLiquidGlass,
                    materialArrows = playerViewModel.materialArrows.value,
                    currentPlayingSongId = currentSong?.id,
                    isCurrentlyPlaying = isPlaying,
                    onPlayFavTrack = { fav -> playerViewModel.playProfileTrack(fav) },
                    onBack = { showProfileEditor = false },
                    onLoggedOut = { showProfileEditor = false },
                    onSyncNow = {
                        accountSyncScope.launch {
                            com.lormusic.app.data.LorCloudSync.pushLibrary(context)
                            if (com.lormusic.app.data.LorCloudSync.pullLibrary(context)) {
                                playerViewModel.reloadSyncedLibrary()
                            }
                        }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showFriendsScreen,
            enter = slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(170))
        ) {
            var friendsBackProgress by remember { mutableFloatStateOf(0f) }
            BackHandler(previewOverride = { friendsBackProgress = it }, enabled = showFriendsScreen) { showFriendsScreen = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backPreviewTransform { friendsBackProgress }
            ) {
                com.lormusic.app.ui.screens.FriendsScreen(
                    enableBlur = effectiveEnableBlur,
                    useLiquidGlass = effectiveUseLiquidGlass,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    onTogglePlay = playerViewModel::togglePlayPause,
                    onNext = playerViewModel::skipNext,
                    onOpenPlayer = { showNowPlaying = true },
                    onOpenUserProfile = { uid ->
                        showFriendsScreen = false
                        publicProfileUserId = uid
                    },
                    onPlaySharedTrack = { s ->
                        playerViewModel.playSong(s)
                    },
                    onOpenSharedArtist = { artist ->
                        showFriendsScreen = false
                        playerViewModel.openArtistProfile(artist)
                    },
                    onClose = { showFriendsScreen = false }
                )
            }
        }

        if (showDevicesScreen) {
            var devicesBackProgress by remember { mutableFloatStateOf(0f) }
            BackHandler(previewOverride = { devicesBackProgress = it }, enabled = true) { showDevicesScreen = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backPreviewTransform { devicesBackProgress }
            ) {
                com.lormusic.app.ui.screens.LorDevicesScreen(
                    enableBlur = effectiveEnableBlur,
                    useLiquidGlass = effectiveUseLiquidGlass,
                    materialArrows = playerViewModel.materialArrows.value,
                    onBack = { showDevicesScreen = false },
                    onCurrentRevoked = { showDevicesScreen = false }
                )
            }
        }

        publicProfileUserId?.let { targetUid ->
            var pubProfileBackProgress by remember { mutableFloatStateOf(0f) }
            BackHandler(previewOverride = { pubProfileBackProgress = it }, enabled = true) { publicProfileUserId = null }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backPreviewTransform { pubProfileBackProgress }
            ) {
                com.lormusic.app.ui.screens.LorPublicProfileScreen(
                    userId = targetUid,
                    enableBlur = effectiveEnableBlur,
                    useLiquidGlass = effectiveUseLiquidGlass,
                    materialArrows = playerViewModel.materialArrows.value,
                    currentPlayingSongId = currentSong?.id,
                    isCurrentlyPlaying = isPlaying,
                    onPlayFavTrack = { fav -> playerViewModel.playProfileTrack(fav) },
                    onBack = { publicProfileUserId = null }
                )
            }
        }

        com.lormusic.app.ui.components.LiquidWindow(
            state = lorraineWindow,
            open = showLorraine,
            origin = lorraineButton,
            onBack = { showLorraine = false },
            cover = { lorraineButton?.let { com.lormusic.app.ui.screens.LorraineCapsuleIcons(it) } }
        ) {
            LorraineScreen(
                language = appLanguage.contentLanguageCode,
                enableBlur = effectiveEnableBlur,
                useGlass = isGlassActive,
                transparency = playerViewModel.glassTransparency.value,
                materialArrows = playerViewModel.materialArrows.value,
                close = { showLorraine = false },
                glass = { glassRequest = true; showLorraine = false; selectedTab = LorTab.SETTINGS },
                openSettings = {
                    returnToLorraineFromSettings = true
                    openLorraineSettingsRequest = true
                    showLorraine = false
                    selectedTab = LorTab.SETTINGS
                },
                appVersion = BuildConfig.VERSION_NAME,
                nowPlayingInfo = currentSong?.let {
                    "${it.title} — ${it.artist} (${if (isPlaying) "playing" else "paused"})"
                } ?: "Nothing playing",
                onPlayChatTrack = { s -> playerViewModel.playSong(s) },
                onDownloadChatTrack = playerViewModel::downloadYtSongWithTags,
                downloadingSongIds = downloadingSongIds,
                librarySummary = (playerViewModel.getRecentlyPlayedSongs() + allSongs)
                    .distinctBy { it.id }
                    .take(25)
                    .joinToString("; ") { "${it.title} - ${it.artist}" },
                playTrack = { query ->
                    val q = query.trim()
                    if (q.isBlank()) null else {
                        val pool = (allSongs + savedYtSongs + playerViewModel.savedScSongs.value).distinctBy { it.id }
                        val localMatch = pool.firstOrNull {
                            it.title.contains(q, ignoreCase = true) ||
                                it.artist.contains(q, ignoreCase = true) ||
                                "${it.artist} ${it.title}".contains(q, ignoreCase = true)
                        }
                        val target = localMatch ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.lormusic.app.data.YouTubeMusicRepository.searchYtMusic(q, 5).firstOrNull()
                                ?: com.lormusic.app.data.SoundCloudRepository.searchSoundCloud(q, 5).firstOrNull()
                        }
                        if (target != null) {
                            playerViewModel.playSong(target)
                            "${target.title} — ${target.artist}"
                        } else null
                    }
                },
                playlist = { artist ->
                    val search = artist.trim().replace("рамштайн", "rammstein", ignoreCase = true)
                    val local = if (search.isBlank()) emptyList() else (playerViewModel.allSongs.value + playerViewModel.savedYtSongs.value + playerViewModel.savedScSongs.value).distinctBy { it.id }.filter {
                        it.artist.replace("рамштайн", "rammstein", ignoreCase = true).contains(search, ignoreCase = true)
                    }.take(100)
                    val songs = if (local.isEmpty() && search.isNotBlank()) {
                        com.lormusic.app.data.YouTubeMusicRepository.searchYtMusic(search, 25)
                            .filter { it.artist.contains(search, ignoreCase = true) }
                    } else local
                    if (songs.isNotEmpty()) playerViewModel.createPlaylist(artist, songs)
                    songs.size
                }
            )
        }

        if (showUpdaterPreview) {
            com.lormusic.app.ui.components.BetaAutoUpdaterPreview(
                icon = selectedAppIcon,
                language = appLanguage,
                beta = playerViewModel.enableBetaUpdates.value,
                onBeta = playerViewModel::setEnableBetaUpdates,
                onDocument = { doc -> systemDocument = doc },
                onBack = { showUpdaterPreview = false }
            )
        }

        systemDocument?.let { document ->
            val closeDocument = { systemDocument = null }
            var docBackProgress by remember { mutableFloatStateOf(0f) }
            BackHandler(previewOverride = { docBackProgress = it }, onBack = closeDocument)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backPreviewTransform { docBackProgress }
            ) {
                com.lormusic.app.ui.components.SystemDocumentScreen(
                    document, selectedAppIcon, appLanguage.contentLanguageCode, closeDocument
                )
            }
        }

        com.lormusic.app.ui.components.NewYearGarland(
            modifier = Modifier.align(Alignment.TopCenter)
        )

        com.lormusic.app.ui.components.SnowfallOverlay(
            modifier = Modifier.fillMaxSize()
        )

        com.lormusic.app.ui.components.DialogOverlayHostRenderer(dialogOverlayHost)
    }
    }
    }
}
