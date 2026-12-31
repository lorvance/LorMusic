package com.lormusic.app.ui.screens

import com.lormusic.app.ui.components.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as playerLayerBackdrop

import com.lormusic.app.model.lText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.lormusic.app.ui.components.ColoredNicknameText
import com.lormusic.app.ui.components.IosBackChevron
import com.lormusic.app.ui.components.LocalMaterialArrows
import com.lormusic.app.ui.components.LorUserBadgesRow
import com.lormusic.app.ui.components.NicknameColorPickerDialog
import com.lormusic.app.ui.components.QrCodeImage
import com.lormusic.app.ui.components.liquidGlassBubble
import com.lormusic.app.ui.components.topBackdropBlur
import com.lormusic.app.ui.components.ImageAreaCropDialog
import com.lormusic.app.ui.components.LorBannerMediaView
import com.lormusic.app.ui.components.ProfileFavTrackPill
import com.lormusic.app.ui.components.trimVideoTo30Seconds
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.R
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.data.LorAccountManager
import com.lormusic.app.data.LorUser
import com.lormusic.app.model.AppIconOption
import com.lormusic.app.ui.components.AppIconVectorPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 6 GitHub-style 5x5 symmetric pixel identicons matching reference (2). */
private val IDENTICON_PATTERNS = listOf(
    // #1 Green
    Color(0xFF2ECC71) to arrayOf(
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 1, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1)
    ),
    // #2 Blue
    Color(0xFF3B82F6) to arrayOf(
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 1, 1, 1, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 1, 1, 1, 1),
        intArrayOf(1, 0, 0, 0, 1)
    ),
    // #3 Purple
    Color(0xFF9333EA) to arrayOf(
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 1, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1)
    ),
    // #4 Orange
    Color(0xFFF97316) to arrayOf(
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 0, 1, 0),
        intArrayOf(1, 1, 0, 1, 1),
        intArrayOf(1, 0, 1, 0, 1),
        intArrayOf(0, 1, 0, 1, 0)
    ),
    // #5 Cyan
    Color(0xFF06B6D4) to arrayOf(
        intArrayOf(0, 1, 0, 1, 0),
        intArrayOf(1, 1, 1, 1, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 1, 1, 1, 1),
        intArrayOf(0, 1, 0, 1, 0)
    ),
    // #6 Pink
    Color(0xFFEC4899) to arrayOf(
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 0, 1, 0),
        intArrayOf(1, 0, 1, 0, 1),
        intArrayOf(1, 1, 0, 1, 1),
        intArrayOf(1, 0, 0, 0, 1)
    )
)

@Composable
fun IdenticonAvatar(
    identiconId: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val idx = (identiconId - 1).coerceIn(0, IDENTICON_PATTERNS.lastIndex)
    val (color, grid) = IDENTICON_PATTERNS[idx]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF1A1B1E)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val cell = this.size.width / 5f
            for (r in 0 until 5) {
                for (c in 0 until 5) {
                    if (grid[r][c] == 1) {
                        val shade = if ((r + c) % 2 == 0) color else color.copy(alpha = 0.78f)
                        drawRect(
                            color = shade,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell + 0.5f, cell + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LorUserAvatar(
    user: LorUser?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    if (user != null && user.avatarUrl.isNotBlank()) {
        val lower = user.avatarUrl.lowercase()
        val isAnimated = lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".gif")
        if (isAnimated) {
            LorBannerMediaView(
                bannerUrl = user.avatarUrl,
                modifier = modifier.size(size).clip(CircleShape)
            )
        } else {
            RemoteUrlImage(
                url = user.avatarUrl,
                contentDescription = user.displayName,
                contentScale = ContentScale.Crop,
                modifier = modifier.size(size).clip(CircleShape)
            )
        }
    } else {
        IdenticonAvatar(
            identiconId = user?.identiconId ?: 1,
            size = size,
            modifier = modifier
        )
    }
}

enum class LorAuthStep {
    RECOMMEND,
    LOGIN,
    REGISTER_METHOD,
    EMAIL_INPUT,
    EMAIL_CODE,
    CREATE_PASSWORD,
    CREATE_PROFILE
}

@Composable
fun LorAuthFlowScreen(
    initialStep: LorAuthStep = LorAuthStep.RECOMMEND,
    allowSkip: Boolean = true,
    onAuthenticated: () -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember(initialStep) { mutableStateOf(initialStep) }
    var emailPurpose by remember { mutableStateOf("register") } // "register" or "reset"
    var email by remember { mutableStateOf("") }
    var verifyToken by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    // React only to NEW OAuth / login completions (do not auto-close when adding a 2nd/3rd account!)
    val initialAuthNonce = remember { LorAccountManager.authEventNonce }
    val authNonce = LorAccountManager.authEventNonce
    val loggedIn = LorAccountManager.isLoggedIn
    val needsProfile = LorAccountManager.pendingProfileSetup
    LaunchedEffect(authNonce, loggedIn, needsProfile) {
        if (authNonce != initialAuthNonce && loggedIn) {
            if (needsProfile && step != LorAuthStep.CREATE_PROFILE) {
                step = LorAuthStep.CREATE_PROFILE
            } else if (!needsProfile && step != LorAuthStep.CREATE_PROFILE) {
                onAuthenticated()
            }
        }
    }

    val onBackStep: () -> Unit = {
        errorMsg = null
        when (step) {
            LorAuthStep.LOGIN, LorAuthStep.REGISTER_METHOD -> step = LorAuthStep.RECOMMEND
            LorAuthStep.EMAIL_INPUT -> step = if (emailPurpose == "reset") LorAuthStep.LOGIN else LorAuthStep.REGISTER_METHOD
            LorAuthStep.EMAIL_CODE -> step = LorAuthStep.EMAIL_INPUT
            LorAuthStep.CREATE_PASSWORD -> step = LorAuthStep.EMAIL_CODE
            LorAuthStep.CREATE_PROFILE -> if (allowSkip) onAuthenticated() else step = LorAuthStep.RECOMMEND
            LorAuthStep.RECOMMEND -> if (allowSkip) onSkip()
        }
    }
    BackHandler(enabled = step != LorAuthStep.RECOMMEND || allowSkip, onBack = onBackStep)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0F12))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (targetState.ordinal >= initialState.ordinal) {
                    (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)))
                }
            },
            label = "lorAuthStep"
        ) { current ->
            when (current) {
                LorAuthStep.RECOMMEND -> AuthRecommendView(
                    allowSkip = allowSkip,
                    onLogin = { errorMsg = null; step = LorAuthStep.LOGIN },
                    onCreateAccount = { errorMsg = null; step = LorAuthStep.REGISTER_METHOD },
                    onSkip = onSkip
                )
                LorAuthStep.LOGIN -> AuthLoginView(
                    busy = busy,
                    error = errorMsg,
                    onSubmit = { login, pass ->
                        scope.launch {
                            busy = true; errorMsg = null
                            val res = LorAccountManager.loginWithPassword(context, login, pass)
                            busy = false
                            res.onSuccess { user ->
                                if (!user.profileCompleted) step = LorAuthStep.CREATE_PROFILE
                                else onAuthenticated()
                            }.onFailure { errorMsg = it.message }
                        }
                    },
                    onForgotPassword = {
                        errorMsg = null
                        emailPurpose = "reset"
                        step = LorAuthStep.EMAIL_INPUT
                    },
                    onGoogle = { LorAccountManager.openOAuth(context, "google") },
                    onGitHub = { LorAccountManager.openOAuth(context, "github") },
                    onCreateAccount = { errorMsg = null; step = LorAuthStep.REGISTER_METHOD },
                    onBack = onBackStep
                )
                LorAuthStep.REGISTER_METHOD -> AuthRegisterMethodView(
                    onGoogle = { LorAccountManager.openOAuth(context, "google") },
                    onGitHub = { LorAccountManager.openOAuth(context, "github") },
                    onEmail = {
                        errorMsg = null
                        emailPurpose = "register"
                        step = LorAuthStep.EMAIL_INPUT
                    },
                    onHaveAccount = { errorMsg = null; step = LorAuthStep.LOGIN },
                    onBack = onBackStep
                )
                LorAuthStep.EMAIL_INPUT -> AuthEmailInputView(
                    initialEmail = email,
                    isReset = emailPurpose == "reset",
                    busy = busy,
                    error = errorMsg,
                    onNext = { addr ->
                        email = addr.trim()
                        scope.launch {
                            busy = true; errorMsg = null
                            val res = LorAccountManager.sendEmailCode(email, emailPurpose)
                            busy = false
                            res.onSuccess { step = LorAuthStep.EMAIL_CODE }
                                .onFailure { errorMsg = it.message }
                        }
                    },
                    onBack = onBackStep
                )
                LorAuthStep.EMAIL_CODE -> AuthEmailCodeView(
                    email = email,
                    busy = busy,
                    error = errorMsg,
                    onVerify = { code ->
                        scope.launch {
                            busy = true; errorMsg = null
                            val res = LorAccountManager.verifyEmailCode(email, code, emailPurpose)
                            busy = false
                            res.onSuccess { tok ->
                                verifyToken = tok
                                step = LorAuthStep.CREATE_PASSWORD
                            }.onFailure { errorMsg = it.message }
                        }
                    },
                    onResend = {
                        scope.launch {
                            errorMsg = null
                            LorAccountManager.sendEmailCode(email, emailPurpose)
                                .onFailure { errorMsg = it.message }
                        }
                    },
                    onBack = onBackStep
                )
                LorAuthStep.CREATE_PASSWORD -> AuthCreatePasswordView(
                    isReset = emailPurpose == "reset",
                    busy = busy,
                    error = errorMsg,
                    onSubmit = { pass ->
                        scope.launch {
                            busy = true; errorMsg = null
                            val res = if (emailPurpose == "reset") {
                                LorAccountManager.resetPassword(context, email, verifyToken, pass)
                            } else {
                                LorAccountManager.registerWithEmail(context, email, verifyToken, pass)
                            }
                            busy = false
                            res.onSuccess {
                                if (emailPurpose == "reset") onAuthenticated()
                                else step = LorAuthStep.CREATE_PROFILE
                            }.onFailure { errorMsg = it.message }
                        }
                    },
                    onBack = onBackStep
                )
                LorAuthStep.CREATE_PROFILE -> AuthCreateProfileView(
                    initialUser = LorAccountManager.currentUser,
                    busy = busy,
                    error = errorMsg,
                    onSubmit = { nick, uname, bio, identicon, avatarBytes, bannerBytes ->
                        scope.launch {
                            busy = true; errorMsg = null
                            val res = LorAccountManager.updateProfile(
                                context = context,
                                nickname = nick,
                                username = uname,
                                bio = bio,
                                identiconId = identicon,
                                avatarBytes = avatarBytes,
                                bannerBytes = bannerBytes
                            )
                            busy = false
                            res.onSuccess { onAuthenticated() }
                                .onFailure { errorMsg = it.message }
                        }
                    },
                    onBack = onBackStep
                )
            }
        }
    }
}

@Composable
private fun AuthWhitePillButton(
    text: String,
    enabled: Boolean = true,
    busy: Boolean = false,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color(0xFF0E0F12),
            disabledContainerColor = Color.White.copy(alpha = 0.4f),
            disabledContentColor = Color(0xFF0E0F12).copy(alpha = 0.6f)
        )
    ) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.2.dp, color = Color(0xFF0E0F12))
        } else {
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AuthOutlinedButton(
    text: String,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0xFF17181C),
            contentColor = Color.White
        )
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Text(text, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    }
}

@Composable
private fun GoogleGIcon() {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = androidx.compose.ui.geometry.Size(w - strokeWidth, h - strokeWidth)
        val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)

        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue horizontal bar
        drawLine(
            color = Color(0xFF4285F4),
            start = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.50f),
            end = androidx.compose.ui.geometry.Offset(w * 0.96f, h * 0.50f),
            strokeWidth = strokeWidth
        )
    }
}

@Composable
private fun AuthBackLink(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(com.lormusic.app.model.betaText("Назад", "Back", "Назад", "Zurück", "Wstecz"), color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
    }
}

@Composable
private fun AuthRecommendView(
    allowSkip: Boolean,
    onLogin: () -> Unit,
    onCreateAccount: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            AppIconVectorPreview(AppIconOption.REGULAR, size = 96.dp, cornerRadius = 24.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                lText("Для больших возможностей", "Unlock more features", "Для більших можливостей", "Für mehr Möglichkeiten", "Więcej możliwości"),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                lText("Войдите или создайте аккаунт, чтобы получить полный доступ к функциям LorMusic", "Sign in or create an account to get full access to LorMusic features", "Увійдіть або створіть акаунт, щоб отримати повний доступ до функцій LorMusic", "Melde dich an oder erstelle ein Konto für vollen Zugriff auf LorMusic", "Zaloguj się lub utwórz konto, aby uzyskać pełny dostęp do LorMusic"),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1A1B1F),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FeatureRow(Icons.Filled.Sync, lText("Синхронизация медиатеки", "Library sync", "Синхронізація медіатеки", "Mediathek-Sync", "Synchronizacja biblioteki"), lText("Плейлисты и любимые треки на всех устройствах", "Playlists and favorite tracks on all your devices", "Плейлисти та улюблені треки на всіх пристроях", "Playlists und Lieblingstitel auf allen Geräten", "Playlisty i ulubione utwory na wszystkich urządzeniach"))
                    FeatureRow(Icons.Filled.Star, lText("Персональные рекомендации", "Personal recommendations", "Персональні рекомендації", "Persönliche Empfehlungen", "Osobiste rekomendacje"), lText("Подборки под ваш вкус", "Mixes tailored to your taste", "Добірки під ваш смак", "Mixe nach deinem Geschmack", "Składanki dopasowane do Ciebie"))
                    FeatureRow(Icons.Filled.AutoAwesome, lText("Нейросеть Lorraine", "Lorraine AI", "Нейромережа Lorraine", "Lorraine KI", "Sztuczna inteligencja Lorraine"), lText("Умный ИИ-помощник и персональные плейлисты", "Smart AI assistant and custom playlists", "Розумний ШІ-помічник і персональні плейлисти", "Smarter KI-Assistent und eigene Playlists", "Inteligentny asystent AI i własne playlisty"))
                    FeatureRow(Icons.Filled.CloudUpload, lText("Облачное резервное копирование", "Cloud backup", "Хмарне резервне копіювання", "Cloud-Backup", "Kopia w chmurze"), lText("Ваша музыка не потеряется", "Your music stays safe", "Ваша музика не загубиться", "Deine Musik geht nicht verloren", "Twoja muzyka nie zginie"))
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AuthWhitePillButton(lText("Войти", "Sign in", "Увійти", "Anmelden", "Zaloguj się"), onClick = onLogin)
            AuthOutlinedButton(lText("Создать аккаунт", "Create account", "Створити акаунт", "Konto erstellen", "Utwórz konto"), onClick = onCreateAccount)
            if (allowSkip) {
                TextButton(onClick = onSkip) {
                    Text(com.lormusic.app.model.betaText("Продолжить без аккаунта", "Continue without account", "Продовжити без акаунта", "Ohne Konto fortfahren", "Kontynuuj bez konta"), color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF2A2C32)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun AuthLoginView(
    busy: Boolean,
    error: String?,
    onSubmit: (String, String) -> Unit,
    onForgotPassword: () -> Unit,
    onGoogle: () -> Unit,
    onGitHub: () -> Unit,
    onCreateAccount: () -> Unit,
    onBack: () -> Unit
) {
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        AppIconVectorPreview(AppIconOption.REGULAR, size = 88.dp, cornerRadius = 22.dp)
        Spacer(Modifier.height(20.dp))
        Text(com.lormusic.app.model.betaText("Вход в аккаунт", "Sign in", "Вхід в акаунт", "Anmelden", "Zaloguj się"), color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(com.lormusic.app.model.betaText("Войдите, чтобы продолжить в LorMusic", "Sign in to continue in LorMusic", "Увійдіть, щоб продовжити в LorMusic", "Melde dich an, um in LorMusic fortzufahren", "Zaloguj się, aby kontynuować w LorMusic"), color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            singleLine = true,
            placeholder = { Text(com.lormusic.app.model.betaText("Имя пользователя или email", "Username or email", "Ім'я користувача або email", "Benutzername oder E-Mail", "Nazwa użytkownika lub e-mail")) },
            leadingIcon = { Icon(Icons.Filled.Person, null) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            singleLine = true,
            placeholder = { Text(com.lormusic.app.model.betaText("Пароль", "Password", "Пароль", "Passwort", "Hasło")) },
            leadingIcon = { Icon(Icons.Filled.Lock, null) },
            trailingIcon = {
                IconButton(onClick = { showPass = !showPass }) {
                    Icon(if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null)
                }
            },
            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgotPassword) {
                Text(com.lormusic.app.model.betaText("Забыли пароль?", "Forgot password?", "Забули пароль?", "Passwort vergessen?", "Nie pamiętasz hasła?"), color = Color(0xFF60A5FA), fontSize = 13.sp)
            }
        }
        if (!error.isNullOrBlank()) {
            Text(error, color = Color(0xFFF87171), fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
        }
        AuthWhitePillButton(lText("Войти", "Sign in", "Увійти", "Anmelden", "Zaloguj się"), enabled = login.isNotBlank() && password.isNotBlank(), busy = busy) {
            onSubmit(login, password)
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.12f))
            Text(lText("  или через  ", "  or via  ", "  або через  ", "  oder über  ", "  lub przez  "), color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.12f))
        }
        Spacer(Modifier.height(16.dp))
        AuthOutlinedButton(lText("Войти через Google", "Sign in with Google", "Увійти через Google", "Mit Google anmelden", "Zaloguj przez Google"), leading = { GoogleGIcon() }, onClick = onGoogle)
        Spacer(Modifier.height(10.dp))
        AuthOutlinedButton(lText("Войти через GitHub", "Sign in with GitHub", "Увійти через GitHub", "Mit GitHub anmelden", "Zaloguj przez GitHub"), leading = {
            Icon(painterResource(R.drawable.ic_github_mark), null, tint = Color.White, modifier = Modifier.size(20.dp))
        }, onClick = onGitHub)
        Spacer(Modifier.height(10.dp))
        var showQrLoginDialog by remember { mutableStateOf(false) }
        AuthOutlinedButton(lText("Войти по QR-коду", "Sign in with QR code", "Увійти за QR-кодом", "Mit QR-Code anmelden", "Zaloguj kodem QR"), leading = {
            Icon(Icons.Filled.QrCode2, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }, onClick = { showQrLoginDialog = true })
        if (showQrLoginDialog) {
            QrLoginShowDialog(
                onDismiss = { showQrLoginDialog = false },
                onApproved = { showQrLoginDialog = false }
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(com.lormusic.app.model.betaText("Нет аккаунта? ", "Don't have an account? ", "Немає акаунта? ", "Kein Konto? ", "Nie masz konta? "), color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            Text(com.lormusic.app.model.betaText("Создать", "Create", "Створити", "Erstellen", "Utwórz"), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onCreateAccount))
        }
        Spacer(Modifier.height(10.dp))
        AuthBackLink(onBack)
    }
}

@Composable
private fun AuthRegisterMethodView(
    onGoogle: () -> Unit,
    onGitHub: () -> Unit,
    onEmail: () -> Unit,
    onHaveAccount: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            AppIconVectorPreview(AppIconOption.REGULAR, size = 92.dp, cornerRadius = 24.dp)
            Spacer(Modifier.height(22.dp))
            Text(com.lormusic.app.model.betaText("Создание аккаунта", "Create account", "Створення акаунта", "Konto erstellen", "Utwórz konto"), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(com.lormusic.app.model.betaText("Выберите способ регистрации", "Choose sign-up method", "Виберіть спосіб реєстрації", "Wähle eine Registrierungsmethode", "Wybierz metodę rejestracji"), color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp)
            Spacer(Modifier.height(28.dp))
            AuthOutlinedButton(lText("Продолжить через Google", "Continue with Google", "Продовжити через Google", "Mit Google fortfahren", "Kontynuuj z Google"), leading = { GoogleGIcon() }, onClick = onGoogle)
            Spacer(Modifier.height(12.dp))
            AuthOutlinedButton(lText("Продолжить через GitHub", "Continue with GitHub", "Продовжити через GitHub", "Mit GitHub fortfahren", "Kontynuuj z GitHub"), leading = {
                Icon(painterResource(R.drawable.ic_github_mark), null, tint = Color.White, modifier = Modifier.size(20.dp))
            }, onClick = onGitHub)
            Spacer(Modifier.height(12.dp))
            AuthOutlinedButton(lText("Продолжить через Email", "Continue with Email", "Продовжити через Email", "Mit E-Mail fortfahren", "Kontynuuj przez Email"), leading = {
                Icon(Icons.Filled.Email, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }, onClick = onEmail)
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(com.lormusic.app.model.betaText("Уже есть аккаунт? ", "Already have an account? ", "Вже є акаунт? ", "Bereits ein Konto? ", "Masz już konto? "), color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                Text(com.lormusic.app.model.betaText(lText("Войти", "Sign in", "Увійти", "Anmelden", "Zaloguj się"), "Sign in", "Увійти", "Anmelden", "Zaloguj się"), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onHaveAccount))
            }
        }
        AuthBackLink(onBack)
    }
}

@Composable
private fun AuthEmailInputView(
    initialEmail: String,
    isReset: Boolean,
    busy: Boolean,
    error: String?,
    onNext: (String) -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf(initialEmail) }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(54.dp))
            Box(
                modifier = Modifier.size(110.dp).clip(CircleShape).background(Color(0xFF26272B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Email, null, tint = Color.White, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text(
                if (isReset) lText("Восстановление пароля", "Password recovery", "Відновлення пароля", "Passwort wiederherstellen", "Odzyskiwanie hasła") else lText("Введите email", "Enter your email", "Введіть email", "E-Mail eingeben", "Wpisz email"),
                color = Color.White,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                lText("На этот адрес будет отправлен код подтверждения", "A verification code will be sent to this address", "На цю адресу буде надіслано код підтвердження", "Ein Bestätigungscode wird an diese Adresse gesendet", "Kod weryfikacyjny zostanie wysłany na ten adres"),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                singleLine = true,
                placeholder = { Text(com.lormusic.app.model.betaText("Электронная почта", "Email address", "Електронна пошта", "E-Mail-Adresse", "Adres e-mail")) },
                leadingIcon = { Icon(Icons.Filled.Email, null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = Color(0xFFF87171), fontSize = 13.sp)
            }
            Spacer(Modifier.height(18.dp))
            AuthWhitePillButton(lText("Далее", "Next", "Далі", "Weiter", "Dalej"), enabled = email.contains("@"), busy = busy, trailingIcon = Icons.AutoMirrored.Filled.ArrowForward) {
                onNext(email)
            }
        }
        AuthBackLink(onBack)
    }
}

@Composable
private fun AuthEmailCodeView(
    email: String,
    busy: Boolean,
    error: String?,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableIntStateOf(60) }
    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(50.dp))
            Box(
                modifier = Modifier.size(110.dp).clip(CircleShape).background(Color(0xFF26272B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.VerifiedUser, null, tint = Color.White, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text(com.lormusic.app.model.betaText("Введите код", "Enter code", "Введіть код", "Code eingeben", "Wpisz kod"), color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                lText("Мы отправили 6-значный код на $email", "We sent a 6-digit code to $email", "Ми надіслали 6-значний код на $email", "Wir haben einen 6-stelligen Code an $email gesendet", "Wysłaliśmy 6-cyfrowy kod na $email"),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            BasicTextField(
                value = code,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(6)
                    code = digits
                    if (digits.length == 6 && !busy) onVerify(digits)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                cursorBrush = SolidColor(Color.Transparent),
                textStyle = TextStyle(color = Color.Transparent),
                decorationBox = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        for (i in 0 until 6) {
                            val ch = code.getOrNull(i)?.toString().orEmpty()
                            val focused = code.length == i
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1A1B1F))
                                    .border(
                                        width = if (focused) 2.dp else 1.dp,
                                        color = if (focused) Color.White else Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(ch, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            )
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(error, color = Color(0xFFF87171), fontSize = 13.sp)
            }
            Spacer(Modifier.height(20.dp))
            AuthWhitePillButton(lText("Подтвердить", "Verify", "Підтвердити", "Bestätigen", "Potwierdź"), enabled = code.length == 6, busy = busy) { onVerify(code) }
            Spacer(Modifier.height(14.dp))
            if (secondsLeft > 0) {
                Text(
                    lText("Отправить код повторно через 0:${secondsLeft.toString().padStart(2, '0')}", "Resend code in 0:${secondsLeft.toString().padStart(2, '0')}", "Надіслати код повторно через 0:${secondsLeft.toString().padStart(2, '0')}", "Code erneut senden in 0:${secondsLeft.toString().padStart(2, '0')}", "Wyślij ponownie za 0:${secondsLeft.toString().padStart(2, '0')}"),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp
                )
            } else {
                TextButton(onClick = { secondsLeft = 60; onResend() }) {
                    Text(com.lormusic.app.model.betaText("Отправить код повторно", "Resend code", "Надіслати код повторно", "Code erneut senden", "Wyślij kod ponownie"), color = Color(0xFF60A5FA))
                }
            }
        }
        AuthBackLink(onBack)
    }
}

@Composable
private fun AuthCreatePasswordView(
    isReset: Boolean,
    busy: Boolean,
    error: String?,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit
) {
    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var show1 by remember { mutableStateOf(false) }
    var show2 by remember { mutableStateOf(false) }
    val mismatch = pass2.isNotEmpty() && pass1 != pass2
    val valid = pass1.length >= 8 && pass1 == pass2

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(46.dp))
            Box(
                modifier = Modifier.size(110.dp).clip(CircleShape).background(Color(0xFF26272B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text(
                if (isReset) lText("Новый пароль", "New password", "Новий пароль", "Neues Passwort", "Nowe hasło") else lText("Создайте пароль", "Create password", "Створіть пароль", "Passwort erstellen", "Utwórz hasło"),
                color = Color.White,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                lText("Придумайте надёжный пароль для защиты аккаунта", "Choose a strong password to protect your account", "Придумайте надійний пароль для захисту акаунта", "Wähle ein sicheres Passwort für dein Konto", "Wybierz silne hasło, aby chronić konto"),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            OutlinedTextField(
                value = pass1,
                onValueChange = { pass1 = it },
                singleLine = true,
                placeholder = { Text(com.lormusic.app.model.betaText(lText("Новый пароль", "New password", "Новий пароль", "Neues Passwort", "Nowe hasło"), "New password", "Новий пароль", "Neues Passwort", "Nowe hasło")) },
                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { show1 = !show1 }) {
                        Icon(if (show1) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null)
                    }
                },
                visualTransformation = if (show1) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = pass2,
                onValueChange = { pass2 = it },
                singleLine = true,
                placeholder = { Text(com.lormusic.app.model.betaText("Повторите пароль", "Confirm password", "Повторіть пароль", "Passwort wiederholen", "Powtórz hasło")) },
                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { show2 = !show2 }) {
                        Icon(if (show2) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null)
                    }
                },
                visualTransformation = if (show2) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (mismatch) lText("Пароли не совпадают", "Passwords do not match", "Паролі не збігаються", "Passwörter stimmen nicht überein", "Hasła nie pasują do siebie") else lText("Минимум 8 символов", "At least 8 characters", "Мінімум 8 символів", "Mindestens 8 Zeichen", "Minimum 8 znaków"),
                color = if (mismatch) Color(0xFFF87171) else Color.White.copy(alpha = 0.55f),
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth()
            )
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = Color(0xFFF87171), fontSize = 13.sp)
            }
            Spacer(Modifier.height(18.dp))
            AuthWhitePillButton(lText("Далее", "Next", "Далі", "Weiter", "Dalej"), enabled = valid, busy = busy, trailingIcon = Icons.AutoMirrored.Filled.ArrowForward) {
                onSubmit(pass1)
            }
        }
        AuthBackLink(onBack)
    }
}

@Composable
private fun AuthCreateProfileView(
    initialUser: LorUser?,
    busy: Boolean,
    error: String?,
    onSubmit: (String, String, String, Int, ByteArray?, ByteArray?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nickname by remember(initialUser) { mutableStateOf(initialUser?.nickname.orEmpty()) }
    var username by remember(initialUser) { mutableStateOf(initialUser?.username.orEmpty()) }
    var bio by remember(initialUser) { mutableStateOf(initialUser?.bio.orEmpty()) }
    var identiconId by remember(initialUser) { mutableIntStateOf(initialUser?.identiconId ?: 1) }
    var avatarBytes by remember { mutableStateOf<ByteArray?>(null) }
    var bannerBytes by remember { mutableStateOf<ByteArray?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
                .getOrNull()?.takeIf { it.size <= 3_500_000 }?.let { avatarBytes = it }
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
                .getOrNull()?.takeIf { it.size <= 3_500_000 }?.let { bannerBytes = it }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Banner + overlapping circular avatar (matching reference 8)
        Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1A1B1F))
                    .clickable { bannerPicker.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                val bBmp = remember(bannerBytes) { bannerBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } }
                if (bBmp != null) {
                    Image(bBmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else if (!initialUser?.bannerUrl.isNullOrBlank()) {
                    RemoteUrlImage(initialUser!!.bannerUrl, null, Modifier.fillMaxSize(), ContentScale.Crop)
                } else {
                    Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.22f),
                            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(32f, 32f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.AddPhotoAlternate, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(com.lormusic.app.model.betaText("Выбрать баннер (необязательно)", "Choose banner (optional)", "Вибрати банер (необов'язково)", "Banner wählen (optional)", "Wybierz baner (opcjonalnie)"), color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                        Text(lText("+ Добавить баннер", "+ Add banner", "+ Додати банер", "+ Banner hinzufügen", "+ Dodaj baner"), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(92.dp)
                    .clickable { avatarPicker.launch("image/*") }
            ) {
                val aBmp = remember(avatarBytes) { avatarBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } }
                if (aBmp != null) {
                    Image(
                        aBmp.asImageBitmap(),
                        null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape).border(3.dp, Color(0xFF0E0F12), CircleShape)
                    )
                } else if (!initialUser?.avatarUrl.isNullOrBlank()) {
                    RemoteUrlImage(
                        initialUser!!.avatarUrl,
                        null,
                        Modifier.fillMaxSize().clip(CircleShape).border(3.dp, Color(0xFF0E0F12), CircleShape),
                        ContentScale.Crop
                    )
                } else {
                    IdenticonAvatar(
                        identiconId = identiconId,
                        size = 92.dp,
                        modifier = Modifier.border(3.dp, Color(0xFF0E0F12), CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, null, tint = Color(0xFF0E0F12), modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(com.lormusic.app.model.betaText("Фото профиля (необязательно)", "Profile photo (optional)", "Фото профілю (необов'язково)", "Profilfoto (optional)", "Zdjęcie profilowe (opcjonalnie)"), color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        // 6 default GitHub-style identicons picker (reference 2)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            for (id in 1..6) {
                val selected = avatarBytes == null && identiconId == id
                IdenticonAvatar(
                    identiconId = id,
                    size = 40.dp,
                    modifier = Modifier
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                            shape = CircleShape
                        )
                        .clickable {
                            avatarBytes = null
                            identiconId = id
                        }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(com.lormusic.app.model.betaText("Создание профиля", "Create profile", "Створення профілю", "Profil erstellen", "Tworzenie profilu"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(com.lormusic.app.model.betaText("Расскажите о себе, чтобы завершить регистрацию", "Tell us about yourself to finish setup", "Розкажіть про себе, щоб завершити реєстрацію", "Erzähle etwas über dich, um abzuschließen", "Opowiedz o sobie, aby dokończyć rejestrację"), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it },
            singleLine = true,
            placeholder = { Text(com.lormusic.app.model.betaText("Никнейм (обязательно)", "Nickname (required)", "Нікнейм (обов'язково)", "Spitzname (erforderlich)", "Nick (wymagane)")) },
            leadingIcon = { Icon(Icons.Filled.Badge, null) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = username,
            onValueChange = { username = it.filter { c -> c.isLetterOrDigit() || c in "_.-" }.take(32) },
            singleLine = true,
            placeholder = { Text(com.lormusic.app.model.betaText("Юзернейм @username (от 4 символов)", "Username @username (min 4 chars)", "Юзернейм @username (від 4 символів)", "Benutzername @username (mind. 4 Zeichen)", "Nazwa @username (min. 4 znaki)")) },
            leadingIcon = { Icon(Icons.Filled.AlternateEmail, null) },
            isError = username.trim().length in 1..3,
            supportingText = if (username.trim().length in 1..3) { { Text(com.lormusic.app.model.betaText("Минимум 4 символа", "Minimum 4 characters", "Мінімум 4 символи", "Mindestens 4 Zeichen", "Minimum 4 znaki")) } } else null,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it.take(200) },
            minLines = 2,
            maxLines = 3,
            placeholder = { Text(com.lormusic.app.model.betaText("О себе / любимые жанры (необязательно)", "About / favorite genres (optional)", "Про себе / улюблені жанри (необов'язково)", "Über mich / Lieblingsgenres (optional)", "O mnie / ulubione gatunki (opcjonalnie)")) },
            leadingIcon = { Icon(Icons.Filled.QueueMusic, null) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = Color(0xFFF87171), fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))
        AuthWhitePillButton(
            lText("Готово", "Done", "Готово", "Fertig", "Gotowe"),
            enabled = nickname.trim().isNotEmpty() && (username.trim().isEmpty() || username.trim().length >= 4),
            busy = busy,
            trailingIcon = Icons.Filled.Check
        ) {
            onSubmit(nickname, username, bio, identiconId, avatarBytes, bannerBytes)
        }
        Spacer(Modifier.height(8.dp))
        AuthBackLink(onBack)
    }
}

/** Final onboarding screen matching reference (9): lText("Приятного использования!", "Enjoy LorMusic!", "Приємного користування!", "Viel Spaß mit LorMusic!", "Miłego korzystania!") */
@Composable
fun OnboardingEnjoyStep(
    isSignedIn: Boolean,
    onStartListening: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0F12))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(32.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(140.dp)) {
                    Icon(Icons.Filled.MusicNote, null, tint = Color.White.copy(alpha = 0.28f), modifier = Modifier.align(Alignment.CenterStart).size(22.dp))
                    Icon(Icons.Filled.AutoAwesome, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.align(Alignment.TopEnd).size(24.dp))
                    AppIconVectorPreview(AppIconOption.REGULAR, size = 100.dp, cornerRadius = 26.dp)
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    lText("Приятного использования!", "Enjoy LorMusic!", "Приємного користування!", "Viel Spaß mit LorMusic!", "Miłego korzystania!"),
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    lText("Настройка завершена. Всё готово к прослушиванию музыки в LorMusic", "Setup complete. Everything is ready for listening in LorMusic", "Налаштування завершено. Усе готово до прослуховування в LorMusic", "Einrichtung abgeschlossen. Alles bereit für LorMusic", "Konfiguracja zakończona. Wszystko gotowe w LorMusic"),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(28.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A1B1F),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(22.dp))
                            Text(
                                if (isSignedIn) lText("Аккаунт успешно подключён", "Account connected", "Акаунт успішно підключено", "Konto erfolgreich verbunden", "Konto połączone") else lText("Гостевой режим активирован", "Guest mode enabled", "Гостьовий режим активовано", "Gastmodus aktiviert", "Tryb gościa aktywowany"),
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                        }
                        Text(
                            if (isSignedIn) lText("Ваша медиатека теперь синхронизирована", "Your library is now synced", "Ваша медіатека тепер синхронізована", "Deine Mediathek wird jetzt synchronisiert", "Twoja biblioteka jest teraz zsynchronizowana") else lText("Вы можете войти в аккаунт в любой момент в настройках", "You can sign in anytime in Settings", "Ви можете увійти в акаунт будь-коли в налаштуваннях", "Du kannst dich jederzeit in den Einstellungen anmelden", "Możesz zalogować się w dowolnym momencie w Ustawieniach"),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(start = 34.dp)
                        )
                        Text(
                            if (isSignedIn) lText("Доступны все возможности и нейросеть Lorraine", "All features and Lorraine AI unlocked", "Доступні всі можливості та нейромережа Lorraine", "Alle Funktionen und Lorraine KI freigeschaltet", "Wszystkie funkcje i Lorraine AI są dostępne") else lText("Войдите в аккаунт, чтобы открыть нейросеть Lorraine и облако", "Sign in to unlock Lorraine AI and cloud sync", "Увійдіть в акаунт, щоб відкрити Lorraine AI та хмару", "Melde dich an, um Lorraine KI und Cloud freizuschalten", "Zaloguj się, aby odblokować Lorraine AI i chmurę"),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(start = 34.dp)
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AuthWhitePillButton(lText("Начать прослушивание", "Start listening", "Почати прослуховування", "Jetzt hören", "Zacznij słuchać"), onClick = onStartListening)
                Spacer(Modifier.height(10.dp))
                Text(
                    lText("Вы всегда можете изменить настройки в профиле", "You can always change settings in your profile", "Ви завжди можете змінити налаштування в профілі", "Du kannst die Einstellungen jederzeit im Profil ändern", "Zawsze możesz zmienić ustawienia w profilu"),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun QrLoginShowDialog(
    onDismiss: () -> Unit,
    onApproved: () -> Unit
) {
    val context = LocalContext.current
    var qrPayload by remember { mutableStateOf<String?>(null) }
    var qrCode by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val created = LorAccountManager.createQrLogin()
        created.onSuccess { (code, payload) ->
            qrCode = code
            qrPayload = payload
        }.onFailure {
            errorMsg = lText("Не удалось создать QR-код", "Failed to generate QR code", "Не вдалося створити QR-код", "QR-Code konnte nicht erstellt werden", "Nie udało się wygenerować kodu QR")
        }
    }

    LaunchedEffect(qrCode) {
        val code = qrCode ?: return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(2000L)
            val status = LorAccountManager.pollQrLogin(context, code)
            if (status == "approved") {
                onApproved()
                break
            } else if (status == "expired") {
                errorMsg = lText("QR-код истёк", "QR code expired", "Термін дії QR-коду минув", "QR-Code abgelaufen", "Kod QR wygasł")
                break
            }
        }
    }

    com.lormusic.app.ui.components.BlurredAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.lormusic.app.model.betaText("Вход по QR-коду", "QR Code Sign-In", "Вхід за QR-кодом", "QR-Code-Anmeldung", "Logowanie kodem QR"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    lText("Откройте LorMusic на другом устройстве -> Настройки -> Устройства -> QR -> Сканировать", "Open LorMusic on another device -> Settings -> Devices -> QR -> Scan", "Відкрийте LorMusic на іншому пристрої -> Налаштування -> Пристрої -> QR -> Сканувати", "Öffne LorMusic auf einem anderen Gerät -> Einstellungen -> Geräte -> QR -> Scannen", "Otwórz LorMusic na innym urządzeniu -> Ustawienia -> Urządzenia -> QR -> Skanuj"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (qrPayload != null) {
                    QrCodeImage(payload = qrPayload!!, size = 200.dp)
                } else if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                } else {
                    CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(com.lormusic.app.model.betaText("Закрыть", "Close", "Закрити", "Schließen", "Zamknij")) }
        }
    )
}

@Composable
fun LorProfileEditScreen(
    enableBlur: Boolean = true,
    useLiquidGlass: Boolean = false,
    materialArrows: Boolean = false,
    currentPlayingSongId: String? = null,
    isCurrentlyPlaying: Boolean = false,
    onPlayFavTrack: (com.lormusic.app.data.LorFavTrack) -> Unit = {},
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    onSyncNow: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val haze = remember { HazeState() }
    val user = LorAccountManager.currentUser
    var nickname by remember(user?.id) { mutableStateOf(user?.nickname.orEmpty()) }
    var username by remember(user?.id) { mutableStateOf(user?.username.orEmpty()) }
    var bio by remember(user?.id) { mutableStateOf(user?.bio.orEmpty()) }
    var nickColorStart by remember(user?.id, user?.nickColorStart) { mutableStateOf(user?.nickColorStart.orEmpty()) }
    var nickColorMid by remember(user?.id, user?.nickColorMid) { mutableStateOf(user?.nickColorMid.orEmpty()) }
    var nickColorEnd by remember(user?.id, user?.nickColorEnd) { mutableStateOf(user?.nickColorEnd.orEmpty()) }
    var avatarExt by remember { mutableStateOf("") }
    var showAvatarMediaPicker by remember { mutableStateOf(false) }
    var showBannerMediaPicker by remember { mutableStateOf(false) }
    var selectedIdenticon by remember(user?.id) { mutableIntStateOf((user?.identiconId ?: 1).coerceIn(1, 6)) }
    var avatarBytes by remember { mutableStateOf<ByteArray?>(null) }
    var avatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var bannerBytes by remember { mutableStateOf<ByteArray?>(null) }
    var bannerExt by remember { mutableStateOf("") }
    var bannerBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pendingCropAvatar by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pendingCropBanner by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var clearAvatar by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showBgColorPicker by remember { mutableStateOf(false) }
    var profileBgStart by remember(user?.id, user?.profileBgStart) { mutableStateOf(user?.profileBgStart.orEmpty()) }
    var profileBgEnd by remember(user?.id, user?.profileBgEnd) { mutableStateOf(user?.profileBgEnd.orEmpty()) }
    var myPublicPlaylists by remember(user?.id) { mutableStateOf<List<com.lormusic.app.data.LorPublicPlaylist>>(emptyList()) }
    val hasAnyBadge = user?.hasAnyBadge == true
    LaunchedEffect(user?.id) {
        LorAccountManager.refreshMe(context)
        LorAccountManager.currentUser?.let { fresh ->
            profileBgStart = fresh.profileBgStart
            profileBgEnd = fresh.profileBgEnd
            myPublicPlaylists = LorAccountManager.fetchPublicPlaylists(ownerId = fresh.id)
        }
    }

    fun handleAvatarUri(uri: android.net.Uri) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                val allowAnim = user?.hasVideoAvatar == true
                when {
                    allowAnim && mime.startsWith("video/") -> {
                        withContext(Dispatchers.Main) {
                            isError = false
                            statusText = lText("Обработка видео-аватара (до 30 сек)...", "Processing video avatar (up to 30s)...", "Обробка відео-аватара (до 30 сек)...", "Video-Avatar wird verarbeitet (bis 30 Sek.)...", "Przetwarzanie awatara wideo (do 30 s)...")
                        }
                        val trimmed = trimVideoTo30Seconds(context, uri)
                        withContext(Dispatchers.Main) {
                            if (trimmed != null) {
                                avatarBitmap = null
                                avatarBytes = trimmed
                                avatarExt = "mp4"
                                clearAvatar = false
                                statusText = lText("Видео-аватар готов, нажмите «Сохранить изменения»", "Video avatar ready, tap Save changes", "Відео-аватар готовий, натисніть «Зберегти зміни»", "Video-Avatar bereit, tippe auf Änderungen speichern", "Awatar wideo gotowy, kliknij Zapisz zmiany")
                            } else {
                                isError = true
                                statusText = lText("Не удалось обработать видео (макс. 15 МБ)", "Failed to process video (max 15 MB)", "Не вдалося обробити відео (макс. 15 МБ)", "Video konnte nicht verarbeitet werden (max. 15 MB)", "Nie udało się przetworzyć wideo (maks. 15 MB)")
                            }
                        }
                    }
                    allowAnim && mime == "image/gif" -> {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        withContext(Dispatchers.Main) {
                            if (bytes != null && bytes.size <= 15_500_000) {
                                avatarBitmap = null
                                avatarBytes = bytes
                                avatarExt = "gif"
                                clearAvatar = false
                                isError = false
                                statusText = lText("GIF-аватар выбран", "GIF avatar selected", "GIF-аватар вибрано", "GIF-Avatar ausgewählt", "Wybrano awatar GIF")
                            } else {
                                isError = true
                                statusText = lText("GIF слишком большой (макс. 15 МБ)", "GIF is too large (max 15 MB)", "GIF занадто великий (макс. 15 МБ)", "GIF ist zu groß (max. 15 MB)", "GIF jest za duży (maks. 15 MB)")
                            }
                        }
                    }
                    else -> {
                        context.contentResolver.openInputStream(uri)?.use { ins ->
                            val bmp = android.graphics.BitmapFactory.decodeStream(ins) ?: return@use
                            withContext(Dispatchers.Main) {
                                avatarExt = "jpg"
                                pendingCropAvatar = bmp
                            }
                        }
                    }
                }
            }
        }
    }

    fun handleBannerUri(uri: android.net.Uri) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                when {
                    mime.startsWith("video/") -> {
                        withContext(Dispatchers.Main) {
                            isError = false
                            statusText = lText("Обработка видео (до 30 сек)...", "Processing video (up to 30s)...", "Обробка відео (до 30 сек)...", "Video wird verarbeitet (bis 30 Sek.)...", "Przetwarzanie wideo (do 30 s)...")
                        }
                        val trimmed = trimVideoTo30Seconds(context, uri)
                        withContext(Dispatchers.Main) {
                            if (trimmed != null) {
                                bannerBitmap = null
                                bannerBytes = trimmed
                                bannerExt = "mp4"
                                statusText = lText("Видео-баннер готов, нажмите «Сохранить изменения»", "Video banner ready, tap Save changes", "Відео-банер готовий, натисніть «Зберегти зміни»", "Video-Banner bereit, tippe auf Änderungen speichern", "Baner wideo gotowy, kliknij Zapisz zmiany")
                            } else {
                                isError = true
                                statusText = lText("Не удалось обработать видео (макс. 15 МБ)", "Failed to process video (max 15 MB)", "Не вдалося обробити відео (макс. 15 МБ)", "Video konnte nicht verarbeitet werden (max. 15 MB)", "Nie udało się przetworzyć wideo (maks. 15 MB)")
                            }
                        }
                    }
                    mime == "image/gif" -> {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        withContext(Dispatchers.Main) {
                            if (bytes != null && bytes.size <= 15_500_000) {
                                bannerBitmap = null
                                bannerBytes = bytes
                                bannerExt = "gif"
                                isError = false
                                statusText = lText("GIF-баннер выбран", "GIF banner selected", "GIF-банер вибрано", "GIF-Banner ausgewählt", "Wybrano baner GIF")
                            } else {
                                isError = true
                                statusText = lText("GIF слишком большой (макс. 15 МБ)", "GIF is too large (max 15 MB)", "GIF занадто великий (макс. 15 МБ)", "GIF ist zu groß (max. 15 MB)", "GIF jest za duży (maks. 15 MB)")
                            }
                        }
                    }
                    else -> {
                        context.contentResolver.openInputStream(uri)?.use { ins ->
                            val bmp = android.graphics.BitmapFactory.decodeStream(ins) ?: return@use
                            withContext(Dispatchers.Main) { pendingCropBanner = bmp }
                        }
                    }
                }
            }
        }
    }

    if (showAvatarMediaPicker) {
        com.lormusic.app.ImagePicker(
            language = lText("ru", "en", "uk", "de", "pl"),
            allowVideo = user?.hasVideoAvatar == true,
            close = { showAvatarMediaPicker = false },
            choose = { uri, _ ->
                showAvatarMediaPicker = false
                handleAvatarUri(uri)
            }
        )
    }

    if (showBannerMediaPicker) {
        com.lormusic.app.ImagePicker(
            language = lText("ru", "en", "uk", "de", "pl"),
            allowVideo = true,
            close = { showBannerMediaPicker = false },
            choose = { uri, _ ->
                showBannerMediaPicker = false
                handleBannerUri(uri)
            }
        )
    }

    pendingCropAvatar?.let { srcBmp ->
        ImageAreaCropDialog(
            sourceBitmap = srcBmp,
            isCircle = true,
            aspectRatio = 1f,
            onConfirm = { cropped ->
                pendingCropAvatar = null
                scope.launch(Dispatchers.IO) {
                    val baos = java.io.ByteArrayOutputStream()
                    cropped.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, baos)
                    val bytes = baos.toByteArray()
                    withContext(Dispatchers.Main) {
                        avatarBitmap = cropped
                        avatarBytes = bytes
                        clearAvatar = false
                    }
                }
            },
            onDismiss = { pendingCropAvatar = null }
        )
    }

    pendingCropBanner?.let { srcBmp ->
        ImageAreaCropDialog(
            sourceBitmap = srcBmp,
            isCircle = false,
            aspectRatio = 2.6f,
            onConfirm = { cropped ->
                pendingCropBanner = null
                scope.launch(Dispatchers.IO) {
                    val baos = java.io.ByteArrayOutputStream()
                    cropped.compress(android.graphics.Bitmap.CompressFormat.JPEG, 86, baos)
                    val bytes = baos.toByteArray()
                    withContext(Dispatchers.Main) {
                        bannerBitmap = cropped
                        bannerBytes = bytes
                        bannerExt = "jpg"
                    }
                }
            },
            onDismiss = { pendingCropBanner = null }
        )
    }

    val editorDialogHost = remember { com.lormusic.app.ui.components.DialogOverlayHost() }
    val editorModernBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val editorGlassBackdrops = remember(editorModernBackdrop) {
        val source = com.lormusic.app.ui.components.NtBackdropAdapter(editorModernBackdrop)
        io.github.ntvien.liquidglass.GlassBackdrops(source, source, samplesContent = true)
    }
    val editorAppBackdrop = com.lormusic.app.ui.components.backdrop.backdrops.rememberLayerBackdrop(onDraw = {
        drawRect(colors.background)
        drawContent()
    })

    CompositionLocalProvider(
        com.lormusic.app.ui.components.LocalDialogOverlayHost provides editorDialogHost,
        com.lormusic.app.ui.components.LocalAppHazeState provides haze,
        com.lormusic.app.ui.components.LocalAppBackdrop provides editorAppBackdrop,
        com.lormusic.app.ui.components.LocalModernBackdrop provides editorModernBackdrop,
        io.github.ntvien.liquidglass.LocalGlassBackdrops provides editorGlassBackdrops
    ) {
    if (showColorPicker) {
        NicknameColorPickerDialog(
            displayName = nickname.ifBlank { user?.displayName ?: "LorMusic" },
            initialStart = nickColorStart,
            initialMid = nickColorMid,
            initialEnd = nickColorEnd,
            allowTripleAndRgb = user?.hasTripleNick == true,
            onApply = { c1, cMid, c2 ->
                nickColorStart = c1
                nickColorMid = cMid
                nickColorEnd = c2
                showColorPicker = false
                scope.launch {
                    LorAccountManager.updateProfile(
                        context = context,
                        nickname = nickname.trim().ifBlank { user?.displayName ?: "LorMusic" },
                        username = username.trim(),
                        bio = bio.trim(),
                        identiconId = selectedIdenticon,
                        nickColorStart = c1,
                        nickColorMid = cMid,
                        nickColorEnd = c2
                    ).onSuccess {
                        isError = false
                        statusText = lText("Цвет никнейма обновлён", "Nickname color updated", "Колір нікнейму оновлено", "Nickname-Farbe aktualisiert", "Kolor pseudonimu zaktualizowany")
                    }
                }
            },
            onDismiss = { showColorPicker = false }
        )
    }

    if (showBgColorPicker) {
        val bgUpdatedText = com.lormusic.app.model.betaText(
            "Фон профиля обновлён",
            "Profile background updated",
            "Фон профілю оновлено",
            "Profilhintergrund aktualisiert",
            "Tło profilu zaktualizowane"
        )
        com.lormusic.app.ui.components.ProfileBackgroundColorPickerDialog(
            initialStart = profileBgStart,
            initialEnd = profileBgEnd,
            onApply = { c1, c2 ->
                profileBgStart = c1
                profileBgEnd = c2
                showBgColorPicker = false
                scope.launch {
                    LorAccountManager.updateProfile(
                        context = context,
                        nickname = nickname.trim().ifBlank { user?.displayName ?: "LorMusic" },
                        username = username.trim(),
                        bio = bio.trim(),
                        identiconId = selectedIdenticon,
                        nickColorStart = nickColorStart,
                        nickColorEnd = nickColorEnd,
                        profileBgStart = c1,
                        profileBgEnd = c2
                    ).onSuccess { updated ->
                        profileBgStart = updated.profileBgStart
                        profileBgEnd = updated.profileBgEnd
                        isError = false
                        statusText = bgUpdatedText
                    }.onFailure { err ->
                        isError = true
                        statusText = err.message ?: "Error"
                    }
                }
            },
            onDismiss = { showBgColorPicker = false }
        )
    }

    if (showLogoutConfirm) {
        com.lormusic.app.ui.components.BlurredAlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(com.lormusic.app.model.betaText("Выйти из аккаунта?", "Sign out?", "Вийти з акаунта?", "Abmelden?", "Wylogować się?"), fontWeight = FontWeight.Bold) },
            text = { Text(com.lormusic.app.model.betaText("Вы уверены, что хотите выйти из аккаунта LorMusic на этом устройстве? Облачные чаты и история останутся в безопасности на сервере.", "Are you sure you want to sign out of LorMusic on this device? Your cloud chats and history will stay safe on the server.", "Ви впевнені, що хочете вийти з акаунта LorMusic на цьому пристрої? Хмарні чати та історія залишаться на сервері.", "Möchtest du dich auf diesem Gerät wirklich von LorMusic abmelden? Deine Cloud-Chats und dein Verlauf bleiben auf dem Server gespeichert.", "Czy na pewno chcesz się wylogować z LorMusic na tym urządzeniu? Czaty w chmurze i historia pozostaną bezpieczne na serwerze.")) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    scope.launch {
                        LorAccountManager.logout(context)
                        onLoggedOut()
                    }
                }) {
                    Text(com.lormusic.app.model.betaText("Выйти", "Sign out", "Вийти", "Abmelden", "Wyloguj"), color = colors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(com.lormusic.app.model.betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"))
                }
            }
        )
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(com.lormusic.app.ui.components.profileBackgroundBrush(profileBgStart, profileBgEnd, colors.background))
                    .hazeSource(haze)
                    .then(
                        if (useLiquidGlass && com.lormusic.app.ui.components.isLiquidGlassSupported()) {
                            Modifier.layerBackdrop(editorAppBackdrop).playerLayerBackdrop(editorModernBackdrop)
                        } else Modifier
                    )
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = statusTop + 72.dp, bottom = 28.dp)
                    .animateContentSize()
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(bottom = 18.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                    .background(
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(
                                                colors.primaryContainer.copy(alpha = 0.55f),
                                                colors.surfaceContainerHigh
                                            )
                                        )
                                    )
                                    .clickable { showBannerMediaPicker = true },
                                contentAlignment = Alignment.Center
                            ) {
                                val hasBannerMedia = bannerBitmap != null || bannerBytes != null || !user?.bannerUrl.isNullOrBlank()
                                if (hasBannerMedia) {
                                    LorBannerMediaView(
                                        bannerUrl = user?.bannerUrl.orEmpty(),
                                        localBitmap = bannerBitmap,
                                        localMediaBytes = bannerBytes,
                                        localMediaExt = bannerExt,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Filled.AddPhotoAlternate, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(26.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text(com.lormusic.app.model.betaText("Фото, GIF или видео до 30с", "Photo, GIF or video up to 30s", "Фото, GIF або відео до 30с", "Foto, GIF oder Video bis 30s", "Zdjęcie, GIF lub wideo do 30s"), color = colors.onSurfaceVariant, fontSize = 12.sp)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.Black.copy(alpha = 0.52f),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                        Text(com.lormusic.app.model.betaText("Баннер", "Banner", "Банер", "Banner", "Baner"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainerLow)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .clickable { showAvatarMediaPicker = true },
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    avatarBytes != null && avatarExt in listOf("mp4", "webm", "gif") -> LorBannerMediaView(
                                        bannerUrl = "",
                                        localMediaBytes = avatarBytes,
                                        localMediaExt = avatarExt,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                    avatarBitmap != null -> Image(
                                        bitmap = avatarBitmap!!.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                    clearAvatar -> IdenticonAvatar(identiconId = selectedIdenticon, size = 84.dp)
                                    else -> LorUserAvatar(user = user, size = 84.dp)
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = colors.primary,
                                    modifier = Modifier.align(Alignment.BottomEnd).size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.CameraAlt, null, tint = colors.onPrimary, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ColoredNicknameText(
                                name = nickname.ifBlank { user?.displayName ?: "LorMusic" },
                                colorStart = nickColorStart,
                                colorMid = nickColorMid,
                                colorEnd = nickColorEnd,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (user != null && user.badges.isNotEmpty()) {
                                LorUserBadgesRow(
                                    badges = user.badges,
                                    compact = true,
                                    centered = false,
                                    emblemSize = 20.dp
                                )
                            }
                        }
                        if (username.isNotBlank()) {
                            Text(
                                text = "@$username",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                        user?.favTrack?.let { fav ->
                            Spacer(Modifier.height(10.dp))
                            ProfileFavTrackPill(
                                track = fav,
                                isPlaying = isCurrentlyPlaying && currentPlayingSongId == fav.id,
                                onPlayClick = { onPlayFavTrack(fav) },
                                onRemoveClick = {
                                    scope.launch { LorAccountManager.setFavoriteTrack(context, null) }
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 16.dp)
                            )
                        }
                        val pinnedAchId = user?.pinnedAchievementId ?: 0
                        val pinnedAchTitle = if (pinnedAchId > 0) com.lormusic.app.achievementTitleForId(pinnedAchId) else null
                        if (!pinnedAchTitle.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.primaryContainer.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, null, tint = colors.primary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = pinnedAchTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = com.lormusic.app.model.betaText("Стандартные аватары", "Default avatars", "Стандартні аватари", "Standard-Avatare", "Domyślne awatary"),
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            (1..6).forEach { id ->
                                val isSel = selectedIdenticon == id && (clearAvatar || (avatarBitmap == null && user?.avatarUrl.isNullOrBlank()))
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isSel) 2.5.dp else 1.dp,
                                            color = if (isSel) colors.primary else colors.outlineVariant.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        )
                                        .padding(3.dp)
                                        .clickable {
                                            selectedIdenticon = id
                                            avatarBitmap = null
                                            avatarBytes = null
                                            clearAvatar = true
                                        }
                                ) {
                                    IdenticonAvatar(identiconId = id, size = 40.dp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { nickname = it.take(40) },
                            label = { Text(com.lormusic.app.model.betaText("Никнейм", "Nickname", "Нікнейм", "Spitzname", "Nick")) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' || ch == '-' }.take(28) },
                            label = { Text(com.lormusic.app.model.betaText("Имя пользователя", "Username", "Ім'я користувача", "Benutzername", "Nazwa użytkownika")) },
                            prefix = { Text("@") },
                            singleLine = true,
                            isError = username.trim().length in 1..3,
                            supportingText = if (username.trim().length in 1..3) { { Text(com.lormusic.app.model.betaText("Минимум 4 символа", "Minimum 4 characters", "Мінімум 4 символи", "Mindestens 4 Zeichen", "Minimum 4 znaki")) } } else null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it.take(180) },
                            label = { Text(com.lormusic.app.model.betaText("О себе", "About", "Про себе", "Über mich", "O mnie")) },
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (user != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (user.publicId > 0) {
                                Text(lText("ID пользователя: #${user.publicId}", "User ID: #${user.publicId}", "ID користувача: #${user.publicId}", "Benutzer-ID: #${user.publicId}", "ID użytkownika: #${user.publicId}"), color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            if (user.email.isNotBlank()) {
                                var showFullEmail by remember(user.id) { mutableStateOf(false) }
                                val maskedEmail = remember(user.email) {
                                    val at = user.email.indexOf('@')
                                    if (at <= 0) user.email else {
                                        val local = user.email.substring(0, at)
                                        val domain = user.email.substring(at)
                                        when {
                                            local.length <= 2 -> "•".repeat(local.length) + domain
                                            local.length <= 5 -> local.take(1) + "•".repeat(local.length - 2) + local.takeLast(1) + domain
                                            else -> local.take(2) + "•".repeat(local.length - 5) + local.takeLast(3) + domain
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Email: ${if (showFullEmail) user.email else maskedEmail}",
                                        color = colors.onSurface,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { showFullEmail = !showFullEmail },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (showFullEmail) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            val providers = buildList {
                                if (user.hasGoogle) add("Google")
                                if (user.hasGithub) add("GitHub")
                                if (user.email.isNotBlank()) add("Email")
                            }.joinToString(" · ")
                            if (providers.isNotBlank()) {
                                Text(lText("Способы входа: $providers", "Sign-in methods: $providers", "Способи входу: $providers", "Anmeldemethoden: $providers", "Metody logowania: $providers"), color = colors.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                    }
                }

                if (myPublicPlaylists.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${com.lormusic.app.model.betaText("Публичные плейлисты", "Public playlists", "Публічні плейлисти", "Öffentliche Playlists", "Publiczne playlisty")} (${myPublicPlaylists.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            myPublicPlaylists.forEach { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceContainerHigh)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (pl.coverUrl.isNotBlank()) {
                                        RemoteUrlImage(
                                            url = pl.coverUrl,
                                            contentDescription = pl.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(colors.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.QueueMusic, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, fontWeight = FontWeight.SemiBold, maxLines = 1, color = colors.onSurface)
                                        Text(
                                            "${pl.trackCount} ${com.lormusic.app.model.betaText("треков", "tracks", "треків", "Titel", "utworów")}",
                                            fontSize = 11.sp,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = statusText != null) {
                    statusText?.let { msg ->
                        Text(
                            text = msg,
                            color = if (isError) colors.error else Color(0xFF66BB6A),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            statusText = null
                            val res = LorAccountManager.updateProfile(
                                context = context,
                                nickname = nickname.trim(),
                                username = username.trim(),
                                bio = bio.trim(),
                                identiconId = selectedIdenticon,
                                avatarBytes = avatarBytes,
                                avatarExt = avatarExt,
                                bannerBytes = bannerBytes,
                                bannerExt = bannerExt,
                                clearAvatar = clearAvatar,
                                nickColorStart = nickColorStart,
                                nickColorMid = nickColorMid,
                                nickColorEnd = nickColorEnd,
                                profileBgStart = profileBgStart,
                                profileBgEnd = profileBgEnd
                            )
                            busy = false
                            res.onSuccess {
                                isError = false
                                statusText = lText("Профиль сохранён", "Profile saved", "Профіль збережено", "Profil gespeichert", "Profil zapisany")
                            }.onFailure { err ->
                                isError = true
                                statusText = err.message ?: lText("Не удалось сохранить профиль", "Failed to save profile", "Не вдалося зберегти профіль", "Profil konnte nicht gespeichert werden", "Nie udało się zapisać profilu")
                            }
                        }
                    },
                    enabled = !busy && nickname.trim().isNotEmpty() && (username.trim().isEmpty() || username.trim().length >= 4),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                    } else {
                        Text(com.lormusic.app.model.betaText("Сохранить изменения", "Save changes", "Зберегти зміни", "Änderungen speichern", "Zapisz zmiany"), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))

                FilledTonalButton(
                    onClick = { showLogoutConfirm = true },
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.errorContainer.copy(alpha = 0.55f),
                        contentColor = colors.error
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Filled.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(com.lormusic.app.model.betaText("Выйти из аккаунта", "Sign out", "Вийти з акаунта", "Abmelden", "Wyloguj się"), fontWeight = FontWeight.SemiBold)
                }
            }

            if (enableBlur) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusTop + 88.dp)
                        .topBackdropBlur(haze, colors.background)
                )
            }

            // Floating Liquid Glass / Blurred Top Bar with iOS Back Chevron & Three-Dot Menu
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
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalMaterialArrows provides materialArrows) {
                        IosBackChevron(color = colors.onSurface)
                    }
                }
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .liquidGlassBubble(RoundedCornerShape(23.dp), haze, enableBlur, useLiquidGlass)
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(com.lormusic.app.model.betaText("Профиль", "Profile", "Профіль", "Profil", "Profil"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                            .clip(CircleShape)
                            .clickable { showMoreMenu = !showMoreMenu },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MoreHoriz, contentDescription = null, tint = colors.onSurface)
                    }
                }
            }

            // Animated blurred 3-dot dropdown menu ("Цветной никнейм")
            AnimatedVisibility(
                visible = showMoreMenu,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 62.dp, end = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(220.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .then(
                            if (enableBlur) {
                                Modifier.hazeEffect(
                                    state = haze,
                                    style = HazeStyle(
                                        backgroundColor = colors.surfaceContainerHigh,
                                        blurRadius = 26.dp,
                                        tint = HazeTint(colors.surfaceContainerHigh.copy(alpha = 0.72f))
                                    )
                                )
                            } else {
                                Modifier.background(colors.surfaceContainerHigh)
                            }
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMoreMenu = false
                                showColorPicker = true
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Palette, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                        Text(com.lormusic.app.model.betaText("Цветной никнейм", "Colored nickname", "Кольоровий нікнейм", "Farbiger Spitzname", "Kolorowy nick"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMoreMenu = false
                                if (hasAnyBadge) {
                                    showBgColorPicker = true
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        lText("Доступно только владельцам любого бейджа", "Available only to users with any badge", "Доступно лише власникам будь-якого бейджа", "Nur für Nutzer mit einem Abzeichen verfügbar", "Dostępne tylko dla posiadaczy dowolnej odznaki"),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (hasAnyBadge) Icons.Filled.Gradient else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (hasAnyBadge) colors.primary else colors.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = com.lormusic.app.model.betaText("Фон профиля", "Profile background", "Фон профілю", "Profilhintergrund", "Tło profilu"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (hasAnyBadge) colors.onSurface else colors.onSurface.copy(alpha = 0.42f),
                            modifier = Modifier.weight(1f)
                        )
                        if (!hasAnyBadge) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = colors.onSurface.copy(alpha = 0.38f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            com.lormusic.app.ui.components.DialogOverlayHostRenderer(editorDialogHost)
        }
    }
    }
}

private fun isDesktopDeviceName(name: String): Boolean {
    val lower = name.lowercase()
    return listOf("windows", "linux", "macos", "desktop", "pc", "ubuntu", "arch", "fedora", "debian", "macbook", "imac").any { lower.contains(it) }
}

@Composable
fun LorDevicesScreen(
    enableBlur: Boolean = true,
    useLiquidGlass: Boolean = false,
    materialArrows: Boolean = false,
    onBack: () -> Unit,
    onCurrentRevoked: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val haze = remember { HazeState() }
    var sessions by remember { mutableStateOf<List<com.lormusic.app.data.LorDeviceSession>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var pendingRevoke by remember { mutableStateOf<com.lormusic.app.data.LorDeviceSession?>(null) }
    var confirmRevokeAll by remember { mutableStateOf(false) }
    var showQrMenu by remember { mutableStateOf(false) }
    var showQrCodeDialog by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            loading = true
            sessions = LorAccountManager.fetchSessions()
            loading = false
        }
    }
    LaunchedEffect(Unit) { reload() }

    val qrScanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val scanned = result.contents?.trim()
        if (!scanned.isNullOrBlank()) {
            scope.launch {
                val res = LorAccountManager.approveQrLogin(scanned)
                res.onSuccess {
                    android.widget.Toast.makeText(context, lText("Устройство успешно авторизовано", "Device authorized successfully", "Пристрій успішно авторизовано", "Gerät erfolgreich autorisiert", "Urządzenie zostało autoryzowane"), android.widget.Toast.LENGTH_SHORT).show()
                    reload()
                }.onFailure { err ->
                    android.widget.Toast.makeText(context, err.message ?: lText("Ошибка QR-входа", "QR sign-in failed", "Помилка QR-входу", "QR-Anmeldefehler", "Błąd logowania QR"), android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showQrCodeDialog) {
        QrLoginShowDialog(
            onDismiss = { showQrCodeDialog = false },
            onApproved = {
                showQrCodeDialog = false
                reload()
            }
        )
    }

    pendingRevoke?.let { sess ->
        com.lormusic.app.ui.components.BlurredAlertDialog(
            onDismissRequest = { pendingRevoke = null },
            title = { Text(com.lormusic.app.model.betaText("Завершить сеанс?", "End session?", "Завершити сеанс?", "Sitzung beenden?", "Zakończyć sesję?"), fontWeight = FontWeight.Bold) },
            text = { Text(lText("Устройство «${sess.deviceName}» будет отключено от вашего аккаунта LorMusic.", "Device «${sess.deviceName}» will be signed out of your LorMusic account.", "Пристрій «${sess.deviceName}» буде відключено від вашого акаунта LorMusic.", "Gerät «${sess.deviceName}» wird von deinem LorMusic-Konto abgemeldet.", "Urządzenie «${sess.deviceName}» zostanie wylogowane z Twojego konta LorMusic.")) },
            confirmButton = {
                TextButton(onClick = {
                    pendingRevoke = null
                    scope.launch {
                        if (sess.isCurrent) {
                            LorAccountManager.logout(context)
                            onCurrentRevoked()
                        } else {
                            LorAccountManager.revokeSession(sessionId = sess.sessionId)
                            reload()
                        }
                    }
                }) { Text(com.lormusic.app.model.betaText("Выйти", "Sign out", "Вийти", "Abmelden", "Wyloguj"), color = colors.error, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { pendingRevoke = null }) { Text(com.lormusic.app.model.betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj")) } }
        )
    }

    if (confirmRevokeAll) {
        com.lormusic.app.ui.components.BlurredAlertDialog(
            onDismissRequest = { confirmRevokeAll = false },
            title = { Text(lText("Завершить все другие сеансы?", "Sign out all other sessions?", "Завершити всі інші сеанси?", "Alle anderen Sitzungen beenden?", "Zakończyć wszystkie inne sesje?"), fontWeight = FontWeight.Bold) },
            text = { Text(lText("Все устройства, кроме текущего, будут отключены от аккаунта.", "All devices except this one will be signed out.", "Усі пристрої, крім поточного, буде відключено від акаунта.", "Alle Geräte außer diesem werden abgemeldet.", "Wszystkie urządzenia poza obecnym zostaną wylogowane.")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRevokeAll = false
                    scope.launch {
                        LorAccountManager.revokeSession(allOthers = true)
                        reload()
                    }
                }) { Text(com.lormusic.app.model.betaText("Завершить", "End", "Завершити", "Beenden", "Zakończ"), color = colors.error, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { confirmRevokeAll = false }) { Text(com.lormusic.app.model.betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj")) } }
        )
    }

    com.lormusic.app.ui.components.ModernGlassProviders {
    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .hazeSource(haze)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = statusTop + 72.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (sessions.isEmpty()) {
                    Text(
                        lText("Нет активных устройств", "No active devices", "Немає активних пристроїв", "Keine aktiven Geräte", "Brak aktywnych urządzeń"),
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 32.dp)
                    )
                } else {
                    val currentSession = sessions.firstOrNull { it.isCurrent }
                    val otherSessions = sessions.filterNot { it.isCurrent }
                    val signOutLabel = com.lormusic.app.model.betaText("Выйти", "Sign out", "Вийти", "Abmelden", "Wyloguj")
                    val onlinePrefix = lText("в сети", "online", "у мережі", "online", "online")

                    @Composable
                    fun DeviceSessionRow(sess: com.lormusic.app.data.LorDeviceSession) {
                        val fmtDate = remember(sess.lastActive) {
                            if (sess.lastActive <= 0L) "" else java.text.SimpleDateFormat("dd.MM.yy HH:mm", java.util.Locale.getDefault())
                                .format(java.util.Date(sess.lastActive * 1000L))
                        }
                        val isDesktop = isDesktopDeviceName(sess.deviceName)
                        val clientText = sess.appClient.ifBlank {
                            if (sess.isCurrent) "LorMusic ${com.lormusic.app.BuildConfig.VERSION_NAME}"
                            else if (isDesktop) "LorMusic Desktop"
                            else "LorMusic"
                        }
                        var rowMenuOpen by remember(sess.sessionId) { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (sess.isCurrent) colors.primaryContainer else colors.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDesktop) Icons.Filled.Laptop else Icons.Filled.Smartphone,
                                    contentDescription = null,
                                    tint = if (sess.isCurrent) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(sess.deviceName, fontWeight = FontWeight.SemiBold, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (fmtDate.isNotBlank()) {
                                    Text("$onlinePrefix: $fmtDate", fontSize = 12.sp, color = colors.onSurfaceVariant)
                                }
                                Text(clientText, fontSize = 12.sp, color = colors.primary.copy(alpha = 0.88f), fontWeight = FontWeight.Medium)
                            }
                            Box {
                                if (useLiquidGlass && !com.lormusic.app.ui.components.LocalPureMaterialYou.current && com.lormusic.app.ui.components.isLiquidGlassSupported()) {
                                    io.github.ntvien.liquidglass.component.LiquidMenuButton(
                                        items = listOf(
                                            io.github.ntvien.liquidglass.component.LiquidMenuItem(signOutLabel, Icons.Filled.Logout) {
                                                pendingRevoke = sess
                                            }
                                        ),
                                        contentDescription = signOutLabel,
                                        modifier = Modifier.size(38.dp),
                                        drawTriggerGlass = false
                                    ) {
                                        Icon(Icons.Filled.MoreHoriz, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    }
                                } else {
                                    IconButton(onClick = { rowMenuOpen = true }, modifier = Modifier.size(38.dp)) {
                                        Icon(Icons.Filled.MoreHoriz, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    }
                                    DropdownMenu(expanded = rowMenuOpen, onDismissRequest = { rowMenuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text(signOutLabel, color = colors.error) },
                                            leadingIcon = { Icon(Icons.Filled.Logout, null, tint = colors.error) },
                                            onClick = {
                                                rowMenuOpen = false
                                                pendingRevoke = sess
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (currentSession != null) {
                        Text(
                            text = lText("Это устройство", "This device", "Цей пристрій", "Dieses Gerät", "To urządzenie"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DeviceSessionRow(currentSession)
                        }
                    }

                    if (otherSessions.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = lText("Другие устройства", "Other devices", "Інші пристрої", "Andere Geräte", "Inne urządzenia"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                otherSessions.forEachIndexed { idx, sess ->
                                    DeviceSessionRow(sess)
                                    if (idx < otherSessions.lastIndex) {
                                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(horizontal = 16.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (otherSessions.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = { confirmRevokeAll = true },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.errorContainer.copy(alpha = 0.55f),
                                contentColor = colors.error
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(com.lormusic.app.model.betaText("Завершить все другие сеансы", "Sign out all other sessions", "Завершити всі інші сеанси", "Alle anderen Sitzungen beenden", "Zakończ wszystkie inne sesje"), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (enableBlur) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusTop + 88.dp)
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
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalMaterialArrows provides materialArrows) {
                        IosBackChevron(color = colors.onSurface)
                    }
                }
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .liquidGlassBubble(RoundedCornerShape(23.dp), haze, enableBlur, useLiquidGlass)
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(com.lormusic.app.model.betaText("Устройства", "Devices", "Пристрої", "Geräte", "Urządzenia"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .liquidGlassBubble(CircleShape, haze, enableBlur, useLiquidGlass)
                        .clip(CircleShape)
                        .clickable { showQrMenu = !showQrMenu },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = lText("QR-вход", "QR Sign-In", "QR-вхід", "QR-Anmeldung", "Logowanie QR"), tint = colors.onSurface)
                }
            }

            // Animated blurred QR menu (Scan QR / Show QR)
            AnimatedVisibility(
                visible = showQrMenu,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 62.dp, end = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(230.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .then(
                            if (enableBlur) {
                                Modifier.hazeEffect(
                                    state = haze,
                                    style = HazeStyle(
                                        backgroundColor = colors.surfaceContainerHigh,
                                        blurRadius = 26.dp,
                                        tint = HazeTint(colors.surfaceContainerHigh.copy(alpha = 0.72f))
                                    )
                                )
                            } else {
                                Modifier.background(colors.surfaceContainerHigh)
                            }
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showQrMenu = false
                                val opts = ScanOptions().apply {
                                    setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                    setPrompt(lText("Наведите камеру на QR-код LorMusic", "Point your camera at a LorMusic QR code", "Наведіть камеру на QR-код LorMusic", "Richte die Kamera auf einen LorMusic QR-Code", "Skieruj kamerę na kod QR LorMusic"))
                                    setBeepEnabled(false)
                                    setOrientationLocked(false)
                                }
                                qrScanner.launch(opts)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                        Text(com.lormusic.app.model.betaText("Сканировать QR-код", "Scan QR code", "Сканувати QR-код", "QR-Code scannen", "Skanuj kod QR"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(horizontal = 14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showQrMenu = false
                                showQrCodeDialog = true
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.QrCode2, null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                        Text(com.lormusic.app.model.betaText("Показать QR-код", "Show QR code", "Показати QR-код", "QR-Code anzeigen", "Pokaż kod QR"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    }
                }
            }
        }
    }
    }
}

@Composable
fun LorPublicProfileScreen(
    userId: String,
    enableBlur: Boolean = true,
    useLiquidGlass: Boolean = false,
    materialArrows: Boolean = false,
    currentPlayingSongId: String? = null,
    isCurrentlyPlaying: Boolean = false,
    onPlayFavTrack: (com.lormusic.app.data.LorFavTrack) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val haze = remember { HazeState() }
    var user by remember(userId) { mutableStateOf<com.lormusic.app.data.LorPublicUser?>(null) }
    var userPublicPlaylists by remember(userId) { mutableStateOf<List<com.lormusic.app.data.LorPublicPlaylist>>(emptyList()) }
    var loading by remember(userId) { mutableStateOf(true) }
    LaunchedEffect(userId) {
        loading = true
        user = LorAccountManager.fetchPublicUser(userId)
        userPublicPlaylists = LorAccountManager.fetchPublicPlaylists(ownerId = userId)
        loading = false
    }

    com.lormusic.app.ui.components.ModernGlassProviders {
    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        com.lormusic.app.ui.components.profileBackgroundBrush(
                            user?.profileBgStart.orEmpty(),
                            user?.profileBgEnd.orEmpty(),
                            colors.background
                        )
                    )
                    .hazeSource(haze)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = statusTop + 72.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (user == null) {
                    Text(
                        lText("Профиль не найден", "Profile not found", "Профіль не знайдено", "Profil nicht gefunden", "Nie znaleziono profilu"),
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 48.dp)
                    )
                } else {
                    val u = user!!
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = colors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(bottom = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                        .background(
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                listOf(colors.primaryContainer.copy(alpha = 0.6f), colors.surfaceContainerHigh)
                                            )
                                        )
                                ) {
                                    if (u.bannerUrl.isNotBlank()) {
                                        LorBannerMediaView(
                                            bannerUrl = u.bannerUrl,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .size(92.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerLow)
                                        .padding(4.dp)
                                ) {
                                    if (u.avatarUrl.isNotBlank()) {
                                        val avLow = u.avatarUrl.lowercase()
                                        if (avLow.endsWith(".mp4") || avLow.endsWith(".webm") || avLow.endsWith(".gif")) {
                                            LorBannerMediaView(
                                                bannerUrl = u.avatarUrl,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        } else {
                                            RemoteUrlImage(
                                                url = u.avatarUrl,
                                                contentDescription = u.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        }
                                    } else {
                                        IdenticonAvatar(identiconId = u.identiconId, size = 84.dp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ColoredNicknameText(
                                    name = u.displayName,
                                    colorStart = u.nickColorStart,
                                    colorMid = u.nickColorMid,
                                    colorEnd = u.nickColorEnd,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (u.badges.isNotEmpty()) {
                                    LorUserBadgesRow(
                                        badges = u.badges,
                                        compact = true,
                                        centered = false,
                                        emblemSize = 20.dp
                                    )
                                }
                            }
                            if (u.username.isNotBlank()) {
                                Text("@${u.username}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            }
                            u.favTrack?.let { fav ->
                                Spacer(Modifier.height(14.dp))
                                ProfileFavTrackPill(
                                    track = fav,
                                    isPlaying = isCurrentlyPlaying && currentPlayingSongId == fav.id,
                                    onPlayClick = { onPlayFavTrack(fav) },
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                            val pubPinnedTitle = if (u.pinnedAchievementId > 0) com.lormusic.app.achievementTitleForId(u.pinnedAchievementId) else null
                            if (!pubPinnedTitle.isNullOrBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.primaryContainer.copy(alpha = 0.42f),
                                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.EmojiEvents, null, tint = colors.primary, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = pubPinnedTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (u.bio.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = com.lormusic.app.model.betaText("О себе", "About", "Про себе", "Über mich", "O mnie"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = u.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }

                    // Friend action button (Add / Pending / Accept / Chat)
                    if (LorAccountManager.isLoggedIn && LorAccountManager.currentUser?.id != u.id) {
                        val friendScope = rememberCoroutineScope()
                        var friendStatus by remember(u.id) { mutableStateOf("loading") }
                        var friendBusy by remember(u.id) { mutableStateOf(false) }
                        var openDirectChat by remember(u.id) { mutableStateOf(false) }
                        LaunchedEffect(u.id) {
                            friendStatus = com.lormusic.app.data.LorSocialManager.getFriendStatus(u.id)
                        }
                        if (openDirectChat) {
                            val peerObj = remember(u) {
                                com.lormusic.app.data.LorFriendUser(
                                    id = u.id,
                                    publicId = u.publicId,
                                    nickname = u.displayName,
                                    username = u.username,
                                    avatarUrl = u.avatarUrl,
                                    identiconId = u.identiconId,
                                    badges = u.badges,
                                    nickColorStart = u.nickColorStart,
                                    nickColorMid = u.nickColorMid,
                                    nickColorEnd = u.nickColorEnd
                                )
                            }
                            androidx.compose.ui.window.Dialog(
                                onDismissRequest = { openDirectChat = false },
                                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
                            ) {
                                FriendChatScreen(
                                    peer = peerObj,
                                    enableBlur = enableBlur,
                                    useLiquidGlass = useLiquidGlass,
                                    onOpenProfile = { openDirectChat = false },
                                    onPlaySharedTrack = { s ->
                                        onPlayFavTrack(
                                            com.lormusic.app.data.LorFavTrack(
                                                id = s.id,
                                                title = s.title,
                                                artist = s.artist,
                                                album = s.album,
                                                durationMs = s.durationMs,
                                                uri = s.uri,
                                                albumArtUri = s.albumArtUri,
                                                isRemoteYt = s.isRemoteYt,
                                                isRemoteSc = s.isRemoteSc
                                            )
                                        )
                                    },
                                    onOpenSharedArtist = {},
                                    onClose = { openDirectChat = false }
                                )
                            }
                        }
                        if (friendStatus != "loading" && friendStatus != "self") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when (friendStatus) {
                                    "friends" -> {
                                        Button(
                                            enabled = !friendBusy,
                                            onClick = { openDirectChat = true },
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.weight(1f).height(46.dp)
                                        ) {
                                            Icon(Icons.Filled.ChatBubbleOutline, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(com.lormusic.app.model.betaText("Написать", "Message", "Написати", "Nachricht", "Wiadomość"), fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedIconButton(
                                            enabled = !friendBusy,
                                            onClick = {
                                                friendBusy = true
                                                friendScope.launch {
                                                    com.lormusic.app.data.LorSocialManager.removeFriend(u.id).onSuccess { friendStatus = it }
                                                    friendBusy = false
                                                }
                                            },
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            Icon(Icons.Filled.PersonRemove, null, tint = colors.error, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    "pending_in" -> {
                                        Button(
                                            enabled = !friendBusy,
                                            onClick = {
                                                friendBusy = true
                                                friendScope.launch {
                                                    com.lormusic.app.data.LorSocialManager.respondFriendRequest(u.id, accept = true).onSuccess { friendStatus = it }
                                                    friendBusy = false
                                                }
                                            },
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.weight(1f).height(46.dp)
                                        ) {
                                            Icon(Icons.Filled.Check, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(com.lormusic.app.model.betaText("Принять заявку", "Accept request", "Прийняти заявку", "Anfrage annehmen", "Akceptuj"), fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedButton(
                                            enabled = !friendBusy,
                                            onClick = {
                                                friendBusy = true
                                                friendScope.launch {
                                                    com.lormusic.app.data.LorSocialManager.respondFriendRequest(u.id, accept = false).onSuccess { friendStatus = it }
                                                    friendBusy = false
                                                }
                                            },
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.height(46.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    "pending_out" -> {
                                        FilledTonalButton(
                                            enabled = !friendBusy,
                                            onClick = {
                                                friendBusy = true
                                                friendScope.launch {
                                                    com.lormusic.app.data.LorSocialManager.removeFriend(u.id).onSuccess { friendStatus = it }
                                                    friendBusy = false
                                                }
                                            },
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            Icon(Icons.Filled.Schedule, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(com.lormusic.app.model.betaText("Запрос отправлен • Отменить", "Request sent • Cancel", "Запит надіслано • Скасувати", "Anfrage gesendet • Abbrechen", "Wysłano • Anuluj"), fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    else -> {
                                        Button(
                                            enabled = !friendBusy,
                                            onClick = {
                                                friendBusy = true
                                                friendScope.launch {
                                                    com.lormusic.app.data.LorSocialManager.sendFriendRequest(u.id).onSuccess { friendStatus = it }
                                                    friendBusy = false
                                                }
                                            },
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            Icon(Icons.Filled.PersonAdd, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(com.lormusic.app.model.betaText("Добавить в друзья", "Add friend", "Додати в друзі", "Freund hinzufügen", "Dodaj znajomego"), fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (u.publicId > 0) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("LorMusic ID", "#${u.publicId}"))
                                    android.widget.Toast.makeText(context, lText("ID #${u.publicId} скопирован", "ID #${u.publicId} copied", "ID #${u.publicId} скопійовано", "ID #${u.publicId} kopiert", "Skopiowano ID #${u.publicId}"), android.widget.Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = com.lormusic.app.model.betaText("Уникальный ID", "Unique ID", "Унікальний ID", "Eindeutige ID", "Unikalne ID"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "#${u.publicId}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface
                                    )
                                }
                                Icon(Icons.Filled.ContentCopy, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (userPublicPlaylists.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${com.lormusic.app.model.betaText("Публичные плейлисты", "Public playlists", "Публічні плейлисти", "Öffentliche Playlists", "Publiczne playlisty")} (${userPublicPlaylists.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                userPublicPlaylists.forEach { pl ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                pl.tracks.firstOrNull()?.let { first ->
                                                    onPlayFavTrack(
                                                        com.lormusic.app.data.LorFavTrack(
                                                            id = first.id,
                                                            title = first.title,
                                                            artist = first.artist,
                                                            album = first.album,
                                                            durationMs = first.durationMs,
                                                            uri = first.uri,
                                                            albumArtUri = first.albumArtUri,
                                                            isRemoteYt = first.isRemoteYt,
                                                            isRemoteSc = first.isRemoteSc
                                                        )
                                                    )
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (pl.coverUrl.isNotBlank()) {
                                                RemoteUrlImage(
                                                    url = pl.coverUrl,
                                                    contentDescription = pl.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(colors.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Filled.QueueMusic, null, tint = colors.onPrimaryContainer)
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, fontWeight = FontWeight.SemiBold, maxLines = 1, color = colors.onSurface)
                                                Text(lText("${pl.trackCount} треков", "${pl.trackCount} tracks", "${pl.trackCount} треків", "${pl.trackCount} Titel", "${pl.trackCount} utworów"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                            }
                                            Icon(Icons.Filled.PlayArrow, null, tint = colors.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (enableBlur) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusTop + 88.dp)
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
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalMaterialArrows provides materialArrows) {
                        IosBackChevron(color = colors.onSurface)
                    }
                }
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .liquidGlassBubble(RoundedCornerShape(23.dp), haze, enableBlur, useLiquidGlass)
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(com.lormusic.app.model.betaText("Профиль", "Profile", "Профіль", "Profil", "Profil"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                }
                Spacer(Modifier.size(46.dp))
            }
        }
    }
    }
}

@Composable
fun LorUserSearchDialog(
    onOpenUser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<com.lormusic.app.data.LorPublicUser>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val q = query.trim().removePrefix("@")
        if (q.length < 2) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        kotlinx.coroutines.delay(260)
        results = LorAccountManager.searchUsers(q)
        searching = false
    }

    com.lormusic.app.ui.components.BlurredAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.lormusic.app.model.betaText("Поиск пользователей", "Search users", "Пошук користувачів", "Benutzer suchen", "Szukaj użytkowników"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(com.lormusic.app.model.betaText("@username, ник или #ID", "@username, nickname or #ID", "@username, нік або #ID", "@username, Spitzname oder #ID", "@username, nick lub #ID")) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (searching) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                } else if (query.trim().removePrefix("@").length >= 2 && results.isEmpty()) {
                    Text(
                        lText("Пользователи не найдены", "No users found", "Користувачів не знайдено", "Keine Benutzer gefunden", "Nie znaleziono użytkowników"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        results.forEach { u ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenUser(u.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (u.avatarUrl.isNotBlank()) {
                                        RemoteUrlImage(
                                            url = u.avatarUrl,
                                            contentDescription = u.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(38.dp).clip(CircleShape)
                                        )
                                    } else {
                                        IdenticonAvatar(identiconId = u.identiconId, size = 38.dp)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            ColoredNicknameText(
                                                name = u.displayName,
                                                colorStart = u.nickColorStart,
                                                colorEnd = u.nickColorEnd,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (u.badges.isNotEmpty()) {
                                                LorUserBadgesRow(badges = u.badges, compact = true, centered = false, emblemSize = 14.dp)
                                            }
                                        }
                                        Text(
                                            text = buildString {
                                                if (u.username.isNotBlank()) append("@${u.username}")
                                                if (u.publicId > 0) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append("#${u.publicId}")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(com.lormusic.app.model.betaText("Закрыть", "Close", "Закрити", "Schließen", "Zamknij")) }
        }
    )
}
