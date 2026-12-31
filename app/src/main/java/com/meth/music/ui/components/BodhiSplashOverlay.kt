package com.meth.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meth.music.R
import kotlinx.coroutines.delay

/**
 * Brief, serene launch overlay for BODHI MUSIC with the Bodhi leaf emblem,
 * wordmark, and "Made With Heart in India" tagline. Respects reduced motion.
 */
@Composable
fun BodhiSplashOverlay(
    visible: Boolean,
    reduceMotion: Boolean,
    onFinished: () -> Unit,
) {
    val scale = remember { Animatable(if (reduceMotion) 1f else 0.90f) }
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion) {
            delay(450L)
        } else {
            alpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            scale.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            delay(520L)
        }
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(if (reduceMotion) 0 else 360, easing = FastOutSlowInEasing)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1A1610),
                            Color(0xFF0A0A0D),
                            Color(0xFF040406),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer {
                    this.alpha = alpha.value
                    this.scaleX = scale.value
                    this.scaleY = scale.value
                },
            ) {
                Image(
                    painter = painterResource(R.drawable.meth_welcome_mark),
                    contentDescription = "BODHI MUSIC",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(116.dp),
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "BODHI MUSIC",
                    style = TextStyle(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = Color.White,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Made With Heart in India",
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.7.sp,
                        color = Color(0xFFE5C158),
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Dhamma Edition · by Arisu",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 1.1.sp,
                        color = Color.White.copy(alpha = 0.45f),
                    ),
                )
            }
        }
    }
}
