package com.lormusic.app.ui.screens

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.sp

import com.lormusic.app.ui.components.BlurredAlertDialog as AlertDialog
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.lormusic.app.ui.components.LocalDialogBottomInset
import com.lormusic.app.ui.components.LocalDialogTopInset

import com.lormusic.app.ui.components.LocalBottomControlsHeight

import com.lormusic.app.ui.components.FullWindowDialog

import com.lormusic.app.ui.components.PhysicsSwitch as Switch

import com.lormusic.app.model.betaText
import android.os.Build
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.lormusic.app.ui.components.PreviewBackHandler as BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import io.github.ntvien.liquidglass.liquidGlass as systemGlass
import com.kyant.backdrop.backdrops.layerBackdrop as systemLayerBackdrop
import androidx.compose.ui.draw.drawBehind
import com.lormusic.app.beta190Text
import com.lormusic.app.ui.components.blurredCover
import com.lormusic.app.ui.components.classicSlider
import com.lormusic.app.ui.components.savePlayerBetaOption
import androidx.compose.foundation.background
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.lormusic.app.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.lormusic.app.data.GlassStrength
import com.lormusic.app.model.AppIconOption
import com.lormusic.app.model.LocalStrings
import com.lormusic.app.model.ThemeMode
import com.lormusic.app.ui.components.AppIconVectorPreview
import com.lormusic.app.ui.components.meltAnchor
import com.lormusic.app.ui.components.parallax
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.lormusic.app.ui.components.parallax
import androidx.compose.material.icons.outlined.SpatialAudio
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import com.lormusic.app.ui.components.PlaybackSpeedAutoUpdaterDialog
import com.lormusic.app.ui.components.ThemeAutoUpdaterDialog
import com.lormusic.app.ui.components.appBackdropSource
import com.lormusic.app.ui.components.formatDurationShort
import com.lormusic.app.ui.components.liquidGlassBubble
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

enum class SettingsCategory {
    APPEARANCE,
    EMOJI_STORE,
    LIQUID_GLASS,
    NAVIGATION,
    MATERIAL_YOU,
    ACHIEVEMENTS,
    LORRAINE,
    PLAYBACK,
    BETA,
    LANGUAGE,
    SYSTEM
}

@Composable
internal fun ProfileScreen(
    openLiquidGlass: Boolean = false,
    onLiquidGlassOpened: () -> Unit = {},
    openNavigation: Boolean = false,
    onNavigationOpened: () -> Unit = {},
    openLorraineSettings: Boolean = false,
    onLorraineSettingsOpened: () -> Unit = {},
    returnToLorraineOnBack: Boolean = false,
    onReturnToLorraine: () -> Unit = {},
    onboardingMode: Boolean = false,
    onFinishOnboarding: (() -> Unit)? = null,
    totalSongsCount: Int,
    localSongsCount: Int,
    favoritesCount: Int,
    playlistsCount: Int,
    themeMode: ThemeMode,
    accentColor: com.lormusic.app.model.AppAccentColor = com.lormusic.app.model.AppAccentColor.PIXEL_BLUE,
    useDynamicColor: Boolean,
    useSquigglySlider: Boolean,
    expressiveHeader: Boolean = false,
    materialArrows: Boolean = false,
    onToggleExpressiveHeader: (Boolean) -> Unit = {},
    onToggleMaterialArrows: (Boolean) -> Unit = {},
    expressiveNavigation: Boolean = false,
    onToggleExpressiveNavigation: (Boolean) -> Unit = {},
    ytNavTabOrder: List<com.lormusic.app.ui.components.YtMusicTab> = com.lormusic.app.ui.components.DEFAULT_YT_TAB_ORDER,
    scNavTabOrder: List<com.lormusic.app.ui.components.ScTab> = com.lormusic.app.ui.components.DEFAULT_SC_TAB_ORDER,
    onUpdateYtNavTabOrder: (List<com.lormusic.app.ui.components.YtMusicTab>)->Unit = {},
    onUpdateScNavTabOrder: (List<com.lormusic.app.ui.components.ScTab>)->Unit = {},
    navTabOrder: List<com.lormusic.app.ui.components.LorTab> = com.lormusic.app.ui.components.DEFAULT_LOR_TAB_ORDER,
    onUpdateNavTabOrder: (List<com.lormusic.app.ui.components.LorTab>) -> Unit = {},
    enableBlur: Boolean,
    pureMaterialYou: Boolean = false,
    showNavBarLabels: Boolean = false,
    useLiquidGlass: Boolean = false,
    glassTransparency: Int = GlassStrength.DEFAULT_TRANSPARENCY,
    onGlassTransparencyChange: (Int) -> Unit = {},
    hazeState: HazeState? = null,
    enableBetaUpdates: Boolean = false,
    betaExpandingSearch: Boolean = true,
    betaSeparateHeaderBubbles: Boolean = false,
    betaDynamicPlaybackContext: Boolean = true,
    betaAutoHideNavBar: Boolean = false,
    betaTesterJokes: Boolean = false,
    betaTesterJokesUnlocked: Boolean = false,
    onUnlockBetaTesterJokes: (String) -> Boolean = { false },
    onToggleBetaTesterJokes: (Boolean) -> Unit = {},
    onOpenUpdaterPreview: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onOpenAccountAuth: () -> Unit = {},
    onOpenProfileEditor: () -> Unit = {},
    onOpenDevices: () -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onSyncLibraryNow: () -> Unit = {},
    betaHideDividers: Boolean = false,
    useAlbumArtGradient: Boolean = true,
    useMyWaveCoverGradient: Boolean = false,
    useDynamicPlayerColors: Boolean = true,
    autoTagFixEnabled: Boolean = false,
    classicLibraryDesign: Boolean = false,
    appLanguage: com.lormusic.app.model.AppLanguage = com.lormusic.app.model.AppLanguage.SYSTEM,
    enablePlayerSwipe: Boolean,
    hideDemoTracks: Boolean,
    selectedAppIcon: AppIconOption,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Int?,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeAccentColor: (com.lormusic.app.model.AppAccentColor) -> Unit = {},
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleSquigglySlider: (Boolean) -> Unit,
    onToggleBlur: (Boolean) -> Unit,
    onTogglePureMaterialYou: (Boolean) -> Unit = {},
    onToggleShowNavBarLabels: (Boolean) -> Unit = {},
    onToggleLiquidGlass: (Boolean) -> Unit = {},
    onToggleBetaUpdates: (Boolean) -> Unit = {},
    onToggleBetaExpandingSearch: (Boolean) -> Unit = {},
    onToggleBetaSeparateHeaderBubbles: (Boolean) -> Unit = {},
    onToggleBetaDynamicPlaybackContext: (Boolean) -> Unit = {},
    onToggleBetaAutoHideNavBar: (Boolean) -> Unit = {},
    onToggleBetaHideDividers: (Boolean) -> Unit = {},
    onToggleAlbumArtGradient: (Boolean) -> Unit = {},
    onToggleMyWaveCoverGradient: (Boolean) -> Unit = {},
    onToggleDynamicPlayerColors: (Boolean) -> Unit = {},
    onToggleAutoTagFix: (Boolean) -> Unit = {},
    onToggleClassicLibraryDesign: (Boolean) -> Unit = {},
    onSelectLanguage: (com.lormusic.app.model.AppLanguage) -> Unit = {},
    onTogglePlayerSwipe: (Boolean) -> Unit,
    onToggleHideDemoTracks: (Boolean) -> Unit,
    onSelectAppIcon: (AppIconOption) -> Unit,
    onChangePlaybackSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onRescanLocalMusic: () -> Unit,
    onOpenTagFix: () -> Unit,
    onExportBackup: () -> String = { "" },
    onImportBackup: (String) -> Boolean = { false },
    onCheckForUpdates: () -> Unit = {},
    onCategoryOpenChange: (Boolean) -> Unit = {},
    restoreSystemCategory: Boolean = false,
    onSystemCategoryRestored: () -> Unit = {},
    onOpenSystemDocument: (com.lormusic.app.ui.components.SystemDocument) -> Unit,
    onBackToLibrary: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val awards = com.lormusic.app.Achievements.of(context)
    val prefs = remember(context) { com.lormusic.app.data.PreferencesRepository(context) }
    var aboutClickCount by remember { mutableIntStateOf(0) }
    var logoTaps by remember { mutableIntStateOf(0) }
    var developerMenu by remember { mutableStateOf(false) }
    var penguin by remember { mutableStateOf(false) }
    if (developerMenu) AlertDialog(onDismissRequest = { developerMenu = false }, title = { Text("Меню разработчика") }, text = { Text("LorMusic " + com.lormusic.app.BuildConfig.VERSION_NAME) }, confirmButton = { TextButton(onClick = { developerMenu = false; penguin = true; awards.award(37) }) { Text("🐧") } }, dismissButton = { TextButton(onClick = { developerMenu = false }) { Text(com.lormusic.app.model.betaText("Закрыть", "Close", "Закрити", "Schließen", "Zamknij")) } })
    if (penguin) AlertDialog(onDismissRequest = { penguin = false }, title = { Text("Сочный пингвин 🐧") }, confirmButton = { TextButton(onClick = { penguin = false }) { Text(com.lormusic.app.model.betaText("Закрыть", "Close", "Закрити", "Schließen", "Zamknij")) } })
    var easterEggStage by remember { mutableIntStateOf(0) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAccentColorDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showEffectsSheet by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showLiquidGlassWarning by remember { mutableStateOf<String?>(null) }
    val isLiquidGlassSupported = Build.VERSION.SDK_INT >= 33
    var showBackupDialog by remember { mutableStateOf(false) }
    var showBetaTesterPassword by remember { mutableStateOf(false) }
    var activeCategory by rememberSaveable {
        mutableStateOf(if (restoreSystemCategory) SettingsCategory.SYSTEM else null)
    }
    LaunchedEffect(restoreSystemCategory) {
        if (restoreSystemCategory) {
            activeCategory = SettingsCategory.SYSTEM
            onSystemCategoryRestored()
        }
    }
    LaunchedEffect(openLiquidGlass) {
        if (openLiquidGlass) {
            activeCategory = SettingsCategory.LIQUID_GLASS
            onLiquidGlassOpened()
        }
    }
    LaunchedEffect(openNavigation) {
        if (openNavigation) {
            activeCategory = SettingsCategory.NAVIGATION
            onNavigationOpened()
        }
    }
    LaunchedEffect(openLorraineSettings) {
        if (openLorraineSettings) {
            activeCategory = SettingsCategory.LORRAINE
            onLorraineSettingsOpened()
        }
    }

    var showNavigationPreview by rememberSaveable { mutableStateOf(prefs.getShowNavigationPreview()) }
    LaunchedEffect(activeCategory) {
        onCategoryOpenChange(activeCategory != null)
    }
    DisposableEffect(Unit) { onDispose { onCategoryOpenChange(false) } }
    val headerDensity = LocalDensity.current
    var profileHeaderHeight by remember { mutableStateOf(164.dp) }
    val headerBottom = remember { mutableFloatStateOf(0f) }
    val scrollState = rememberScrollState()
    val systemMelt = remember { com.lormusic.app.ui.components.MeltState(scrollState, headerBottom) }
    if (activeCategory == SettingsCategory.SYSTEM) com.lormusic.app.ui.components.SettleMelt(systemMelt)
    LaunchedEffect(activeCategory) {
        if (activeCategory != SettingsCategory.SYSTEM) systemMelt.rest = null
        scrollState.scrollTo(0)
    }
    var backPreview by remember { mutableFloatStateOf(0f) }
    val handleCategoryBack: () -> Unit = {
        if (activeCategory == SettingsCategory.EMOJI_STORE) {
            activeCategory = SettingsCategory.APPEARANCE
        } else if (activeCategory == SettingsCategory.LORRAINE && returnToLorraineOnBack) {
            activeCategory = null
            onReturnToLorraine()
        } else {
            activeCategory = null
        }
    }
    BackHandler(enabled = activeCategory != null, previewOverride = { backPreview = it }, onBack = handleCategoryBack)

    val systemLabels = com.lormusic.app.ui.components.systemLabels(strings)
    val glow = when (selectedAppIcon) {
        AppIconOption.REGULAR -> Color(0xFF5489F2)
        AppIconOption.PULSE -> Color(0xFF415DFF)
        AppIconOption.MINIMAL -> Color(0xFF71B9F6)
        AppIconOption.OLD -> Color(0xFF8B62DE)
        AppIconOption.WINTER -> Color(0xFF729FED)
        AppIconOption.VICE_CITY -> Color(0xFFCD478F)
        AppIconOption.MINT -> Color(0xFF58C88C)
        AppIconOption.IOS_STYLE -> Color(0xFF69A8FF)
    }
    val screenWidthPx = with(headerDensity) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val previewOffset = Modifier.graphicsLayer {
        translationX = com.lormusic.app.ui.components.backPreviewTranslation(
            backPreview, screenWidthPx, minOf(screenWidthPx * .22f, 86.dp.toPx())
        )
    }
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val systemBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
        val systemHaze = remember { HazeState() }
        val systemBackdrops = remember(systemBackdrop) {
            val source = com.lormusic.app.ui.components.NtBackdropAdapter(systemBackdrop)
            io.github.ntvien.liquidglass.GlassBackdrops(source, source, samplesContent = true)
        }
        if (activeCategory == SettingsCategory.SYSTEM) {
            Box(Modifier.matchParentSize().then(previewOffset)
                .background(MaterialTheme.colorScheme.background)
                .then(if (useLiquidGlass && !pureMaterialYou && com.lormusic.app.ui.components.isLiquidGlassSupported())
                    Modifier.systemLayerBackdrop(systemBackdrop) else Modifier)
                .then(if (enableBlur && !pureMaterialYou) Modifier.hazeSource(systemHaze) else Modifier)
                .drawBehind {
                    drawRect(androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(glow.copy(alpha = .58f), glow.copy(alpha = .21f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * .52f, size.height * .25f),
                        radius = maxOf(1f, size.width * 1.05f, size.height * .72f)
                    ))
                })
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (activeCategory == SettingsCategory.SYSTEM) Color.Transparent else MaterialTheme.colorScheme.background)
                .then(if (hazeState != null) Modifier.hazeSource(state = hazeState) else Modifier)
                .then(if ((showLanguageDialog || showSleepDialog || showThemeDialog || showAccentColorDialog || showSpeedDialog || showEqualizerSheet || showEffectsSheet || easterEggStage > 0) && enableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(24.dp) else Modifier)
                .appBackdropSource()

        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = profileHeaderHeight, bottom = LocalBottomControlsHeight.current + 16.dp)
            ) {
                @Composable
                fun BetaBadge() {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.6.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.wrapContentSize()
                    ) {
                        Text(
                            text = "BETA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                @Composable
                fun BetaHeadline(title: String) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        BetaBadge()
                    }
                }

                @Composable
                fun SettingsDivider() {
                    if (!betaHideDividers) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                val currentAppVersion = "${com.lormusic.app.BuildConfig.VERSION_NAME} | ${systemLabels.build} ${com.lormusic.app.BuildConfig.VERSION_CODE}"
                val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
                val isIgnoringBattery = remember(context) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                    } else true
                }

                val waveGradTitle = when (strings) {
                    com.lormusic.app.model.StringsEn -> "Live 'Flow' cover gradient"
                    com.lormusic.app.model.StringsUk -> "Живий градієнт «Потоку»"
                    com.lormusic.app.model.StringsDe -> "Lebendiger Farbverlauf für Flow"
                    com.lormusic.app.model.StringsPl -> "Żywy gradient «Strumienia»"
                    com.lormusic.app.model.StringsKk -> "«Ағын» тірі градиенті"
                    else -> "Живой градиент «Потока»"
                }
                val waveGradDesc = when (strings) {
                    com.lormusic.app.model.StringsEn -> "Powerful moving gradient and Play button color from wave track covers"
                    com.lormusic.app.model.StringsUk -> "Потужний рухомий градієнт та колір кнопки Play з обкладинок треків хвилі"
                    com.lormusic.app.model.StringsDe -> "Animierter Hintergrund und Play-Farbe aus den Covers deiner Welle"
                    com.lormusic.app.model.StringsPl -> "Dynamiczny ruchomy gradient i kolor przycisku Play z okładek utworów fali"
                    else -> "Мощный движущийся градиент и цвет кнопки Play из обложек треков волны"
                }

                @Composable
                fun AppIconSelectorContent() {
                    com.lormusic.app.ui.components.AppIconCarousel(
                        strings, selectedAppIcon, onSelectAppIcon
                    )
                }

                @Composable
                fun AppearanceContent(includeIconSelector: Boolean) {
                    if (includeIconSelector) {
                        AppIconSelectorContent()
                        Spacer(Modifier.height(20.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column {
                            val newYearEnabled = remember(context) { com.lormusic.app.ui.components.newYearModePreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "ru" -> "Новогодний режим"
                                                "kk" -> "Жаңа жылдық режим"
                                                "uk" -> "Новорічний режим"
                                                "de" -> "Neujahrsmodus"
                                                "pl" -> "Tryb noworoczny"
                                                else -> "New Year mode"
                                            }
                                        )
                                    }
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Праздничные гирлянды на шапках экранов"
                                            "kk" -> "Экран тақырыптарында мерекелік гирляндалар"
                                            "uk" -> "Святкові гірлянди на шапках екранів"
                                            "de" -> "Festliche Lichterketten in den Kopfzeilen"
                                            "pl" -> "Świąteczne lampki w nagłówkach ekranów"
                                            else -> "Festive garlands on screen headers"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = newYearEnabled.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setNewYearMode(context, it) }
                                    )
                                }
                            )
                            SettingsDivider()
                            val snowEnabled = remember(context) { com.lormusic.app.ui.components.snowModePreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "ru" -> "Снег"
                                                "kk" -> "Қар"
                                                "uk" -> "Сніг"
                                                "de" -> "Schnee"
                                                "pl" -> "Śnieg"
                                                else -> "Snow"
                                            }
                                        )
                                    }
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Лёгкий снегопад поверх интерфейса"
                                            "kk" -> "Интерфейс үстінде жеңіл қар жаууы"
                                            "uk" -> "Легкий снігопад поверх інтерфейсу"
                                            "de" -> "Leichter Schneefall über der Oberfläche"
                                            "pl" -> "Lekki opad śniegu nad interfejsem"
                                            else -> "Gentle snowfall over the interface"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.AcUnit, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = snowEnabled.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setSnowMode(context, it) }
                                    )
                                }
                            )
                            SettingsDivider()
                            val legacyEnabled = remember(context) { com.lormusic.app.ui.components.legacyDesignPreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "ru" -> "Старый дизайн"
                                                "kk" -> "Ескі дизайн"
                                                "uk" -> "Старий дизайн"
                                                "de" -> "Altes Design"
                                                "pl" -> "Stary wygląd"
                                                else -> "Classic design"
                                            }
                                        )
                                    }
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Вернуть прежний вид мини-плеера и диалоговых окон"
                                            "kk" -> "Мини-плеер мен диалог терезелерінің бұрынғы түрін қайтару"
                                            "uk" -> "Повернути колишній вигляд міні-плеєра та діалогових вікон"
                                            "de" -> "Früheres Aussehen von Mini-Player und Dialogen wiederherstellen"
                                            "pl" -> "Przywróć poprzedni wygląd mini-odtwarzacza i okien dialogowych"
                                            else -> "Restore the previous look of the mini player and dialogs"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.History, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = legacyEnabled.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setLegacyDesign(context, it) }
                                    )
                                }
                            )
                            SettingsDivider()
                            val noticeSwitches = remember { com.lormusic.app.NoticeSwitches.of(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Text(beta190Text("Тактильный отклик", "Haptics", "Тактильний відгук", "Haptik", "Haptyka"))
                                },
                                supportingContent = {
                                    Text(beta190Text("Кнопки, тумблеры и ползунки отвечают на касание", "Buttons, switches and sliders answer the touch", "Кнопки, перемикачі та повзунки відповідають на дотик", "Tasten, Schalter und Regler antworten auf Berührung", "Przyciski, przełączniki i suwaki odpowiadają na dotyk"))
                                },
                                leadingContent = { Icon(Icons.Filled.Vibration, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = noticeSwitches.haptics,
                                        onCheckedChange = noticeSwitches::haptics
                                    )
                                }
                            )
                            if (remember { com.lormusic.app.ui.components.hasTilt(context) }) {
                                SettingsDivider()
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = {
                                        Text(beta190Text("Параллакс", "Parallax", "Паралакс", "Parallaxe", "Paralaksa"))
                                    },
                                    supportingContent = {
                                        Text(beta190Text("Обложки сдвигаются при наклоне телефона", "Covers move when you tilt the phone", "Обкладинки зсуваються при нахилі телефону", "Cover bewegen sich beim Neigen des Telefons", "Okładki przesuwają się przy przechylaniu telefonu"))
                                    },
                                    leadingContent = { Icon(Icons.Filled.ScreenRotation, contentDescription = null) },
                                    trailingContent = {
                                        Switch(
                                            checked = noticeSwitches.parallax,
                                            onCheckedChange = noticeSwitches::parallax
                                        )
                                    }
                                )
                            }
                            run {
                                SettingsDivider()
                                val wpModeState = remember(context) { com.lormusic.app.ui.components.chatWallpaperModePreference(context) }
                                var showWpDialog by remember { mutableStateOf(false) }
                                var showWpPicker by remember { mutableStateOf(false) }
                                val wpScope = rememberCoroutineScope()
                                val wpSubtitle = when (wpModeState.value) {
                                    "custom" -> beta190Text("Своё фото · нажмите для изменения", "Custom photo · tap to change", "Власне фото · натисніть для зміни", "Eigenes Foto · zum Ändern tippen", "Własne zdjęcie · dotknij, aby zmienić")
                                    "none" -> beta190Text("Выключен (однотонный)", "Off (solid color)", "Вимкнено (однотонний)", "Aus (einfarbig)", "Wyłączone (jednolity kolor)")
                                    else -> beta190Text("Стандартные обои LorMusic", "Default LorMusic wallpaper", "Стандартні шпалери LorMusic", "Standard-LorMusic-Hintergrund", "Domyślna tapeta LorMusic")
                                }
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = {
                                        Text(beta190Text("Фон комментариев", "Comments wallpaper", "Фон коментарів", "Kommentar-Hintergrund", "Tło komentarzy"))
                                    },
                                    supportingContent = { Text(wpSubtitle) },
                                    leadingContent = { Icon(Icons.Filled.Wallpaper, contentDescription = null) },
                                    modifier = Modifier.clickable { showWpDialog = true }
                                )
                                if (showWpDialog) {
                                    val wpRevState = remember(context) { com.lormusic.app.ui.components.chatWallpaperRevisionPreference(context) }
                                    val isDarkPreview = MaterialTheme.colorScheme.background.luminance() < 0.5f
                                    val customPreviewBmp = remember(wpModeState.value, wpRevState.value) {
                                        val f = com.lormusic.app.ui.components.customChatWallpaperFile(context)
                                        if (f.exists()) runCatching { android.graphics.BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
                                    }
                                    com.lormusic.app.ui.components.BlurredAlertDialog(
                                        onDismissRequest = { showWpDialog = false },
                                        title = {
                                            Text(
                                                beta190Text("Фон комментариев", "Comments wallpaper", "Фон коментарів", "Kommentar-Hintergrund", "Tło komentarzy"),
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                // Live chat preview card
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(176.dp)
                                                        .clip(RoundedCornerShape(20.dp))
                                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                                ) {
                                                    when {
                                                        wpModeState.value == "custom" && customPreviewBmp != null -> {
                                                            androidx.compose.foundation.Image(
                                                                bitmap = customPreviewBmp.asImageBitmap(),
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        }
                                                        wpModeState.value != "none" -> {
                                                            androidx.compose.foundation.Image(
                                                                painter = androidx.compose.ui.res.painterResource(
                                                                    id = if (isDarkPreview) com.lormusic.app.R.drawable.bg_chat_dark else com.lormusic.app.R.drawable.bg_chat_light
                                                                ),
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        }
                                                        else -> {
                                                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                                                        }
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(12.dp),
                                                        verticalArrangement = Arrangement.Bottom
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 5.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            modifier = Modifier.align(Alignment.Start)
                                                        ) {
                                                            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                                Text(
                                                                    text = beta190Text("Как тебе новый фон?", "How's the new wallpaper?", "Як тобі новий фон?", "Wie gefällt dir der Hintergrund?", "Jak ci się podoba tło?"),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                        Spacer(Modifier.height(6.dp))
                                                        Surface(
                                                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 5.dp),
                                                            color = if (isDarkPreview) Color(0xFF2D313A) else MaterialTheme.colorScheme.primaryContainer,
                                                            modifier = Modifier.align(Alignment.End)
                                                        ) {
                                                            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                                Text(
                                                                    text = beta190Text("Выглядит топово!", "Looks awesome!", "Виглядає топово!", "Sieht super aus!", "Wygląda świetnie!"),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = if (isDarkPreview) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                // Visual thumbnail selector row
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    // 1. Default wallpaper thumbnail
                                                    val defSelected = wpModeState.value == "default"
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .clickable { com.lormusic.app.ui.components.setChatWallpaperMode(context, "default") }
                                                            .padding(2.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(68.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .border(
                                                                    width = if (defSelected) 2.dp else 1.dp,
                                                                    color = if (defSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                                    shape = RoundedCornerShape(12.dp)
                                                                )
                                                        ) {
                                                            androidx.compose.foundation.Image(
                                                                painter = androidx.compose.ui.res.painterResource(
                                                                    id = if (isDarkPreview) com.lormusic.app.R.drawable.bg_chat_dark else com.lormusic.app.R.drawable.bg_chat_light
                                                                ),
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                            if (defSelected) {
                                                                Icon(
                                                                    Icons.Filled.CheckCircle,
                                                                    null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            beta190Text("Стандарт", "Default", "Стандарт", "Standard", "Domyślne"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (defSelected) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1
                                                        )
                                                    }

                                                    // 2. Custom photo thumbnail
                                                    val customSelected = wpModeState.value == "custom"
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .clickable { showWpPicker = true }
                                                            .padding(2.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(68.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                                .border(
                                                                    width = if (customSelected) 2.dp else 1.dp,
                                                                    color = if (customSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                                    shape = RoundedCornerShape(12.dp)
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (customPreviewBmp != null) {
                                                                androidx.compose.foundation.Image(
                                                                    bitmap = customPreviewBmp.asImageBitmap(),
                                                                    contentDescription = null,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(30.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color.Black.copy(alpha = 0.45f)),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(Icons.Filled.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                            }
                                                            if (customSelected) {
                                                                Icon(
                                                                    Icons.Filled.CheckCircle,
                                                                    null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            beta190Text("Своё фото", "Custom", "Своє фото", "Eigenes", "Własne"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (customSelected) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1
                                                        )
                                                    }

                                                    // 3. Solid / None thumbnail
                                                    val noneSelected = wpModeState.value == "none"
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .clickable { com.lormusic.app.ui.components.setChatWallpaperMode(context, "none") }
                                                            .padding(2.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(68.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(MaterialTheme.colorScheme.background)
                                                                .border(
                                                                    width = if (noneSelected) 2.dp else 1.dp,
                                                                    color = if (noneSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                                    shape = RoundedCornerShape(12.dp)
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(Icons.Filled.HideImage, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                                            if (noneSelected) {
                                                                Icon(
                                                                    Icons.Filled.CheckCircle,
                                                                    null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            beta190Text("Без обоев", "None", "Без шпалер", "Keine", "Brak"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (noneSelected) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            TextButton(onClick = { showWpDialog = false }) {
                                                Text(beta190Text("Готово", "Done", "Готово", "Fertig", "Gotowe"), fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    )
                                }
                                if (showWpPicker) {
                                    com.lormusic.app.ImagePicker(
                                        language = beta190Text("ru", "en", "uk", "de", "pl"),
                                        allowVideo = false,
                                        close = { showWpPicker = false },
                                        choose = { uri, _ ->
                                            showWpPicker = false
                                            wpScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                runCatching {
                                                    context.contentResolver.openInputStream(uri)?.use { ins ->
                                                        val bmp = android.graphics.BitmapFactory.decodeStream(ins) ?: return@use
                                                        val maxDim = 2048
                                                        val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
                                                        val outBmp = if (scale < 1f) {
                                                            android.graphics.Bitmap.createScaledBitmap(
                                                                bmp,
                                                                (bmp.width * scale).toInt().coerceAtLeast(1),
                                                                (bmp.height * scale).toInt().coerceAtLeast(1),
                                                                true
                                                            )
                                                        } else bmp
                                                        val outFile = com.lormusic.app.ui.components.customChatWallpaperFile(context)
                                                        java.io.FileOutputStream(outFile).use { fos ->
                                                            outBmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, fos)
                                                        }
                                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                            com.lormusic.app.ui.components.setChatWallpaperMode(context, "custom")
                                                            com.lormusic.app.ui.components.bumpChatWallpaperRevision(context)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            if (com.lormusic.app.ui.theme.EmojiFont.supported) {
                                SettingsDivider()
                                val emojiScope = rememberCoroutineScope()
                                var emojiBusy by remember { mutableStateOf(false) }
                                val wrongEmojiMsg = beta190Text("В этом файле нет цветных эмодзи", "This file has no color emoji", "У цьому файлі немає кольорових емодзі", "Diese Datei enthält keine farbigen Emojis", "Ten plik nie zawiera kolorowych emoji")
                                val emojiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                                    if (uri != null) emojiScope.launch {
                                        emojiBusy = true
                                        val done = try { com.lormusic.app.ui.theme.EmojiFont.import(context, uri) } finally { emojiBusy = false }
                                        if (!done) android.widget.Toast.makeText(context, wrongEmojiMsg, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                }
                                val customEmoji = com.lormusic.app.ui.theme.EmojiFont.file != null
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = {
                                        Text(beta190Text("Шрифт эмодзи", "Emoji font", "Шрифт емодзі", "Emoji-Schrift", "Czcionka emoji") + "  😀🎧❤️🔥")
                                    },
                                    supportingContent = {
                                        Text(
                                            if (customEmoji) beta190Text("Свой файл · нажми, чтобы заменить", "Your file · tap to replace", "Власний файл · натисни, щоб замінити", "Eigene Datei · zum Ersetzen tippen", "Własny plik · dotknij, aby zmienić")
                                            else beta190Text("Системный · выбери файл .ttf", "System · choose a .ttf file", "Системний · вибери файл .ttf", "System · .ttf-Datei wählen", "Systemowa · wybierz plik .ttf")
                                        )
                                    },
                                    leadingContent = { Icon(Icons.Filled.EmojiEmotions, contentDescription = null) },
                                    trailingContent = {
                                        if (emojiBusy) com.lormusic.app.ui.components.IosSpinner()
                                        else if (customEmoji) TextButton({ com.lormusic.app.ui.theme.EmojiFont.reset(context) }) {
                                            Text(beta190Text("Сбросить", "Reset", "Скинути", "Zurücksetzen", "Resetuj"))
                                        }
                                    },
                                    modifier = Modifier.clickable(enabled = !emojiBusy) {
                                        emojiPicker.launch(arrayOf("font/*", "application/x-font-ttf", "application/octet-stream", "*/*"))
                                    }
                                )
                                SettingsDivider()
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "kk" -> "Эмодзи дүкені"
                                                else -> beta190Text("Магазин эмодзи", "Emoji Store", "Магазин емодзі", "Emoji-Store", "Sklep emoji")
                                            }
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "kk" -> "Apple, Fluent, Noto, Twemoji және т.б."
                                                else -> "Apple, Fluent, Noto, OpenMoji, Twemoji"
                                            }
                                        )
                                    },
                                    leadingContent = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                                    trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                                    modifier = Modifier.clickable { activeCategory = SettingsCategory.EMOJI_STORE }
                                )
                            }
                            SettingsDivider()


                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.themeModeTitle) },
                                supportingContent = { Text(themeMode.getDisplayName(strings)) },
                                leadingContent = { Icon(Icons.Filled.Palette, contentDescription = null) },
                                modifier = Modifier.clickable { showThemeDialog = true }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.betaText("accentColor")) },
                                supportingContent = {
                                    Text(
                                        if (useDynamicColor) strings.materialYouTitle
                                        else accentColor.getDisplayName(strings)
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.ColorLens, contentDescription = null) },
                                trailingContent = {
                                    if (useDynamicColor) {
                                        com.lormusic.app.ui.components.DynamicWallpaperSwatchPreview()
                                    } else {
                                        com.lormusic.app.ui.components.AccentColorSwatchPreview(accent = accentColor)
                                    }
                                },
                                modifier = Modifier.clickable { showAccentColorDialog = true }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.blurEffectTitle) },
                                supportingContent = { Text(strings.blurEffectDesc) },
                                leadingContent = { Icon(Icons.Filled.BlurOn, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = enableBlur,
                                        onCheckedChange = onToggleBlur
                                    )
                                }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(beta190Text("Использовать размытую обложку как фон", "Use blurred artwork as background", "Використовувати розмиту обкладинку як фон", "Unscharfes Cover als Hintergrund verwenden", "Użyj rozmytej okładki jako tła"), fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text(beta190Text("Использовать размытую обложку текущего трека в качестве фона.", "Use blurred artwork from the current track as the background.", "Використовувати розмиту обкладинку поточного треку як фон.", "Das verschwommene Cover des aktuellen Titels als Hintergrund verwenden.", "Użyj rozmytej okładki bieżącego utworu jako tła.")) },
                                leadingContent = { Icon(Icons.Filled.Image, null) },
                                trailingContent = { Switch(blurredCover, { savePlayerBetaOption(context, "blurred_cover", it) }, enabled = Build.VERSION.SDK_INT >= 31) }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(text = waveGradTitle) },
                                supportingContent = { Text(waveGradDesc) },
                                leadingContent = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = useMyWaveCoverGradient,
                                        onCheckedChange = onToggleMyWaveCoverGradient
                                    )
                                }
                            )
                        }
                    }
                }

                @Composable
                fun MaterialYouContent() {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.pureMaterialYouTitle) },
                                supportingContent = { Text(strings.pureMaterialYouDesc) },
                                leadingContent = { Icon(Icons.Filled.ColorLens, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = pureMaterialYou,
                                        onCheckedChange = onTogglePureMaterialYou
                                    )
                                }
                            )
                            SettingsDivider()

                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.betaText("expressiveHeader")) },
                                supportingContent = { Text(strings.betaText("expressiveHeaderDesc")) },
                                leadingContent = { Icon(Icons.Filled.ViewHeadline, null) },
                                trailingContent = { Switch(checked = expressiveHeader, onCheckedChange = onToggleExpressiveHeader) }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.betaText("expressiveNav")) },
                                supportingContent = { Text(strings.betaText("expressiveNavDesc")) },
                                leadingContent = { Icon(Icons.Filled.AutoAwesome, null) },
                                trailingContent = { Switch(checked = expressiveNavigation, onCheckedChange = onToggleExpressiveNavigation) }
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.betaText("preview"), style = MaterialTheme.typography.labelLarge)
                                    TextButton(onClick = {
                                        showNavigationPreview = !showNavigationPreview
                                        prefs.saveShowNavigationPreview(showNavigationPreview)
                                    }) {
                                        Icon(if (showNavigationPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (showNavigationPreview) strings.betaText("hide") else strings.betaText("show"))
                                    }
                                }
                                AnimatedVisibility(visible = showNavigationPreview) {
                                    val cardBg = MaterialTheme.colorScheme.surfaceContainerLow
                                    com.lormusic.app.ui.components.NavigationBarPreview(
                                        useExpressive = expressiveNavigation,
                                        tabOrder = navTabOrder,
                                        backgroundColor = cardBg,
                                        enableBlur = enableBlur && !pureMaterialYou,
                                        useLiquidGlass = useLiquidGlass && !pureMaterialYou,
                                        showLabels = showNavBarLabels,
                                        showSearchButton = true
                                    )
                                }
                            }
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.betaText("materialArrows")) },
                                supportingContent = { Text(strings.betaText("materialArrowsDesc")) },
                                leadingContent = { com.lormusic.app.ui.components.IosBackChevron() },
                                trailingContent = { Switch(checked = materialArrows, onCheckedChange = onToggleMaterialArrows) }
                            )
                        }
                    }
                }

                @Composable
                fun NavigationContent() {
                    val predictiveBack = remember { com.lormusic.app.ui.components.predictiveBackPreference(context) }
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column {
                            ListItem(
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        headlineContent = { Text("Predictive Back") },
                        supportingContent = { Text(beta190Text("Предпросмотр перехода во время жеста «Назад»", "Preview the transition during the back gesture", "Попередній перегляд переходу під час жесту «Назад»", "Vorschau des Übergangs bei der Zurück-Geste", "Podgląd przejścia podczas gestu Wstecz")) },
                        leadingContent = { Icon(Icons.Filled.ChevronLeft, null) },
                        trailingContent = {
                            Switch(predictiveBack.value, { enabled ->
                                predictiveBack.value = enabled
                                com.lormusic.app.ui.components.backPreferences(context).edit().putBoolean("enabled", enabled).apply()
                            }, enabled = Build.VERSION.SDK_INT >= 34)
                        }
                    )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.betaAutoHideNavBarTitle) },
                                supportingContent = { Text(strings.betaAutoHideNavBarDesc) },
                                leadingContent = { Icon(Icons.Filled.VisibilityOff, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = betaAutoHideNavBar,
                                        onCheckedChange = onToggleBetaAutoHideNavBar
                                    )
                                }
                            )
                            SettingsDivider()
                            val showNewsTab = remember(context) { com.lormusic.app.ui.components.newsTabPreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "ru" -> "Вкладка новостей"
                                                "kk" -> "Жаңалықтар қойындысы"
                                                "uk" -> "Вкладка новин"
                                                "de" -> "Neuigkeiten-Tab"
                                                "pl" -> "Karta aktualności"
                                                else -> "News tab"
                                            }
                                        )
                                    }
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Показывать кнопку новостей в панели навигации"
                                            "kk" -> "Навигация панелінде жаңалықтар батырмасын көрсету"
                                            "uk" -> "Показувати кнопку новин на панелі навігації"
                                            "de" -> "Neuigkeiten-Schaltfläche in der Navigationsleiste anzeigen"
                                            "pl" -> "Pokaż przycisk aktualności na pasku nawigacji"
                                            else -> "Show the news button in the navigation bar"
                                        }
                                    )
                                },
                                leadingContent = { Icon(com.lormusic.app.ui.components.LorIcons.News, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = showNewsTab.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setNewsTabEnabled(context, it) }
                                    )
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.betaText("preview"), style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = {
                            showNavigationPreview = !showNavigationPreview
                            prefs.saveShowNavigationPreview(showNavigationPreview)
                        }) {
                            Icon(if (showNavigationPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (showNavigationPreview) strings.betaText("hide") else strings.betaText("show"))
                        }
                    }
                    AnimatedVisibility(visible = showNavigationPreview) {
                        com.lormusic.app.ui.components.NavigationBarPreview(
                            useExpressive = expressiveNavigation,
                            tabOrder = navTabOrder,
                            enableBlur = enableBlur && !pureMaterialYou,
                            useLiquidGlass = useLiquidGlass && !pureMaterialYou,
                            showLabels = showNavBarLabels,
                            showSearchButton = true
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.betaText("navTabOrder"),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = strings.betaText("navTabOrderDesc"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (navTabOrder != com.lormusic.app.ui.components.DEFAULT_LOR_TAB_ORDER) {
                                        TextButton(
                                            onClick = {
                                                onUpdateNavTabOrder(com.lormusic.app.ui.components.DEFAULT_LOR_TAB_ORDER)
                                            }
                                        ) {
                                            Text(strings.betaText("resetOrder"))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                var pickedTab by remember { mutableStateOf<com.lormusic.app.ui.components.LorTab?>(null) }
                                var orderWidth by remember { mutableIntStateOf(0) }
                                val currentOrder by rememberUpdatedState(navTabOrder)
                                val updateOrder by rememberUpdatedState(onUpdateNavTabOrder)
                                var fingerX by remember { mutableFloatStateOf(0f) }
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .onSizeChanged { orderWidth = it.width }
                                        .pointerInput(Unit) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { point ->
                                                    fingerX = point.x
                                                    val index = (point.x / (orderWidth.toFloat() / currentOrder.size)).toInt().coerceIn(0, currentOrder.lastIndex)
                                                    pickedTab = currentOrder[index]
                                                },
                                                onDragEnd = { pickedTab = null },
                                                onDragCancel = { pickedTab = null }
                                            ) { change, delta ->
                                                change.consume()
                                                fingerX += delta.x
                                                val target = (fingerX / (orderWidth.toFloat() / currentOrder.size)).toInt().coerceIn(0, currentOrder.lastIndex)
                                                val from = currentOrder.indexOf(pickedTab)
                                                if (from >= 0 && from != target) {
                                                    val next = currentOrder.toMutableList()
                                                    next.add(target, next.removeAt(from))
                                                    updateOrder(next)
                                                }
                                            }
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    navTabOrder.forEachIndexed { index, tab ->
                                        val isPicked = pickedTab == tab
                                        val itemShape = RoundedCornerShape(18.dp)
                                        Surface(
                                            shape = itemShape,
                                            color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .weight(1f)
                                                .zIndex(if (isPicked) 1f else 0f)
                                                .graphicsLayer {
                                                    if (isPicked) {
                                                        translationX = fingerX - (index + .5f) * orderWidth / navTabOrder.size
                                                        scaleX = 1.04f
                                                        scaleY = 1.04f
                                                    }
                                                }
                                                .border(
                                                    width = if (isPicked) 2.dp else 1.dp,
                                                    color = if (isPicked) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                    shape = itemShape
                                                )
                                                .clip(itemShape)

                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isPicked) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${index + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isPicked) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Icon(
                                                    imageVector = tab.filled,
                                                    contentDescription = tab.getDisplayName(strings),
                                                    tint = if (isPicked) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = tab.getDisplayName(strings),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isPicked) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isPicked) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsDivider()

                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.showNavBarLabelsTitle) },
                                supportingContent = { Text(strings.showNavBarLabelsDesc) },
                                leadingContent = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = showNavBarLabels,
                                        onCheckedChange = onToggleShowNavBarLabels
                                    )
                                }
                            )

                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerLow){
                        Column {
                            com.lormusic.app.ui.components.ServiceNavOrderEditor(
                                beta190Text("Библиотека песен LorMusic", "LorMusic Music Library", "Бібліотека пісень LorMusic", "LorMusic-Musikbibliothek", "Biblioteka utworów LorMusic"),
                                ytNavTabOrder,
                                com.lormusic.app.ui.components.DEFAULT_YT_TAB_ORDER,
                                { it.getDisplayName(strings) },
                                { it.filled },
                                onUpdateYtNavTabOrder
                            )
                        }
                    }
                }

                @Composable
                fun PlaybackContent() {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column {
                            val mixPrefs = remember { com.lormusic.app.service.autoMixPreferences(context) }
                            var mixEnabled by remember { mutableStateOf(mixPrefs.getBoolean("enabled", false)) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text("AutoMix") },
                                supportingContent = { Text(beta190Text("ИИ-сведение треков на сервере LorMusic", "Server-side AI track mixing", "ШІ-зведення треків на сервері LorMusic", "Serverbasiertes KI-Mixing", "Miksuj utwory z AI na serwerze LorMusic")) },
                                leadingContent = { Icon(Icons.Filled.GraphicEq, null) },
                                trailingContent = { Switch(mixEnabled, {
                                    mixEnabled = it
                                    mixPrefs.edit().putBoolean("enabled", it).apply()
                                }) }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.equalizerTitle) },
                                supportingContent = { Text(if (prefs.getEqualizerEnabled()) strings.equalizerStatusEnabled else strings.equalizerStatusDisabled) },
                                leadingContent = { Icon(Icons.Filled.GraphicEq, contentDescription = null) },
                                modifier = Modifier.clickable { showEqualizerSheet = true }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(beta190Text("Звук и эффекты", "Sound and effects", "Звук та ефекти", "Klang und Effekte", "Dźwięk i efekty")) },
                                supportingContent = {
                                    val eff = remember(showEffectsSheet) { com.lormusic.app.service.SoundTuning.start(context); com.lormusic.app.service.SoundTuning.effect.effect }
                                    Text(com.lormusic.app.ui.components.effectName(eff))
                                },
                                leadingContent = { Icon(Icons.Outlined.SpatialAudio, contentDescription = null) },
                                modifier = Modifier.clickable { showEffectsSheet = true }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.dynamicPlayerColorsTitle) },
                                supportingContent = { Text(strings.dynamicPlayerColorsDesc) },
                                leadingContent = { Icon(Icons.Filled.InvertColors, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = useDynamicPlayerColors,
                                        onCheckedChange = onToggleDynamicPlayerColors
                                    )
                                }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(beta190Text("Стиль ползунка трека", "Track slider style", "Стиль повзунка треку", "Stil des Wiedergabereglers", "Styl suwaka utworu")) },
                                supportingContent = { Text(beta190Text("Выберите оформление дорожки воспроизведения", "Choose a playback slider style", "Виберіть оформлення доріжки відтворення", "Wähle einen Stil für den Wiedergaberegler", "Wybierz styl suwaka odtwarzania")) },
                                leadingContent = { Icon(Icons.Filled.Waves, null) }
                            )
                            val sliderStyles = listOf(
                                "Material 3 Expressive",
                                beta190Text("Волнистый", "Wavy", "Хвилястий", "Wellig", "Falisty"),
                                beta190Text("Классический", "Classic", "Класичний", "Klassisch", "Klasyczny"),
                                "iOS"
                            )
                            val selectedStyle = when {
                                com.lormusic.app.ui.components.iosSlider -> 3
                                classicSlider -> 2
                                useSquigglySlider -> 1
                                else -> 0
                            }
                            sliderStyles.forEachIndexed { index, label ->
                                val styling = MaterialTheme.colorScheme
                                Surface(
                                    onClick = {
                                        savePlayerBetaOption(context, "ios_slider", index == 3)
                                        savePlayerBetaOption(context, "classic_slider", index == 2)
                                        onToggleSquigglySlider(index == 1)
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        if (index == selectedStyle) 2.dp else 1.dp,
                                        if (index == selectedStyle) styling.primary else styling.outlineVariant
                                    ),
                                    color = styling.surfaceContainerLow
                                ) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(label, fontWeight = FontWeight.SemiBold)
                                            when (index) {
                                                0 -> Slider(.47f, {}, enabled = false)
                                                3 -> com.lormusic.app.ui.components.IosProgressSlider(
                                                    value = .47f,
                                                    max = 1f,
                                                    color = styling.onSurface,
                                                    onValueChange = {},
                                                    onValueChangeFinished = {},
                                                    enabled = false
                                                )
                                                else -> com.lormusic.app.ui.components.SquigglySlider(
                                                    .47f, 0f..1f, index == 1, {}, {}, enabled = false, classic = index == 2
                                                )
                                            }
                                        }
                                        RadioButton(selected = index == selectedStyle, onClick = null, modifier = Modifier.padding(start = 12.dp))
                                    }
                                }
                            }
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(beta190Text("Стиль кнопок", "Button style", "Стиль кнопок", "Tastenstil", "Styl przycisków")) },
                                supportingContent = { Text(beta190Text("Выберите оформление кнопок переключения треков", "Choose track switch button style", "Виберіть оформлення кнопок перемикання треків", "Wähle den Stil der Steuertasten", "Wybierz styl przycisków odtwarzania")) },
                                leadingContent = { Icon(Icons.Filled.SmartDisplay, null) }
                            )
                            val useIosBtns = com.lormusic.app.ui.components.PlayerButtonStyleStore.useIosButtons
                            com.lormusic.app.ui.components.PlayerButtonStylePreviewCard(
                                label = "iOS",
                                isIos = true,
                                selected = useIosBtns,
                                onClick = { com.lormusic.app.ui.components.PlayerButtonStyleStore.setUseIosButtons(context, true) }
                            )
                            com.lormusic.app.ui.components.PlayerButtonStylePreviewCard(
                                label = "Material You",
                                isIos = false,
                                selected = !useIosBtns,
                                onClick = { com.lormusic.app.ui.components.PlayerButtonStyleStore.setUseIosButtons(context, false) }
                            )
                            Spacer(Modifier.height(6.dp))
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(beta190Text("Стиль кнопки воспроизведения", "Play / Pause button style", "Стиль кнопки відтворення", "Wiedergabetasten-Stil", "Styl przycisku odtwarzania")) },
                                supportingContent = { Text(beta190Text("Выберите дизайн центральной кнопки воспроизведения", "Choose the central playback button design", "Виберіть дизайн центральної кнопки відтворення", "Wähle das Design der Wiedergabetaste", "Wybierz wygląd głównego przycisku odtwarzania")) },
                                leadingContent = { Icon(Icons.Filled.PlayCircleOutline, null) }
                            )
                            val curPlayStyle = com.lormusic.app.ui.components.PlayerButtonStyleStore.playPauseStyle
                            com.lormusic.app.ui.components.PlayPauseStylePreviewCard(
                                label = beta190Text("Волнистый", "Wavy", "Хвилястий", "Wellig", "Falisty"),
                                style = com.lormusic.app.ui.components.PlayPauseStyle.WAVY,
                                selected = curPlayStyle == com.lormusic.app.ui.components.PlayPauseStyle.WAVY,
                                onClick = { com.lormusic.app.ui.components.PlayerButtonStyleStore.setPlayPauseStyle(context, com.lormusic.app.ui.components.PlayPauseStyle.WAVY) }
                            )
                            com.lormusic.app.ui.components.PlayPauseStylePreviewCard(
                                label = beta190Text("Классический", "Classic", "Класичний", "Klassisch", "Klasyczny"),
                                style = com.lormusic.app.ui.components.PlayPauseStyle.CLASSIC,
                                selected = curPlayStyle == com.lormusic.app.ui.components.PlayPauseStyle.CLASSIC,
                                onClick = { com.lormusic.app.ui.components.PlayerButtonStyleStore.setPlayPauseStyle(context, com.lormusic.app.ui.components.PlayPauseStyle.CLASSIC) }
                            )
                            com.lormusic.app.ui.components.PlayPauseStylePreviewCard(
                                label = "iOS",
                                style = com.lormusic.app.ui.components.PlayPauseStyle.IOS,
                                selected = curPlayStyle == com.lormusic.app.ui.components.PlayPauseStyle.IOS,
                                onClick = { com.lormusic.app.ui.components.PlayerButtonStyleStore.setPlayPauseStyle(context, com.lormusic.app.ui.components.PlayPauseStyle.IOS) }
                            )
                            Spacer(Modifier.height(6.dp))
                            SettingsDivider()
                            val keepScreenOnLyrics = remember(context) { com.lormusic.app.ui.components.lyricsKeepScreenOnPreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Не гасить экран в тексте"
                                            "kk" -> "Мәтінде экранды өшірмеу"
                                            "uk" -> "Не гасити екран у тексті"
                                            "de" -> "Bildschirm bei Songtext anlassen"
                                            "pl" -> "Nie wygaszaj ekranu w tekście"
                                            else -> "Keep screen on in lyrics"
                                        }
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Экран остаётся включённым, пока открыт текст песни"
                                            "kk" -> "Ән мәтіні ашық тұрғанда экран қосулы қалады"
                                            "uk" -> "Екран залишається увімкненим, поки відкритий текст пісні"
                                            "de" -> "Der Bildschirm bleibt an, solange der Vollbild-Songtext geöffnet ist"
                                            "pl" -> "Ekran pozostaje włączony, gdy otwarty jest pełnoekranowy tekst"
                                            else -> "Keep the display awake while fullscreen lyrics are open"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.BrightnessHigh, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = keepScreenOnLyrics.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setLyricsKeepScreenOn(context, it) }
                                    )
                                }
                            )
                            SettingsDivider()
                            val blurInactiveLyrics = remember(context) { com.lormusic.app.ui.components.lyricsBlurInactivePreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Размытие неактивных строк"
                                            "kk" -> "Белсенді емес жолдарды бұлдырату"
                                            "uk" -> "Розмиття неактивних рядків"
                                            "de" -> "Inaktive Textzeilen weichzeichnen"
                                            "pl" -> "Rozmycie nieaktywnych wersów"
                                            else -> "Blur inactive lyrics lines"
                                        }
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Размывать неактивные строки в полноэкранном тексте"
                                            "kk" -> "Толық экранды мәтінде белсенді емес жолдарды бұлдырату"
                                            "uk" -> "Розмивати неактивні рядки в повноекранному тексті"
                                            "de" -> "Nicht aktive Zeilen im Vollbild-Songtext weichzeichnen"
                                            "pl" -> "Rozmywaj nieaktywne wersy w pełnoekranowym tekście"
                                            else -> "Blur non-active lines in fullscreen synced lyrics"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.BlurOn, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = blurInactiveLyrics.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setLyricsBlurInactive(context, it) }
                                    )
                                }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.sleepTimerTitle) },
                                supportingContent = {
                                    val status = sleepTimerRemainingSec?.let {
                                        formatDurationShort(it * 1000L)
                                    } ?: strings.sleepTimerOff
                                    Text(status)
                                },
                                leadingContent = { Icon(Icons.Filled.Bedtime, contentDescription = null) },
                                modifier = Modifier.clickable { showSleepDialog = true }
                            )
                            SettingsDivider()
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.backgroundPlaybackTitle) },
                                supportingContent = { Text(strings.backgroundPlaybackDesc) },
                                leadingContent = { Icon(Icons.Filled.ElectricBolt, contentDescription = null) },
                                trailingContent = {
                                    Icon(
                                        if (isIgnoringBattery) Icons.Filled.Check else Icons.Filled.ChevronRight,
                                        contentDescription = null,
                                        tint = if (isIgnoringBattery) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                },
                                modifier = Modifier.clickable {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        try {
                                            val intent = Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            val intent = Intent(android.provider.Settings.ACTION_SETTINGS)
                                            context.startActivity(intent)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                @Composable
                fun LiquidGlassContent() {
                    Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerLow) { Column {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { Text(strings.liquidGlassTitle) },
                                supportingContent = {
                                    Text(
                                        if (isLiquidGlassSupported) {
                                            strings.liquidGlassDescSupported
                                        } else {
                                            "${strings.liquidGlassUnavailableTitle}. Android ${Build.VERSION.RELEASE}"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.AutoFixNormal, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = useLiquidGlass,
                                        onCheckedChange = { checked ->
                                            if (!isLiquidGlassSupported) {
                                                showLiquidGlassWarning = "${strings.liquidGlassUnavailableTitle}. Android ${Build.VERSION.RELEASE}"
                                            } else {
                                                onToggleLiquidGlass(checked)
                                            }
                                        }
                                    )
                                }
                            )
                            SettingsDivider()
                            val joinedNav = remember(context) { com.lormusic.app.ui.components.liquidGlassJoinedNavPreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "ru" -> "Поиск внутри панели навигации"
                                                "kk" -> "Навигация панелінің ішіндегі іздеу"
                                                "uk" -> "Пошук усередині панелі навігації"
                                                "de" -> "Suche in der Navigationsleiste"
                                                "pl" -> "Wyszukiwanie w pasku nawigacji"
                                                else -> "Search inside navigation bar"
                                            },
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Кнопка поиска объединяется с основной панелью навигации"
                                            "kk" -> "Іздеу батырмасы негізгі навигация панелімен біріктіріледі"
                                            "uk" -> "Кнопка пошуку об'єднується з основною панеллю навігації"
                                            "de" -> "Suchschaltfläche wird mit der Navigationsleiste verbunden"
                                            "pl" -> "Przycisk wyszukiwania łączy się z głównym paskiem nawigacji"
                                            else -> "Merge the search button with the main navigation bar"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.ViewCarousel, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = joinedNav.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setLiquidGlassJoinedNav(context, it) }
                                    )
                                }
                            )
                    } }
                    Spacer(Modifier.height(12.dp))
                    com.lormusic.app.ui.components.GlassTransparencySettings(
                        percent = glassTransparency,
                        onPercentChange = onGlassTransparencyChange,
                        tabOrder = navTabOrder,
                        showLabels = showNavBarLabels,
                        showSearchButton = true
                    )
                    Spacer(Modifier.height(12.dp))
                }

                @Composable
                fun BetaContent() {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column {
                            val hasBetaAccess = com.lormusic.app.data.LorAccountManager.currentUser?.hasBetaBadge == true
                            if (hasBetaAccess) {
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = { Text("приколы для бета тестеров") },
                                    supportingContent = { Text("сурге лох лорванс топ") },
                                    leadingContent = {
                                        Icon(painterResource(R.drawable.ic_beta_clawd), contentDescription = null)
                                    },
                                    trailingContent = {
                                        Switch(checked = betaTesterJokes, onCheckedChange = onToggleBetaTesterJokes)
                                    },
                                )
                                SettingsDivider()
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = {
                                        Text(beta190Text(
                                            "Предпросмотр автоапдейтера",
                                            "Auto-updater preview",
                                            "Попередній перегляд автооновлення",
                                            "Auto-Updater-Vorschau",
                                            "Podgląd auto-aktualizacji"
                                        ))
                                    },
                                    supportingContent = {
                                        Text(beta190Text(
                                            "Тестовый экран «Обновление ПО» с загрузкой",
                                            "Preview the Software Update screen with download simulation",
                                            "Тестовий екран «Оновлення ПЗ» із завантаженням",
                                            "Vorschau des Softwareupdate-Bildschirms mit Download-Simulation",
                                            "Podgląd ekranu aktualizacji z symulacją pobierania"
                                        ))
                                    },
                                    leadingContent = {
                                        Icon(Icons.Filled.SystemUpdate, contentDescription = null)
                                    },
                                    trailingContent = {
                                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                                    },
                                    modifier = Modifier
                                        .onGloballyPositioned { com.lormusic.app.ui.components.SoftwareUpdateOrigin.row = it.boundsInRoot() }
                                        .clickable { onOpenUpdaterPreview() }
                                )
                                SettingsDivider()
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "kk" -> "Қарсы алу экранын қайта көру"
                                                else -> beta190Text(
                                                    "Экран приветствия",
                                                    "Replay welcome screen",
                                                    "Повторний перегляд екрана привітання",
                                                    "Begrüßungsbildschirm erneut ansehen",
                                                    "Odtwórz ekran powitalny"
                                                )
                                            }
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            when (appLanguage.contentLanguageCode) {
                                                "kk" -> "Бастапқы баптау экранын қайта ашу"
                                                else -> beta190Text(
                                                    "Повторный просмотр экрана приветствия и первоначальной настройки",
                                                    "Preview the welcome and initial setup flow again",
                                                    "Повторний перегляд екрана привітання та початкового налаштування",
                                                    "Begrüßungs- und Einrichtungsbildschirm erneut öffnen",
                                                    "Ponownie otwórz ekran powitalny i wstępną konfigurację"
                                                )
                                            }
                                        )
                                    },
                                    leadingContent = {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                    },
                                    trailingContent = {
                                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                                    },
                                    modifier = Modifier.clickable { onReplayOnboarding() }
                                )
                                SettingsDivider()
                                var showColorTokensDialog by remember { mutableStateOf(false) }
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = {
                                        Text(beta190Text(
                                            "Палитра акцентных цветов",
                                            "Accent color tokens",
                                            "Палітра акцентних кольорів",
                                            "Akzentfarben-Palette",
                                            "Paleta kolorów akcentu"
                                        ))
                                    },
                                    supportingContent = {
                                        Text(beta190Text(
                                            "Все цвета текущей темы в формате #AARRGGBB с предпросмотром",
                                            "All current theme color tokens in #AARRGGBB format with preview",
                                            "Усі кольори поточної теми у форматі #AARRGGBB з переглядом",
                                            "Alle Farben des aktuellen Themes als #AARRGGBB mit Vorschau",
                                            "Wszystkie kolory motywu w formacie #AARRGGBB z podglądem"
                                        ))
                                    },
                                    leadingContent = { Icon(Icons.Filled.Palette, contentDescription = null) },
                                    trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                                    modifier = Modifier.clickable { showColorTokensDialog = true }
                                )
                                if (showColorTokensDialog) {
                                    val cs = MaterialTheme.colorScheme
                                    val copiedLabel = beta190Text("Скопировано", "Copied", "Скопійовано", "Kopiert", "Skopiowano")
                                    val allTokens = listOf(
                                        "primary" to cs.primary,
                                        "onPrimary" to cs.onPrimary,
                                        "primaryContainer" to cs.primaryContainer,
                                        "onPrimaryContainer" to cs.onPrimaryContainer,
                                        "inversePrimary" to cs.inversePrimary,
                                        "secondary" to cs.secondary,
                                        "onSecondary" to cs.onSecondary,
                                        "secondaryContainer" to cs.secondaryContainer,
                                        "onSecondaryContainer" to cs.onSecondaryContainer,
                                        "tertiary" to cs.tertiary,
                                        "onTertiary" to cs.onTertiary,
                                        "tertiaryContainer" to cs.tertiaryContainer,
                                        "onTertiaryContainer" to cs.onTertiaryContainer,
                                        "background" to cs.background,
                                        "onBackground" to cs.onBackground,
                                        "surface" to cs.surface,
                                        "onSurface" to cs.onSurface,
                                        "surfaceVariant" to cs.surfaceVariant,
                                        "onSurfaceVariant" to cs.onSurfaceVariant,
                                        "surfaceTint" to cs.surfaceTint,
                                        "inverseSurface" to cs.inverseSurface,
                                        "inverseOnSurface" to cs.inverseOnSurface,
                                        "surfaceContainerLowest" to cs.surfaceContainerLowest,
                                        "surfaceContainerLow" to cs.surfaceContainerLow,
                                        "surfaceContainer" to cs.surfaceContainer,
                                        "surfaceContainerHigh" to cs.surfaceContainerHigh,
                                        "surfaceContainerHighest" to cs.surfaceContainerHighest,
                                        "outline" to cs.outline,
                                        "outlineVariant" to cs.outlineVariant,
                                        "error" to cs.error,
                                        "onError" to cs.onError,
                                        "errorContainer" to cs.errorContainer,
                                        "onErrorContainer" to cs.onErrorContainer,
                                        "scrim" to cs.scrim
                                    )
                                    com.lormusic.app.ui.components.BlurredAlertDialog(
                                        onDismissRequest = { showColorTokensDialog = false },
                                        title = {
                                            Text(
                                                beta190Text("Все цвета темы (${allTokens.size})", "All theme colors (${allTokens.size})", "Усі кольори теми (${allTokens.size})", "Alle Theme-Farben (${allTokens.size})", "Wszystkie kolory (${allTokens.size})"),
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        text = {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 420.dp)
                                                    .verticalScroll(rememberScrollState()),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                allTokens.forEach { (tokenName, col) ->
                                                    val aInt = (col.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
                                                    val rInt = (col.red * 255f + 0.5f).toInt().coerceIn(0, 255)
                                                    val gInt = (col.green * 255f + 0.5f).toInt().coerceIn(0, 255)
                                                    val bInt = (col.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
                                                    val hex = String.format("#%02X%02X%02X%02X", aInt, rInt, gInt, bInt)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(cs.surfaceContainerHigh.copy(alpha = 0.6f))
                                                            .clickable {
                                                                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                                cm.setPrimaryClip(android.content.ClipData.newPlainText(tokenName, hex))
                                                                android.widget.Toast.makeText(context, "$copiedLabel: $hex", android.widget.Toast.LENGTH_SHORT).show()
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(col)
                                                                .border(1.dp, cs.outline.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(tokenName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = cs.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                                            Text(hex, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                                                        }
                                                        Icon(Icons.Filled.ContentCopy, null, tint = cs.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            TextButton(onClick = { showColorTokensDialog = false }) {
                                                Text(strings.close, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    )
                                }
                            } else {
                                val accessStrings = if (strings === com.lormusic.app.model.StringsRandom) {
                                    com.lormusic.app.model.StringsRu
                                } else {
                                    strings
                                }
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    headlineContent = { Text(com.lormusic.app.model.betaText("Функции бета-тестеров", "Beta tester features", "Функції бета-тестерів", "Beta-Tester-Funktionen", "Funkcje beta-testerów")) },
                                    supportingContent = { Text(com.lormusic.app.model.betaText("Доступно с бейджами Автор, Соавтор или Бета-тестер", "Available with Author, Co-author or Beta Tester badges", "Доступно з бейджами Автор, Співавтор або Бета-тестер", "Verfügbar mit Autor-, Co-Autor- oder Beta-Tester-Abzeichen", "Dostępne z odznakami Autor, Współautor lub Beta-tester")) },
                                    leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                )
                            }
                            SettingsDivider()

                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = { BetaHeadline(strings.betaHideDividersTitle) },
                                supportingContent = { Text(strings.betaHideDividersDesc) },
                                leadingContent = { Icon(Icons.Filled.LineWeight, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = betaHideDividers,
                                        onCheckedChange = onToggleBetaHideDividers
                                    )
                                }
                            )
                            SettingsDivider()
                            val newGlassStyle = remember(context) { com.lormusic.app.ui.components.newLiquidGlassStylePreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    BetaHeadline(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Новый тип Liquid Glass"
                                            "kk" -> "Liquid Glass жаңа түрі"
                                            "uk" -> "Новий тип Liquid Glass"
                                            "de" -> "Neuer Liquid-Glass-Stil"
                                            "pl" -> "Nowy styl Liquid Glass"
                                            else -> "New Liquid Glass style"
                                        }
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Усиленное оптическое преломление с хроматической аберрацией по всему приложению"
                                            "kk" -> "Бүкіл қолданбада күшейтілген оптикалық сыну және хроматикалық аберрация"
                                            "uk" -> "Посилене оптичне заломлення з хроматичною аберацією по всьому додатку"
                                            "de" -> "Stärkere optische Brechung mit chromatischer Aberration in der gesamten App"
                                            "pl" -> "Wzmocnione załamanie optyczne z aberracją chromatyczną w całej aplikacji"
                                            else -> "Stronger optical refraction with chromatic aberration across the whole app"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = newGlassStyle.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setNewLiquidGlassStyle(context, it) }
                                    )
                                }
                            )
                            SettingsDivider()
                            val betaTabletMode = remember(context) { com.lormusic.app.ui.components.betaTabletModePreference(context) }
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                headlineContent = {
                                    BetaHeadline(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Планшетный режим"
                                            "kk" -> "Планшет режимі"
                                            "uk" -> "Планшетний режим"
                                            "de" -> "Tablet-Modus"
                                            "pl" -> "Tryb tabletu"
                                            else -> "Tablet mode"
                                        }
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        when (appLanguage.contentLanguageCode) {
                                            "ru" -> "Боковая панель навигации и встроенный плеер рядом в горизонтальной ориентации"
                                            "kk" -> "Көлденең бағдарда бүйірлік навигация және қатар орналасқан плеер"
                                            "uk" -> "Бічна панель навігації та вбудований плеєр поруч у горизонтальній орієнтації"
                                            "de" -> "Seitliche Navigationsleiste und eingebetteter Player im Querformat"
                                            "pl" -> "Boczny pasek nawigacji i wbudowany odtwarzacz w orientacji poziomej"
                                            else -> "Side navigation rail and embedded player side-by-side in landscape"
                                        }
                                    )
                                },
                                leadingContent = { Icon(Icons.Filled.TabletAndroid, contentDescription = null) },
                                trailingContent = {
                                    Switch(
                                        checked = betaTabletMode.value,
                                        onCheckedChange = { com.lormusic.app.ui.components.setBetaTabletMode(context, it) }
                                    )
                                }
                            )
                        }
                    }
                }

                @Composable
                fun SystemContent() {
                    var confirmGithub by rememberSaveable { mutableStateOf(false) }
                    val repository = com.lormusic.app.ui.components.LOR_MUSIC_REPOSITORY
                    val scheme = MaterialTheme.colorScheme
                    val tint = androidx.compose.ui.graphics.lerp(scheme.primary, glow, .55f)
                    val card = androidx.compose.ui.graphics.lerp(scheme.surfaceContainer, glow, .10f).copy(alpha = .85f)

                    if (confirmGithub) AlertDialog(
                        onDismissRequest = { confirmGithub = false },
                        title = { Text(systemLabels.openGithub) },
                        text = { Text(repository) },
                        dismissButton = { TextButton({ confirmGithub = false }) { Text(systemLabels.cancel) } },
                        confirmButton = { TextButton({
                            confirmGithub = false
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(repository)))
                            }.onFailure {
                                android.widget.Toast.makeText(context, systemLabels.openError, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }) { Text(systemLabels.open) } }
                    )

                    @Composable
                    fun Entry(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, detail: String? = null, githubMark: Boolean = false, action: () -> Unit) {
                        ListItem(
                            headlineContent = { Text(title, fontWeight = FontWeight.SemiBold) },
                            supportingContent = detail?.let { { Text(it) } },
                            leadingContent = {
                                if (githubMark) Icon(painterResource(R.drawable.ic_github_mark), null, tint = tint)
                                else Icon(icon, null, tint = tint)
                            },
                            trailingContent = { Icon(Icons.Filled.ChevronRight, null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable(onClick = action)
                        )
                    }

                    val systemShape = RoundedCornerShape(24.dp)
                    val glassCards = useLiquidGlass && !pureMaterialYou && com.lormusic.app.ui.components.isLiquidGlassSupported()
                    @Composable
                    fun cardChrome(): Modifier = when {
                        glassCards -> Modifier.systemGlass(
                            style = com.lormusic.app.ui.components.headerGlassStyle(enableBlur).copy(surface = card.copy(alpha = .22f), fallbackSurface = card.copy(alpha = .38f)),
                            shape = systemShape,
                            interaction = io.github.ntvien.liquidglass.rememberGlassInteraction(stretchCards = true)
                        )
                        enableBlur && !pureMaterialYou -> Modifier.liquidGlassBubble(systemShape, systemHaze, true, false)
                        else -> Modifier
                    }
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIconVectorPreview(
                                selectedAppIcon,
                                size = 112.dp,
                                cornerRadius = 27.dp,
                                modifier = Modifier
                                    .parallax(8.dp, lean = 12f)
                                    .meltAnchor(systemMelt)
                                    .clickable {
                                        logoTaps++
                                        if (logoTaps == 10) awards.award(32)
                                        if (logoTaps == 12) { developerMenu = true; awards.award(39); logoTaps = 0 }
                                    }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "LorMusic",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.graphicsLayer { alpha = systemMelt.titleAlpha }
                            )
                            Text(currentAppVersion, color = scheme.onSurfaceVariant, modifier = Modifier.clickable {
                                aboutClickCount++
                                if (aboutClickCount == 10 || aboutClickCount == 20) {
                                    playScreamSound()
                                    easterEggStage = if (aboutClickCount == 10) 1 else 2
                                }
                            })
                        }
                        Surface(modifier = cardChrome(), shape = systemShape, color = if (glassCards || enableBlur && !pureMaterialYou) Color.Transparent else card) {
                            Column {
                                Entry(strings.checkForUpdatesTitle, Icons.Filled.Sync, action = onCheckForUpdates)
                                SettingsDivider()
                                var updateNotifyEnabled by remember { mutableStateOf(com.lormusic.app.data.AppUpdateNotifier.isEnabled(context)) }
                                val updateLangCode = appLanguage.code.takeIf { it.isNotBlank() && it != "system" } ?: java.util.Locale.getDefault().language
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    headlineContent = {
                                        Text(
                                            when (updateLangCode) {
                                                "kk" -> "Жаңарту хабарландырулары"
                                                else -> beta190Text("Уведомления об обновлениях", "Update notifications", "Сповіщення про оновлення", "Update-Benachrichtigungen", "Powiadomienia o aktualizacjach")
                                            }
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            when (updateLangCode) {
                                                "kk" -> "Жаңа нұсқа шыққанда хабарлау"
                                                else -> beta190Text("Сообщать о выходе новых версий", "Notify when a new version is released", "Повідомляти про вихід нових версій", "Bei neuen Versionen benachrichtigen", "Powiadamiaj o nowych wersjach")
                                            }
                                        )
                                    },
                                    leadingContent = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = tint) },
                                    trailingContent = {
                                        Switch(
                                            checked = updateNotifyEnabled,
                                            onCheckedChange = {
                                                updateNotifyEnabled = it
                                                com.lormusic.app.data.AppUpdateNotifier.setEnabled(context, it)
                                            }
                                        )
                                    }
                                )
                                SettingsDivider()
                                var newsNotifyEnabled by remember { mutableStateOf(com.lormusic.app.data.NewsUpdateNotifier.isEnabled(context)) }
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    headlineContent = {
                                        Text(beta190Text(
                                            "Уведомления о новостях",
                                            "News notifications",
                                            "Сповіщення про новини",
                                            "Benachrichtigungen über Neuigkeiten",
                                            "Powiadomienia o aktualnościach"
                                        ))
                                    },
                                    supportingContent = {
                                        Text(beta190Text(
                                            "Присылать уведомление при выходе новой публикации",
                                            "Notify when a new news post is published",
                                            "Надсилати сповіщення при виході нової публікації",
                                            "Bei neuen Beiträgen benachrichtigen",
                                            "Powiadamiaj o nowych wpisach"
                                        ))
                                    },
                                    leadingContent = { Icon(com.lormusic.app.ui.components.LorIcons.News, contentDescription = null, tint = tint) },
                                    trailingContent = {
                                        Switch(
                                            checked = newsNotifyEnabled,
                                            onCheckedChange = {
                                                newsNotifyEnabled = it
                                                com.lormusic.app.data.NewsUpdateNotifier.setEnabled(context, it)
                                            }
                                        )
                                    }
                                )
                            }
                        }
                        Surface(modifier = cardChrome(), shape = systemShape, color = if (glassCards || enableBlur && !pureMaterialYou) Color.Transparent else card) {
                            Column {
                                Entry(strings.backupTitle, Icons.Filled.Backup, strings.backupDesc) { showBackupDialog = true }
                            }
                        }
                        Surface(modifier = cardChrome(), shape = systemShape, color = if (glassCards || enableBlur && !pureMaterialYou) Color.Transparent else card) {
                            Column {
                                Entry("GitHub", Icons.Filled.Code, systemLabels.source, githubMark = true) { confirmGithub = true }
                                SettingsDivider()
                                Entry(systemLabels.license, Icons.Filled.Balance, "GNU General Public License v3.0") { onOpenSystemDocument(com.lormusic.app.ui.components.SystemDocument.LICENSE) }
                                SettingsDivider()
                                Entry(systemLabels.history, Icons.Filled.Description, systemLabels.whatsNew) { onOpenSystemDocument(com.lormusic.app.ui.components.SystemDocument.CHANGELOG) }
                            }
                        }
                    }
                }

                @Composable
                fun SettingsCategories() {
                            Column {
                                if (!onboardingMode) {
                                    val accountUser = com.lormusic.app.data.LorAccountManager.currentUser
                                    val isSignedIn = com.lormusic.app.data.LorAccountManager.isLoggedIn
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 14.dp)
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        if (isSignedIn) onOpenProfileEditor() else onOpenAccountAuth()
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                if (isSignedIn && accountUser != null) {
                                                    com.lormusic.app.ui.screens.LorUserAvatar(
                                                        user = accountUser,
                                                        size = 48.dp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            com.lormusic.app.ui.components.ColoredNicknameText(
                                                                name = accountUser.displayName,
                                                                colorStart = accountUser.nickColorStart,
                                                                colorEnd = accountUser.nickColorEnd,
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            com.lormusic.app.ui.components.LorUserBadgesRow(
                                                                badges = accountUser.badges,
                                                                compact = true,
                                                                centered = false
                                                            )
                                                        }
                                                        Text(
                                                            text = if (accountUser.username.isNotBlank()) "@${accountUser.username}" else accountUser.email,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Filled.ChevronRight,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Person,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = com.lormusic.app.model.betaText("Аккаунт LorMusic", "LorMusic Account", "Акаунт LorMusic", "LorMusic-Konto", "Konto LorMusic"),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = com.lormusic.app.model.betaText(
                                                                "Войдите для синхронизации и Lorraine AI",
                                                                "Sign in for cloud sync and Lorraine AI",
                                                                "Увійдіть для синхронізації та Lorraine AI",
                                                                "Anmelden für Cloud-Sync und Lorraine AI",
                                                                "Zaloguj się dla synchronizacji i Lorraine AI"
                                                            ),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    FilledTonalButton(
                                                        onClick = onOpenAccountAuth,
                                                        shape = RoundedCornerShape(20.dp),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(com.lormusic.app.model.betaText("Войти", "Sign in", "Увійти", "Anmelden", "Zaloguj się"))
                                                    }
                                                }
                                            }
                                            if (isSignedIn) {
                                                val savedAccounts = com.lormusic.app.data.LorAccountManager.savedAccounts
                                                val otherAccounts = savedAccounts.filter { it.user.id != accountUser?.id }
                                                val switchScope = rememberCoroutineScope()
                                                otherAccounts.forEach { acc ->
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                                                        modifier = Modifier.padding(horizontal = 16.dp)
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                if (com.lormusic.app.data.LorAccountManager.switchAccount(context, acc.user.id)) {
                                                                    switchScope.launch {
                                                                        com.lormusic.app.data.LorAccountManager.refreshMe(context)
                                                                        com.lormusic.app.data.LorCloudSync.pullAchievements(context)
                                                                        onSyncLibraryNow()
                                                                    }
                                                                }
                                                            }
                                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        com.lormusic.app.ui.screens.LorUserAvatar(user = acc.user, size = 34.dp)
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            com.lormusic.app.ui.components.ColoredNicknameText(
                                                                name = acc.user.displayName,
                                                                colorStart = acc.user.nickColorStart,
                                                                colorEnd = acc.user.nickColorEnd,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                            if (acc.user.username.isNotBlank()) {
                                                                Text("@${acc.user.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            }
                                                        }
                                                        Text(com.lormusic.app.model.betaText("Переключить", "Switch", "Перемкнути", "Wechseln", "Przełącz"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                                if (savedAccounts.size < 3) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                                                        modifier = Modifier.padding(horizontal = 16.dp)
                                                    )
                                                    val badgeOnlyMsg = com.lormusic.app.model.betaText(
                                                        "Доступно только владельцам любого бейджа",
                                                        "Available only to users with any badge",
                                                        "Доступно лише власникам будь-якого бейджа",
                                                        "Nur für Nutzer mit einem Abzeichen verfügbar",
                                                        "Dostępne tylko dla posiadaczy dowolnej odznaki"
                                                    )
                                                    val canAddAccount = com.lormusic.app.data.LorAccountManager.currentUser?.hasAnyBadge == true
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                if (canAddAccount) {
                                                                    onOpenAccountAuth()
                                                                } else {
                                                                    android.widget.Toast.makeText(
                                                                        context,
                                                                        badgeOnlyMsg,
                                                                        android.widget.Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                            }
                                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(34.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = if (canAddAccount) Icons.Filled.PersonAdd else Icons.Filled.Lock,
                                                                contentDescription = null,
                                                                tint = if (canAddAccount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = "${beta190Text("Добавить аккаунт", "Add account", "Додати акаунт", "Konto hinzufügen", "Dodaj konto")} (${savedAccounts.size}/3)",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Medium,
                                                            color = if (canAddAccount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (!canAddAccount) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Lock,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                                    modifier = Modifier.padding(horizontal = 16.dp)
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onOpenDevices() }
                                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Devices,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = com.lormusic.app.model.betaText("Устройства", "Devices", "Пристрої", "Geräte", "Urządzenia"),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = com.lormusic.app.model.betaText(
                                                                "Активные сеансы аккаунта",
                                                                "Active account sessions",
                                                                "Активні сеанси акаунта",
                                                                "Aktive Kontositzungen",
                                                                "Aktywne sesje konta"
                                                            ),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Filled.ChevronRight,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                    )
                                                }
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                                    modifier = Modifier.padding(horizontal = 16.dp)
                                                )
                                                val unreadSoc = com.lormusic.app.data.LorSocialManager.unreadSocialCount.intValue
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onOpenFriends() }
                                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.People,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = com.lormusic.app.model.betaText("Друзья и чаты", "Friends & Chats", "Друзі та чати", "Freunde & Chats", "Znajomi i czaty"),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = com.lormusic.app.model.betaText(
                                                                "Заявки в друзья и личные сообщения",
                                                                "Friend requests and direct messages",
                                                                "Заявки в друзі та особисті повідомлення",
                                                                "Freundschaftsanfragen und Nachrichten",
                                                                "Zaproszenia i wiadomości prywatne"
                                                            ),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (unreadSoc > 0) {
                                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                                            Text(
                                                                text = unreadSoc.toString(),
                                                                color = MaterialTheme.colorScheme.onPrimary,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Filled.ChevronRight,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                run {
                                    var playingCheckers by remember { mutableStateOf(false) }
                                    com.lormusic.app.checkers.CheckersCard { playingCheckers = true }
                                    if (playingCheckers) {
                                        com.lormusic.app.checkers.CheckersDialog { playingCheckers = false }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        val primary = MaterialTheme.colorScheme.primary
                                        val secondary = MaterialTheme.colorScheme.secondary
                                        val tertiary = MaterialTheme.colorScheme.tertiary
                                        val badgeShape = RoundedCornerShape(
                                            topStart = 20.dp,
                                            topEnd = 16.dp,
                                            bottomEnd = 20.dp,
                                            bottomStart = 18.dp
                                        )
                                        @Composable
                                        fun CategoryIconBadge(
                                            icon: androidx.compose.ui.graphics.vector.ImageVector,
                                            tintA: Color,
                                            tintB: Color
                                        ) {
                                            val richA = if (tintA.luminance() > 0.42f) {
                                                androidx.compose.ui.graphics.lerp(tintA, Color(0xFF171B24), 0.44f)
                                            } else tintA
                                            val richB = if (tintB.luminance() > 0.42f) {
                                                androidx.compose.ui.graphics.lerp(tintB, Color(0xFF171B24), 0.44f)
                                            } else tintB
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(badgeShape)
                                                    .background(
                                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                                            listOf(richA, richB)
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }

                                        ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { Text(strings.settingsCategoryAppearance, fontWeight = FontWeight.SemiBold) },
                                            supportingContent = { Text(strings.settingsCategoryAppearanceDesc) },
                                            leadingContent = {
                                                CategoryIconBadge(
                                                    icon = Icons.Filled.Palette,
                                                    tintA = primary.copy(alpha = 0.92f),
                                                    tintB = androidx.compose.ui.graphics.lerp(primary, secondary, 0.35f)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.APPEARANCE }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { Text("Liquid Glass", fontWeight = FontWeight.SemiBold) },
                                            supportingContent = { Text(strings.betaText("glassCategoryDesc")) },
                                            leadingContent = {
                                                Image(
                                                    painter = androidx.compose.ui.res.painterResource(com.lormusic.app.R.drawable.ic_liquid_glass_settings),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(44.dp),
                                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(primary, androidx.compose.ui.graphics.BlendMode.Modulate)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.LIQUID_GLASS }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { Text(strings.betaText("materialDesign"), fontWeight = FontWeight.SemiBold) },
                                            supportingContent = { Text(strings.betaText("materialDesignDesc")) },
                                            leadingContent = {
                                                CategoryIconBadge(
                                                    icon = Icons.Filled.Layers,
                                                    tintA = androidx.compose.ui.graphics.lerp(primary, Color(0xFF3E8ED0), 0.25f),
                                                    tintB = androidx.compose.ui.graphics.lerp(primary, tertiary, 0.45f)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.MATERIAL_YOU }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { Text(strings.settingsCategoryNavigation, fontWeight = FontWeight.SemiBold) },
                                            supportingContent = { Text(strings.settingsCategoryNavigationDesc) },
                                            leadingContent = {
                                                CategoryIconBadge(
                                                    icon = Icons.Filled.Navigation,
                                                    tintA = androidx.compose.ui.graphics.lerp(primary, Color(0xFF4CA9B8), 0.32f),
                                                    tintB = androidx.compose.ui.graphics.lerp(secondary, Color(0xFF2D8C9E), 0.35f)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.NAVIGATION }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { Text(strings.settingsCategoryPlayback, fontWeight = FontWeight.SemiBold) },
                                            supportingContent = { Text(strings.settingsCategoryPlaybackDesc) },
                                            leadingContent = {
                                                CategoryIconBadge(
                                                    icon = Icons.Filled.MusicNote,
                                                    tintA = androidx.compose.ui.graphics.lerp(primary, Color(0xFFB36CC4), 0.32f),
                                                    tintB = androidx.compose.ui.graphics.lerp(tertiary, primary, 0.4f)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.PLAYBACK }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { Text(beta190Text("Достижения", "Achievements", "Досягнення", "Erfolge", "Osiągnięcia"), fontWeight = FontWeight.SemiBold) },
                                            supportingContent = { Text(beta190Text("Награды и статистика прослушивания", "Awards and listening statistics", "Нагороди й статистика прослуховування", "Erfolge und Hörstatistik", "Nagrody i statystyki słuchania")) },
                                            leadingContent = {
                                                CategoryIconBadge(Icons.Filled.EmojiEvents, primary, androidx.compose.ui.graphics.lerp(primary, secondary, .35f))
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.ACHIEVEMENTS }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        when (appLanguage.contentLanguageCode) {
                                                            "ru" -> "Ассистент Lorraine"
                                                            "kk" -> "Lorraine ассистенті"
                                                            "uk" -> "Асистент Lorraine"
                                                            "de" -> "Lorraine-Assistent"
                                                            "pl" -> "Asystent Lorraine"
                                                            else -> "Lorraine Assistant"
                                                        },
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            },
                                            supportingContent = {
                                                Text(
                                                    when (appLanguage.contentLanguageCode) {
                                                        "ru" -> "Лимиты, свой API-ключ, память"
                                                        "kk" -> "Лимиттер, өз API кілті, жад"
                                                        "uk" -> "Ліміти, свій API-ключ, пам'ять"
                                                        "de" -> "Limits, eigener API-Schlüssel, Gedächtnis"
                                                        "pl" -> "Limity, własny klucz API, pamięć"
                                                        else -> "Limits, custom API key, memory"
                                                    }
                                                )
                                            },
                                            leadingContent = {
                                                val baseA = androidx.compose.ui.graphics.lerp(primary, Color(0xFF7B61B8), 0.35f)
                                                val baseB = androidx.compose.ui.graphics.lerp(secondary, Color(0xFF4A3D73), 0.38f)
                                                val richA = if (baseA.luminance() > 0.42f) androidx.compose.ui.graphics.lerp(baseA, Color(0xFF171B24), 0.44f) else baseA
                                                val richB = if (baseB.luminance() > 0.42f) androidx.compose.ui.graphics.lerp(baseB, Color(0xFF171B24), 0.44f) else baseB
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(badgeShape)
                                                        .background(
                                                            Brush.linearGradient(listOf(richA, richB))
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_lorraine),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.LORRAINE }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { BetaHeadline(strings.settingsCategoryBeta) },
                                            supportingContent = { Text(strings.settingsCategoryBetaDesc) },
                                            leadingContent = {
                                                CategoryIconBadge(
                                                    icon = Icons.Filled.Science,
                                                    tintA = androidx.compose.ui.graphics.lerp(primary, Color(0xFF8B6CC4), 0.38f),
                                                    tintB = androidx.compose.ui.graphics.lerp(secondary, tertiary, 0.4f)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.BETA }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        when (appLanguage.contentLanguageCode) {
                                                            "ru" -> "Язык"
                                                            "kk" -> "Тіл"
                                                            "uk" -> "Мова"
                                                            "de" -> "Sprache"
                                                            "pl" -> "Język"
                                                            else -> "Language"
                                                        },
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            },
                                            supportingContent = {
                                                Text(
                                                    when (appLanguage.contentLanguageCode) {
                                                        "ru" -> "Выбор языка интерфейса"
                                                        "kk" -> "Интерфейс тілін таңдау"
                                                        "uk" -> "Вибір мови інтерфейсу"
                                                        "de" -> "Oberflächensprache wählen"
                                                        "pl" -> "Wybór języka interfejsu"
                                                        else -> "Choose interface language"
                                                    }
                                                )
                                            },
                                            leadingContent = {
                                                CategoryIconBadge(
                                                    icon = Icons.Filled.Translate,
                                                    tintA = androidx.compose.ui.graphics.lerp(primary, Color(0xFF607D8B), 0.3f),
                                                    tintB = primary.copy(alpha = 0.85f)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.LANGUAGE }
                                        )
                                        SettingsDivider()
                                        ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            headlineContent = { Text(strings.settingsCategorySystem, fontWeight = FontWeight.SemiBold) },
                                            supportingContent = { Text(strings.settingsCategorySystemDesc) },
                                            leadingContent = {
                                                CategoryIconBadge(
                                                    icon = Icons.Filled.Sync,
                                                    tintA = androidx.compose.ui.graphics.lerp(primary, Color(0xFF3E78D0), 0.3f),
                                                    tintB = primary.copy(alpha = 0.85f)
                                                )
                                            },
                                            trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                            modifier = Modifier.clickable { activeCategory = SettingsCategory.SYSTEM }
                                        )
                                    }
                                }
                            }
                }

                Box(Modifier.fillMaxWidth()) {
                    if (backPreview > 0f && activeCategory != null) {
                        Box(Modifier.fillMaxWidth().clearAndSetSemantics {}.drawWithContent {
                            val reveal = com.lormusic.app.ui.components.backPreviewTranslation(
                                backPreview, screenWidthPx, minOf(screenWidthPx * .22f, 86.dp.toPx())
                            )
                            clipRect(right = (reveal - 20.dp.toPx()).coerceIn(0f, size.width)) { this@drawWithContent.drawContent() }
                        }) {
                            if (activeCategory == SettingsCategory.EMOJI_STORE) {
                                AppearanceContent(includeIconSelector = !onboardingMode)
                            } else {
                                SettingsCategories()
                            }
                        }
                    }
                    AnimatedContent(
                        modifier = Modifier.then(if (activeCategory != null) previewOffset else Modifier).background(
                            if (backPreview > 0f && activeCategory != SettingsCategory.SYSTEM)
                                MaterialTheme.colorScheme.background else Color.Transparent
                        ),
                        targetState = activeCategory,
                        transitionSpec = {
                            if (backPreview > 1f || targetState == SettingsCategory.SYSTEM || initialState == SettingsCategory.SYSTEM) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else if (targetState != null && initialState == null) {
                                (slideInHorizontally(animationSpec = tween(280)) { width -> (width * 0.25f).toInt() } + fadeIn(animationSpec = tween(240)))
                                    .togetherWith(slideOutHorizontally(animationSpec = tween(240)) { width -> -(width * 0.2f).toInt() } + fadeOut(animationSpec = tween(180)))
                            } else if (targetState == null && initialState != null) {
                                (slideInHorizontally(animationSpec = tween(280)) { width -> -(width * 0.2f).toInt() } + fadeIn(animationSpec = tween(240)))
                                    .togetherWith(slideOutHorizontally(animationSpec = tween(240)) { width -> (width * 0.25f).toInt() } + fadeOut(animationSpec = tween(180)))
                            } else {
                                (fadeIn(animationSpec = tween(220))).togetherWith(fadeOut(animationSpec = tween(180)))
                            }
                        },
                        label = "settingsCategoryAnimation"
                    ) { category ->
                        if (category == null) {
                            SettingsCategories()
                        } else {
                            Column {
                                when (category) {
                                    SettingsCategory.LIQUID_GLASS -> LiquidGlassContent()
                                    SettingsCategory.APPEARANCE -> AppearanceContent(includeIconSelector = !onboardingMode)
                                    SettingsCategory.EMOJI_STORE -> com.lormusic.app.ui.components.EmojiStoreContent(appLanguage.contentLanguageCode)
                                    SettingsCategory.MATERIAL_YOU -> MaterialYouContent()
                                    SettingsCategory.NAVIGATION -> NavigationContent()
                                    SettingsCategory.PLAYBACK -> PlaybackContent()
                                    SettingsCategory.ACHIEVEMENTS -> com.lormusic.app.AchievementSettings(awards, appLanguage.contentLanguageCode)
                                    SettingsCategory.LORRAINE -> com.lormusic.app.ui.components.LorraineSettingsContent(appLanguage)
                                    SettingsCategory.BETA -> BetaContent()
                                    SettingsCategory.LANGUAGE -> {
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                                val entries = com.lormusic.app.model.AppLanguage.entries
                                                entries.forEachIndexed { idx, lang ->
                                                    val isSelected = lang == appLanguage
                                                    Surface(
                                                        onClick = { onSelectLanguage(lang) },
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 16.dp, vertical = 18.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            RadioButton(
                                                                selected = isSelected,
                                                                onClick = null,
                                                                colors = RadioButtonDefaults.colors(
                                                                    selectedColor = MaterialTheme.colorScheme.onSurface,
                                                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            )
                                                            Spacer(Modifier.width(14.dp))
                                                            com.lormusic.app.ui.components.LanguageFlag(lang, width = 38.dp, height = 26.dp)
                                                            Spacer(Modifier.width(16.dp))
                                                            Text(
                                                                text = lang.getLabel(strings),
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                    }
                                                    if (idx < entries.lastIndex && !isSelected && entries[idx + 1] != appLanguage) {
                                                        HorizontalDivider(
                                                            modifier = Modifier.padding(horizontal = 16.dp),
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    SettingsCategory.SYSTEM -> CompositionLocalProvider(
                                        io.github.ntvien.liquidglass.LocalGlassBackdrops provides systemBackdrops
                                    ) { SystemContent() }
                                }
                            }
                        }
                    }

                }

                Spacer(Modifier.height(210.dp))
            }
        }
        if (onboardingMode && onFinishOnboarding != null) {
            Button(
                onClick = onFinishOnboarding,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .height(54.dp)
            ) {
                Text(strings.done, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(if (activeCategory != null) previewOffset else Modifier)
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { size ->
                    profileHeaderHeight = with(headerDensity) { size.height.toDp() }
                    headerBottom.floatValue = size.height.toFloat()
                }
        ) {
            val title = if (activeCategory != null) when (activeCategory) {
                SettingsCategory.LIQUID_GLASS -> "Liquid Glass"
                SettingsCategory.APPEARANCE -> strings.settingsCategoryAppearance
                SettingsCategory.EMOJI_STORE -> when (appLanguage.contentLanguageCode) {
                    "kk" -> "Эмодзи дүкені"
                    else -> beta190Text("Магазин эмодзи", "Emoji Store", "Магазин емодзі", "Emoji-Store", "Sklep emoji")
                }
                SettingsCategory.MATERIAL_YOU -> strings.betaText("materialDesign")
                SettingsCategory.NAVIGATION -> strings.settingsCategoryNavigation
                SettingsCategory.PLAYBACK -> strings.settingsCategoryPlayback
                SettingsCategory.ACHIEVEMENTS -> beta190Text("Достижения", "Achievements", "Досягнення", "Erfolge", "Osiągnięcia")
                SettingsCategory.LORRAINE -> when (appLanguage.contentLanguageCode) {
                    "ru" -> "Ассистент Lorraine"
                    "kk" -> "Lorraine ассистенті"
                    "uk" -> "Асистент Lorraine"
                    "de" -> "Lorraine-Assistent"
                    "pl" -> "Asystent Lorraine"
                    else -> "Lorraine Assistant"
                }
                SettingsCategory.BETA -> strings.settingsCategoryBeta
                SettingsCategory.LANGUAGE -> when (appLanguage.contentLanguageCode) {
                    "ru" -> "Язык"
                    "kk" -> "Тіл"
                    "uk" -> "Мова"
                    "de" -> "Sprache"
                    "pl" -> "Język"
                    else -> "Language"
                }
                SettingsCategory.SYSTEM -> strings.settingsCategorySystem
                null -> strings.navSettings
            } else strings.navSettings
            val categoryIcon = when (activeCategory) {
                SettingsCategory.APPEARANCE -> Icons.Filled.Palette
                SettingsCategory.EMOJI_STORE -> Icons.Filled.EmojiEmotions
                SettingsCategory.LIQUID_GLASS -> Icons.Filled.Layers
                SettingsCategory.MATERIAL_YOU -> Icons.Filled.ColorLens
                SettingsCategory.NAVIGATION -> Icons.Filled.Navigation
                SettingsCategory.PLAYBACK -> Icons.Filled.MusicNote
                SettingsCategory.ACHIEVEMENTS -> Icons.Filled.EmojiEvents
                SettingsCategory.LORRAINE -> Icons.Filled.AutoAwesome
                SettingsCategory.BETA -> Icons.Filled.Science
                SettingsCategory.LANGUAGE -> Icons.Filled.Language
                SettingsCategory.SYSTEM -> Icons.Filled.Sync
                null -> Icons.Filled.MoreHoriz
            }
            val plainHeader = activeCategory == SettingsCategory.SYSTEM
            if (expressiveHeader && activeCategory == null) {
                com.lormusic.app.ui.components.ExpressiveScreenHeader(
                    title = title,
                    onBack = { if (activeCategory != null) handleCategoryBack() else onBackToLibrary() },
                    onAction = { showBackupDialog = true }
                )
            } else {
                val headerBackdrop = if (plainHeader) systemBackdrops else io.github.ntvien.liquidglass.LocalGlassBackdrops.current
                CompositionLocalProvider(io.github.ntvien.liquidglass.LocalGlassBackdrops provides headerBackdrop) {
                com.lormusic.app.ui.components.LegacyScreenHeader(
                    title = title,
                    onBack = { if (activeCategory != null) handleCategoryBack() else onBackToLibrary() },
                    onAction = { showBackupDialog = true },
                    hazeState = if (plainHeader) systemHaze else hazeState, enableBlur = enableBlur,
                    useLiquidGlass = useLiquidGlass, plainHeader = plainHeader, actionIcon = categoryIcon,
                    buttonTint = if (plainHeader) glow else null
                )
                }
            }
        }
        if (activeCategory == SettingsCategory.SYSTEM) {
            if (enableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(profileHeaderHeight + 16.dp)
                        .graphicsLayer { alpha = (scrollState.value / 140f).coerceIn(0f, 1f) }
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            com.lormusic.app.ui.components.MeltingIcon(
                state = systemMelt,
                size = 112.dp,
                corner = 27.dp,
                color = glow
            ) {
                AppIconVectorPreview(selectedAppIcon, size = 112.dp, cornerRadius = 27.dp)
            }
        }
    }
    if (showThemeDialog) {
        ThemeAutoUpdaterDialog(
            currentTheme = themeMode,
            enableBlur = enableBlur,
            onSelectTheme = { onChangeThemeMode(it) },
            onDismiss = { showThemeDialog = false }
        )
    }
    if (showAccentColorDialog) {
        com.lormusic.app.ui.components.AccentColorAutoUpdaterDialog(
            currentAccent = accentColor,
            useDynamicColor = useDynamicColor,
            enableBlur = enableBlur,
            onSelectDynamicColor = { onToggleDynamicColor(true) },
            onSelectAccent = { onChangeAccentColor(it) },
            onDismiss = { showAccentColorDialog = false }
        )
    }
    if (showSpeedDialog) {
        PlaybackSpeedAutoUpdaterDialog(
            currentSpeed = playbackSpeed,
            enableBlur = enableBlur,
            onSelectSpeed = { onChangePlaybackSpeed(it) },
            onDismiss = { showSpeedDialog = false }
        )
    }
    if (showSleepDialog) {
        com.lormusic.app.ui.components.SleepTimerAutoUpdaterDialog(
            currentRemainingSec = null,
            enableBlur = enableBlur,
            onSelectMinutes = onSetSleepTimer,
            onDismiss = { showSleepDialog = false }
        )
    }
    if (showLiquidGlassWarning != null) {
        AlertDialog(
            onDismissRequest = { showLiquidGlassWarning = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text(strings.liquidGlassUnavailableTitle, fontWeight = FontWeight.Bold) },
            text = { Text(showLiquidGlassWarning ?: "") },
            confirmButton = {
                TextButton(onClick = { showLiquidGlassWarning = null }) {
                    Text(strings.understood)
                }
            }
        )
    }
    if (showLanguageDialog) {
        FullWindowDialog(
            onDismissRequest = { showLanguageDialog = false },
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
                    ) { showLanguageDialog = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        .padding(bottom = LocalDialogBottomInset.current)
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f) else surfaceContainerHigh)
                        .border(1.dp, if (enableBlur) Color.White.copy(alpha = 0.18f) else outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.languageTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        com.lormusic.app.model.AppLanguage.entries.forEach { lang ->
                            val isSelected = appLanguage == lang
                            val itemBg = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(itemBg)
                                    .clickable {
                                        onSelectLanguage(lang)
                                        showLanguageDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        onSelectLanguage(lang)
                                        showLanguageDialog = false
                                    }
                                )
                                Spacer(Modifier.width(10.dp))
                                com.lormusic.app.ui.components.LanguageFlag(lang)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = lang.getLabel(strings),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { showLanguageDialog = false },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(strings.close)
                        }
                    }
                }
            }
        }
    }
    if (easterEggStage == 1) {
        FullWindowDialog(
            onDismissRequest = { easterEggStage = 0 },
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
                    ) { easterEggStage = 0 },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        .padding(bottom = LocalDialogBottomInset.current)
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f) else surfaceContainerHigh)
                        .border(1.dp, if (enableBlur) Color.White.copy(alpha = 0.18f) else outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.easterEgg1Title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.easter_cat_1),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = strings.easterEgg1Text,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { easterEggStage = 0 },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.easterEgg1Button)
                        }
                    }
                }
            }
        }
    } else if (easterEggStage == 2) {
        FullWindowDialog(
            onDismissRequest = { easterEggStage = 0 },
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
                    ) { easterEggStage = 0 },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        .padding(bottom = LocalDialogBottomInset.current)
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (enableBlur) surfaceContainerHigh.copy(alpha = 0.96f) else surfaceContainerHigh)
                        .border(1.dp, if (enableBlur) Color.White.copy(alpha = 0.18f) else outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.easterEgg2Title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.easter_cat_2),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = strings.easterEgg2Text,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { easterEggStage = 0 },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.easterEgg2Button)
                        }
                    }
                }
            }
        }
    }
    if (showBetaTesterPassword && !betaTesterJokesUnlocked) {
        BetaTesterPasswordDialog(
            onUnlock = onUnlockBetaTesterJokes,
            onDismiss = { showBetaTesterPassword = false },
        )
    }
    if (showBackupDialog) {
        com.lormusic.app.ui.components.BackupDialogs(
            onExport = onExportBackup, onImport = onImportBackup,
            onDismiss = { showBackupDialog = false }
        )
    }
    if (showEqualizerSheet) {
        com.lormusic.app.ui.components.EqualizerSheet(
            onDismiss = { showEqualizerSheet = false }
        )
    }
    if (showEffectsSheet) {
        com.lormusic.app.ui.components.EffectsSheet(
            onDismiss = { showEffectsSheet = false }
        )
    }
}

private fun playScreamSound() {
    try {
        val sampleRate = 44100
        val durationMs = 600
        val numSamples = sampleRate * durationMs / 1000
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / numSamples
            val freq = 800.0 + progress * 2400.0 + kotlin.math.sin(t * 150.0) * 180.0
            val angle = 2.0 * Math.PI * freq * t
            val amplitude = 32767.0 * (1.0 - progress * 0.15)
            val sample = (kotlin.math.sin(angle) * amplitude * 0.85).toInt().toShort()
            buffer[i] = sample
        }
        val track = android.media.AudioTrack.Builder()
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                android.media.AudioFormat.Builder()
                    .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(android.media.AudioTrack.MODE_STATIC)
            .build()
        track.write(buffer, 0, buffer.size)
        track.play()
    } catch (_: Exception) {
    }
}


@Composable
private fun BetaTesterPasswordDialog(onUnlock: (String) -> Boolean, onDismiss: () -> Unit) {
    val localStrings = LocalStrings.current
    val strings = if (localStrings === com.lormusic.app.model.StringsRandom) {
        com.lormusic.app.model.StringsRu
    } else {
        localStrings
    }
    var password by remember { mutableStateOf("") }
    var rejected by remember { mutableStateOf(false) }

    fun submit() {
        if (password.isEmpty()) return
        if (onUnlock(password)) onDismiss() else rejected = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.betaText("betaJokesPasswordTitle")) },
        text = {
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    rejected = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings.betaText("betaJokesPasswordLabel")) },
                singleLine = true,
                isError = rejected,
                supportingText = {
                    if (rejected) Text(strings.betaText("betaJokesPasswordError"))
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
        },
        confirmButton = {
            TextButton(onClick = { submit() }, enabled = password.isNotEmpty()) {
                Text(strings.betaText("betaJokesUnlock"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}
