package com.meth.music.ui.spicy.lyrics

/**
 * Stand-ins for the reference's provider bookkeeping. The notices only need to know whether a
 * source was disabled or skipped, so these keep the ported text compiling without that machinery.
 */
data class ProviderAttempt(val sourceId: String, val outcome: ProviderAttemptOutcome = ProviderAttemptOutcome.DISABLED)

enum class ProviderAttemptOutcome { OK, DISABLED, SKIPPED, FAILED }

object LyricsBlends {
    fun byId(id: String): String? = null
}
