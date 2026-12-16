package com.meth.music.playback

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks the listener reverted to YouTube's own upload, kept that way. Persisted, because the queue
 * is restored from disk after process death and the automatic upgrade would otherwise undo it.
 *
 * [Song.toMediaItem] reads this wherever a queue entry is built. Only "Upgrade quality" in the
 * player menu clears an entry (`ACTION_UPGRADE_QUALITY` in
 * [PlaybackService][com.meth.music.playback.PlaybackService]).
 */
object OriginalVersion {

    private lateinit var prefs: SharedPreferences

    private val _pinned = MutableStateFlow<Set<String>>(emptySet())

    /** Which tracks are pinned, for a menu that has to offer the right row. */
    val pinned: StateFlow<Set<String>> = _pinned.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Stored as one newline-joined string rather than as a string set,
        // because the order is what the cap below evicts by and a set of
        // strings comes back from SharedPreferences in no particular order.
        _pinned.value = prefs.getString(KEY_PINNED, null)
            ?.split('\n')
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    fun isPinned(videoId: String?): Boolean = videoId != null && videoId in _pinned.value

    /** Keeps [videoId] on YouTube's own upload for every play from here on. */
    fun pin(videoId: String) {
        if (videoId.isBlank() || isPinned(videoId)) return
        var next = _pinned.value + videoId
        // Oldest first, because the newest entry is the one the listener just
        // made. A cap at all is only about not carrying a list that grows for
        // the life of the install; at this size it is not a limit anyone
        // reverting songs by hand is going to reach.
        while (next.size > MAX_PINNED) next = next - next.first()
        write(next)
    }

    /** Lets [videoId] be substituted and upgraded again. */
    fun unpin(videoId: String) {
        if (!isPinned(videoId)) return
        write(_pinned.value - videoId)
    }

    private fun write(ids: Set<String>) {
        _pinned.value = ids
        // The flow is updated either way: a unit test or a not-yet-initialised
        // process should still behave correctly for as long as it lasts.
        if (!::prefs.isInitialized) return
        prefs.edit().putString(KEY_PINNED, ids.joinToString("\n")).apply()
    }

    private const val MAX_PINNED = 500
    private const val PREFS_NAME = "bitchord_original_versions"
    private const val KEY_PINNED = "pinned"
}
