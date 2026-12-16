package com.meth.music.data.listentogether


/**
 * This device's offset from the party server's clock, NTP style over one WebSocket:
 *
 *     offset    = serverMs - (t0 + t1) / 2
 *     roundTrip = t1 - t0
 *
 * The error is at most half the round trip, so the sample with the smallest round trip wins, not the
 * newest or the average. The local time is monotonic (`elapsedRealtime`), because wall-clock steps
 * would move this device's playhead.
 */
class ServerClock(
    /**
     * This device's monotonic milliseconds. Injected because the right source differs per platform:
     * Android wants `SystemClock.elapsedRealtime`, which counts through deep sleep, and a desktop
     * has `System.nanoTime`. Both are monotonic, which is the whole requirement — see the note on
     * the wall clock above.
     */
    private val localNowMs: () -> Long = { System.nanoTime() / 1_000_000L },
) {

    private data class Sample(val offsetMs: Long, val roundTripMs: Long, val takenAtMs: Long)

    private val samples = ArrayDeque<Sample>()

    @Volatile
    var offsetMs: Long? = null
        private set

    @Volatile
    var roundTripMs: Long = 0
        private set

    /** True once at least one round trip has completed. */
    val synced: Boolean get() = offsetMs != null

    @Synchronized
    fun record(sentAtLocalMs: Long, serverMs: Long, receivedAtLocalMs: Long) {
        val roundTrip = (receivedAtLocalMs - sentAtLocalMs).coerceAtLeast(0)
        val midpoint = sentAtLocalMs + roundTrip / 2
        samples.addLast(Sample(serverMs - midpoint, roundTrip, receivedAtLocalMs))
        while (samples.size > WINDOW) samples.removeFirst()

        // Stale samples are dropped before choosing, or one lucky round trip
        // early in a session would pin the offset for the whole of it — and
        // clocks do drift, on a phone by milliseconds per minute.
        val cutoff = receivedAtLocalMs - SAMPLE_TTL_MS
        val usable = samples.filter { it.takenAtMs >= cutoff }.ifEmpty { samples.toList() }
        val best = usable.minBy { it.roundTripMs }
        offsetMs = best.offsetMs
        roundTripMs = best.roundTripMs
    }

    /** The server's clock, read from here. Null until the first pong lands. */
    fun serverNowMs(): Long? = offsetMs?.let { localNowMs() + it }

    @Synchronized
    fun reset() {
        samples.clear()
        offsetMs = null
        roundTripMs = 0
    }

    /** This device's monotonic reading, for stamping a ping on its way out. */
    fun nowMs(): Long = localNowMs()

    companion object {
        private const val WINDOW = 12
        private const val SAMPLE_TTL_MS = 120_000L
    }
}
