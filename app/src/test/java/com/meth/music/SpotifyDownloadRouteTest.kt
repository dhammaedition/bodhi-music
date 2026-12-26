package com.meth.music

import com.meth.music.data.model.SPOTIFY_MISSING_PREFIX
import com.meth.music.data.model.Song
import com.meth.music.data.sources.ExtensionPlayback
import com.meth.music.data.sources.SourceConfig
import com.meth.music.data.sources.SourceKind
import com.meth.music.data.sources.SourceRegistry
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A Spotify song downloads as its YouTube Music copy. That has to include a Spotify row whose
 * match is still missing, or its download falls through to a YouTube lookup of an id that is
 * not a video.
 */
class SpotifyDownloadRouteTest {

    private val before = SourceRegistry.configs.value
    private val extension = SourceConfig(kind = SourceKind.EXTENSION, label = "Spotify")

    @After
    fun tearDown() {
        SourceRegistry.configs.value = before
    }

    @Test
    fun directSpotifySongDownloadsAsItsYoutubeCopy() {
        SourceRegistry.configs.value = listOf(extension)
        val song = Song(
            videoId = SourceRegistry.trackKey(extension.id, "4cOdK2wGLETKBW3PvgPWqT"),
            title = "t",
            artist = "a",
            thumbnailUrl = null,
        )
        assertTrue(ExtensionPlayback.downloadsFromYoutubeCopy(song))
    }

    @Test
    fun spotifySongWithNoMatchYetDownloadsAsItsYoutubeCopy() {
        val song = Song(
            videoId = SPOTIFY_MISSING_PREFIX + "4cOdK2wGLETKBW3PvgPWqT",
            title = "t",
            artist = "a",
            thumbnailUrl = null,
        )
        assertTrue(ExtensionPlayback.downloadsFromYoutubeCopy(song))
    }

    @Test
    fun youtubeSongDoesNot() {
        val song = Song(videoId = "dQw4w9WgXcQ", title = "t", artist = "a", thumbnailUrl = null)
        assertFalse(ExtensionPlayback.downloadsFromYoutubeCopy(song))
    }
}
