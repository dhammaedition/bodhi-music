package com.meth.music.ui.spicy.canvas

import android.graphics.Bitmap
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A full-screen composable that renders the rotating-circles dynamic background.
 * Place this behind all other content using a Box/Stack layout.
 *
 * @param coverArtBitmap The album cover art to derive the background from.
 * @param blurIntensity Background blur intensity 0–100 (default 60).
 * @param animate When false the per-frame rotation loop is suspended, so the
 *   background stops waking the CPU/GPU while it is not visible (e.g. the now
 *   playing sheet is collapsed to the mini player).
 */
@Composable
fun DynamicBackgroundView(
    coverArtBitmap: Bitmap?,
    modifier: Modifier = Modifier,
    blurIntensity: Int = 60,
    animate: Boolean = true,
    sourceId: String? = null,
) {
    val bgRenderer = remember { DynamicBackgroundRenderer() }
    
    // Use a state to trigger a redraw once setImage is done
    var textureUpdateTrigger by remember { mutableIntStateOf(0) }

    var rotationAngle by remember { mutableFloatStateOf(0f) }

    val transitionProgress = remember { Animatable(1.0f) }
    val animateNow by rememberUpdatedState(animate)
    
    // Prepare the blurred texture when the cover art changes. Only the blur runs off the main
    // thread; the crossfade must run on the composition's frame clock or it stalls at 0 and the
    // cover stays invisible. The first cover snaps in, so it is visible even while paused.
    LaunchedEffect(coverArtBitmap, blurIntensity, sourceId) {
        val bmp = coverArtBitmap ?: return@LaunchedEffect
        val id = sourceId ?: "${System.identityHashCode(bmp)}_blur$blurIntensity"
        val hadTexture = bgRenderer.hasTexture()
        val changed = withContext(Dispatchers.Default) {
            bgRenderer.setImage(bmp, id, blurIntensity)
        }
        if (!changed) return@LaunchedEffect
        if (!hadTexture || !animateNow) {
            transitionProgress.snapTo(1.0f)
        } else {
            transitionProgress.snapTo(0.0f)
            transitionProgress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(1000, easing = LinearEasing),
            )
        }
        textureUpdateTrigger++
    }

    DisposableEffect(Unit) {
        onDispose { bgRenderer.release() }
    }

    // Continuous animation loop for smooth, non-periodic rotation. Gated on
    // [animate] so a collapsed/hidden background doesn't burn battery redrawing
    // every frame, and driven by the real frame delta so the rotation runs at a
    // constant ROTATION_SPEED rad/s regardless of the panel's refresh rate.
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var lastFrameNanos = 0L
        // Low-end: move the cover over at 30 fps. The angle advances by the real elapsed time, so
        // the drift is the same, just redrawn on fewer frames.
        val minGapNanos = com.meth.music.ui.spicy.SpicyPerf.frameGapNanos()
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (!bgRenderer.hasTexture()) return@withFrameNanos
                if (lastFrameNanos == 0L || frameTimeNanos - lastFrameNanos >= minGapNanos) {
                    if (lastFrameNanos != 0L) {
                        val deltaSeconds = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
                        rotationAngle += deltaSeconds * DynamicBackgroundRenderer.ROTATION_SPEED
                    }
                    lastFrameNanos = frameTimeNanos
                }
            }
        }
    }

    // The redraw is triggered by both rotationAngle and textureUpdateTrigger
    Canvas(modifier = modifier.fillMaxSize()) {
        val trigger = textureUpdateTrigger // Observe trigger
        val progress = transitionProgress.value // Observe progress
        if (bgRenderer.hasTexture()) {
            drawIntoCanvas { canvas ->
                bgRenderer.draw(canvas.nativeCanvas, size.width, size.height, rotationAngle, progress)
            }
        }
    }
}
