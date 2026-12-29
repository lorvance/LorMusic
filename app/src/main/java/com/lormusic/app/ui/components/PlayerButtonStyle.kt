package com.lormusic.app.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class PlayPauseStyle(val id: String) {
    WAVY("wavy"),
    CLASSIC("classic"),
    IOS("ios");

    companion object {
        fun fromId(id: String?): PlayPauseStyle = entries.firstOrNull { it.id == id } ?: IOS
    }
}

object PlayerButtonStyleStore {
    private const val PREFS = "player_button_style_v1"
    private const val KEY_IOS = "use_ios_buttons"
    private const val KEY_PLAY_STYLE = "play_pause_style_v1101"
    private var loaded = false

    var useIosButtons by mutableStateOf(true)
        private set

    var playPauseStyle by mutableStateOf(PlayPauseStyle.IOS)
        private set

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        useIosButtons = p.getBoolean(KEY_IOS, true)
        playPauseStyle = PlayPauseStyle.fromId(p.getString(KEY_PLAY_STYLE, PlayPauseStyle.IOS.id))
    }

    fun setUseIosButtons(context: Context, ios: Boolean) {
        loaded = true
        useIosButtons = ios
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IOS, ios)
            .apply()
    }

    fun setPlayPauseStyle(context: Context, style: PlayPauseStyle) {
        loaded = true
        playPauseStyle = style
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PLAY_STYLE, style.id)
            .apply()
    }
}

@Composable
fun IosSkipPreviousIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val triH = h * 0.56f
        val halfH = triH / 2f
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun drawLeftTri(tipX: Float, baseX: Float) {
            val p = Path().apply {
                moveTo(tipX, cy)
                lineTo(baseX, cy - halfH)
                lineTo(baseX, cy + halfH)
                close()
            }
            drawPath(p, color = tint, style = Fill)
            drawPath(p, color = tint, style = stroke)
        }
        drawLeftTri(w * 0.10f, w * 0.50f)
        drawLeftTri(w * 0.48f, w * 0.88f)
    }
}

@Composable
fun IosSkipNextIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val triH = h * 0.56f
        val halfH = triH / 2f
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun drawRightTri(baseX: Float, tipX: Float) {
            val p = Path().apply {
                moveTo(tipX, cy)
                lineTo(baseX, cy - halfH)
                lineTo(baseX, cy + halfH)
                close()
            }
            drawPath(p, color = tint, style = Fill)
            drawPath(p, color = tint, style = stroke)
        }
        drawRightTri(w * 0.12f, w * 0.52f)
        drawRightTri(w * 0.50f, w * 0.90f)
    }
}

@Composable
fun PlaybackSkipPrevIcon(
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    if (PlayerButtonStyleStore.useIosButtons) {
        IosSkipPreviousIcon(tint = tint, modifier = modifier)
    } else {
        Icon(
            imageVector = Icons.Filled.SkipPrevious,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

@Composable
fun PlaybackSkipNextIcon(
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    if (PlayerButtonStyleStore.useIosButtons) {
        IosSkipNextIcon(tint = tint, modifier = modifier)
    } else {
        Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

@Composable
fun PlayerButtonStylePreviewCard(
    label: String,
    isIos: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isIos) {
                        IosSkipPreviousIcon(tint = colors.onSurface, modifier = Modifier.size(22.dp))
                    } else {
                        Icon(Icons.Filled.SkipPrevious, null, tint = colors.onSurface, modifier = Modifier.size(24.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.primary,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Pause, null, tint = colors.onPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                    if (isIos) {
                        IosSkipNextIcon(tint = colors.onSurface, modifier = Modifier.size(22.dp))
                    } else {
                        Icon(Icons.Filled.SkipNext, null, tint = colors.onSurface, modifier = Modifier.size(24.dp))
                    }
                }
            }
            RadioButton(
                selected = selected,
                onClick = null,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
fun PlayPauseStylePreviewCard(
    label: String,
    style: PlayPauseStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WavyPlayPauseButton(
                        isPlaying = false,
                        onClick = onClick,
                        size = 40.dp,
                        containerColor = colors.onSurface,
                        contentColor = colors.surface,
                        styleOverride = style
                    )
                    WavyPlayPauseButton(
                        isPlaying = true,
                        onClick = onClick,
                        size = 40.dp,
                        containerColor = colors.onSurface,
                        contentColor = colors.surface,
                        styleOverride = style
                    )
                }
            }
            RadioButton(
                selected = selected,
                onClick = null,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}
