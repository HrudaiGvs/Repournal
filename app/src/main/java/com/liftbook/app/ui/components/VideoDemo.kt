package com.liftbook.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.liftbook.app.data.EXERCISE_VIDEOS
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

private enum class VState { LOADING, READY, PLAYING, FAILED }

/**
 * In-app form video. Uses YouTube's official embedded (IFrame) player with all of YouTube's own
 * controls, suggestions and annotations switched off, and a slim control bar of our own underneath.
 * Each exercise has a few candidate videos; if one can't be embedded, the next one is tried.
 */
@Composable
fun VideoDemo(exerciseId: String, modifier: Modifier = Modifier) {
    val candidates = remember(exerciseId) { EXERCISE_VIDEOS[exerciseId].orEmpty() }
    val cs = MaterialTheme.colorScheme
    if (candidates.isEmpty()) {
        Text("No video", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = modifier)
        return
    }

    var index by remember(exerciseId) { mutableIntStateOf(0) }
    var attempt by remember(exerciseId) { mutableIntStateOf(0) }
    var state by remember(exerciseId) { mutableStateOf(VState.LOADING) }
    var muted by remember { mutableStateOf(true) }
    var slow by remember { mutableStateOf(false) }
    val player = remember { arrayOfNulls<YouTubePlayer>(1) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    fun load(i: Int, autoplay: Boolean = true) {
        val p = player[0] ?: return
        state = VState.LOADING
        if (autoplay) p.loadVideo(candidates[i], 0f) else p.cueVideo(candidates[i], 0f)
    }

    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)).background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            // Creating the YouTube WebView is heavy; wait until the page has finished sliding in so the transition stays smooth.
            var ready by remember { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(Motion.PUSH + 80L); ready = true }
            // If the player never gets going (offline, WebView missing), stop spinning and offer "Try again".
            androidx.compose.runtime.LaunchedEffect(state, attempt, index) {
                if (state == VState.LOADING) {
                    kotlinx.coroutines.delay(20_000)
                    if (state == VState.LOADING) state = VState.FAILED
                }
            }
            // Keyed so a new exercise or a retry always gets a fresh player instead of a released one.
            androidx.compose.runtime.key(exerciseId, attempt) {
            val view = remember { arrayOfNulls<YouTubePlayerView>(1) }
            if (ready) AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    YouTubePlayerView(ctx).apply {
                        enableAutomaticInitialization = false
                        lifecycle.addObserver(this)
                        val options = IFramePlayerOptions.Builder(ctx)
                            .controls(0)        // no YouTube control bar
                            .rel(0)             // no "more videos" at the end
                            .ivLoadPolicy(3)    // no annotations
                            .ccLoadPolicy(0)
                            .fullscreen(0)
                            .autoplay(1)
                            .mute(1)
                            .build()
                        initialize(object : AbstractYouTubePlayerListener() {
                            override fun onReady(youTubePlayer: YouTubePlayer) {
                                player[0] = youTubePlayer
                                youTubePlayer.mute()
                                youTubePlayer.loadVideo(candidates[index], 0f)
                            }

                            override fun onStateChange(youTubePlayer: YouTubePlayer, state0: PlayerConstants.PlayerState) {
                                when (state0) {
                                    PlayerConstants.PlayerState.PLAYING -> state = VState.PLAYING
                                    PlayerConstants.PlayerState.PAUSED, PlayerConstants.PlayerState.VIDEO_CUED -> state = VState.READY
                                    // Loop the demo.
                                    PlayerConstants.PlayerState.ENDED -> { youTubePlayer.seekTo(0f); youTubePlayer.play() }
                                    else -> Unit
                                }
                            }

                            override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                                // Not embeddable / removed: fall through to the next candidate.
                                if (index < candidates.lastIndex) { index++; youTubePlayer.loadVideo(candidates[index], 0f) }
                                else state = VState.FAILED
                            }
                        }, true, options)
                        view[0] = this
                    }
                },
            )
            DisposableEffect(Unit) {
                onDispose { view[0]?.let { lifecycle.removeObserver(it); it.release() }; player[0] = null }
            }
            }
            when (state) {
                VState.LOADING -> CircularProgressIndicator(color = cs.primary, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
                VState.FAILED -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Video unavailable", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        index = 0
                        if (player[0] != null) load(0) else { state = VState.LOADING; attempt++ }
                    }) { Text("Try again") }
                }
                else -> Unit
            }
        }

        // Minimal controls under the video (YouTube's own player is never covered).
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tint = cs.onSurfaceVariant
            IconButton(onClick = { val p = player[0] ?: return@IconButton; if (state == VState.PLAYING) p.pause() else p.play() }) {
                Icon(if (state == VState.PLAYING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (state == VState.PLAYING) "Pause" else "Play", tint = cs.onSurface)
            }
            IconButton(onClick = {
                val p = player[0] ?: return@IconButton
                muted = !muted; if (muted) p.mute() else p.unMute()
            }) { Icon(if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, if (muted) "Unmute" else "Mute", tint = tint) }
            IconButton(onClick = {
                val p = player[0] ?: return@IconButton
                slow = !slow
                p.setPlaybackRate(if (slow) PlayerConstants.PlaybackRate.RATE_0_5 else PlayerConstants.PlaybackRate.RATE_1)
            }) { Text(if (slow) "0.5×" else "1×", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (slow) cs.primary else tint) }
            if (candidates.size > 1) {
                IconButton(onClick = { index = (index + 1) % candidates.size; load(index) }) { Icon(Icons.Rounded.SkipNext, "Another video", tint = tint) }
            }
        }
    }
}

