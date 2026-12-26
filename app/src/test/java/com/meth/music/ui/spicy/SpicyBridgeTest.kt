package com.meth.music.ui.spicy

import com.meth.music.data.lyrics.LyricAlignment
import com.meth.music.data.lyrics.LyricLine
import com.meth.music.data.lyrics.LyricWord
import com.meth.music.ui.spicy.models.LineRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpicyBridgeTest {

    @Test
    fun wordSyncedLineKeepsTokenTimes() {
        val line = LyricLine(
            timeMs = 1_000,
            text = "hello world",
            words = listOf(
                LyricWord(startMs = 1_000, endMs = 1_400, text = "hello"),
                LyricWord(startMs = 1_500, endMs = 2_000, text = "world"),
            ),
        )
        val spicy = listOf(line).toSpicyLines().single()
        assertEquals(listOf("hello", "world"), spicy.words.map { it.text })
        assertEquals(1_000, spicy.words[0].startMs)
        assertEquals(1_400, spicy.words[0].endMs)
        assertEquals(1_500, spicy.words[1].startMs)
        assertEquals(2_000, spicy.words[1].endMs)
        assertFalse(spicy.lineTimed)
    }

    @Test
    fun tokensWithoutSpaceBetweenThemAreGlued() {
        val line = LyricLine(
            timeMs = 0,
            text = "eighteen",
            words = listOf(
                LyricWord(startMs = 0, endMs = 500, text = "eight"),
                LyricWord(startMs = 500, endMs = 1_000, text = "teen"),
            ),
        )
        val words = listOf(line).toSpicyLines().single().words
        assertFalse(words[0].isPartOfWord)
        assertTrue(words[1].isPartOfWord)
    }

    @Test
    fun lineSyncedLineSplitsWordsByLength() {
        val lines = listOf(
            LyricLine(timeMs = 1_000, text = "one two three"),
            LyricLine(timeMs = 3_000, text = "next"),
        )
        val first = lines.toSpicyLines().first()
        assertTrue(first.lineTimed)
        assertEquals(listOf("one", "two", "three"), first.words.map { it.text })
        assertEquals(1_000, first.words.first().startMs)
        assertEquals(3_000, first.words.last().endMs)
        assertTrue(first.words[0].endMs <= first.words[1].startMs)
        assertTrue(first.words[1].endMs <= first.words[2].startMs)
    }

    @Test
    fun translationsAttachOnlyWhenParallelLengthsMatch() {
        val lines = listOf(
            LyricLine(timeMs = 0, text = "hello"),
            LyricLine(timeMs = 1_000, text = "world"),
        )
        val translations = listOf(
            LyricLine(timeMs = 0, text = " hola "),
            LyricLine(timeMs = 1_000, text = "mundo"),
        )
        val withSubs = lines.toSpicyLines(translations)
        assertEquals("hola", withSubs[0].translation)
        assertEquals("mundo", withSubs[1].translation)

        val mismatched = lines.toSpicyLines(listOf(LyricLine(timeMs = 0, text = "hola")))
        assertNull(mismatched[0].translation)
        assertNull(mismatched[1].translation)
    }

    @Test
    fun duetAlignmentCarriesToOppositeAligned() {
        val lines = listOf(
            LyricLine(timeMs = 0, text = "first voice", alignment = LyricAlignment.Start),
            LyricLine(timeMs = 1_000, text = "second voice", alignment = LyricAlignment.End),
        )
        val spicy = lines.toSpicyLines()
        assertFalse(spicy[0].oppositeAligned)
        assertTrue(spicy[1].oppositeAligned)
    }

    @Test
    fun backgroundVocalBecomesGroupedBackgroundLine() {
        val lines = listOf(
            LyricLine(
                timeMs = 35_971,
                text = "Louder",
                words = listOf(LyricWord(35_971, 36_714, "Louder")),
                background = LyricLine(
                    timeMs = 37_183,
                    text = "(Louder)",
                    words = listOf(LyricWord(37_183, 40_479, "(Louder)")),
                ),
            ),
            LyricLine(
                timeMs = 41_780,
                text = "Higher",
                words = listOf(LyricWord(41_780, 42_379, "Higher")),
            ),
        )
        val spicy = lines.toSpicyLines()
        assertEquals(3, spicy.size)
        assertTrue(spicy.none { it.isInterlude })
        val lead = spicy[0]
        val back = spicy[1]
        assertEquals(LineRole.LEAD, lead.role)
        assertEquals(LineRole.BACKGROUND, back.role)
        assertEquals(lead.groupId, back.groupId)
        assertEquals(37_183, back.startMs)
        assertEquals(40_479, back.endMs)
        assertEquals(listOf("Louder"), back.words.map { it.text })
        assertTrue(lead.endMs >= back.endMs)
        assertEquals("Higher", spicy[2].words.single().text)
    }

    @Test
    fun lineSyncedBackgroundVocalGetsSynthesizedWords() {
        val line = LyricLine(
            timeMs = 1_000,
            text = "I'm foolishly patient",
            sungUntilMs = 4_000,
            background = LyricLine(timeMs = 1_000, text = "(Foolishly patient)", sungUntilMs = 4_000),
        )
        val spicy = listOf(line).toSpicyLines()
        assertEquals(2, spicy.size)
        val back = spicy[1]
        assertEquals(LineRole.BACKGROUND, back.role)
        assertTrue(back.lineTimed)
        assertEquals(listOf("Foolishly", "patient"), back.words.map { it.text })
    }

    @Test
    fun longGapWithoutMarkerBecomesThreeDotInterlude() {
        val lines = listOf(
            LyricLine(timeMs = 1_000, text = "first", sungUntilMs = 2_000),
            LyricLine(timeMs = 8_000, text = "second"),
        )
        val spicy = lines.toSpicyLines()
        assertEquals(3, spicy.size)
        assertEquals(LineRole.INTERLUDE, spicy[1].role)
        assertEquals(2_000, spicy[1].startMs)
        assertEquals(8_000, spicy[1].endMs)
    }

    @Test
    fun longGapWithoutMarkerAlsoWorksForGluedWordSync() {
        val lines = listOf(
            LyricLine(
                timeMs = 100,
                text = "withoutspace",
                words = listOf(
                    LyricWord(100, 900, "without"),
                    LyricWord(900, 1_400, "space"),
                ),
            ),
            LyricLine(
                timeMs = 7_000,
                text = "next line",
                words = listOf(LyricWord(7_000, 7_500, "next"), LyricWord(7_500, 8_000, "line")),
            ),
        )
        val spicy = lines.toSpicyLines()
        assertEquals(LineRole.INTERLUDE, spicy.single { it.isInterlude }.role)
        assertTrue(spicy.first().words.last().isPartOfWord)
    }
}
