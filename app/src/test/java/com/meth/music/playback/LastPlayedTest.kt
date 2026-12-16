package com.meth.music.playback

import com.meth.music.data.model.Song
import com.meth.music.playback.BoundedContextPersistenceTest.FakeSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class LastPlayedTest {

    private lateinit var queue: FakeSharedPreferences
    private lateinit var progress: FakeSharedPreferences

    private val songs = listOf("a", "b", "c").map { Song(videoId = it, title = it, artist = "x", thumbnailUrl = null) }

    @Before
    fun setUp() {
        queue = FakeSharedPreferences()
        progress = FakeSharedPreferences()
        LastPlayed.initForTesting(queue, progress)
    }

    private fun restored() = requireNotNull(LastPlayed.load()).let { it.index to it.positionMs }

    @Test
    fun `progress is restored without rewriting the queue file`() {
        LastPlayed.saveQueue(songs, 0)
        val queueFile = queue.getAll().toMap()

        LastPlayed.savePlaybackState(1, 5_000L)

        assertEquals(1 to 5_000L, restored())
        assertEquals(queueFile, queue.getAll().toMap())
    }

    @Test
    fun `a new queue keeps the last position and ignores the older index`() {
        LastPlayed.saveQueue(songs, 0)
        LastPlayed.savePlaybackState(1, 5_000L)

        LastPlayed.saveQueue(songs, 2)

        assertEquals(2 to 5_000L, restored())
    }

    @Test
    fun `an immediate save wins over an earlier sample`() {
        LastPlayed.saveQueue(songs, 0)
        LastPlayed.savePlaybackState(1, 5_000L)

        LastPlayed.saveQueueImmediately(songs, 2, 100L)

        assertEquals(2 to 100L, restored())
    }

    @Test
    fun `a snapshot written before the split still restores`() {
        LastPlayed.saveQueue(songs, 0)
        queue.edit().remove("revision").putInt("index", 2).putLong("position", 7_000L).apply()

        assertEquals(2 to 7_000L, restored())
    }

    @Test
    fun `clearing removes both files and a sample alone restores nothing`() {
        LastPlayed.saveQueue(songs, 0)
        LastPlayed.savePlaybackState(1, 5_000L)

        LastPlayed.clearImmediately()
        LastPlayed.savePlaybackState(1, 6_000L)

        assertNull(LastPlayed.load())
        assertEquals(emptyMap<String, Any?>(), progress.getAll().toMap())
    }
}
