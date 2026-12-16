package com.meth.music

import com.meth.music.data.model.Song
import com.meth.music.data.sources.ExtensionPlayback
import com.meth.music.data.sources.TrackMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The match behind playing a YouTube-refused song from Spotify. It plays in place of the song
 * the listener picked with no audition first, so it has to refuse anything that may be another
 * recording.
 */
class SpotifyCopyMatchTest {

    private val feelNoWays = TrackMatcher.Target(
        title = "Feel No Ways",
        artist = "Drake",
        durationSec = 241,
        album = "Views",
    )

    private fun row(id: String, title: String, artist: String, duration: String?) =
        Song(videoId = "spotify-config:$id", title = title, artist = artist, thumbnailUrl = "", durationText = duration)

    @Test
    fun takesTheSameRecording() {
        val hit = row("a", "Feel No Ways", "Drake", "4:01")
        assertEquals(hit, ExtensionPlayback.sameRecording(listOf(hit), feelNoWays))
    }

    @Test
    fun allowsAFewSecondsOfDrift() {
        val hit = row("a", "Feel No Ways", "Drake", "4:04")
        assertEquals(hit, ExtensionPlayback.sameRecording(listOf(hit), feelNoWays))
    }

    @Test
    fun refusesAnotherArtist() {
        val cover = row("b", "Feel No Ways", "Some Cover Band", "4:01")
        assertNull(ExtensionPlayback.sameRecording(listOf(cover), feelNoWays))
    }

    @Test
    fun refusesAnotherLength() {
        val edit = row("c", "Feel No Ways", "Drake", "3:20")
        assertNull(ExtensionPlayback.sameRecording(listOf(edit), feelNoWays))
    }

    @Test
    fun refusesNothingFound() {
        assertNull(ExtensionPlayback.sameRecording(emptyList(), feelNoWays))
    }

    @Test
    fun matchesOnArtistWhenNoLengthIsKnown() {
        val hit = row("a", "Feel No Ways", "Drake", null)
        assertEquals(hit, ExtensionPlayback.sameRecording(listOf(hit), feelNoWays.copy(durationSec = null)))
    }
}
