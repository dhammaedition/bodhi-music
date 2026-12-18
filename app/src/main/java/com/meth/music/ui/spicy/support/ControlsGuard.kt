package com.meth.music.ui.spicy.support

import androidx.compose.ui.Modifier

/**
 * The reference guards the player's controls while its lyrics are being read. The host app has its
 * own chrome policy, so this is a no-op kept only so the ported view compiles unchanged.
 */
fun Modifier.keepsControlsHidden(tapsOnly: Boolean = false, hit: (androidx.compose.ui.geometry.Offset) -> Boolean = { true }): Modifier = this
