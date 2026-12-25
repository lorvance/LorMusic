package com.lormusic.app.service

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal var autoMixActive by mutableStateOf(false)
    private set

internal fun autoMixPreferences(context: Context) = context.getSharedPreferences("auto_mix", Context.MODE_PRIVATE)

/** Keeps the media session on the primary player. A second decoder is used only during overlap. */
@OptIn(UnstableApi::class)
internal class AutoMixEngine(private val context: Context, private val primary: ExoPlayer) : Player.Listener {
    private val handler = Handler(primary.applicationLooper)
    private val prefs = autoMixPreferences(context)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = reset()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = reset()
    }
    private val analysisScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val analyzer = TrackAnalyzer(context)
    private val serverClient = ServerAutoMixClient(context)
    private var analysis: Job? = null
    private var analyzedPair: Pair<android.net.Uri, android.net.Uri>? = null
    private var edges: Pair<TrackEdge?, TrackEdge?>? = null
    private var serverPlan: ServerMixPlan? = null
    private var transitionAttempted = false
    private var incoming: ExoPlayer? = null
    private var index = C.INDEX_UNSET
    private var start = 0L
    private var baseVolume = 1f
    private var levelMatch = 1.0
    private var handoff = false
    private val tick = object : Runnable {
        override fun run() {
            runCatching { update() }.onFailure { reset() }
            handler.postDelayed(this, if (autoMixActive) 35 else 180)
        }
    }

    init {
        primary.addListener(this)
        audioManager?.registerAudioDeviceCallback(devices, handler)
        handler.post(tick)
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (handoff) {
            if (!primary.playWhenReady || events.containsAny(Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED, Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)) reset()
            return
        }
        if (events.containsAny(
                Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_PLAYBACK_PARAMETERS_CHANGED
            )) {
            transitionAttempted = false
            cancelAnalysis()
            reset()
        } else if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && !primary.isPlaying) reset()
    }

    private fun update() {
        if (handoff) {
            if (!prefs.getBoolean("enabled", false) || !primary.playWhenReady || ExternalPlaybackSession.active) reset()
            return
        }
        val duration = primary.duration
        val next = primary.nextMediaItemIndex
        if (!prefs.getBoolean("enabled", false) || ExternalPlaybackSession.active || !primary.isPlaying ||
            primary.repeatMode == Player.REPEAT_MODE_ONE || primary.playbackParameters.speed != 1f ||
            duration < 8000 || next == C.INDEX_UNSET || next == primary.currentMediaItemIndex ||
            primary.volume == 0f && !autoMixActive) {
            cancelAnalysis()
            reset()
            return
        }
        val remaining = duration - primary.currentPosition
        val currentUri = primary.currentMediaItem?.localConfiguration?.uri
        val nextUri = primary.getMediaItemAt(next).localConfiguration?.uri
        if (remaining in 0..32_000 && currentUri != null && nextUri != null && analyzedPair != (currentUri to nextUri)) {
            cancelAnalysis()
            analyzedPair = currentUri to nextUri
            analysis = analysisScope.launch {
                val plan = serverClient.requestPlan(currentUri, nextUri, duration, 0L)
                serverPlan = plan
                if (plan == null) {
                    edges = analyzer.measure(currentUri, true) to analyzer.measure(nextUri, false)
                }
            }
        }
        val activePlan = serverPlan
        val effectiveDuration = (duration - (activePlan?.tailTrimMs ?: 0L)).coerceAtLeast(duration / 2)
        val effectiveRemaining = effectiveDuration - primary.currentPosition
        val rawOverlap = activePlan?.overlapMs ?: planOverlap(duration, edges)
        val overlap = rawOverlap.coerceIn(5000L, (duration / 3).coerceAtLeast(5000L).coerceAtMost(10_500L))
        if (effectiveRemaining > overlap + 4000 || effectiveRemaining < 0) {
            reset()
            return
        }
        if (incoming == null && transitionAttempted) return
        val secondary = incoming ?: run {
            transitionAttempted = true
            index = next
            SharedPlayerHolder.newPlayer(context, false).also {
                incoming = it
                it.volume = 0f
                it.setMediaItem(primary.getMediaItemAt(next))
                val cue = activePlan?.cueMs ?: 0L
                if (cue > 0L) it.seekTo(cue)
                val spd = activePlan?.speed ?: 1f
                if (spd != 1f) it.playbackParameters = androidx.media3.common.PlaybackParameters(spd)
                it.prepare()
            }
        }
        if (next != index || secondary.playerError != null) {
            reset()
            return
        }
        if (!autoMixActive) {
            if (effectiveRemaining !in 550..overlap || secondary.playbackState != Player.STATE_READY) return
            baseVolume = primary.volume
            levelMatch = activePlan?.levelMatch ?: run {
                val outgoingRms = edges?.first?.rms
                val incomingRms = edges?.second?.rms
                if (outgoingRms != null && incomingRms != null && outgoingRms > .005 && incomingRms > .005) {
                    (outgoingRms / incomingRms).coerceIn(.70, 1.35)
                } else 1.0
            }
            start = primary.currentPosition
            autoMixActive = true
            secondary.play()
        }
        if (!secondary.isPlaying) {
            if (effectiveRemaining < 240) reset()
            return
        }
        val fraction = ((primary.currentPosition - start).toDouble() / (effectiveDuration - start - 220).coerceAtLeast(1)).coerceIn(0.0, 1.0)
        // Smooth S-curve equal-power crossfade without midpoint loudness dip or handoff jump.
        val smooth = fraction * fraction * (3.0 - 2.0 * fraction)
        val angle = smooth * PI / 2.0
        val fadeOut = cos(angle)
        val gainMatch = levelMatch + (1.0 - levelMatch) * smooth
        val fadeIn = sin(angle) * gainMatch
        val energy = kotlin.math.sqrt(fadeOut * fadeOut + fadeIn * fadeIn).coerceAtLeast(1.0)
        primary.volume = (baseVolume * fadeOut / energy).toFloat().coerceIn(0f, baseVolume)
        secondary.volume = (baseVolume * fadeIn / energy).toFloat().coerceIn(0f, baseVolume)
        if (fraction >= 1.0) {
            val target = secondary.currentPosition
            handoff = true
            try {
                // Keep primary silent until seek completes, then swap atomically in handoffTick.
                primary.volume = 0f
                primary.seekTo(next, target)
                handler.postDelayed(handoffTick, 25)
            } catch (error: RuntimeException) {
                reset()
            }
        }
    }

    private val handoffTick = object : Runnable {
        private var attempts = 0
        override fun run() {
            if (!handoff) { attempts = 0; return }
            if (!primary.playWhenReady || primary.currentMediaItemIndex != index || primary.isPlaying || ++attempts >= 30) {
                attempts = 0
                transitionAttempted = false
                // Atomic volume swap to prevent double-loudness spike or sudden jump
                incoming?.volume = 0f
                primary.volume = baseVolume
                cancelAnalysis()
                reset()
            } else handler.postDelayed(this, 25)
        }
    }

    private fun reset() {
        handler.removeCallbacks(handoffTick)
        handoff = false
        incoming?.release()
        incoming = null
        index = C.INDEX_UNSET
        if (autoMixActive) primary.volume = baseVolume
        autoMixActive = false
    }

    private fun cancelAnalysis() {
        analysis?.cancel()
        analysis = null
        analyzedPair = null
        edges = null
        serverPlan = null
    }

    fun close() {
        analysisScope.cancel()
        handler.removeCallbacks(tick)
        primary.removeListener(this)
        audioManager?.unregisterAudioDeviceCallback(devices)
        reset()
    }
}
