# Audit

- Repository scopes: app, shared, sharedUi, extension-spotify, native audio, Gradle and Android publishing.
- PlaybackService autoplay loop: successful recommendations can all be removed by the second duplicate check; session history and seed can still be updated. Late results added to an ended player need explicit continuation.
- TrackMatcher: exact duration currently overrides conflicting known artist names even when there is no corroborating release.
- UI/battery: collaborator reduced decorative idle redraws and paused playback polling. Continue from video visibility, transition clocks, and the now-playing state boundary.
- Screen-level traces, settings inventory, source-set coverage and hardware baselines remain open.
- Follow-up: album rows are taken from the album's track shelf; search/source substitution requires stronger evidence when credits differ. Checked the YouTube browse parser and shared source matcher. Live catalogue and cache migration still need verification.
- Settings meter now reads animated position in Canvas and exposes progress semantics. The AutoMix reveal clock does no background frame work and uses one owner when expanded and mini covers coexist. Only the touched UI paths were inspected this batch.
- Source reader validates start/end and known file size before consuming a 206. A truncated range retries the same offset against the next link. Verify retry timing and provider variations with actual playback.
- Queue deck collapse changed list padding mid-gesture and could clamp the scroll offset. Retain the inset while scrolling; use the actual deck for the drag edge. The queue fade brushes are cached by viewport size and inset.
- Each recommendation chip registered an infinite transition while idle. Only the loading selection now animates in the foreground; the lossless label releases its offscreen layer after a brief sweep.
- Reviewed scheduling entry points for playlist sync, liked-track sync, download recovery and Drive backup. They use unique WorkManager jobs, with network and low-battery constraints on playlist/Drive sync. Idle download queues cancel periodic recovery. Media3 uses a local playback wake mode. Runtime lock lifetimes and the remaining workers, sockets and collectors still need a device trace and source audit.
- Source inventory for rendered review: Home and pagination, Explore, Search, Library, detail routes (albums, artists, playlists), Queue, mini/full player, Lyrics, Automix and Mixes, History/Replay, Downloads, Onboarding, Sources/Extensions, account, backup/devices, login and Listen Together.
- Settings already groups listening, music, sharing/data and app controls and has search. Traced the Sound, Playback, Player, Lyrics, Services, Storage, Local Music, Connected, Backup, Look, Beta, Library and Nav Bar routes. Verify nested choices, scrolling, insets, font scaling, persistence and touch targets on hardware.
- Direct-source queue scouting now runs on playback, queue, source and repeat/shuffle changes. The playback tick still checks when the next track is close enough to prefetch.
- Artwork decode, blur generation and frame palette extraction cancel when the UI leaves the foreground and reuse cached images. The portrait artwork mode is selected by the user's switch for both still artwork and Canvas.
- PlaybackService now waits on the existing connectivity flow after an offline stream error. The wait ends on pause, position change, another error or service shutdown. Reconnection retries only the same active queue item.
- CrossfadeController now tracks the media ID as well as queue position while easing back to the listener's speed. A replacement at the same queue index resets the tempo instead of inheriting the outgoing track's easing.
