package com.meth.music

import com.meth.music.data.sources.SourceStream
import com.meth.music.playback.QualityUpgrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** METH: a failed audition of one rendition must not erase the stream another rendition plays. */
class ForcedRenditionTest {

    private val mediaId = "src:cfg::track"

    @Test
    fun `forcing a candidate rendition leaves the playing rendition resolvable`() {
        val playing = SourceStream(url = "https://cdn.example.com/qobuz.flac", sourceConfigId = "qobuz")
        val candidate = SourceStream(url = "https://cdn.example.com/muzo.aac", sourceConfigId = "muzo")
        QualityUpgrade.force(mediaId, "hifi-2", playing)
        QualityUpgrade.force(mediaId, "hifi-3", candidate)

        assertEquals(playing, QualityUpgrade.forcedFor(mediaId, "hifi-2"))
        assertEquals(candidate, QualityUpgrade.forcedFor(mediaId, "hifi-3"))

        QualityUpgrade.forgetRendition(mediaId, "hifi-3")

        assertEquals(playing, QualityUpgrade.forcedFor(mediaId, "hifi-2"))
        assertNull(QualityUpgrade.forcedFor(mediaId, "hifi-3"))
    }

    @Test
    fun `forgetting a track clears every rendition of it`() {
        val playing = SourceStream(url = "https://cdn.example.com/qobuz.flac")
        QualityUpgrade.force(mediaId, "hifi-2", playing)

        QualityUpgrade.forget(mediaId)

        assertNull(QualityUpgrade.forcedFor(mediaId, "hifi-2"))
    }
}
