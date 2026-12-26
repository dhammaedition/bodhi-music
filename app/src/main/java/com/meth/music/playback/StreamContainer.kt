package com.meth.music.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import java.util.concurrent.ConcurrentHashMap
import java.util.Locale

/**
 * Whether the URL serving a track points at audio or at a manifest (DASH or HLS).
 *
 * Media3 picks the media source from the [MediaItem] before any byte is fetched, and
 * `bitchord://watch?v=…` / `bitchord://source?…` carry no extension, so a manifest reaches a
 * progressive source and fails with `ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED`. The URL itself is
 * fine; the type has to be declared.
 *
 * Asked by the upgrade when it builds its item, by the live path before substituting, and by failure
 * recovery. Judged on the URL's extension, not the module's codec: `format: "flac"` says nothing
 * about the envelope.
 */
object StreamContainer {

    /**
     * Gives a manifest retry a different playback URI from the progressive
     * item it replaces.
     *
     * Media3's [androidx.media3.exoplayer.source.ProgressiveMediaSource]
     * accepts an updated [androidx.media3.common.MediaItem] in place when its
     * URI, image duration and custom cache key are unchanged. MIME type is not
     * part of that decision. Consequently, replacing an item with the same URI
     * plus `application/dash+xml` only updates the old progressive source; it
     * does not send the item back through `DefaultMediaSourceFactory` to build
     * a DASH source.
     *
     * The marker changes only the app's virtual `bitchord://` URI. The resolver
     * ignores it, and [AudioCache] keys YouTube tracks from `v`/`q` and source
     * tracks from `s`/`t`, so it neither changes the real stream selected nor
     * invents another cache rendition. Its sole job is to make Media3 construct
     * the correctly typed source.
     *
     * Kept as a string operation so this rule remains testable on the plain JVM
     * without Android's `Uri` implementation.
     */
    fun markedForManifestReopen(uri: String, mime: String): String {
        val transport = when (mime) {
            MimeTypes.APPLICATION_MPD -> "dash"
            MimeTypes.APPLICATION_M3U8 -> "hls"
            else -> return uri
        }
        val fragmentAt = uri.indexOf('#')
        val base = if (fragmentAt >= 0) uri.substring(0, fragmentAt) else uri
        val fragment = if (fragmentAt >= 0) uri.substring(fragmentAt) else ""
        val separator = if ('?' in base) '&' else '?'
        return "$base$separator$REOPEN_PARAMETER=$transport$fragment"
    }

    /**
     * Marks [uri] so Media3 rebuilds the source for [mime]: `dash`, `hls`, or null for
     * progressive audio. Replaces an earlier reopen marker rather than stacking one.
     */
    fun markedForReopen(uri: String, mime: String?): String {
        val transport = when (mime) {
            MimeTypes.APPLICATION_MPD -> "dash"
            MimeTypes.APPLICATION_M3U8 -> "hls"
            null -> "audio"
            else -> return uri
        }
        val fragmentAt = uri.indexOf('#')
        val base = if (fragmentAt >= 0) uri.substring(0, fragmentAt) else uri
        val fragment = if (fragmentAt >= 0) uri.substring(fragmentAt) else ""
        val query = base.substringBefore('?')
        val kept = base.substringAfter('?', "").split('&')
            .filter { it.isNotEmpty() && !it.startsWith("$REOPEN_PARAMETER=") }
        return "$query?${(kept + "$REOPEN_PARAMETER=$transport").joinToString("&")}$fragment"
    }

    /** The manifest-reopen marker on [uri], or null when it is an ordinary progressive URI. */
    fun reopenMarker(uri: Uri): String? = uri.getQueryParameter(REOPEN_PARAMETER)

    /**
     * Removes any manifest-reopen marker from [uri], restoring the progressive
     * virtual URI a Spotify-fallback retry must open after a manifest failed.
     */
    fun clearReopen(uri: String): String {
        val fragmentAt = uri.indexOf('#')
        val base = if (fragmentAt >= 0) uri.substring(0, fragmentAt) else uri
        val fragment = if (fragmentAt >= 0) uri.substring(fragmentAt) else ""
        val q = base.indexOf('?')
        if (q < 0) return uri
        val path = base.substring(0, q)
        val kept = base.substring(q + 1).split('&')
            .filter { it.isNotEmpty() && !it.startsWith("$REOPEN_PARAMETER=") }
        return if (kept.isEmpty()) "$path$fragment" else "$path?${kept.joinToString("&")}$fragment"
    }

    /**
     * What the first bytes of a stream actually are: an HLS playlist, a DASH manifest, or
     * null for anything else (audio bytes). Used when a declaration or a URL ending turns
     * out not to match what the server sends.
     */
    fun sniffManifestMime(bytes: ByteArray): String? {
        val text = String(bytes, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        return when {
            text.startsWith("#EXTM3U") -> MimeTypes.APPLICATION_M3U8
            text.contains("<MPD") -> MimeTypes.APPLICATION_MPD
            else -> null
        }
    }

    /**
     * The mime type Media3 needs to be told for [url], or null when it points
     * at ordinary audio and needs no telling.
     *
     * A source that *said* what the URL is outranks the extension — see
     * [declare]. The extension is the fallback, and remains the only answer
     * available for a source that says nothing.
     */
    fun manifestMimeOf(url: String): String? =
        declared[url]
            ?: when (url.substringBefore('?').substringAfterLast('.').lowercase(Locale.ROOT)) {
                "m3u8" -> MimeTypes.APPLICATION_M3U8
                "mpd" -> MimeTypes.APPLICATION_MPD
                else -> null
            }

    /**
     * Records that [url] carries [transport] — `hls` or `dash` — because the
     * source that handed it over said so.
     *
     * Judging on the extension is a guess, and it is wrong in exactly the case
     * this app now meets most often: an addon that serves an HLS playlist from
     * an extensionless path. The reference addon does this at `/dash/{id}`,
     * which has no `.m3u8` to read, is not a DASH manifest despite the name,
     * and reports `format: "flac"` — three ways of looking like a plain FLAC
     * file while being an index of one. Handed to a progressive source, that
     * fails on the only error it can raise, and the recovery path that would
     * normally re-prepare with a declared type has nothing to declare either,
     * because it asks this same question.
     *
     * So a source that knows says so, once, and every existing caller —
     * the item builder, the may-I-substitute check, the failure recovery —
     * gets the right answer without any of them learning about addons.
     *
     * Keyed by URL rather than by media id because that is what all three
     * callers hold, and because a signed URL is already unique to one
     * resolution of one track. Bounded the same cheap way as [serving]: this is
     * an optimisation over sniffing, and losing an entry costs a guess, not a
     * track.
     */
    fun declare(url: String, transport: String) {
        val mime = when (transport.lowercase(Locale.ROOT)) {
            "hls" -> MimeTypes.APPLICATION_M3U8
            "dash" -> MimeTypes.APPLICATION_MPD
            else -> return
        }
        if (declared.size >= MAX_REMEMBERED) declared.clear()
        declared[url] = mime
    }

    /**
     * What a source stated about a URL, where it stated anything.
     *
     * Separate from [serving] because the two answer different questions —
     * this one is "what is this URL", which is true wherever the URL turns up,
     * and that one is "what is this track being served right now", which is
     * only true until the track moves.
     */
    private val declared = ConcurrentHashMap<String, String>()

    /** Whether [url] is an index of the audio rather than the audio. */
    fun isManifest(url: String) = manifestMimeOf(url) != null

    /**
     * What each track was last actually served, keyed by media id.
     *
     * The resolving data source is the only place that knows: everything above
     * it sees `bitchord://…` and everything below it sees bytes. Recorded on
     * every resolve rather than only the interesting ones, so the entry is
     * never a stale claim about a track that has since moved to another source
     * — last write wins, and the last write is what is playing.
     */
    private val serving = ConcurrentHashMap<String, String>()
    private val servingHeaders = ConcurrentHashMap<String, Map<String, String>>()

    /** Records that [mediaId] is being served from [url] with [headers]. */
    fun served(mediaId: String, url: String, headers: Map<String, String> = emptyMap()) {
        // Bounded rather than pruned: nothing here is a promise the way
        // [StreamChoice]'s entries are, so the cheap eviction is the right one.
        if (serving.size >= MAX_REMEMBERED) {
            serving.clear()
            servingHeaders.clear()
        }
        serving[mediaId] = url
        servingHeaders[mediaId] = headers
    }

    /** The real URL [mediaId] was last served from, or null before it resolved. */
    fun servedUrl(mediaId: String): String? = serving[mediaId]

    /** The headers that URL was opened with. */
    fun servedHeaders(mediaId: String): Map<String, String> = servingHeaders[mediaId].orEmpty()

    /**
     * The mime type [mediaId]'s current stream needed and did not get, or null
     * if it is not being served a manifest.
     */
    fun manifestServing(mediaId: String): String? = serving[mediaId]?.let(::manifestMimeOf)

    private const val REOPEN_PARAMETER = "manifest_reopen"
    private const val MAX_REMEMBERED = 64
}

/**
 * Sets the media type [streamUrl] needs, or clears an earlier declaration.
 *
 * A `MediaItem` reopened as a manifest keeps that MIME through `buildUpon()`,
 * so without the null here a later swap to a plain audio stream inherited
 * HLS/DASH and was parsed as a manifest instead of audio.
 */
fun MediaItem.Builder.withStreamType(streamUrl: String): MediaItem.Builder =
    setMimeType(StreamContainer.manifestMimeOf(streamUrl))
