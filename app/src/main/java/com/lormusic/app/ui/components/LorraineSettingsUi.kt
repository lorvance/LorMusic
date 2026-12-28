package com.lormusic.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import com.lormusic.app.ui.components.PhysicsSwitch as Switch
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.LorraineApiProvider
import com.lormusic.app.LorraineLimitsSnapshot
import com.lormusic.app.LorraineStore
import com.lormusic.app.model.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dynamic dual-arc limits icon:
 * Top arc = hourly limit remaining; Bottom arc = 3-day limit remaining; diamond in center.
 */
@Composable
fun LorraineLimitsIcon(
    hourlyRemaining: Float,
    threeDayRemaining: Float,
    color: Color,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val strokePx = (size.minDimension * 0.11f).coerceAtLeast(2.2f)
        val pad = strokePx / 2f + 1.dp.toPx()
        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
        val topLeft = Offset(pad, pad)
        val trackColor = color.copy(alpha = 0.24f)

        // Top arc track (200°..340°, sweep 140°) = Hourly
        drawArc(
            color = trackColor,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        if (hourlyRemaining > 0.01f) {
            drawArc(
                color = color,
                startAngle = 200f,
                sweepAngle = 140f * hourlyRemaining.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        // Bottom arc track (20°..160°, sweep 140°) = 3-day
        drawArc(
            color = trackColor,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        if (threeDayRemaining > 0.01f) {
            drawArc(
                color = color,
                startAngle = 20f,
                sweepAngle = 140f * threeDayRemaining.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        // Center diamond
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.17f
        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(diamond, color = color)
    }
}

@Composable
fun LorraineLimitsSheet(
    lang: String,
    hazeState: HazeState? = null,
    enableBlur: Boolean = true,
    useGlass: Boolean = false,
    sheetModifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val snap = LorraineStore.snapshot(context, nowMs)
    val colors = MaterialTheme.colorScheme
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val isPureMy = LocalPureMaterialYou.current
    val sheetBlurModifier = when {
        isPureMy || !enableBlur || hazeState == null -> Modifier
            .background(colors.surfaceContainerHigh, sheetShape)
        useGlass && isLiquidGlassSupported() -> Modifier
            .liquidGlass(sheetShape, hazeState = hazeState, enableBlur = true, interactive = false)
            .background(colors.surfaceContainerHigh.copy(alpha = 0.36f), sheetShape)
        else -> Modifier
            .hazeEffect(state = hazeState) {
                blurEnabled = true
                backgroundColor = colors.surfaceContainerHigh
                blurRadius = 38.dp
                tints = listOf(HazeTint(colors.surfaceContainerHigh.copy(alpha = 0.56f)))
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))
                ),
                shape = sheetShape
            )
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = sheetModifier
                .fillMaxWidth()
                .clip(sheetShape)
                .then(sheetBlurModifier)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = 0.42f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (lang) {
                            "ru" -> "Лимиты запросов"
                            "kk" -> "Сұрау лимиттері"
                            "uk" -> "Ліміти запитів"
                            "de" -> "Anfragelimits"
                            "pl" -> "Limity zapytań"
                            else -> "Request limits"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                LimitCard(
                    title = when (lang) {
                        "ru" -> "3-часовой лимит"
                        "kk" -> "3 сағаттық лимит"
                        "uk" -> "3-годинний ліміт"
                        "de" -> "3-Stunden-Limit"
                        "pl" -> "Limit 3-godzinny"
                        else -> "3-hour limit"
                    },
                    remainingPercent = snap.shortRemainingPercent,
                    remainingLabel = when (lang) {
                        "ru" -> "осталось"
                        "kk" -> "қалды"
                        "uk" -> "залишилось"
                        "de" -> "verbleibend"
                        "pl" -> "pozostało"
                        else -> "remaining"
                    },
                    resetText = if (snap.bypassedByOwnKey) {
                        when (lang) {
                            "ru" -> "Не ограничено (свой API-ключ)"
                            "kk" -> "Шектеусіз (өз API кілті)"
                            "uk" -> "Без обмежень (свій API-ключ)"
                            "de" -> "Unbegrenzt (eigener API-Schlüssel)"
                            "pl" -> "Bez limitu (własny klucz API)"
                            else -> "Unlimited (own API key)"
                        }
                    } else if (snap.hourlyResetMs > 0L) {
                        val dur = LorraineStore.formatDuration(snap.hourlyResetMs, lang)
                        when (lang) {
                            "ru" -> "Полное обновление через $dur"
                            "kk" -> "$dur кейін толық жаңарады"
                            "uk" -> "Повне оновлення через $dur"
                            "de" -> "Vollständiger Reset in $dur"
                            "pl" -> "Pełne odnowienie za $dur"
                            else -> "Full reset in $dur"
                        }
                    } else {
                        when (lang) {
                            "ru" -> "Обновление каждые 3 часа"
                            "kk" -> "Әр 3 сағат сайын жаңарады"
                            "uk" -> "Оновлення кожні 3 години"
                            "de" -> "Zurücksetzung alle 3 Stunden"
                            "pl" -> "Odnawia się co 3 godziny"
                            else -> "Resets every 3 hours"
                        }
                    },
                    progress = if (snap.bypassedByOwnKey) 1f else snap.hourlyRemainingFraction,
                    gradientStart = Color(0xFF4CC9F0),
                    gradientEnd = Color(0xFFB8F2E6)
                )

                LimitCard(
                    title = when (lang) {
                        "ru" -> "5-дневный лимит"
                        "kk" -> "5 күндік лимит"
                        "uk" -> "5-денний ліміт"
                        "de" -> "5-Tage-Limit"
                        "pl" -> "Limit 5-dniowy"
                        else -> "5-day limit"
                    },
                    remainingPercent = snap.longRemainingPercent,
                    remainingLabel = when (lang) {
                        "ru" -> "осталось"
                        "kk" -> "қалды"
                        "uk" -> "залишилось"
                        "de" -> "verbleibend"
                        "pl" -> "pozostało"
                        else -> "remaining"
                    },
                    resetText = if (snap.bypassedByOwnKey) {
                        when (lang) {
                            "ru" -> "Не ограничено (свой API-ключ)"
                            "kk" -> "Шектеусіз (өз API кілті)"
                            "uk" -> "Без обмежень (свій API-ключ)"
                            "de" -> "Unbegrenzt (eigener API-Schlüssel)"
                            "pl" -> "Bez limitu (własny klucz API)"
                            else -> "Unlimited (own API key)"
                        }
                    } else if (snap.threeDayResetMs > 0L) {
                        val dur = LorraineStore.formatDuration(snap.threeDayResetMs, lang)
                        when (lang) {
                            "ru" -> "Полное обновление через $dur"
                            "kk" -> "$dur кейін толық жаңарады"
                            "uk" -> "Повне оновлення через $dur"
                            "de" -> "Vollständiger Reset in $dur"
                            "pl" -> "Pełne odnowienie za $dur"
                            else -> "Full reset in $dur"
                        }
                    } else {
                        when (lang) {
                            "ru" -> "Обновление раз в 5 дней"
                            "kk" -> "5 күнде бір рет жаңарады"
                            "uk" -> "Оновлення раз на 5 днів"
                            "de" -> "Zurücksetzung alle 5 Tage"
                            "pl" -> "Odnowienie co 5 dni"
                            else -> "Resets every 5 days"
                        }
                    },
                    progress = if (snap.bypassedByOwnKey) 1f else snap.threeDayRemainingFraction,
                    gradientStart = Color(0xFF9D4EDD),
                    gradientEnd = Color(0xFFE0AAFF)
                )
            }
        }
    }
}

@Composable
fun LorraineLimitsIntroSheet(
    lang: String,
    hazeState: HazeState? = null,
    enableBlur: Boolean = true,
    useGlass: Boolean = false,
    sheetModifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val isPureMy = LocalPureMaterialYou.current
    val sheetBlurModifier = when {
        isPureMy || !enableBlur || hazeState == null -> Modifier
            .background(colors.surfaceContainerHigh, sheetShape)
        useGlass && isLiquidGlassSupported() -> Modifier
            .liquidGlass(sheetShape, hazeState = hazeState, enableBlur = true, interactive = false)
            .background(colors.surfaceContainerHigh.copy(alpha = 0.42f), sheetShape)
        else -> Modifier
            .hazeEffect(state = hazeState) {
                blurEnabled = true
                backgroundColor = colors.surfaceContainerHigh
                blurRadius = 38.dp
                tints = listOf(HazeTint(colors.surfaceContainerHigh.copy(alpha = 0.58f)))
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))
                ),
                shape = sheetShape
            )
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = sheetModifier
                .fillMaxWidth()
                .clip(sheetShape)
                .then(sheetBlurModifier)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = 0.42f))
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when (lang) {
                        "ru" -> "Представляем лимиты"
                        "kk" -> "Лимиттерді таныстырамыз"
                        "uk" -> "Представляємо ліміти"
                        "de" -> "Limits vorgestellt"
                        "pl" -> "Przedstawiamy limity"
                        else -> "Introducing limits"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
                Text(
                    text = when (lang) {
                        "ru" -> "Следите за доступными лимитами и временем их обновления."
                        "kk" -> "Қолжетімді лимиттер мен олардың жаңару уақытын бақылаңыз."
                        "uk" -> "Стежте за доступними лімітами та часом їх оновлення."
                        "de" -> "Behalte verfügbare Limits und ihre Reset-Zeiten im Blick."
                        "pl" -> "Śledź dostępne limity i czas ich odnowienia."
                        else -> "Keep track of your available limits and reset times."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceContainerLow.copy(alpha = 0.82f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                        IntroLimitRow(
                            title = when (lang) {
                                "ru" -> "Трёхчасовой лимит"
                                "kk" -> "Үш сағаттық лимит"
                                "uk" -> "Тригодинний ліміт"
                                "de" -> "3-Stunden-Limit"
                                "pl" -> "Limit 3-godzinny"
                                else -> "3-hour limit"
                            },
                            percentText = "100%",
                            resetText = when (lang) {
                                "ru" -> "Обновление через 2 ч 45 мин"
                                "kk" -> "2 сағ 45 мин кейін жаңарады"
                                "uk" -> "Оновлення через 2 год 45 хв"
                                "de" -> "Reset in 2 Std 45 Min"
                                "pl" -> "Odnowienie za 2 godz 45 min"
                                else -> "Resets in 2h 45m"
                            },
                            progress = 1f,
                            gradientStart = Color(0xFF4CC9F0),
                            gradientEnd = Color(0xFFB8F2E6)
                        )
                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.28f),
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                        IntroLimitRow(
                            title = when (lang) {
                                "ru" -> "Пятидневный лимит"
                                "kk" -> "Бес күндік лимит"
                                "uk" -> "П'ятиденний ліміт"
                                "de" -> "5-Tage-Limit"
                                "pl" -> "Limit 5-dniowy"
                                else -> "5-day limit"
                            },
                            percentText = "40%",
                            resetText = when (lang) {
                                "ru" -> "Обновление через 4 д 18 ч"
                                "kk" -> "4 к 18 сағ кейін жаңарады"
                                "uk" -> "Оновлення через 4 д 18 год"
                                "de" -> "Reset in 4 T 18 Std"
                                "pl" -> "Odnowienie za 4 d 18 godz"
                                else -> "Resets in 4d 18h"
                            },
                            progress = 0.40f,
                            gradientStart = Color(0xFF9D4EDD),
                            gradientEnd = Color(0xFFE0AAFF)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainerHighest.copy(alpha = 0.9f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = when (lang) {
                                "ru" -> "Понятно"
                                "kk" -> "Түсінікті"
                                "uk" -> "Зрозуміло"
                                "de" -> "Verstanden"
                                "pl" -> "Rozumiem"
                                else -> "Got it"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroLimitRow(
    title: String,
    percentText: String,
    resetText: String,
    progress: Float,
    gradientStart: Color,
    gradientEnd: Color
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(
                text = percentText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(colors.onSurface.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(gradientStart, gradientEnd)))
                )
            }
            Text(resetText, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Canvas(modifier = Modifier.size(62.dp)) {
            val stroke = 6.dp.toPx()
            val pad = stroke / 2f
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = colors.onSurface.copy(alpha = 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = sz,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(gradientStart, gradientEnd, gradientStart)),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = sz,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun LimitCard(
    title: String,
    remainingPercent: Int,
    remainingLabel: String,
    resetText: String,
    progress: Float,
    gradientStart: Color,
    gradientEnd: Color
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "$remainingPercent%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Text(
                        text = remainingLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(colors.onSurface.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(gradientStart, gradientEnd)))
                    )
                }
                Text(
                    text = resetText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Canvas(modifier = Modifier.size(64.dp)) {
                val stroke = 6.dp.toPx()
                val pad = stroke / 2f
                val sz = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = colors.onSurface.copy(alpha = 0.12f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = sz,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                if (progress > 0.005f) {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(gradientStart, gradientEnd, gradientStart)),
                        startAngle = -90f,
                        sweepAngle = 360f * progress.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = sz,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun LorraineSettingsContent(appLanguage: AppLanguage) {
    val context = LocalContext.current
    val lang = appLanguage.contentLanguageCode
    LaunchedEffect(Unit) { LorraineStore.ensureLoaded(context) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val snap = LorraineStore.snapshot(context, nowMs)
    var showKey by remember { mutableStateOf(false) }
    var showAddInstructionDialog by remember { mutableStateOf(false) }
    var newInstructionText by remember { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Limits Overview
        Text(
            text = when (lang) {
                "ru" -> "Лимиты"
                "kk" -> "Лимиттер"
                "uk" -> "Ліміти"
                "de" -> "Limits"
                "pl" -> "Limity"
                else -> "Limits"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp)
        )
        LimitCard(
            title = when (lang) {
                "ru" -> "3-часовой лимит"
                "kk" -> "3 сағаттық лимит"
                "uk" -> "3-годинний ліміт"
                "de" -> "3-Stunden-Limit"
                "pl" -> "Limit 3-godzinny"
                else -> "3-hour limit"
            },
            remainingPercent = snap.shortRemainingPercent,
            remainingLabel = when (lang) {
                "ru" -> "осталось"
                "kk" -> "қалды"
                "uk" -> "залишилось"
                "de" -> "verbleibend"
                "pl" -> "pozostało"
                else -> "remaining"
            },
            resetText = if (snap.bypassedByOwnKey) {
                when (lang) {
                    "ru" -> "Не ограничено (свой API-ключ)"
                    "kk" -> "Шектеусіз (өз API кілті)"
                    "uk" -> "Без обмежень (свій API-ключ)"
                    "de" -> "Unbegrenzt (eigener API-Schlüssel)"
                    "pl" -> "Bez limitu (własny klucz API)"
                    else -> "Unlimited (own API key)"
                }
            } else if (snap.hourlyResetMs > 0L) {
                val dur = LorraineStore.formatDuration(snap.hourlyResetMs, lang)
                when (lang) {
                    "ru" -> "Полное обновление через $dur"
                    "kk" -> "$dur кейін толық жаңарады"
                    "uk" -> "Повне оновлення через $dur"
                    "de" -> "Vollständiger Reset in $dur"
                    "pl" -> "Pełne odnowienie za $dur"
                    else -> "Full reset in $dur"
                }
            } else {
                when (lang) {
                    "ru" -> "Обновление каждые 3 часа"
                    "kk" -> "Әр 3 сағат сайын жаңарады"
                    "uk" -> "Оновлення кожні 3 години"
                    "de" -> "Zurücksetzung alle 3 Stunden"
                    "pl" -> "Odnawia się co 3 godziny"
                    else -> "Resets every 3 hours"
                }
            },
            progress = if (snap.bypassedByOwnKey) 1f else snap.hourlyRemainingFraction,
            gradientStart = Color(0xFF4CC9F0),
            gradientEnd = Color(0xFFB8F2E6)
        )
        LimitCard(
            title = when (lang) {
                "ru" -> "5-дневный лимит"
                "kk" -> "5 күндік лимит"
                "uk" -> "5-денний ліміт"
                "de" -> "5-Tage-Limit"
                "pl" -> "Limit 5-dniowy"
                else -> "5-day limit"
            },
            remainingPercent = snap.longRemainingPercent,
            remainingLabel = when (lang) {
                "ru" -> "осталось"
                "kk" -> "қалды"
                "uk" -> "залишилось"
                "de" -> "verbleibend"
                "pl" -> "pozostało"
                else -> "remaining"
            },
            resetText = if (snap.bypassedByOwnKey) {
                when (lang) {
                    "ru" -> "Не ограничено (свой API-ключ)"
                    "kk" -> "Шектеусіз (өз API кілті)"
                    "uk" -> "Без обмежень (свій API-ключ)"
                    "de" -> "Unbegrenzt (eigener API-Schlüssel)"
                    "pl" -> "Bez limitu (własny klucz API)"
                    else -> "Unlimited (own API key)"
                }
            } else if (snap.threeDayResetMs > 0L) {
                val dur = LorraineStore.formatDuration(snap.threeDayResetMs, lang)
                when (lang) {
                    "ru" -> "Полное обновление через $dur"
                    "kk" -> "$dur кейін толық жаңарады"
                    "uk" -> "Повне оновлення через $dur"
                    "de" -> "Vollständiger Reset in $dur"
                    "pl" -> "Pełne odnowienie za $dur"
                    else -> "Full reset in $dur"
                }
            } else {
                when (lang) {
                    "ru" -> "Обновление раз в 5 дней"
                    "kk" -> "5 күнде бір рет жаңарады"
                    "uk" -> "Оновлення раз на 5 днів"
                    "de" -> "Zurücksetzung alle 5 Tage"
                    "pl" -> "Odnowienie co 5 dni"
                    else -> "Resets every 5 days"
                }
            },
            progress = if (snap.bypassedByOwnKey) 1f else snap.threeDayRemainingFraction,
            gradientStart = Color(0xFF9D4EDD),
            gradientEnd = Color(0xFFE0AAFF)
        )

        // Limit resets card
        run {
            val resetScope = rememberCoroutineScope()
            var resettingLimit by remember { mutableStateOf(false) }
            val availableResets = com.lormusic.app.data.LorAccountManager.currentUser?.limitResets ?: 0
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when (lang) {
                                "ru" -> "Сбросы лимитов: $availableResets"
                                "kk" -> "Лимитті қалпына келтірулер: $availableResets"
                                "uk" -> "Скидання лімітів: $availableResets"
                                "de" -> "Limit-Resets: $availableResets"
                                "pl" -> "Resety limitów: $availableResets"
                                else -> "Limit resets: $availableResets"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = when (lang) {
                                "ru" -> "Мгновенно восстанавливает 3-часовой и 5-дневный лимит"
                                "kk" -> "3 сағаттық және 5 күндік лимитті бірден қалпына келтіреді"
                                "uk" -> "Миттєво відновлює 3-годинний та 5-денний ліміт"
                                "de" -> "Setzt das 3-Stunden- und 5-Tage-Limit sofort zurück"
                                "pl" -> "Natychmiast odnawia limit 3-godzinny i 5-dniowy"
                                else -> "Instantly restores both 3-hour and 5-day limits"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Button(
                        enabled = !resettingLimit && availableResets > 0 && com.lormusic.app.data.LorAccountManager.isLoggedIn,
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            resettingLimit = true
                            resetScope.launch {
                                com.lormusic.app.data.LorAccountManager.useLorraineLimitReset(context)
                                    .onSuccess {
                                        nowMs = System.currentTimeMillis()
                                        android.widget.Toast.makeText(
                                            context,
                                            when (lang) {
                                                "ru" -> "Лимиты Lorraine сброшены!"
                                                "uk" -> "Ліміти Lorraine скинуто!"
                                                "de" -> "Lorraine-Limits zurückgesetzt!"
                                                "pl" -> "Limity Lorraine zresetowane!"
                                                else -> "Lorraine limits reset!"
                                            },
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .onFailure { err ->
                                        android.widget.Toast.makeText(context, err.message ?: "Error", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                resettingLimit = false
                            }
                        }
                    ) {
                        if (resettingLimit) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        } else {
                            Text(
                                text = when (lang) {
                                    "ru" -> "Сбросить лимит"
                                    "kk" -> "Лимитті сбростау"
                                    "uk" -> "Скинути ліміт"
                                    "de" -> "Limit zurücksetzen"
                                    "pl" -> "Resetuj limit"
                                    else -> "Reset limit"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 2. Web Search toggle
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerLow
        ) {
            ListItem(
                colors = ListItemDefaults.colors(containerColor = colors.surfaceContainerLow),
                headlineContent = {
                    Text(
                        when (lang) {
                            "ru" -> "Поиск в интернете"
                            "kk" -> "Интернеттен іздеу"
                            "uk" -> "Пошук в інтернеті"
                            "de" -> "Websuche"
                            "pl" -> "Wyszukiwanie w sieci"
                            else -> "Web search"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                },
                supportingContent = {
                    Text(
                        when (lang) {
                            "ru" -> "Поиск фактов, картинок и проверка изображений в интернете"
                            "kk" -> "Фактілерді, суреттерді іздеу және фотоны интернеттен тексеру"
                            "uk" -> "Пошук фактів, картинок і перевірка зображень в інтернеті"
                            "de" -> "Fakten, Bilder suchen und Fotos im Internet überprüfen"
                            "pl" -> "Wyszukiwanie faktów, obrazów i weryfikacja zdjęć w sieci"
                            else -> "Search facts, images, and verify photos on the web"
                        }
                    )
                },
                leadingContent = { Icon(Icons.Filled.Public, contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = LorraineStore.webSearchEnabled,
                        onCheckedChange = { LorraineStore.updateWebSearchEnabled(context, it) }
                    )
                }
            )
        }

        // 3. Own API Key
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = if (LorraineStore.useCustomApiKey) 16.dp else 0.dp)
            ) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = colors.surfaceContainerLow),
                    headlineContent = {
                        Text(
                            when (lang) {
                                "ru" -> "Свой API-ключ"
                                "kk" -> "Өз API кілті"
                                "uk" -> "Свій API-ключ"
                                "de" -> "Eigener API-Schlüssel"
                                "pl" -> "Własny klucz API"
                                else -> "Custom API key"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    supportingContent = {
                        Text("Groq, OpenRouter, Google, DeepSeek, z.ai, OpenAI")
                    },
                    leadingContent = { Icon(Icons.Filled.Key, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = LorraineStore.useCustomApiKey,
                            onCheckedChange = { LorraineStore.updateUseCustomApiKey(context, it) }
                        )
                    }
                )
                if (LorraineStore.useCustomApiKey) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LorraineApiProvider.entries.forEach { provider ->
                                FilterChip(
                                    selected = LorraineStore.apiProvider == provider,
                                    onClick = { LorraineStore.updateApiProvider(context, provider) },
                                    label = { Text(provider.displayName) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = LorraineStore.apiKey,
                            onValueChange = { LorraineStore.updateApiKey(context, it) },
                            label = { Text("API Key (${LorraineStore.apiProvider.displayName})") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = LorraineStore.customModel,
                            onValueChange = { LorraineStore.updateCustomModel(context, it) },
                            label = {
                                Text(
                                    when (lang) {
                                        "ru" -> "Модель (необязательно)"
                                        "kk" -> "Модель (міндетті емес)"
                                        "uk" -> "Модель (необов'язково)"
                                        "de" -> "Modell (optional)"
                                        "pl" -> "Model (opcjonalnie)"
                                        else -> "Model (optional)"
                                    }
                                )
                            },
                            placeholder = { Text(LorraineStore.apiProvider.defaultModel) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 4. Custom Instructions
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                "ru" -> "Пользовательские инструкции"
                                "kk" -> "Пайдаланушы нұсқаулары"
                                "uk" -> "Користувацькі інструкції"
                                "de" -> "Eigene Anweisungen"
                                "pl" -> "Własne instrukcje"
                                else -> "Custom instructions"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when (lang) {
                                "ru" -> "Lorraine будет учитывать все добавленные правила"
                                "kk" -> "Lorraine барлық қосылған ережелерді ескереді"
                                "uk" -> "Lorraine враховуватиме всі додані правила"
                                "de" -> "Lorraine berücksichtigt alle hinzugefügten Regeln"
                                "pl" -> "Lorraine będzie uwzględniać wszystkie dodane zasady"
                                else -> "Lorraine will follow all added instructions"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(onClick = { showAddInstructionDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                    }
                }
                if (LorraineStore.customInstructions.isEmpty()) {
                    Text(
                        text = when (lang) {
                            "ru" -> "Пока нет инструкций. Нажмите +, чтобы добавить."
                            "kk" -> "Әзірге нұсқаулар жоқ. Қосу үшін + басыңыз."
                            "uk" -> "Поки немає інструкцій. Натисніть +, щоб додати."
                            "de" -> "Noch keine Anweisungen. Tippe auf +, um eine hinzuzufügen."
                            "pl" -> "Brak instrukcji. Kliknij +, aby dodać."
                            else -> "No instructions yet. Tap + to add one."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                } else {
                    LorraineStore.customInstructions.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceContainerHigh.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { LorraineStore.removeInstruction(context, idx) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 5. Memory
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = colors.surfaceContainerLow),
                    headlineContent = {
                        Text(
                            when (lang) {
                                "ru" -> "Память"
                                "kk" -> "Жад"
                                "uk" -> "Пам'ять"
                                "de" -> "Gedächtnis"
                                "pl" -> "Pamięć"
                                else -> "Memory"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    supportingContent = {
                        Text(
                            when (lang) {
                                "ru" -> "Lorraine запоминает важные факты из диалогов"
                                "kk" -> "Lorraine диалогтардан маңызды фактілерді есте сақтайды"
                                "uk" -> "Lorraine запам'ятовує важливі факти з діалогів"
                                "de" -> "Lorraine merkt sich nützliche Fakten aus Gesprächen"
                                "pl" -> "Lorraine zapamiętuje ważne fakty z rozmów"
                                else -> "Lorraine remembers useful facts from conversations"
                            }
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.Psychology, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = LorraineStore.memoryEnabled,
                            onCheckedChange = { LorraineStore.updateMemoryEnabled(context, it) }
                        )
                    }
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (LorraineStore.memories.isEmpty()) {
                        Text(
                            text = when (lang) {
                                "ru" -> "Память пуста."
                                "kk" -> "Жад бос."
                                "uk" -> "Пам'ять порожня."
                                "de" -> "Gedächtnis ist leer."
                                "pl" -> "Pamięć jest pusta."
                                else -> "Memory is empty."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        LorraineStore.memories.forEachIndexed { idx, fact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceContainerHigh.copy(alpha = 0.65f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = fact,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { LorraineStore.removeMemory(context, idx) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                        TextButton(
                            onClick = { LorraineStore.clearMemories(context) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                when (lang) {
                                    "ru" -> "Очистить память"
                                    "kk" -> "Жадты тазарту"
                                    "uk" -> "Очистити пам'ять"
                                    "de" -> "Gedächtnis leeren"
                                    "pl" -> "Wyczyść pamięć"
                                    else -> "Clear memory"
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddInstructionDialog) {
        BlurredAlertDialog(
            onDismissRequest = { showAddInstructionDialog = false },
            title = {
                Text(
                    when (lang) {
                        "ru" -> "Новая инструкция"
                        "kk" -> "Жаңа нұсқау"
                        "uk" -> "Нова інструкція"
                        "de" -> "Neue Anweisung"
                        "pl" -> "Nowa instrukcja"
                        else -> "New instruction"
                    }
                )
            },
            text = {
                OutlinedTextField(
                    value = newInstructionText,
                    onValueChange = { if (it.length <= 300) newInstructionText = it },
                    placeholder = {
                        Text(
                            when (lang) {
                                "ru" -> "Например: отвечай коротко и на ты"
                                "kk" -> "Мысалы: қысқа жауап бер"
                                "uk" -> "Наприклад: відповідай коротко"
                                "de" -> "Z. B.: Antworte kurz und direkt"
                                "pl" -> "Np.: odpowiadaj krótko"
                                else -> "e.g., Keep replies short and direct"
                            }
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddInstructionDialog = false
                    newInstructionText = ""
                }) {
                    Text(
                        when (lang) {
                            "ru" -> "Отмена"
                            "kk" -> "Бас тарту"
                            "uk" -> "Скасувати"
                            "de" -> "Abbrechen"
                            "pl" -> "Anuluj"
                            else -> "Cancel"
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newInstructionText.isNotBlank(),
                    onClick = {
                        LorraineStore.addInstruction(context, newInstructionText)
                        newInstructionText = ""
                        showAddInstructionDialog = false
                    }
                ) {
                    Text(
                        when (lang) {
                            "ru" -> "Добавить"
                            "kk" -> "Қосу"
                            "uk" -> "Додати"
                            "de" -> "Hinzufügen"
                            "pl" -> "Dodaj"
                            else -> "Add"
                        }
                    )
                }
            }
        )
    }
}
