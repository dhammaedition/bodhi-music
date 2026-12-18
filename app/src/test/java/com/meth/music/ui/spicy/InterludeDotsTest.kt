package com.meth.music.ui.spicy

import com.meth.music.ui.spicy.animation.BloomMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The three-dot interlude: over a long gap every dot must have finished entering and be at its
 * lit level well before the row closes, and the group must leave only at the end — the failure
 * this guards is a dot whose life is stretched across the whole gap, so it visibly steps.
 */
class InterludeDotsTest {

    private val close = 500L

    @Test
    fun longGapDotsSeparateEarlyThenHold() {
        val duration = 40_000L
        // One second in: the first dot is already entering, the last still dark.
        val first = BloomMotion.dotOpacity(1_000.0, duration, 0, 3, close)
        val last = BloomMotion.dotOpacity(1_000.0, duration, 2, 3, close)
        assertTrue("first dot entering: $first", first > 0.05f)
        assertTrue("last dot still dark: $last", last < first)
        // A quarter of the way in every dot is lit, and the rest of the gap is a hold, not a ramp.
        val quarter = duration / 4
        for (i in 0 until 3) {
            val lit = BloomMotion.dotOpacity(quarter.toDouble(), duration, i, 3, close)
            assertTrue("dot $i lit at a quarter: $lit", lit > 0.8f)
            val threeQuarters = BloomMotion.dotOpacity((duration * 3 / 4).toDouble(), duration, i, 3, close)
            assertEquals("dot $i holds", lit, threeQuarters, 0.02f)
        }
    }

    @Test
    fun dotsStepSmoothlyFrameToFrame() {
        val duration = 30_000L
        var previous = BloomMotion.dotOpacity(0.0, duration, 2, 3, close)
        var biggest = 0f
        var t = 0.0
        while (t <= duration) {
            val current = BloomMotion.dotOpacity(t, duration, 2, 3, close)
            biggest = maxOf(biggest, abs(current - previous))
            previous = current
            t += 16.0
        }
        // At 60 fps no single frame may jump the last dot's opacity by more than a tenth.
        assertTrue("largest frame step $biggest", biggest < 0.1f)
    }

    @Test
    fun groupHoldsThenLeavesAtTheEnd() {
        val duration = 20_000L
        val held = BloomMotion.dotGroup(duration / 2.0, duration, close)
        assertEquals(1f, held.opacity, 0.001f)
        val closing = BloomMotion.dotGroup((duration - close / 2).toDouble(), duration, close)
        assertTrue("group fading as the line closes: ${closing.opacity}", closing.opacity < 0.9f)
    }
}
