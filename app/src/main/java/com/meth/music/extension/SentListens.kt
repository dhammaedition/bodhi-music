package com.meth.music.extension

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * METH: a plain list of the songs METH sent to the extension's service history (Spotify), newest
 * first, kept on the phone. Shown under Settings → Extensions → Send listens and used as the
 * History page's source: only listens actually sent, nothing read back from Spotify.
 */
object SentListens {
    class Entry(
        val title: String,
        val artist: String,
        val atMs: Long,
        val trackId: String? = null,
        val art: String? = null,
        val album: String? = null,
        val durationText: String? = null,
        val origin: String? = null,
    )

    private const val FILE = "sent_listens.json"
    private const val MAX = 200

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    @Volatile private var loaded = false

    /** Reads the saved list once. Call off the main thread. */
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        _entries.value = runCatching {
            val array = JSONArray(File(context.filesDir, FILE).readText())
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                Entry(
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    atMs = o.optLong("at"),
                    trackId = o.optString("trackId").takeIf { it.isNotEmpty() },
                    art = o.optString("art").takeIf { it.isNotEmpty() },
                    album = o.optString("album").takeIf { it.isNotEmpty() },
                    durationText = o.optString("duration").takeIf { it.isNotEmpty() },
                    origin = o.optString("origin").takeIf { it.isNotEmpty() },
                )
            }
        }.getOrDefault(emptyList())
    }

    /** Adds one song at the top and saves. Call off the main thread. */
    fun add(
        context: Context,
        title: String,
        artist: String,
        trackId: String? = null,
        art: String? = null,
        album: String? = null,
        durationText: String? = null,
        origin: String? = null,
        atMs: Long = System.currentTimeMillis(),
    ) {
        load(context)
        val next = (listOf(Entry(title, artist, atMs, trackId, art, album, durationText, origin)) + _entries.value)
            .distinctBy { if (it.trackId != null) "sp:${it.trackId}" else "${it.title}\u0000${it.artist}" }
            .take(MAX)
        _entries.value = next
        save(context, next)
    }

    /** Empties the list. */
    fun clear(context: Context) {
        _entries.value = emptyList()
        runCatching { File(context.filesDir, FILE).delete() }
    }

    private fun save(context: Context, list: List<Entry>) {
        runCatching {
            val array = JSONArray()
            list.forEach {
                array.put(
                    JSONObject()
                        .put("title", it.title)
                        .put("artist", it.artist)
                        .put("at", it.atMs)
                        .apply {
                            it.trackId?.let { v -> put("trackId", v) }
                            it.art?.let { v -> put("art", v) }
                            it.album?.let { v -> put("album", v) }
                            it.durationText?.let { v -> put("duration", v) }
                            it.origin?.let { v -> put("origin", v) }
                        },
                )
            }
            val file = File(context.filesDir, FILE)
            val temp = File(context.filesDir, "$FILE.tmp")
            temp.writeText(array.toString())
            if (!temp.renameTo(file)) { file.delete(); temp.renameTo(file) }
        }
    }
}
