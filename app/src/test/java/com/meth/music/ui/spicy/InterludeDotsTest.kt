package com.meth.music.ui.spicy

import com.meth.music.ui.spicy.animation.BloomMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The three-dot interlude: each dot fills smoothly across its share of the whole gap, so a long
 * instrumental counts down continuously instead of finishing its fill early or stepping between
 * frames.
 */
class InterludeDotsTest {

    private val close = 500L

    @Test
    fun longGapDotsFillAcrossTheWholeGap() {
        val duration = 30_000L
        val start = BloomMotion.dotOpacity(0.0, duration, 0, 3, close)
        assertTrue("first dot starts dark: $start", start < 0.05f)
        // Halfway: the first dot is lit, the second is filling, the third has not started.
        val half = duration / 2.0
        val one = BloomMotion.dotOpacity(half, duration, 0, 3, close)
        val two = BloomMotion.dotOpacity(half, duration, 1, 3, close)
        val three = BloomMotion.dotOpacity(half, duration, 2, 3, close)
        assertTrue("first dot lit at half: $one", one > 0.9f)
        assertTrue("second dot filling at half: $two", two > 0.3f && two < one)
        assertTrue("third dot waiting at half: $three", three <= 0.2f && three < two)
        // Just before the group begins to shrink, all three have finished filling.
        val closing = duration - close - 1.0
        for (i in 0 until 3) {
            val lit = BloomMotion.dotOpacity(closing, duration, i, 3, close)
            assertTrue("dot $i lit before leaving: $lit", lit > 0.9f)
        }
    }

    @Test
    fun dotsInterpolateSmoothlyOnLongGaps() {
        val duration = 40_000L
        for (dot in 0 until 3) {
            var previous = BloomMotion.dotOpacity(0.0, duration, dot, 3, close)
            var biggest = 0f
            var t = 0.0
            while (t <= duration) {
                val current = BloomMotion.dotOpacity(t, duration, dot, 3, close)
                biggest = maxOf(biggest, abs(current - previous))
                previous = current
                t += 16.0
            }
            // At 60 fps no single frame may jump a dot's opacity visibly, even over a 40 s gap.
            assertTrue("dot $dot largest frame step $biggest", biggest < 0.01f)
        }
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
