package com.meth.music.playback

import android.net.Uri
import android.util.Log
import com.meth.music.data.TrackLog
import com.meth.music.data.NerdStats
import com.meth.music.data.sources.SourceResolver
import com.meth.music.data.sources.SourceStream
import com.meth.music.data.sources.StreamFormat
import com.meth.music.data.sources.StreamRequest
import com.meth.music.data.sources.TrackMatcher
import kotlinx.coroutines.Deferred
import java.util.concurrent.ConcurrentHashMap

/**
 * The second look: a track that started on less than was asked for is searched again, with no time
 * limit, while it plays, and swapped only if the result is the same recording and better
 * ([SourceResolver.worthSwapping]). The swap causes a short break, so every guard errs toward not
 * doing it.
 *
 * The swap does not touch the queue's `bitchord://watch?v=…` URI: the stream is parked in [forced]
 * and the item gets a `q=` marker, which makes Media3 rebuild the source and keys the disk cache
 * separately from the half-cached copy being replaced.
 */
object QualityUpgrade {

    private const val TAG = "METH"

    /** The marker that distinguishes an upgraded item from the one it replaced. */
    const val MARKER = "q"
    private const val UPGRADED = "hifi"

    /** What a revert tags its rendition with — see [Song.toDirectYouTubeMediaItem]. */
    private const val ORIGINAL = "original"

    /**
     * A track playing on less than was asked for.
     *
     * [inFlight] is the live lookup that lost the race rather than ran out of
     * answers — still running, and worth waiting on rather than repeating,
     * because whatever it returns is precisely the stream that would have
     * played had it been quicker. Null once the live path has finished and
     * come back with nothing better; the second look then has to go find its
     * own candidates.
     */
    private data class Pending(
        val target: TrackMatcher.Target,
        val inFlight: Deferred<SourceStream?>? = null,
        /**
         * What the listener is actually hearing — the yardstick a lossy
         * candidate is measured against in [SourceResolver.worthSwapping].
         * Known by the time a track is marked pending: whichever stream won
         * the race has already named its format, and a track adopted from the
         * cache without a race has one measured for it — see
         * [adoptUnresolved]. Null only when neither could, and an unknown
         * floor is one nothing lossy clears.
         */
        val playing: StreamFormat? = null,
        /**
         * The source already serving this track, if known — see
         * [SourceResolver.upgradeFor]'s own `servedBy`. Left out of the second
         * look so a deterministic catalogue isn't asked the same question
         * twice for a rejection it already gave the first time.
         */
        val servedBy: String? = null,
    )

    private val pending = ConcurrentHashMap<String, Pending>()
    /**
     * A second pass to make after a worthwhile lossy upgrade.  The first pass
     * intentionally takes the first source that beats Opus so playback improves
     * quickly; with lossless requested, JioSaavn can be that answer while a
     * slower FLAC source is still searching. Once JioSaavn is playing, ask
     * again with its bitrate as the floor: it is then rejected as unchanged and
     * the slower lossless source gets a chance to win. Dolby Atmos is final too:
     * it is lossy by codec definition, but it is the completed immersive tier,
     * not an interim copy to search over and swap to again.
     */
    private val followUps = ConcurrentHashMap<String, Pending>()

    /**
     * METH: upgraded streams keyed by media id and then by rendition tag
     * (`q=hifi`, `q=hifi-2`, ...). A candidate being auditioned must not
     * replace or erase the stream the currently playing rendition still needs
     * when ExoPlayer reopens it for a seek or a cache miss.
     */
    private val forced = ConcurrentHashMap<String, ConcurrentHashMap<String, SourceStream>>()

    internal fun needsLosslessFollowUp(format: StreamFormat): Boolean =
        SourceResolver.requestForNow() is StreamRequest.Lossless &&
            format.isLossless != true &&
            !format.isDolbyAtmos

    /**
     * Tracks whose upgraded stream is being *proved* rather than played — see
     * [PlaybackService][com.meth.music.playback.PlaybackService]'s
     * audition.
     *
     * An audition reaches its bytes through the same resolving data source the
     * real player does, which is where [forcedStream] hands over the URL and
     * where the format it promises is recorded for "stats for nerds". That
     * recording is right for a stream being played and wrong for one being
     * tried out: for the length of an audition the listener is still hearing
     * the old stream, and a badge that reads "Lossless" over it is describing
     * a swap that has not happened and might never.
     */
    private val auditioning = java.util.Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    fun beginAudition(mediaId: String) {
        auditioning += mediaId
    }

    fun endAudition(mediaId: String) {
        auditioning -= mediaId
    }

    /** Whether the fetch about to happen for [videoId] is an audition, not playback. */
    fun isAuditioning(videoId: String?): Boolean = videoId != null && videoId in auditioning

    /**
     * Upgrades that were found, proved and cached, and then never got to
     * happen because the queue moved on in the last moments before the swap.
     *
     * Everything expensive about an upgrade is already spent by that point —
     * the catalogue search, the audition, the megabytes on disk — and all of it
     * was being thrown away over a quarter of a second of timing. Measured: a
     * FLAC found in 10.1s, proved in 2.0s and cached in full, discarded because
     * the listener skipped 254ms before the swap; skipping straight back to the
     * track could not use any of it.
     *
     * Held against exactly that — the listener coming back. The stream stays in
     * [forced] and its bytes stay under the rendition key, so the swap that
     * follows is the cheap kind: no search, no download, and an audition that
     * reads from disk.
     */
    private val shelved = ConcurrentHashMap<String, SourceStream>()

    /** Keeps a proved-but-unused upgrade for [mediaId] against a return visit. */
    fun shelve(mediaId: String, stream: SourceStream) {
        shelved[mediaId] = stream
        // The answer was yes. Recording it as a settled question is what would
        // stop [couldStillUpgrade] ever offering the track again.
        asked -= mediaId
    }

    /** The upgrade already proved for [mediaId], if one ran out of track. */
    fun shelvedFor(mediaId: String): SourceStream? = shelved[mediaId]

    /**
     * Takes [mediaId]'s upgrade off the shelf — it has happened.
     *
     * Without this the entry outlives the swap it describes, and the next time
     * the listener comes back to the track it is offered again: the item URI
     * already carries the marker, so the swap declines, and the decline is read
     * as another missed one and shelved afresh.
     */
    fun unshelve(mediaId: String) {
        shelved.remove(mediaId)
    }

    /**
     * Records that [mediaId] is playing on less than was asked for — whether
     * that is a lossy stream a module handed over, or YouTube's own because no
     * module answered in time.
     *
     * Called from the resolving data source, which is the only place that
     * knows both what was requested and what actually came back. The track
     * stays in [NerdStats.racingLossless] from here until the second look
     * finishes, so the player keeps saying "Loading lossless" rather than
     * going blank and then possibly changing its mind — the badge should
     * describe the search that is genuinely still running, and go out for good
     * once the answer is known to be no.
     *
     * Does nothing unless lossless is what the connection and the settings
     * currently add up to. There is no such thing as an upgrade from a stream
     * that is already everything that was asked for, and marking one pending
     * would light the badge for a search with no possible outcome.
     */
    fun settledForLess(
        mediaId: String,
        target: TrackMatcher.Target,
        inFlight: Deferred<SourceStream?>? = null,
        playing: StreamFormat? = null,
        servedBy: String? = null,
    ): Boolean {
        // Not gated on the request being lossless. A source ranked above
        // YouTube can be worth swapping to on bitrate alone — see
        // [SourceResolver.worthSwapping] — and requiring lossless here meant a
        // lookup that was still running got cancelled outright the moment
        // YouTube won the race, so a 320kbps source never finished and never
        // played. [SourceResolver.upgradeFor] applies the real quality bar.
        if (target.title.isBlank() || target.isVideo ||
            mediaId in refused ||
            !SourceResolver.canSubstituteForYouTube()
        ) {
            inFlight?.cancel()
            return false
        }
        pending[mediaId] = Pending(target, inFlight, playing, servedBy)
        NerdStats.onLosslessRaceStart(mediaId)
        TrackLog.d(
            TAG,
            if (inFlight != null) {
                "'${target.title}' started on the fallback; its lookup is still running"
            } else {
                "below request for '${target.title}'; will look again during playback"
            },
            about = mediaId,
        )
        return true
    }

    /** Whether [mediaId] is worth a second look — and hasn't already had one. */
    fun isPending(mediaId: String?) = mediaId != null && pending.containsKey(mediaId)

    /**
     * Tracks whose upgrade broke the playback it was supposed to improve.
     *
     * A swapped-in stream that fails to serve its bytes costs a cut in the
     * audio and a recovery, and the search that produced it is deterministic —
     * ask again and the same catalogue returns the same dead URL. Nothing here
     * expires on a timer: the entry is worth exactly as long as the player that
     * broke on it, and [forgetLastSession] is what draws that line. It used to
     * read "cleared with the rest when the process goes", which is a lifetime
     * this map does not have — see there.
     */
    private val refused = java.util.Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    /**
     * Stops offering [mediaId] any further upgrades this session — its last
     * one is what killed it. Called from the recovery path; see
     * [PlaybackService][com.meth.music.playback.PlaybackService].
     */
    fun refuseUpgrades(mediaId: String) {
        refused += mediaId
        TrackLog.d(TAG, "$mediaId broke on its upgrade; no more swaps for it", about = mediaId)
    }

    /**
     * Tracks that have already had their second look, whether it found
     * anything or not.
     *
     * [pending] cannot answer this on its own, because [lookAgain] empties it
     * as the question is asked: by the next progress sample a track that has
     * been asked about and a track that was never a candidate look identical.
     * That distinction costs nothing on the resolve path — nothing marks a
     * track pending twice — but it is the whole difference for
     * [adoptUnresolved], which is offered the same playing track every five
     * seconds for as long as it lasts.
     */
    private val asked = java.util.Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    /**
     * Whether [mediaId] is worth *evaluating* for a second look, given that
     * nothing has resolved it.
     *
     * The cheap half of [adoptUnresolved], split out because it is asked on the
     * main thread every progress sample while the other half has to wait for
     * the decoder to settle first. Everything here is a fact about the queue
     * entry and the settings; nothing here touches the network.
     */
    fun couldStillUpgrade(mediaId: String, uri: Uri?): Boolean {
        if (uri == null || uri.getQueryParameter("v") == null ||
            uri.getQueryParameter("m") == "1"
        ) return false
        // Already upgraded: this *is* the better copy. Except when the listener
        // has asked by hand, where the marker is on a *reverted* item and
        // saying "this is the copy that was chosen" is the very thing being
        // overruled — see [askByHand].
        if (mediaId !in handAsked && uri.getQueryParameter(MARKER) != null) return false
        if (mediaId in asked || mediaId in refused || pending.containsKey(mediaId)) return false
        // Direct Source Stream never swaps an addon's answer on its own. A track
        // it had to start on YouTube is still looked for, as it is with the
        // setting off. Asking by hand always works: that is the listener
        // overruling the copy, not a background hunt.
        if (mediaId !in handAsked && DirectSourceGate.isActive() && !StreamChoice.isYouTube(mediaId)) {
            return false
        }
        // Same widening as [settledForLess]: a track playing off the cache is
        // worth a second look whenever anything outranks YouTube, not only
        // when lossless was asked for.
        return SourceResolver.canSubstituteForYouTube()
    }

    /**
     * Marks a track that plays without ever having been resolved. Bytes served from the disk cache never
     * reach the resolving data source, so nothing else would offer such a track a second look.
     *
     * @param playingMime what the decoder reports for this track (see
     *   [PlaybackService.audioFormatFor][com.meth.music.playback.PlaybackService]); a track already
     *   playing lossless is left alone.
     * @param playing how good the bytes are, measured from the decoder or the cache entry size, for
     *   [SourceResolver.worthSwapping]. An unknown floor rejects every lossy candidate, so pass it when
     *   it can be measured.
     * @return true if the track is now pending and worth a [lookAgain].
     */
    fun adoptUnresolved(
        mediaId: String,
        uri: Uri,
        target: TrackMatcher.Target,
        playingMime: String?,
        playing: StreamFormat?,
    ): Boolean {
        if (!couldStillUpgrade(mediaId, uri)) return false
        // [asked] is set only on the two *verdicts* below, not on adoption.
        // Both are facts about the bytes on disk and the row that queued them,
        // neither changes while the track plays, and neither is worth
        // re-deciding every five seconds. A track that gets adopted needs no
        // entry here at all: [pending] keeps [couldStillUpgrade] off it for
        // exactly as long as the question is genuinely open, and marking it
        // answered before it has been asked is what made a skip permanent.
        // Dolby Atmos counts as done too, as it does everywhere else here — see
        // [needsLosslessFollowUp]. A whole addon file now stays in the cache, so
        // an Atmos mix can be replayed from disk, and [cachedFloor] describes it
        // only by bitrate: judged as lossy, it would have a stereo FLAC cut in
        // over the mix the listener chose.
        if (NerdStats.isLosslessMime(playingMime) || NerdStats.isDolbyAtmosMime(playingMime)) {
            asked += mediaId
            // The codec is named because this line is a dead end — the track is
            // in [asked] by now and will never be offered an upgrade again — and
            // without it there is no way to tell a correct verdict from one
            // reached on the previous track's format.
            TrackLog.d(
                TAG,
                "'${target.title}' is already playing $playingMime from cache; no second look needed",
                about = mediaId,
            )
            return false
        }
        if (target.title.isBlank()) {
            asked += mediaId
            return false
        }
        pending[mediaId] = Pending(target, inFlight = null, playing = playing)
        NerdStats.onLosslessRaceStart(mediaId)
        TrackLog.d(
            TAG,
            "'${target.title}' is playing ${playing?.summary ?: "an unmeasured stream"} from cache " +
                "and was never resolved; looking for a better copy",
            about = mediaId,
        )
        return true
    }

    /**
     * Looks for a stream that actually satisfies the request, for a track
     * already playing.
     *
     * The track stays in [NerdStats.racingLossless] when this returns a stream
     * — the caller ends it once the swap has landed or been given up on. The
     * badge describes the *upgrade*, not the search behind it, and those stop
     * being the same thing as soon as the search can finish before the track
     * it was for comes round. That is now the ordinary case: a track is
     * resolved while its predecessor plays, so by the time a listener is
     * hearing it the lookup has often been sitting on the answer for a minute.
     * Ended here, "Upgrading Quality" was drawn for the few milliseconds
     * between the track becoming current and this returning, and the audio
     * then changed five seconds later with nothing on screen having said so.
     *
     * @param playingDurationSec the runtime the *decoder* reports, which is
     *   the one thing here that is measured rather than claimed. A candidate
     *   has to match it — see [SourceResolver.upgradeFor].
     * @return the better stream, or null if there isn't one, in which case
     *   this track is never asked about again.
     */
    /**
     * Computes the duration to match against during an upgrade.
     * When runtime decoder duration differs severely from the known catalogue
     * duration (e.g. a 3:29 video edit playing for a 5:02 album track), the
     * authoritative catalogue duration is preserved so the correct recording can
     * be found.
     */
    fun effectiveTargetDuration(expectedSec: Int?, playingSec: Int?): Int? {
        return if (expectedSec != null && playingSec != null &&
            TrackMatcher.isSevereMismatch(expectedSec, playingSec)
        ) {
            expectedSec
        } else {
            playingSec ?: expectedSec
        }
    }

    suspend fun lookAgain(mediaId: String, playingDurationSec: Int?): SourceStream? {
        val waiting = pending[mediaId] ?: return null
        var found: SourceStream? = null
        /**
         * Whether the search got as far as an answer, as opposed to being
         * cancelled on its way to one. The difference is the whole of what
         * [asked] is allowed to mean.
         */
        var answered = false
        val expectedSec = waiting.target.durationSec
        val effectiveDurationSec = effectiveTargetDuration(expectedSec, playingDurationSec)
        if (expectedSec != null && playingDurationSec != null &&
            TrackMatcher.isSevereMismatch(expectedSec, playingDurationSec)
        ) {
            TrackLog.w(
                TAG,
                "playing duration ($playingDurationSec s) drifted severely from catalogue duration ($expectedSec s); preserving catalogue duration for upgrade",
                about = mediaId,
            )
        }
        return try {
            // The lookup that was still running when the fallback won the race
            // gets first refusal: what it returns is the stream that would
            // have played with no seam at all had it been a few seconds
            // quicker.
            //
            // It is not taken on trust, though, and the reason is the whole
            // difference between where it was going to be used and where it is
            // used now. The live path's match is made against a runtime
            // *claimed* by whoever queued the track, and where nothing in the
            // results agrees with that runtime, [SourceResolver.preferred]
            // lets the title and artist decide alone — correctly, for picking
            // what to play from the start. Cutting into a track already
            // playing is a stricter question, and it gets the stricter test
            // that [SourceResolver.upgradeFor] applies to its own candidates,
            // against the length the decoder is reporting. Measured here, the
            // difference was a 189-second cut swapped into a 163-second song,
            // which played for five seconds of silence and was then put back.
            waiting.inFlight?.let { lookup ->
                val late = runCatching { lookup.await() }.getOrNull()
                val slack = SourceResolver.upgradeSlackSec()
                val sameLength = late != null &&
                    SourceResolver.sameRecordingAs(late.durationSec, effectiveDurationSec, slack)
                // The live lookup logs "substituted … at <format>" on finding
                // this, so a refusal that said nothing read as a swap that had
                // happened. Named, with both runtimes and the bar between them.
                if (late != null && !sameLength) {
                    TrackLog.d(
                        TAG,
                        "'${waiting.target.title}': the live lookup's ${late.format.summary} runs " +
                            "${late.durationSec ?: "?"}s against ${effectiveDurationSec ?: "?"}s playing, " +
                            "outside the ±${slack}s tolerance; searching again",
                        about = mediaId,
                    )
                }
                if (late != null && sameLength &&
                    SourceResolver.worthSwapping(late.format, waiting.playing)
                ) {
                    found = late
                    if (needsLosslessFollowUp(late.format)) {
                        followUps[mediaId] = waiting.copy(
                            target = waiting.target.copy(durationSec = effectiveDurationSec),
                            inFlight = null,
                            playing = late.format,
                            servedBy = late.sourceConfigId,
                        )
                    }
                    answered = true
                    return late
                }
            }
            // It finished with nothing better, so the question gets asked
            // again from scratch — this time waiting on every module, which is
            // what the live path could not afford to do. The source already
            // serving the track is left out — see [SourceResolver.upgradeFor].
            SourceResolver.upgradeFor(
                waiting.target.copy(durationSec = effectiveDurationSec),
                playing = waiting.playing,
                servedBy = waiting.servedBy,
            ).also {
                found = it
                if (it != null && needsLosslessFollowUp(it.format)) {
                    followUps[mediaId] = waiting.copy(
                        target = waiting.target.copy(durationSec = effectiveDurationSec),
                        inFlight = null,
                        playing = it.format,
                        servedBy = it.sourceConfigId,
                    )
                }
                answered = true
            }
        } finally {
            if (answered) {
                // The question has now been asked, whatever the answer. Leaving
                // it pending would re-run the whole search on every pause and
                // resume, and leaving it out of [asked] would let
                // [adoptUnresolved] offer the same track again at the next
                // progress sample.
                pending.remove(mediaId)
                asked += mediaId
            }
            // Otherwise the search was cancelled — the queue moved on while it
            // was still running — and *nothing was learned*. The track is left
            // exactly as it was found: still pending, still worth asking about
            // if the listener comes back to it.
            //
            // It was not, and that was the single biggest hole in this feature.
            // Two seconds on another track was enough to record a search that
            // never finished as a settled "nothing better exists", and the
            // track then played on at its original bitrate for the rest of the
            // session with no badge, no search and no way back:
            //
            // ```
            //   21:36:44  'double take' … looking for a better copy
            //   21:36:46  TIMING track selected: e-9zmBhCfmk
            //   21:36:48  TIMING track selected: IYOfGK5Zos4   ← and nothing
            // ```
            //
            // Only a *no* ends the race here. A yes leaves the badge up for
            // the caller to close out when the swap it describes has actually
            // happened — see this function's own documentation.
            if (found == null) NerdStats.onLosslessRaceEnd(mediaId)
        }
    }

    /**
     * A fresh play of [mediaId] has begun: re-open the "already asked" verdict if it no longer describes
     * what plays. [asked] is meant to last one playback, but it is keyed by media id, so a replay read
     * the old base cache entry and was refused a second look.
     *
     * Guarded on the marker: upgraded and hand-reverted items are already excluded by
     * [couldStillUpgrade]. A progress sample never comes through here.
     *
     * @param rendition the item's [MARKER] via [cacheTag]; null for an ordinary entry. Not a `Uri`,
     *   which is a framework stub under unit test.
     */
    fun onPlaybackStarted(mediaId: String, rendition: String?) {
        if (rendition != null) return
        asked -= mediaId
    }

    /**
     * Whether [mediaId] is known to be playing YouTube's own copy, so the player menu offers upgrade
     * rather than revert. A failed upgrade returns the track to YouTube without pinning it
     * ([OriginalVersion][com.meth.music.playback.OriginalVersion]), so the pin alone is not enough.
     *
     * Both are required:
     *  - no upgrade marker on the item ([StreamChoice] still names YouTube after a successful swap);
     *  - a recorded choice that is not a substitute. With none (playing from cache), the entry's origin
     *    tag decides; with no tag either, revert stays on offer.
     *
     * @param cachedOrigin who filled the cache entry, see [AudioCache.originOf].
     */
    fun isKnownToBePlayingYouTubesOwn(
        mediaId: String,
        rendition: String?,
        cachedOrigin: AudioCache.Origin? = null,
    ): Boolean {
        if (rendition != null) return false
        if (StreamChoice.of(mediaId) != null) return !StreamChoice.isSubstitute(mediaId)
        return cachedOrigin == AudioCache.Origin.YOUTUBE
    }

    /**
     * Test seam. [couldStillUpgrade] cannot answer this on its own — it also
     * consults [SourceResolver.canSubstituteForYouTube], which needs a
     * populated registry — so the verdict is read directly to keep the scoping
     * of [asked] testable without standing a source list up around it.
     */
    internal fun hasAnsweredFor(mediaId: String): Boolean = mediaId in asked

    /** Test seam: puts [mediaId] in the state a completed second look leaves it. */
    internal fun markAnsweredForTest(mediaId: String) {
        asked += mediaId
    }

    /** Abandons the second look for [mediaId] — the queue has moved on. */
    fun forget(mediaId: String) {
        pending.remove(mediaId)?.inFlight?.cancel()
        followUps.remove(mediaId)?.inFlight?.cancel()
        forced.remove(mediaId)
        shelved.remove(mediaId)
        auditioning -= mediaId
        // A request made by hand is about the track the listener was listening
        // to. Once the queue has moved off it there is nothing left to honour,
        // and an exemption that outlived its moment would let the next visit to
        // the track re-run a search that has already been answered.
        handAsked -= mediaId
        NerdStats.onLosslessRaceEnd(mediaId)
    }

    /**
     * Tracks the listener has asked to upgrade themselves.
     *
     * The one exemption from [couldStillUpgrade]'s marker rule, and it needs to
     * be an exemption rather than a rewritten item. A reverted track is playing
     * its `q=original` rendition; the ordinary way to make it a candidate again
     * would be to put the unmarked item back, and that costs a break in the
     * audio *before* anything better has even been looked for — the listener
     * hears the same YouTube copy stop and restart, and then stop again when
     * the upgrade actually lands. Two cuts, one of which bought nothing.
     *
     * Left in place, the marked item is upgraded exactly like any other: the
     * search runs under the music, the audition proves the replacement, and
     * [upgradedUri] takes the `direct_youtube` out of the URI it builds so the
     * one cut the listener does hear is the one that changes the audio.
     */
    private val handAsked = java.util.Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    /**
     * Re-opens the upgrade question for [mediaId] because the listener asked
     * it — the player menu's "Upgrade quality", see
     * [PlaybackService.upgradeQualityNow][com.meth.music.playback.PlaybackService].
     *
     * Both sets this clears hold a *no*: asked and answered, or broke on its
     * last swap. Each is the right answer for the automatic path, which has no
     * way to know anything has changed and would otherwise never look at this
     * track again for the rest of the session. Neither survives being
     * contradicted by the listener.
     *
     * Nothing else is disturbed: a lookup already in flight for this track is
     * the answer being waited for, not a stale one, and the item it was started
     * against is the item still playing.
     */
    fun askByHand(mediaId: String) {
        handAsked += mediaId
        asked -= mediaId
        refused -= mediaId
    }

    /**
     * Drops the second-look state for every track, because the player it was about is gone.
     *
     * This state is process-scoped but the player is scoped to [PlaybackService][PlaybackService], and
     * Android often keeps the process for a new service. A successful upgrade left the id in [asked], so
     * the next service played the lossy cache copy and never looked again. Called from
     * [PlaybackService.onCreate].
     *
     * [StreamChoice] is deliberately not reset: cache entries outlive the process, and a different
     * source for a half-filled one corrupts it.
     */
    fun forgetLastSession() {
        // Via [forget] rather than by clearing the maps, so a track still being
        // auditioned or still holding a live lookup is torn down properly — and
        // so the badge for it goes out with it.
        (pending.keys + followUps.keys + forced.keys + shelved.keys + auditioning).forEach(::forget)
        asked.clear()
        refused.clear()
    }

    /**
     * The quality ceiling just dropped — Settings, a move onto mobile data, or
     * the watch taking the music. Everything here that was found, or is still
     * being looked for, under the old one stops counting.
     *
     *  - A live lookup still running for a [pending] track was started against
     *    sources the new ceiling may not pay for. It is cancelled, and the
     *    track left pending, so the second look runs [SourceResolver.upgradeFor]
     *    afresh against the sources the new ceiling allows.
     *  - [followUps] only ever exist to chase a lossless copy, which a lowered
     *    ceiling is by definition no longer asking for.
     *  - A [shelved] or [forced] stream from a source the new ceiling skips is
     *    dropped — except a forced one in [keep]: that is the copy the player
     *    is reading right now, and every re-open of it has to reach the same
     *    bytes. It plays out and the next track honours the new ceiling.
     */
    fun onCeilingLowered(keep: Set<String>, permitted: (SourceStream) -> Boolean) {
        pending.replaceAll { _, waiting ->
            waiting.inFlight?.cancel()
            waiting.copy(inFlight = null)
        }
        followUps.values.forEach { it.inFlight?.cancel() }
        followUps.clear()
        shelved.entries.removeIf { !permitted(it.value) }
        forced.entries.removeIf { (mediaId, renditions) ->
            if (mediaId in keep) return@removeIf false
            renditions.entries.removeIf { !permitted(it.value) }
            renditions.isEmpty()
        }
    }

    // ── Handing the stream to the player ────────────────────────────────────

    /** Parks [stream] for [mediaId]'s [rendition] (`hifi`, `hifi-2`, …). */
    fun force(mediaId: String, rendition: String, stream: SourceStream) {
        forced.computeIfAbsent(mediaId) { ConcurrentHashMap() }[rendition] = stream
    }

    /** Test seam: the forced stream for one track rendition, or null. */
    internal fun forcedFor(mediaId: String?, rendition: String?): SourceStream? =
        if (mediaId == null || rendition == null || !rendition.startsWith(UPGRADED)) null
        else forced[mediaId]?.get(rendition)

    /**
     * Drops one candidate rendition's stream after a failed audition, leaving
     * every other rendition of the track (notably the one still playing) alone.
     */
    fun forgetRendition(mediaId: String, rendition: String) {
        val renditions = forced[mediaId] ?: return
        renditions.remove(rendition)
        if (renditions.isEmpty()) forced.remove(mediaId, renditions)
    }

    /**
     * Re-arms the lossless pass only after the lossy stream has actually
     * swapped in. A failed audition must leave the original search as the last
     * word rather than triggering a second interruption attempt.
     */
    fun continueAfterLossySwap(mediaId: String): Boolean {
        val next = followUps.remove(mediaId) ?: return false
        pending[mediaId] = next
        asked -= mediaId
        NerdStats.onLosslessRaceStart(mediaId)
        return true
    }

    /**
     * The upgraded stream for a request carrying the [MARKER], or null.
     *
     * Read rather than consumed: ExoPlayer reopens a source more than once
     * over a track's life — a seek past the buffer, a resumed playback, a
     * cache miss — and each of those has to arrive at the same bytes.
     */
    fun forcedStream(uri: Uri): SourceStream? {
        val rendition = uri.getQueryParameter(MARKER) ?: return null
        if (!rendition.startsWith(UPGRADED)) return null
        // METH: a source's song (a Spotify song) has no "v": it is found by its queue id.
        val mediaId = uri.getQueryParameter("v") ?: mediaIdIn(uri) ?: return null
        return forcedFor(mediaId, rendition)
    }

    /** The same URI, marked so Media3 rebuilds it and each upgrade gets its own cache entry. */
    fun upgradedUri(uri: String): String {
        // This marker is always appended by this method, so retaining the URI
        // as text avoids reparsing an otherwise opaque custom URI and keeps
        // the generation logic usable in plain JVM tests.
        val markerStart = "&$MARKER="
        val previous = uri.substringAfter(markerStart, missingDelimiterValue = "")
            .substringBefore('&')
            .ifBlank { null }
            // The rendition a revert installed is not a generation of upgrade
            // to count from — it is the thing being upgraded away from. Read as
            // one, the first swap after a revert came out as `hifi-2`, which
            // [PlaybackService.swapPointFor] refuses outright, so the lossless
            // pass that normally follows a lossy improvement could never run.
            ?.takeUnless { it == ORIGINAL }
        val previousGeneration = previous
            ?.removePrefix("$UPGRADED-")
            ?.toIntOrNull()
            ?: 1
        val tag = if (previous == null) UPGRADED else "$UPGRADED-${previousGeneration + 1}"
        // Upgrade markers are appended by this method and are always the final
        // parameter. Replacing rather than duplicating it matters: Android
        // returns the first duplicate, which would send the second stream back
        // into the first upgrade's cache entry.
        return uri.substringBefore(markerStart)
            // The one parameter that has to be dropped rather than carried
            // over. A reverted item says "this exact YouTube rendition,
            // immediately", and the resolving data source honours that before
            // it ever looks for a forced stream — so an upgrade built on top of
            // one would cut the audio and be handed back the very copy it was
            // replacing. It is gone from the item because the listener asked
            // for it to be; see [askByHand].
            .replace("&$DIRECT_YOUTUBE_PARAMETER=1", "") + "$markerStart$tag"
    }

    /**
     * The suffix that keeps an upgraded track's bytes off the copy it
     * replaced — see [AudioCache]'s key factory for why sharing one entry
     * between two renditions corrupts both.
     */
    fun cacheTag(uri: Uri): String? = uri.getQueryParameter(MARKER)
}
