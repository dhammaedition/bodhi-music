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
    /** In [AppSettings]' own file so an export/restore carries it, with a prefix no other key uses. */
    private const val PREF = "bitchord_settings"
    private const val KEY = "spicy_lyrics"
    private const val KEY_VIEW = "spicy_lyrics_view"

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
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        state.value = p.getBoolean(KEY, true)
        viewState.value = state.value && p.getBoolean(KEY_VIEW, false)
    }

    fun set(context: Context, on: Boolean) {
        state.value = on
        if (!on) viewState.value = false
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY, on)
            .putBoolean(KEY_VIEW, viewState.value)
            .apply()
    }

    /** Switches the player's lyric page to the Spicy canvas (or back to the classic panel). */
    fun setView(context: Context, on: Boolean) {
        viewState.value = on && state.value
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_VIEW, viewState.value)
            .apply()
    }
}
