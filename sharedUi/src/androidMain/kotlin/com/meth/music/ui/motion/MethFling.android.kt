package com.meth.music.ui.motion

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.runtime.Composable
import io.iamjosephmj.flinger.behaviours.FlingPresets

@Composable
actual fun methFlingBehavior(): FlingBehavior = FlingPresets.iOSStyle()
