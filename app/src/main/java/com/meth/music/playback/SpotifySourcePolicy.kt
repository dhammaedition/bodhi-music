package com.meth.music.playback

import android.net.Uri

/** METH: small, testable rules for source selection and fallback on playback URIs. */
internal object SpotifySourcePolicy {
    /**
     * A source URI whose configured source is Spotify's extension. Such a track is playing its
     * own service's audio and must not be silently replaced by an add-on or YouTube copy.
     */
    fun isSpotifySourceUri(uri: Uri): Boolean {
        if (uri.authority != "source") return false
        val sourceId = uri.getQueryParameter("s") ?: return false
        return com.meth.music.data.sources.SourceRegistry.config(sourceId)?.kind ==
            com.meth.music.data.sources.SourceKind.EXTENSION
    }

    /** Whether a failed item is a Spotify-owned audio item that must stay on Spotify. */
    fun blocksAutomaticYouTubeFallback(uri: Uri): Boolean =
        isSpotifySourceUri(uri) || uri.authority == "extension"
}
