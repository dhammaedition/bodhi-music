package com.meth.music

import androidx.media3.common.MimeTypes
import com.meth.music.playback.StreamContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamContainerTest {

    @Test
    fun `dash reopen changes virtual uri while preserving playback identity`() {
        val original = "bitchord://watch?v=iQnRCdtECl8&n=Wait&a=M83&d=344"

        val reopened = StreamContainer.markedForManifestReopen(
            original,
            "application/dash+xml",
        )

        assertNotEquals(original, reopened)
        assertEquals("$original&manifest_reopen=dash", reopened)
    }

    @Test
    fun `hls source-track reopen preserves source parameters and fragment`() {
        val original = "bitchord://source?s=addon-1&t=track-2&n=Wait#part"

        assertEquals(
            "bitchord://source?s=addon-1&t=track-2&n=Wait&manifest_reopen=hls#part",
            StreamContainer.markedForManifestReopen(
                original,
                "application/x-mpegURL",
            ),
        )
    }

    @Test
    fun `non-manifest mime does not force a source rebuild`() {
        val original = "bitchord://watch?v=iQnRCdtECl8"

        assertEquals(
            original,
            StreamContainer.markedForManifestReopen(original, "audio/flac"),
        )
    }

    @Test
    fun `reopen marker is replaced rather than stacked and supports plain audio`() {
        val original = "bitchord://source?s=addon-1&t=track-2#part"

        val asDash = StreamContainer.markedForReopen(original, "application/dash+xml")
        assertEquals("bitchord://source?s=addon-1&t=track-2&manifest_reopen=dash#part", asDash)

        assertEquals(
            "bitchord://source?s=addon-1&t=track-2&manifest_reopen=hls#part",
            StreamContainer.markedForReopen(asDash, "application/x-mpegURL"),
        )
        assertEquals(
            "bitchord://source?s=addon-1&t=track-2&manifest_reopen=audio#part",
            StreamContainer.markedForReopen(asDash, null),
        )
        assertEquals(
            "bitchord://source?s=addon-1&t=track-2#part",
            StreamContainer.clearReopen(StreamContainer.markedForReopen(asDash, null)),
        )
    }

    @Test
    fun `sniffing tells hls, dash and plain audio apart`() {
        assertEquals(
            "application/x-mpegURL",
            StreamContainer.sniffManifestMime("\uFEFF#EXTM3U\n#EXT-X-VERSION:3\n".toByteArray()),
        )
        assertEquals(
            "application/dash+xml",
            StreamContainer.sniffManifestMime("<?xml version=\"1.0\"?><MPD xmlns=\"urn:mpeg:dash\"></MPD>".toByteArray()),
        )
        assertEquals(null, StreamContainer.sniffManifestMime(byteArrayOf(0x66, 0x4C, 0x61, 0x43, 0x00, 0x00, 0x22)))
    }

    @Test
    fun `stream type for a swap is the new stream's and null for plain audio`() {
        // MediaItem.Builder needs a parsed Uri to expose localConfiguration, and
        // the stub android.jar returns null from Uri.parse, so pin the decision
        // the builder receives: null clears any inherited manifest MIME.
        assertNull(StreamContainer.manifestMimeOf("https://cdn.example/track.flac"))
        assertEquals(
            MimeTypes.APPLICATION_M3U8,
            StreamContainer.manifestMimeOf("https://cdn.example/track.m3u8"),
        )
    }
}
