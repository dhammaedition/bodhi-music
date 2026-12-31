package app.kilex.extension.spotify.mirror

import app.kilex.extension.spotify.SpotifyGql
import app.kilex.extension.spotify.SpotifyRows
import com.meth.music.data.TrackLog
import com.meth.music.extension.ExtSong
import com.meth.music.extension.ListenState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.text.Normalizer

/**
 * METH: sends what the listener hears in METH to their Spotify history, Wrapped and top artists.
 *
 * While METH plays a song that Spotify has, a hidden Spotify Connect device named "METH" plays the
 * same song at the same place with the [SilentPlayer]: nothing is heard or decoded, but Spotify
 * gets the same requests and reports as from its Web Player, so the listen counts. The device
 * pauses, seeks and changes song with METH, stops at the song's end (never Spotify's autoplay),
 * and leaves Spotify Connect a minute after METH stops.
 *
 * It never takes playback from another device that is playing (the listener's Spotify app), and
 * never skips or blocks an ad: a song Spotify wants to put an ad before is simply not sent.
 */
internal object SpotifyMirror {
    private const val TAG = "KilexSpotify"
    private const val PREPARED_TRACK_LIMIT = 24
    private const val PREPARE_TIMEOUT_MS = 60_000L
    private const val LOAD_TIMEOUT_MS = 60_000L
    private const val AWAIT_SONG_OR_AD_MS = 60_000L
    private const val ENGINE_START_TIMEOUT_MS = 60_000L
    private const val IDLE_KEEPALIVE_MS = 5_000L
    private const val SEEK_SLACK_MS = 3_000L
    private const val RELINK_LOOKUP_MS = 2_000L
    /** A link this close to expiry is treated as expired before it reaches the player. */
    private const val LINK_EXPIRY_MARGIN_MS = 2_000L
    private const val RETRY_START_MS = 12_000L
    private const val RETRY_AFTER_DROP_MS = 5_000L
    /** The name BODHI MUSIC shows in Spotify Connect (MirrorPlatform). */
    private const val OWN_DEVICE_NAME = "BODHI MUSIC"

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, failure -> reportFailure(failure) },
    )
    private val wanted = MutableStateFlow<ListenState?>(null)
    @Volatile private var worker: Job? = null
    @Volatile private var retryJob: Job? = null
    private var idle: Job? = null

    private var engine: NativeEngine? = null
    private var silent: SilentPlayer? = null
    /** One change of the device at a time: METH's play state, and a song METH asks to hear. */
    private val lock = kotlinx.coroutines.sync.Mutex()
    /** Spotify ids METH asked to hear ([audio]) this session: their states are followed even if another device plays. */
    private val heardIds = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
    private var engineScope: CoroutineScope? = null
    private var startFailedAt = 0L
    /** The Spotify track the device has now, and whether it plays. */
    private var mirrored: String? = null
    private var mirroredTrackUri: String? = null
    private var mirroredPlaying = false
    private var adWaiting: String? = null
    /** The track another Spotify device is playing now, for the status line; null when none. */
    @Volatile private var externalUri: String? = null
    /**
     * Every device id METH has used this run. When Spotify's connection drops, METH comes back as
     * a new device, but Spotify can keep the old one ("METH") as the active player for a while.
     * That old device is us, not someone else listening, so it must never stop listens being sent.
     */
    private val ownDeviceIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    /** METH key -> Spotify track id ("" when Spotify has no match). */
    private val matches = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 500
    }

    @Volatile var status: String = "Off"
        private set

    fun update(state: ListenState?) {
        wanted.value = state
        if (worker?.isActive != true) synchronized(this) {
            if (worker?.isActive != true) worker = scope.launch {
                wanted.collect { next ->
                    lock.withLock {
                        try {
                            apply(next)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            fail(failure)
                        }
                    }
                }
            }
        }
    }

    private suspend fun apply(state: ListenState?) {
        idle?.cancel()
        if (state == null) {
            pauseMirror()
            // Keep the Connect device registered while METH is idle so Spotify sees it.
            idle = scope.launch {
                delay(IDLE_KEEPALIVE_MS)
                lock.withLock { if (wanted.value == null) engine() }
            }
            return
        }
        val id = spotifyId(state)
        if (id == null) {
            pauseMirror()
            status = "Not on Spotify: ${state.title}"
            return
        }
        val e = engine() ?: run {
            scheduleRetry()
            return
        }
        val heard = id in heardIds
        // Someone is listening on another device (their Spotify app): leave it alone. Not for a
        // song METH plays aloud from Spotify: the listener chose to hear it here.
        val cluster = e.cluster.value
        val active = cluster?.devices?.firstOrNull { it.id == cluster.activeDeviceId }
        val activeIsUs = cluster?.activeDeviceId in ownDeviceIds || active?.name == OWN_DEVICE_NAME
        if (!heard && cluster != null && cluster.activeDeviceId != null && cluster.activeDeviceId != e.deviceId && !cluster.paused && !activeIsUs) {
            status = "Spotify is playing on ${active?.name ?: "another device"}, so this one isn't sent"
            mirrored = null
            mirroredTrackUri = null
            return
        }
        val uri = "spotify:track:$id"
        val playableUri = if (mirrored == uri) mirroredTrackUri ?: uri else resolveTrackUri(e, uri)
        val position = state.positionMs + if (state.playing) (System.currentTimeMillis() - state.atMs).coerceAtLeast(0) else 0
        val loaded = e.now.value?.takeIf { it.uri == uri || it.uri == playableUri }
        // Direct audio may already have started this track while the app was
        // preparing it. Adopt that load instead of resetting its position.
        if (loaded != null && mirrored != uri) {
            mirrored = uri
            mirroredTrackUri = loaded.uri
            mirroredPlaying = loaded.playing
        }
        // The same song again after it ended here (repeat one, or played twice): a new listen.
        val endedHere = loaded != null && !loaded.playing && !loaded.buffering &&
            loaded.positionMs >= loaded.durationMs - 2_000
        if (mirrored != uri || loaded == null || (endedHere && state.playing && position < SEEK_SLACK_MS)) {
            if (adWaiting == uri) return
            val since = e.clockMs()
            e.lowestQuality = !heard
            if (heard) silent?.heard?.addAll(listOf(uri, playableUri))
            e.play(uri, uri)
            mirrored = uri
            mirroredTrackUri = playableUri
            mirroredPlaying = true
            if (!e.awaitLoaded(uri, since, LOAD_TIMEOUT_MS, playableUri)) {
                status = if (adWaiting == uri) "Spotify has an ad waiting; this song isn't sent" else "Spotify didn't start ${state.title}"
                // A mirror-only failure must retry on the next state; a heard track is
                // already streaming in METH and keeps its one-shot behaviour.
                if (!heard) {
                    mirrored = null
                    mirroredTrackUri = null
                    mirroredPlaying = false
                }
                return
            }
            if (position > SEEK_SLACK_MS) e.seekTo(position)
            // An initial buffering emission at the start is not a pause. Leave the
            // engine playing so a real pause right after still pauses via the state path.
            if (!state.playing && position > SEEK_SLACK_MS) {
                e.pause()
                mirroredPlaying = false
            } else if (!state.playing) {
                mirroredPlaying = true
            }
            status = "Sending your listen: ${state.title}"
            TrackLog.i(TAG, "mirror: $uri at ${position / 1000}s${if (state.playing) "" else " (paused)"}")
            return
        }
        if (state.playing != mirroredPlaying) {
            if (state.playing) e.resume() else e.pause()
            mirroredPlaying = state.playing
        }
        val now = e.now.value
        if (now != null && (now.uri == uri || now.uri == playableUri)) {
            val there = now.positionMs + if (now.playing) e.clockMs() - now.atMs else 0
            if (kotlin.math.abs(there - position) > SEEK_SLACK_MS) e.seekTo(position)
        }
        status = if (state.playing) "Sending: ${state.title}" else "Paused: ${state.title}"
    }

    private suspend fun resolveTrackUri(e: NativeEngine, uri: String): String =
        withTimeoutOrNull(RELINK_LOOKUP_MS) {
            try {
                e.playableTrackUri(uri)
            } catch (failure: Exception) {
                when (failure) {
                    is CancellationException, is EngineException.Unauthorized -> throw failure
                    is IOException, is EngineException -> uri
                    else -> throw failure
                }
            }
        } ?: uri

    /**
     * METH plays Spotify song [id] aloud: the device loads it as Spotify's own players do (so an
     * ad Spotify wants first is never skipped: then nothing is returned and the song isn't
     * played), and the file's links go to METH's player. The clock follows METH from [update].
     */
    /** METH: songs being looked up ahead ([prepare]), by Spotify uri. */
    private val preparing = LinkedHashMap<String, Deferred<PlayableMedia?>>(16, 0.75f, true)

    /**
     * METH: gets song [id] ready before it is heard: the device is started, the file looked up
     * and the licence server's certificate fetched. Nothing is played or reported, and no audio
     * is downloaded (three small requests), so it costs almost no data or battery.
     */
    suspend fun prepare(id: String) {
        prepared("spotify:track:$id")
        val e = engine ?: return
        runCatching { e.licenceChannel().serviceCertificate() }
    }

    private suspend fun prepared(uri: String): PlayableMedia? = withTimeoutOrNull(PREPARE_TIMEOUT_MS) {
        repeat(2) {
            val job = synchronized(preparing) {
                preparing.getOrPut(uri) {
                    if (preparing.size >= PREPARED_TRACK_LIMIT) {
                        val oldest = preparing.entries.firstOrNull { entry -> entry.value.isCompleted }
                            ?: return@withTimeoutOrNull null
                        preparing.remove(oldest.key)
                    }
                    scope.async(start = CoroutineStart.LAZY) {
                        val e = engine ?: lock.withLock { engine() } ?: return@async null
                        try {
                            withTimeoutOrNull(PREPARE_TIMEOUT_MS) { e.prepare(uri) }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            TrackLog.w(TAG, "prepare $uri: ${failure.message}")
                            null
                        }
                    }
                }
            }
            val media = job.await()
            val now = System.currentTimeMillis()
            if (media != null && media.expiresAtMs - 60_000 > now) {
                return@withTimeoutOrNull media
            }
            synchronized(preparing) {
                if (preparing[uri] === job) preparing.remove(uri)
            }
            if (media == null || media.expiresAtMs > now) return@withTimeoutOrNull media
        }
        null
    }

    /**
     * METH: a prepared song is handed to METH's player at once and the device is told to play it
     * alongside (its listen still counts). Free accounts too, as Melo does: the file picked for
     * them is the 128 kbit/s one Spotify allows Free ([Resolver.chooseFile]). Only when the file
     * can't be found does a Free song fall back to [freeAudio].
     */
    private suspend fun premiumStart(id: String): com.meth.music.extension.ExtAudio? {
        val uri = "spotify:track:$id"
        val media = prepared(uri) ?: return null
        heardIds += id
        scope.launch {
            lock.withLock {
                val e = engine() ?: return@withLock
                val playableUri = media.trackUri
                silent?.heard?.addAll(listOf(uri, playableUri))
                val loaded = e.now.value
                if (mirrored == uri && loaded != null && (loaded.uri == uri || loaded.uri == playableUri)) {
                    return@withLock
                }
                val since = e.clockMs()
                e.lowestQuality = false
                e.play(uri, uri)
                mirrored = uri
                mirroredTrackUri = playableUri
                mirroredPlaying = true
                e.awaitLoaded(uri, since, LOAD_TIMEOUT_MS, playableUri)
            }
        }
        status = "Playing from Spotify"
        TrackLog.i(TAG, "audio: $uri to METH's player at once (${if (app.kilex.extension.spotify.SpotifyEdits.premium() == true) "Premium" else "Free"}, ${media.format})")
        return media.toExtAudio()
    }

    suspend fun audio(id: String): com.meth.music.extension.ExtAudio? =
        premiumStart(id) ?: freeAudio(id)

    /**
     * METH: Premium only: song [id]'s file for METH's player to load ahead, like any next song,
     * with nothing played or reported here. The device starts it when METH says it is heard
     * ([update] with the song: it is followed then even if another device plays). Free: null,
     * so the full load (and any ad Spotify wants) still comes first.
     */
    suspend fun file(id: String): com.meth.music.extension.ExtAudio? {
        val uri = "spotify:track:$id"
        val media = prepared(uri) ?: return null
        heardIds += id
        TrackLog.i(TAG, "file: $uri to METH ahead (nothing played yet, ${media.format})")
        return media.toExtAudio()
    }

    /**
     * METH: a Free account's song: Spotify starts it on its side first. When Spotify puts an ad
     * before it, the ad plays aloud in full (as in Spotify's own app), then the song is asked for
     * again. If Spotify still holds the ad after it was heard, the device starts afresh (a new
     * device has no ad waiting) and the song plays. An ad is never skipped unheard.
     */
    private suspend fun freeAudio(id: String): com.meth.music.extension.ExtAudio? = lock.withLock {
        heardIds += id
        var e = engine() ?: return@withLock null
        var player = silent ?: return@withLock null
        val uri = "spotify:track:$id"
        val playableUri = if (mirrored == uri) mirroredTrackUri ?: uri else resolveTrackUri(e, uri)
        player.heard.addAll(listOf(uri, playableUri))
        val ready = player.relayed.value?.takeIf {
            (it.trackUri == uri || it.trackUri == playableUri) && mirrored == uri &&
                e.now.value?.uri == it.trackUri &&
                it.expiresAtMs > System.currentTimeMillis() + LINK_EXPIRY_MARGIN_MS
        }
        val media = ready ?: try {
            var heardAd = false
            var got: PlayableMedia? = null
            for (attempt in 0 until 3) {
                adWaiting = null
                val since = e.clockMs()
                e.lowestQuality = false
                e.playAds = !heardAd
                e.play(uri, uri)
                mirrored = uri
                mirroredTrackUri = playableUri
                mirroredPlaying = true
                when (awaitSongOrAd(e, uri, playableUri, since)) {
                    Start.SONG -> {
                        if (!e.awaitLoaded(uri, since, LOAD_TIMEOUT_MS, playableUri)) break
                        got = player.relayed.value?.takeIf {
                            (it.trackUri == uri || it.trackUri == playableUri) &&
                                it.expiresAtMs > System.currentTimeMillis() + LINK_EXPIRY_MARGIN_MS
                        }
                        break
                    }
                    Start.AD -> {
                        val ad = e.adPlaying.value
                        status = "Spotify ad${ad?.advertiser?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}: your song plays after it"
                        TrackLog.i(TAG, "audio: Spotify plays an ad before $uri (${(ad?.durationMs ?: 0) / 1000} s), heard in full")
                        withTimeoutOrNull((ad?.durationMs ?: 30_000) + 20_000) { e.adPlaying.first { it == null } }
                        heardAd = true
                    }
                    Start.AD_HELD -> {
                        // The ad was heard, but Spotify still has it first: a new device has none waiting.
                        if (!heardAd) break
                        TrackLog.i(TAG, "audio: Spotify kept the heard ad; the device starts afresh for $uri")
                        closeEngine()
                        e = engine() ?: break
                        player = silent ?: break
                        player.heard.addAll(listOf(uri, playableUri))
                    }
                    Start.NOTHING -> break
                }
            }
            got ?: run {
                status = if (adWaiting == uri) "Spotify has an ad waiting; this song isn't played" else "Spotify didn't start the song"
                TrackLog.i(TAG, "audio: $uri not given ($status)")
                return@withLock null
            }
        } finally {
            e.playAds = false
        }
        status = "Playing from Spotify"
        TrackLog.i(TAG, "audio: $uri to METH's player (${media.format})")
        media.toExtAudio()
    }

    private fun PlayableMedia.toExtAudio() = com.meth.music.extension.ExtAudio(
        urls = cdnUrls,
        headers = cdnHeaders,
        durationMs = durationMs,
        codec = "aac",
        kbps = bitrate.takeIf { it > 0 }?.let { if (it > 1000) it / 1000 else it },
    ).also { audio ->
        segments.lastOrNull()?.let { last ->
            audio.ranges = com.meth.music.extension.ExtAudioRanges(
                length = last.byteRange.last + 1,
                fragmentStarts = segments.map { it.byteRange.first },
            )
        }
    }

    private enum class Start { SONG, AD, AD_HELD, NOTHING }

    /**
     * What Spotify started after a play sent at [since]: the song, an ad played aloud, an ad it
     * holds first that is not played, or nothing within 15 seconds.
     */
    private suspend fun awaitSongOrAd(e: NativeEngine, uri: String, playableUri: String, since: Long): Start {
        val until = System.currentTimeMillis() + AWAIT_SONG_OR_AD_MS
        while (System.currentTimeMillis() < until) {
            val now = e.now.value
            if (now != null && (now.uri == uri || now.uri == playableUri) && now.atMs >= since) return Start.SONG
            if (e.adPlaying.value != null) return Start.AD
            if (adWaiting == uri) return Start.AD_HELD
            delay(100)
        }
        return Start.NOTHING
    }

    /** The Widevine licence for METH's player, through the device's own licence channel. */
    suspend fun licence(challenge: ByteArray): ByteArray? {
        val e = engine ?: lock.withLock { engine() } ?: return null
        return runCatching { e.licenceChannel().licence(challenge) }.onFailure { TrackLog.w(TAG, "audio licence: ${it.message}") }.getOrNull()
    }

    suspend fun certificate(): ByteArray? {
        val e = engine ?: lock.withLock { engine() } ?: return null
        return runCatching { e.licenceChannel().serviceCertificate() }.getOrNull()
    }

    private suspend fun pauseMirror() {
        val e = engine ?: return
        if (mirrored != null && mirroredPlaying) runCatching { e.pause() }
        mirroredPlaying = false
        if (mirrored != null) status = "Paused"
    }

    /** The song's Spotify id: its own when it came from Spotify, else an exact match by title, artist and length. */
    private suspend fun spotifyId(state: ListenState): String? {
        state.serviceId?.let { return it }
        synchronized(matches) { matches[state.key] }?.let { return it.ifEmpty { null } }
        val found = runCatching {
            SpotifyGql.search.tracks("${state.title} ${state.artist}", 0, 5).items.map(SpotifyRows::song)
        }.getOrNull() ?: return null
        val title = plain(state.title)
        val artist = plain(state.artist.substringBefore(',').substringBefore('&'))
        fun sameLength(s: ExtSong) = state.durationMs <= 0 || s.durationMs <= 0 || kotlin.math.abs(s.durationMs - state.durationMs) <= 3_000
        fun sameTitle(s: ExtSong) = title.isNotEmpty() && plain(s.title).let { it == title || it.startsWith("$title ") }
        val match = found.firstOrNull { s -> sameTitle(s) && plain(s.artist).contains(artist) && sameLength(s) }?.id
            // METH: the artist spelled another way (Kessoku Band, 結束バンド): the title alone, at the same length.
            ?: (if (state.durationMs > 0) runCatching {
                SpotifyGql.search.tracks(state.title, 0, 8).items.map(SpotifyRows::song)
            }.getOrNull().orEmpty().firstOrNull { s -> sameTitle(s) && s.durationMs > 0 && sameLength(s) }?.id else null)
        synchronized(matches) { matches[state.key] = match.orEmpty() }
        return match
    }

    private fun plain(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")
        .replace(Regex("\\s*[(\\[].*?[)\\]]"), "")
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private suspend fun engine(): NativeEngine? {
        engine?.let { return it }
        if (System.currentTimeMillis() - startFailedAt < RETRY_START_MS) return null
        val job = SupervisorJob()
        val s = CoroutineScope(
            job + Dispatchers.IO + CoroutineExceptionHandler { _, failure -> reportFailure(failure, job) },
        )
        val player = SilentPlayer(OkHttpEngineHttp, s)
        val e = NativeEngine(OkHttpEngineHttp, SpotifyTokenSource, OkHttpEngineSockets, player, SystemEnvironment, methEngineConfig(), s)
        e.lowestQuality = true
        e.followAdvance = false
        e.passAds = false
        e.setMuted(true)
        s.launch {
            e.events.collect { ev ->
                when (ev) {
                    is EngineEvent.AdBreak -> { adWaiting = mirrored; TrackLog.i(TAG, "mirror: ad waiting, song not sent") }
                    is EngineEvent.Disconnected -> lock.withLock {
                        if (engine === e) {
                            TrackLog.w(TAG, "mirror: Spotify connection closed")
                            dropEngine()
                            scheduleRetry()
                        }
                    }
                    is EngineEvent.Failure -> TrackLog.w(TAG, "mirror: ${ev.message}")
                    is EngineEvent.StateReported -> if (ev.debugSource == "played_threshold_reached") TrackLog.i(TAG, "mirror: listen counted")
                    else -> {}
                }
            }
        }
        var started = false
        try {
            started = withTimeoutOrNull(ENGINE_START_TIMEOUT_MS) { e.start(); true } == true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            fail(failure)
        } finally {
            if (!started) {
                e.disconnect()
                job.cancel()
            }
        }
        if (!started) {
            startFailedAt = System.currentTimeMillis()
            if (status == "Off") status = "Couldn't reach Spotify"
            return null
        }
        TrackLog.i(TAG, "mirror: device METH registered")
        ownDeviceIds += e.deviceId
        engine = e
        engineScope = s
        silent = player
        // The registration answer already carried the account's cluster.
        noteCluster()
        return e
    }

    private fun dropEngine() {
        engine?.disconnect()
        silent?.stop()
        engine = null
        silent = null
        mirrored = null
        mirroredTrackUri = null
        mirroredPlaying = false
        adWaiting = null
        externalUri = null
        synchronized(preparing) {
            preparing.values.forEach { it.cancel() }
            preparing.clear()
        }
        engineScope?.coroutineContext?.get(Job)?.cancel()
        engineScope = null
    }

    /** Re-registers the hidden device while a song is still playing after a drop. */
    private fun scheduleRetry() {
        if (retryJob?.isActive == true) return
        retryJob = scope.launch {
            while (isActive && wanted.value != null) {
                delay(RETRY_AFTER_DROP_MS)
                if (engine != null) return@launch
                try {
                    lock.withLock { wanted.value?.let { apply(it) } }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    fail(failure)
                }
            }
        }
    }

    /**
     * METH: reads the account's Connect cluster after the engine publishes it. When another
     * Spotify device is playing a track, Spotify already shows that listen; record it for the
     * extension's status line and log, and clear when it pauses, stops or returns to METH.
     */
    internal fun noteCluster() {
        val e = engine
        val cluster = e?.cluster?.value
        if (e == null || cluster == null) {
            if (externalUri != null) {
                externalUri = null
                if (status.startsWith("Playing on Spotify")) status = "Off"
            }
            return
        }
        val active = cluster.devices.firstOrNull { it.id == cluster.activeDeviceId }
        val activeIsUs = cluster.activeDeviceId in ownDeviceIds || active?.name == OWN_DEVICE_NAME
        val uri = cluster.trackUri
        val external = cluster.activeDeviceId != null && !activeIsUs && !cluster.paused &&
            uri != null && uri.startsWith("spotify:track:")
        if (!external) {
            if (externalUri != null) {
                externalUri = null
                if (status.startsWith("Playing on Spotify")) status = "Off"
            }
            return
        }
        val trackUri = uri ?: return
        if (externalUri == trackUri) return
        externalUri = trackUri
        val id = trackUri.removePrefix("spotify:track:")
        TrackLog.i(TAG, "mirror: external Spotify on ${active?.name ?: "another device"}: $trackUri")
        val now = e.now.value
        if (now != null && now.uri == trackUri) {
            status = "Playing on Spotify: ${now.name}" + if (now.artists.isNotBlank()) " — ${now.artists}" else ""
        } else {
            status = "Playing on Spotify: $id"
        }
        scope.launch {
            val song = runCatching { app.kilex.extension.spotify.SpotifyExtension().song(id) }.getOrNull()
            if (externalUri == trackUri && song != null) {
                status = "Playing on Spotify: ${song.title}" + if (song.artist.isNotBlank()) " — ${song.artist}" else ""
            }
        }
    }

    private suspend fun closeEngine() {
        val e = engine ?: return
        withTimeoutOrNull(10_000) { runCatching { e.close() } }
        dropEngine()
        status = "Off"
        TrackLog.i(TAG, "mirror: device METH left")
    }

    private fun fail(e: Throwable) {
        // The listener sees plain words; Spotify's own reason goes to the log only.
        status = if (e is EngineException.Unauthorized) "Sign in to Spotify again to send your listens"
        else "Spotify didn't take that listen; METH tries again with the next song"
        TrackLog.w(TAG, "mirror: ${e.message}")
        if (e is EngineException.Unauthorized) dropEngine()
    }

    private fun reportFailure(failure: Throwable, engineJob: Job? = null) {
        if (failure is CancellationException) return
        if (failure !is Exception) throw failure
        scope.launch {
            lock.withLock {
                if (engineJob != null && engineScope?.coroutineContext?.get(Job) !== engineJob) return@withLock
                fail(failure)
                if (engineJob != null && failure !is EngineException.Unauthorized) dropEngine()
            }
        }
    }
}
