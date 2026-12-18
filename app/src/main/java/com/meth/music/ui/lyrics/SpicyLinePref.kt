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
    private var viewState = mutableStateOf(false)

    /** Whether the canvas renderer is on. Read in a composable: it recomposes when it changes. */
    val on: Boolean by state

    /** The same state, for callers that read it in their own composition scope. */
    val onState: State<Boolean> get() = state

    /** Whether the player's lyric page is showing the Spicy canvas instead of the classic panel. */
    val viewOn: Boolean by viewState

    /** The same view state, read in the caller's composition scope. */
    val viewOnState: State<Boolean> get() = viewState

    /** Called once at start with the app context; the stored value wins. */
    fun init(context: Context) {
        // Set through the same state object, never a new one: a composable that read [on] is
        // subscribed to this instance, and replacing it would leave that reader stale (the switch
        // looked dead until something else recomposed).
        state.value = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE).getBoolean(KEY, true)
    }

    fun set(context: Context, on: Boolean) {
        state.value = on
        if (!on) viewState.value = false
        context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }

    /** Switches the player's lyric page to the Spicy canvas (or back to the classic panel). */
    fun setView(context: Context, on: Boolean) {
        val next = on && state.value
        com.meth.music.data.TrackLog.i("Spicy", "setView on=$on master=${state.value} old=${viewState.value} next=$next")
        println("SpicyDbg setView on=$on master=${state.value} old=${viewState.value} next=$next")
        viewState.value = next
    }
}
