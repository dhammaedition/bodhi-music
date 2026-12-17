package com.meth.music.ui.spicy.network.data.spotify

/**
 * The reference paces scroll timing from Spotify's audio analysis. The host app hands the renderer
 * its own clock, so this stays a type placeholder (never populated, so [progress] is always null).
 */
class StaticPace private constructor() {
    /** 0..1 through the song, or null: the renderer falls back to the plain elapsed fraction. */
    fun progress(ms: Long): Float? = null

    companion object { val NONE: StaticPace? = null }
}
