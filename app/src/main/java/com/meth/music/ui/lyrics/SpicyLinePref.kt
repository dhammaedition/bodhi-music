package com.meth.music.ui.lyrics

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * "Spicy": the ported canvas renderer instead of the app's own lyric lines. One switch for every
 * surface that draws lyrics (Classic page and Immersive panel), kept as Compose state so a toggle in
 * one place is seen by the other at once, and persisted so it survives a restart.
 */
object SpicyLinePref {
    private const val KEY = "spicy_lyrics"

    private var state = mutableStateOf(true)

    /** Whether the canvas renderer is on. Read in a composable: it recomposes when it changes. */
    val on: Boolean by state

    /** The same state, for callers that read it in their own composition scope. */
    val onState: State<Boolean> get() = state

    /** Called once at start with the app context; the stored value wins. */
    fun init(context: Context) {
        // Set through the same state object, never a new one: a composable that read [on] is
        // subscribed to this instance, and replacing it would leave that reader stale (the switch
        // looked dead until something else recomposed).
        state.value = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE).getBoolean(KEY, true)
    }

    fun set(context: Context, on: Boolean) {
        state.value = on
        context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }
}
