# Upstream

- BitChord is attributed in THIRD_PARTY_NOTICES.md. Review upstream source revisions after playback stabilization.
- Existing METH history carries the Codeberg listen and playback ports. Revera comparison is in progress.
- Revera `6d76eee8b229c912966535aa1cc61fec90da5624`: adapt bounded range validation and CDN link failover (`0267575`); leave native transport and host wiring outside this batch. Known provider IDs remain first choice; METH has no full shared ISRC contract. Token persistence and source integration review remain open.
- BitChord integration follows Android regression and release gates. History was squashed before this branch, so identify divergence from saved upstream attribution and content rather than assuming an available Git merge base.
- Confirmed canonical remote `https://github.com/kushagrasinghx/BitChord.git`, main at `84e796cd9145d7e4f3ded092b40fcdda0d31b5b2` when checked. The selected BitChord adaptation is recorded below.

| Revision | Scope | Disposition |
| --- | --- | --- |
| BitChord `65a3688f` | Shared player queue inset and drag bounds | Adapted in `7fcc033` with reduced motion and cached fade brushes. Shared unit suite passed. Device queue drag/fling pending. |
| BitChord `84e796cd`, `11b6b6d1` | Keep-screen-on preference and localization | Outside this batch; holding the display awake does not address reported drain. |
| BitChord `624e84b9`, `2a4f1014` | Queue repeat retention change and its upstream revert | Left out; no independent reason to change METH’s repeat behavior. |
| BitChord `7eeef7b7`, `b942e13c` | TV build and karaoke architecture | Outside the playback and Android performance repairs. |
| BitChord `ad3f107b` | Evict idle source connections off the main thread | Adapted as `Http.evictConnections()` on a daemon executor. |
| BitChord `fa70d8b7` | IPv4 fallback for refused YouTube links; InnerTubeX 0.14 and Kotlin 2.4.21 | IPv4 network trial, persistence and Android network key adapted. Dependency and Kotlin upgrade left out to keep this release on the tested InnerTubeX 0.7.0 stack. |
| BitChord `a9656c0a` | Keep the shared OkHttp dispatcher alive when a Ktor client closes | Adapted with `ProcessLifetimeExecutor` and `HttpDispatcherLifetimeTest`. |
| BitChord `72641869` | Read `[bg:]` background vocal rows and drop closing syllable stamps | Adapted with `BackgroundTagTest`. |
| BitChord `9e813dd4` | More playable-stream fallbacks when YouTube refuses | Adapted: playability logging, signed-in WEB_REMIX first, hedged ask, named visionOS fallback, NewPipe video fallback and `PlayabilityLogTest`. METH's Premium route now avoids racing the ordinary ask. |
| BitChord `99f43f42` | Check releases at TeamBitChord/BitChord too | Left out; METH uses its own release repository (`MethReleases`). |
| Revera 6d76eee, Gql.kt | Client-token persistence, device isolation, coalesced authentication | Reviewed. METH already serializes bearer harvesting and caches valid bearer/client tokens in process. A durable store needs account-switch, logout, expiry and reinstall verification before a port. |
| Revera 388d4f6bb31071073f3128a3abd1fda66fe04e21 | Spotify seek-table bounds and fragment transport | Adapted in 539c704 to the existing host reader, using the same seek-table data with bounded ranges. Retained Media3, URL failover and existing account behavior. |
| Revera 9ceb54e | Buffering playback clock | Reviewed. METH uses its own Media3 clock and already marks the mirror paused while buffering. The upstream patch changes position extrapolation and does not address METH's CDN read. |
| Revera 6d76eee, account token lifecycle | Reject auth responses belonging to an invalidated session | Addressed the METH race in 7f066ef. Durable token persistence remains a separate design that requires account-switch and logout verification. |
| Revera f2d3bf3 and 4e12d34 | Bridge cancellation and stale native reconnect attempts | Reviewed. METH auth/session recovery differs; ea92af2 fixes cancellation at its own OkHttp calls and dealer handoff. No Revera bridge/runtime port. |

| BitChord `d51f6fb8`, `31ac90a2` | Addon 429 backoff/Retry-After handling, thrown SharedCalls failures, short-track audition floor | Adapted in METH's `AddonClient`, `SharedCalls`, `AudioCache` manifest preload and `PlaybackService` audition verdict, keeping METH's source/auth model. |
| BitChord `76209e78` | YouTube Music note-only lines are instrumental breaks | Adapted in shared `LyricGaps.kt` / `YouTubeLyrics.kt` with unit tests. |
| BitChord `745fbc56`, `a5aa2f05` | Discord web-client identity and stale Android-identity sign-out | Adapted with the token-based Kizzy gateway RPC: gateway/REST identify as the web client matching the WebView login, the login WebView stops on token capture, stale Android-identity logins are dropped once, and presence replay is deduplicated. Local Android IPC transport removed. |
| BitChord `7747acfc`..`eafca016` | Smart Track Buffering | Left out of this sync: METH's stream resolver is heavily adapted for source switching and Play from, and adding the parallel buffer pipeline needs a separate playback design pass. |
| BitChord `edca27c4`, `77e650da` | Planner-driven AutoMix replacing loop-mix | Left out: METH carries a custom AutoMix editor and transition engine built on the existing loop-mix path. |
| BitChord `5d3729b1`, `df3ffec9`, `6d5bfe35` | Library search and Spotify-style list page, pill home chips | Left out: METH's Library uses its own Kilex list/chip layout; needs UI adaptation pass. |
| BitChord `4651b7b4`..`cff95bc9` | Lock screen player | Adapted in `ui/lockscreen/` and sharedUi `LockScreenNowPlaying.kt`, with the main switch and paused option under Settings → Player → screen, permission-granted before enabling, and the existing screen receiver driving it. Other lock-screen tuning stays on upstream defaults. |
| BitChord `0451bbdb`, `3c457ce7`, `9b0c688c` | Landscape full-screen cover/mesh, Santa cap | Left out: METH's player UI and MainActivity are heavily customized; features need dedicated integration. |
| BitChord `cbe7555d`, `109ba5b0`; `00456fc9`, `84d4edcb` | Karaoke fallback/timing; Connect fixes | Left out: METH has no karaoke or Connect modules. |
| BitChord `115cde8e`, `7b2f5393`, `99f43f42` | Version bump and TeamBitChord repo/update links | Left out; METH owns its versioning and release repository. |
