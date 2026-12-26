package com.meth.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** METH: the exact configured source id travels with a track alongside its display name. */
class NerdStatsSourceTest {

    @Test
    fun `records and clears the exact source config id`() {
        val mediaId = "src:cfg-1::track"
        NerdStats.recordSourceConfigId(mediaId, "cfg-1")
        assertEquals("cfg-1", NerdStats.exactSourceConfigIdFor(mediaId))

        NerdStats.recordSourceConfigId(mediaId, null)
        assertNull(NerdStats.exactSourceConfigIdFor(mediaId))
    }
}
