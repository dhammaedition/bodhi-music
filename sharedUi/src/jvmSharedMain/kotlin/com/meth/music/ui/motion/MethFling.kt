package com.meth.music.ui.motion

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.runtime.Composable

/**
 * METH: the fling physics every scroll surface uses. Android runs Flinger's iOS-style physics;
 * the desktop keeps Compose's default.
 */
@Composable
expect fun methFlingBehavior(): FlingBehavior
