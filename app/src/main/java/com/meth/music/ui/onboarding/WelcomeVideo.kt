package com.meth.music.ui.onboarding

import android.net.Uri
import android.view.TextureView
import androidx.annotation.RawRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.roundToInt

/**
 * A short silent welcome clip. Its own small player, never the
 * music player: no sound, no audio focus, nothing in the notification. Paused while the app is in
 * the background, released when the welcome goes.
 */
@Composable
internal fun rememberWelcomeVideo(@RawRes clip: Int, onFinished: () -> Unit): ExoPlayer {
    val context = LocalContext.current
    val finish by rememberUpdatedState(onFinished)
    val player = remember(clip) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse("android.resource://${context.packageName}/$clip")))
            volume = 0f
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player, lifecycle) {
        var failed = false
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) finish()
            }

            override fun onPlayerError(error: PlaybackException) {
                failed = true
                finish()
            }
        }
        player.addListener(listener)
        player.prepare()
        // Composed while already resumed (a rotation, or returning to the screen): no ON_RESUME
        // event will arrive, so start here instead of leaving the poster still forever.
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) player.play()
        val watcher = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> player.pause()
                Lifecycle.Event.ON_RESUME ->
                    if (!failed && player.playerError == null && player.playbackState != Player.STATE_ENDED) player.play()
                else -> Unit
            }
        }
        lifecycle.addObserver(watcher)
        onDispose {
            lifecycle.removeObserver(watcher)
            player.removeListener(listener)
            player.release()
        }
    }
    return player
}

/**
 * Draws [player] so it covers the whole box (like CSS `object-fit: cover`), cut at the sides or the
 * foot, keeping the middle of the clip in view.
 * Hidden until the first frame is drawn, then faded in, so there is never a black flash.
 */
@Composable
internal fun VideoCover(
    player: ExoPlayer,
    aspect: Float,
    modifier: Modifier = Modifier,
) {
    var shown by remember(player) { mutableStateOf(false) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                if (!shown) shown = true
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(400), label = "videoIn")
    Box(modifier.clipToBounds()) {
        AndroidView(
            factory = { context ->
                TextureView(context).also {
                    it.isOpaque = false
                    player.setVideoTextureView(it)
                }
            },
            onRelease = { player.clearVideoTextureView(it) },
            modifier = Modifier
                .cover(aspect)
                .graphicsLayer { this.alpha = alpha },
        )
    }
}

private fun Modifier.cover(aspect: Float) = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    var videoWidth = width
    var videoHeight = (width / aspect).roundToInt()
    if (videoHeight < height) {
        videoHeight = height
        videoWidth = (height * aspect).roundToInt()
    }
    val placeable = measurable.measure(Constraints.fixed(videoWidth, videoHeight))
    layout(width, height) {
        placeable.place((width - videoWidth) / 2, (height - videoHeight) / 2)
    }
}
