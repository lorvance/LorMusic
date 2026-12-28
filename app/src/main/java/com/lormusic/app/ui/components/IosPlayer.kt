package com.lormusic.app.ui.components

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Apple Music-style progress/volume bar: no thumb, expands on drag, relative movement.
 * Guarded against zero-width division, NaN, and Android AudioManager SecurityException.
 */
@Composable
private fun IosBar(
    fraction: Float,
    color: Color,
    onDrag: (Float) -> Unit,
    onDragFinished: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeFraction = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(safeFraction) }
    val current by rememberUpdatedState(safeFraction)
    val drag by rememberUpdatedState(onDrag)
    val finish by rememberUpdatedState(onDragFinished)
    val thickness by animateDpAsState(
        targetValue = if (dragging) 13.dp else 7.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "iosBarThickness"
    )
    val inset by animateDpAsState(
        targetValue = if (dragging) 0.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "iosBarInset"
    )
    Box(
        modifier = modifier
            .height(28.dp)
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragFraction = current
                                dragging = true
                            },
                            onDragEnd = {
                                dragging = false
                                finish()
                            },
                            onDragCancel = {
                                dragging = false
                                finish()
                            },
                            onHorizontalDrag = { change, amount ->
                                val w = size.width
                                if (w <= 0) return@detectHorizontalDragGestures
                                change.consume()
                                val next = (dragFraction + amount / w.toFloat())
                                if (next.isFinite()) {
                                    dragFraction = next.coerceIn(0f, 1f)
                                    drag(dragFraction)
                                }
                            }
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = inset.coerceAtLeast(0.dp))
                .height(thickness.coerceAtLeast(1.dp))
        ) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color.copy(alpha = 0.22f), cornerRadius = radius)
            val track = Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius))
            }
            val fillW = (size.width * safeFraction).coerceIn(0f, size.width)
            clipPath(track) {
                drawRect(
                    color.copy(alpha = if (dragging) 1f else 0.82f),
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height)
                )
            }
        }
    }
}

@Composable
fun IosProgressSlider(
    value: Float,
    max: Float,
    color: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    enabled: Boolean = true
) {
    val safeMax = if (max.isFinite() && max > 0f) max else 1f
    val safeVal = if (value.isFinite()) value.coerceIn(0f, safeMax) else 0f
    IosBar(
        fraction = safeVal / safeMax,
        color = color,
        onDrag = { onValueChange((it * safeMax).coerceIn(0f, safeMax)) },
        onDragFinished = onValueChangeFinished,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun IosVolumeSlider(
    color: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audio = remember(context) {
        runCatching { context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    } ?: return
    val max = remember(audio) {
        runCatching { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(15).coerceAtLeast(1)
    }
    var fraction by remember {
        mutableStateOf(
            runCatching { audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat() }
                .getOrDefault(0.5f)
                .coerceIn(0f, 1f)
        )
    }
    var lastAppliedVol by remember {
        mutableIntStateOf(runCatching { audio.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(-1))
    }
    var held by remember { mutableStateOf(false) }

    LaunchedEffect(audio, max) {
        while (true) {
            delay(500)
            if (!held) {
                val cur = runCatching { audio.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrNull()
                if (cur != null) {
                    lastAppliedVol = cur
                    fraction = (cur / max.toFloat()).coerceIn(0f, 1f)
                }
            }
        }
    }

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeDown,
            contentDescription = null,
            tint = color.copy(alpha = 0.62f),
            modifier = Modifier.size(18.dp)
        )
        IosBar(
            fraction = fraction,
            color = color,
            onDrag = { f ->
                held = true
                val clamped = if (f.isFinite()) f.coerceIn(0f, 1f) else fraction
                fraction = clamped
                val targetVol = (clamped * max + 0.5f).toInt().coerceIn(0, max)
                if (targetVol != lastAppliedVol) {
                    lastAppliedVol = targetVol
                    runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0) }
                }
            },
            onDragFinished = { held = false },
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = null,
            tint = color.copy(alpha = 0.62f),
            modifier = Modifier.size(18.dp)
        )
    }
}
