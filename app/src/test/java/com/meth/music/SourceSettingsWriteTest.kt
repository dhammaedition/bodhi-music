package com.meth.music

import com.meth.music.data.settings.AppSettings
import com.meth.music.data.settings.HomeSource
import com.meth.music.data.settings.ServiceChoice
import com.meth.music.data.settings.SourceSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A screen passes a change against the value as it is now, never a snapshot from when it composed.
 * Two screens editing different fields used to mean the last writer won and restored the other's
 * field to its stale value.
 */
class SourceSettingsWriteTest {

    @Test
    fun `two screens changing different fields do not undo each other`() {
        val before = AppSettings.sourceSettings.value
        try {
            AppSettings.updateSourceSettings { it.copy(home = HomeSource.EXTENSIONS) }
            AppSettings.updateSourceSettings { it.copy(likesTo = ServiceChoice.EXTENSION) }
            val after = AppSettings.sourceSettings.value
            assertEquals(HomeSource.EXTENSIONS, after.home)
            assertEquals(ServiceChoice.EXTENSION, after.likesTo)
        } finally {
            AppSettings.sourceSettings.value = before
        }
    }

    @Test
    fun `one changed field writes one key`() {
        val current = SourceSettings()
        val next = current.copy(home = HomeSource.EXTENSIONS)
        assertEquals(mapOf("kilex_sources_home" to "EXTENSIONS"), AppSettings.changedSourceSettings(current, next))
    }

    @Test
    fun `identical values write nothing`() {
        val same = SourceSettings()
        assertTrue(AppSettings.changedSourceSettings(same, same).isEmpty())
    }

    @Test
    fun `every differing field is written with its own value`() {
        val defaults = SourceSettings()
        val next = defaults.copy(browseOnExtension = true, spotifySongsDirect = false)
        val changed = AppSettings.changedSourceSettings(defaults, next)
        assertEquals(setOf("kilex_sources_browse_extension", "kilex_sources_spotify_direct"), changed.keys)
        assertEquals(true, changed["kilex_sources_browse_extension"])
        assertEquals(false, changed["kilex_sources_spotify_direct"])
    }
}
