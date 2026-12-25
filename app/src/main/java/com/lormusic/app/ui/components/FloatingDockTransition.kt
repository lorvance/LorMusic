@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.lormusic.app.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalDockSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalDockVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * 1:1 port of BitChord's FloatingTabBarScrollConnection (onPreScroll, 50dp threshold, direction reset).
 */
class FloatingDockScrollConnection(
    private val scrollThresholdPx: Float,
    var enabled: Boolean = true
) : NestedScrollConnection {
    var isInline by mutableStateOf(false)
        private set

    private var accumulatedScroll = 0f

    fun expand() {
        isInline = false
        accumulatedScroll = 0f
    }

    fun inline() {
        isInline = true
        accumulatedScroll = 0f
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (!enabled || source != NestedScrollSource.UserInput) return Offset.Zero
        val scrollDelta = available.y
        if ((accumulatedScroll > 0f && scrollDelta < 0f) || (accumulatedScroll < 0f && scrollDelta > 0f)) {
            accumulatedScroll = 0f
        }
        accumulatedScroll += scrollDelta
        if (accumulatedScroll <= -scrollThresholdPx && !isInline) {
            isInline = true
            accumulatedScroll = 0f
        } else if (accumulatedScroll >= scrollThresholdPx && isInline) {
            isInline = false
            accumulatedScroll = 0f
        }
        return Offset.Zero
    }
}

@Composable
fun rememberFloatingDockScrollConnection(
    enabled: Boolean,
    scrollThreshold: Dp = 50.dp
): FloatingDockScrollConnection {
    val thresholdPx = with(LocalDensity.current) { scrollThreshold.toPx() }
    val conn = remember(thresholdPx) { FloatingDockScrollConnection(thresholdPx, enabled) }
    conn.enabled = enabled
    if (!enabled && conn.isInline) conn.expand()
    return conn
}

@Composable
fun Modifier.dockSharedElement(
    key: String,
    zIndexInOverlay: Float = 0f
): Modifier {
    val shared = LocalDockSharedScope.current ?: return this
    val vis = LocalDockVisibilityScope.current ?: return this
    return with(shared) {
        this@dockSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = vis,
            zIndexInOverlay = zIndexInOverlay
        )
    }
}

@Composable
fun Modifier.dockSkipLookahead(): Modifier {
    val shared = LocalDockSharedScope.current ?: return this
    return with(shared) { this@dockSkipLookahead.skipToLookaheadSize() }
}

/**
 * 1:1 port of BitChord's FloatingTabBar animateEnterExitTab:
 * 150ms keyframes alpha + 12dp BlurEffect dissolve for non-active tabs during collapse/expand.
 */
@Composable
fun Modifier.dockAnimateEnterExitTab(): Modifier {
    val vis = LocalDockVisibilityScope.current ?: return this
    return with(vis) {
        val enterStartFraction = 0.5f
        val enterEndFraction = 0.8f
        val durationMs = 150

        val animatedAlpha by transition.animateFloat(
            transitionSpec = {
                keyframes {
                    durationMillis = durationMs
                    if (targetState == EnterExitState.Visible) {
                        0f atFraction enterStartFraction using FastOutSlowInEasing
                        1f atFraction enterEndFraction
                    }
                }
            },
            label = "dockTabAlpha"
        ) { targetState ->
            when (targetState) {
                EnterExitState.Visible -> 1f
                else -> 0f
            }
        }

        val blurRadius = with(LocalDensity.current) { 12.dp.toPx() }
        val animatedBlur by transition.animateFloat(
            transitionSpec = {
                keyframes {
                    durationMillis = durationMs
                    if (targetState == EnterExitState.Visible) {
                        blurRadius atFraction enterStartFraction using FastOutSlowInEasing
                        0f atFraction enterEndFraction
                    }
                }
            },
            label = "dockTabBlur"
        ) { targetState ->
            when (targetState) {
                EnterExitState.Visible -> 0f
                else -> blurRadius
            }
        }

        this@dockAnimateEnterExitTab.graphicsLayer {
            alpha = animatedAlpha
            renderEffect = if (animatedBlur > 0f) BlurEffect(animatedBlur, animatedBlur) else null
        }
    }
}
