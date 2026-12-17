package com.meth.music.ui.motion

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.runtime.Composable

@Composable
actual fun methFlingBehavior(): FlingBehavior = ScrollableDefaults.flingBehavior()
