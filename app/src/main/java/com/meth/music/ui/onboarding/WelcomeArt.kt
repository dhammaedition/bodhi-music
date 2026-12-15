package com.meth.music.ui.onboarding

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.meth.music.R

internal val WelcomeSmooth = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
internal val WelcomeSpring = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

@Composable
internal fun LogoMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.meth_welcome_mark),
        contentDescription = null,
        modifier = modifier,
    )
}

internal fun View.welcomeTick(success: Boolean = false) {
    val kind = when {
        !success -> HapticFeedbackConstants.KEYBOARD_TAP
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
        else -> HapticFeedbackConstants.LONG_PRESS
    }
    performHapticFeedback(kind)
}
