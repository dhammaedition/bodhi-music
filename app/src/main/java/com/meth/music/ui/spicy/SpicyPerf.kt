package com.meth.music.ui.spicy

import android.app.ActivityManager
import android.content.Context

/**
 * How much this phone can carry, read once at start.
 *
 * A low-end phone — Android's own "low RAM" flag, or four cores with under 3 GB — draws the
 * lyrics and turns the moving cover over at 30 fps instead of the panel's rate. Nothing about the
 * look changes: the springs, the sweep, the glow and the drift all still run, on half the frames.
 */
object SpicyPerf {
    /** A low-end device: the renderer spends half the frames. */
    var lite: Boolean = false
        private set

    private var probed = false

    fun init(context: Context) {
        if (probed) return
        probed = true
        lite = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mem = ActivityManager.MemoryInfo().also(am::getMemoryInfo)
            val ramMb = mem.totalMem / (1024 * 1024)
            am.isLowRamDevice || (Runtime.getRuntime().availableProcessors() <= 4 && ramMb < 3_000)
        }.getOrDefault(false)
    }

    /** The shortest gap between two drawn frames: 30 fps on a low-end phone, every frame otherwise. */
    fun frameGapNanos(): Long = if (lite) 33_000_000L else 0L
}
