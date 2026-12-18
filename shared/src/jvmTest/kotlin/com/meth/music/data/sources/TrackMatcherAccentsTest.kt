package com.meth.music.data.sources

import com.meth.music.data.model.Song
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrackMatcherAccentsTest {
    private fun song(title: String, artist: String) =
        Song(videoId = "x", title = title, artist = artist, thumbnailUrl = null)

    @Test
    fun matchingDurationDoesNotAuthorizeAnUnrelatedArtist() {
        val cover = song("Feel No Ways", "Unrelated Artist").copy(durationText = "4:00")
        val drake = TrackMatcher.Target("Feel No Ways", "Drake", durationSec = 240, album = "Views")
        assertNull(TrackMatcher.best(listOf(cover), drake))
    }

    @Test
    fun aTurkishTitleMatchesItsUnaccentedUpload() {
        assertTrue(TrackMatcher.matches(song("Simarik", "Tarkan"), "Şımarık", "Tarkan"))
        assertTrue(TrackMatcher.matches(song("Şımarık", "Tarkan"), "Simarik", "Tarkan"))
    }

    @Test
    fun anAccentedArtistMatchesItsUnaccentedSpelling() {
        assertTrue(TrackMatcher.matches(song("Nilüfer", "Muslum Gurses"), "Nilüfer", "Müslüm Gürses"))
    }

    @Test
    fun aDifferentTitleStillDoesNotMatch() {
        assertFalse(TrackMatcher.matches(song("Kuzu Kuzu", "Tarkan"), "Şımarık", "Tarkan"))
    }

    @Test
    fun otherScriptsKeepTheirMarks() {
        // Hindi vowel signs are combining marks; they tell these two words apart.
        assertTrue(TrackMatcher.foldLatin("दिल") != TrackMatcher.foldLatin("दल"))
    }

    @Test
    fun aCjkTitlesAccentedRomanizationStillFilesTheUpload() {
        // The bracketed romaji is compared with the other title's (folded) core.
        val cjk = TrackMatcher.parseTitle("東京 (Tōkyō)")
        val latin = TrackMatcher.parseTitle("Tōkyō")
        assertTrue(TrackMatcher.isTranslationMatch(cjk, latin))
        assertTrue(TrackMatcher.isTranslationMatch(latin, cjk))
    }

    @Test
    fun aDifferentCreditNeedsTheSameReleaseAndExactRuntime() {
        val target = TrackMatcher.Target(
            title = "Jhak Maar Ke",
            artist = "Neeraj Shridhar",
            durationSec = 233,
            album = "Desi Boyz",
        )
        val sameRelease = song("Jhak Maar Ke", "Pritam")
            .copy(albumName = "Desi Boyz", durationText = "3:53")
        assertTrue(TrackMatcher.best(listOf(sameRelease), target) == sameRelease)
        assertNull(TrackMatcher.best(listOf(sameRelease.copy(albumName = "Other Album")), target))
        assertNull(TrackMatcher.best(listOf(sameRelease.copy(durationText = "4:05")), target))
    }

    @Test
    fun officialAudioSwitchRejectsAnExplicitMismatch() {
        val target = TrackMatcher.Target(
            title = "Song",
            artist = "Artist",
            durationSec = 200,
            isExplicit = true,
        )
        val clean = song("Song", "Artist").copy(durationText = "3:20", isExplicit = false)
        val explicit = song("Song", "Artist").copy(durationText = "3:20", isExplicit = true)
        assertNull(TrackMatcher.bestOfficialAudioForVideo(listOf(clean), target))
        assertTrue(TrackMatcher.bestOfficialAudioForVideo(listOf(clean, explicit), target) == explicit)
    }
}
