package com.meth.music.playback

import android.os.SystemClock
import com.meth.music.data.sources.SourceStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Which copy of a track is being served, remembered while it is served from it.
 *
 * ExoPlayer re-opens a source on seeks, resumes and cache continuation, and each open goes back
 * through the resolver. A different answer mid-track hands the player another file's middle (seen as
 * `EOFException` in `MatroskaExtractor`). [AudioCache]'s key is chosen before the resolve, so the
 * resolver is held to whoever filled the entry first. [QualityUpgrade] works the same way.
 *
 * Expires after [TTL_MS]: module URLs are signed (about five hours) and a dead URL is no better.
 */
object StreamChoice {

    private class Choice(val stream: SourceStream, val at: Long, val substituted: Boolean)

    private val chosen = ConcurrentHashMap<String, Choice>()

    /**
     * The stream already serving [videoId], or null if this is the first read
     * for it — or the last one was long enough ago that its URL is no longer
     * worth trusting.
     */
    fun of(videoId: String): SourceStream? {
        val choice = chosen[videoId] ?: return null
        if (SystemClock.elapsedRealtime() - choice.at > TTL_MS) {
            chosen.remove(videoId)
            return null
        }
        return choice.stream
    }

    /**
     * Records [stream] as the one copy of [videoId] this play is reading.
     *
     * @param substituted whether this came from a source standing in for
     *   YouTube rather than from YouTube itself. Only the resolver knows, and
     *   only [refuseSubstitutes] needs it — a substitution that turns out to be
     *   unplayable has somewhere else to fall back to, and a YouTube stream
     *   that fails has not.
     */
    fun remember(videoId: String, stream: SourceStream, substituted: Boolean) {
        if (chosen.size >= MAX_REMEMBERED) {
            // Drop what can no longer be honoured, and only then the oldest of
            // what can. This used to `clear()`, which is the one eviction
            // capable of causing the corruption this class exists to prevent:
            // every live entry is a promise that a half-filled cache entry will
            // be finished by the stream that started filling it, and emptying
            // the map frees *all* of those entries to be finished by a
            // different server instead.
            //
            // Harmless while only playback wrote here — an entry was made and
            // consumed within one track. Read-ahead now pins the next track
            // before it is reached and caches its bytes on the strength of that
            // pin, so a promise can outlive several other tracks' worth of
            // entries, and the blunt version became reachable.
            val now = SystemClock.elapsedRealtime()
            chosen.entries.removeIf { now - it.value.at > TTL_MS }
            if (chosen.size >= MAX_REMEMBERED) {
                chosen.minByOrNull { it.value.at }?.let { chosen.remove(it.key) }
            }
        }
        chosen[videoId] = Choice(stream, SystemClock.elapsedRealtime(), substituted)
    }

    /**
     * Whether the copy currently serving [videoId] came from a source standing
     * in for YouTube.
     *
     * Read on the recovery path, before [forget], to tell a track that died on
     * a substitution from one that died on YouTube's own stream. The two have
     * opposite right answers: the first should stop substituting, the second
     * has nothing better to try.
     */
    fun isSubstitute(videoId: String): Boolean = chosen[videoId]?.substituted == true

    /** Whether [videoId] has been settled on YouTube's own copy; false when nothing has been chosen. */
    fun isYouTube(videoId: String): Boolean = chosen[videoId]?.substituted == false

    /**
     * Releases [videoId] to be resolved afresh.
     *
     * Called when the bytes behind the choice are gone or were never any good:
     * the queue moved past the track, its cache entry was discarded after a
     * read error, or [QualityUpgrade] replaced the whole stream with a better
     * one.
     */
    fun forget(videoId: String) {
        chosen.remove(videoId)
    }

    /**
     * Releases every choice [drop] says no longer stands — a lowered quality
     * ceiling, which an addon pinned under the old one must not outlive.
     *
     * Only safe for tracks nothing is reading yet. A track already being read
     * has a half-filled cache entry that only its own stream may finish, which
     * is why the caller passes the tracks around the playhead in [keep].
     */
    fun forgetWhere(keep: Set<String>, drop: (SourceStream) -> Boolean) {
        chosen.entries.removeIf { (videoId, choice) -> videoId !in keep && drop(choice.stream) }
    }

    /**
     * Tracks whose substituted stream refused to serve its bytes, and when. [forget] alone is not
     * enough: the module search is deterministic and cached, so a retry resolves to the same failing URL
     * and the track never plays.
     *
     * A cooling-off period, not a verdict: the usual causes (expired signature, a backend's bad minute)
     * clear up, and a permanent refusal would cost the lossless copy for the whole session.
     * [ModuleSource.malformed] now catches most bad URLs before playback.
     */
    private val refusedSubstitutes = ConcurrentHashMap<String, Long>()

    /**
     * Stops [videoId] being substituted for [REFUSAL_MS], and sends it to
     * YouTube instead. Called from the recovery path; see
     * [PlaybackService.recoverFrom].
     */
    fun refuseSubstitutes(videoId: String) {
        if (refusedSubstitutes.size >= MAX_REMEMBERED) refusedSubstitutes.clear()
        refusedSubstitutes[videoId] = SystemClock.elapsedRealtime()
    }

    /** Whether a substitution has broken [videoId] recently enough to still count. */
    fun substitutesRefused(videoId: String): Boolean {
        val at = refusedSubstitutes[videoId] ?: return false
        if (SystemClock.elapsedRealtime() - at <= REFUSAL_MS) return true
        refusedSubstitutes.remove(videoId)
        return false
    }

    /** Long enough to outlast any one play, far short of any signed URL's life. */
    private const val TTL_MS = 15 * 60 * 1000L

    /**
     * How long a track stays off substitution after one broke it.
     *
     * Comfortably longer than the recovery it exists to protect — the retry
     * happens within seconds — and longer than a play of the track, so nothing
     * swaps back mid-song. Short enough that a module which was briefly
     * returning bad URLs gets another chance inside the same listening session.
     */
    private const val REFUSAL_MS = 10 * 60 * 1000L

    private const val MAX_REMEMBERED = 32
}
