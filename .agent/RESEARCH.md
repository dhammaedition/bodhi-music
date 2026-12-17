# Research

- Recovered collaborator work from current Git history at `d2bd120`; prior tracking files were absent.
- Compose performance guidance: https://developer.android.com/develop/ui/compose/performance
- Media3 load/retry extension points: https://developer.android.com/media/media3/exoplayer/customization
- Revera source reference: https://revera.caruno.wtf/carunodev/Revera
- Official Android skill `jetpack-compose-performance` at `android/skills@be1f7881aa19e20341208930ef7527eaca102d83`. Consulted state-and-stability, animation and effects-and-threading references for draw deferral, memoization and foreground lifecycle ownership.
- Revera at `6d76eee8b229c912966535aa1cc61fec90da5624`, GPL-3.0. Reviewed `SegmentDataSource.kt`, `MediaDataSource.kt`, `TrackIdentity.kt` and catalogue/token entry points. Adopted the compatible idea of bounded, validated responses and backup-link retry. No Revera runtime was integrated.
- Mixkit clip 51134 source page lists the Stock Video Free License and a 1920×1080 download. Kept only an edited six-second portrait rendition and a poster. See THIRD_PARTY_NOTICES.md.

## Settings simplification and scroll physics (2026-12-17)
- Inspiration (web search): RetroMusicPlayer, EffinMusic, PixelPlayer, Sonora, and Material 3 settings-list patterns (flat grouped rows, one row per setting, no decorative hero art).
- Removed the hand-drawn settings hero visuals and option mockups (Sound bars, Playback overlap chart, Player/Lyrics/Services/Storage/Local Music drawings, theme/player/DJ placeholders); option tiles use real icons and real service marks.
- Brand marks replaced with Simple Icons (CC0) vectors/raster: YouTube Music and Spotify, app and sharedUi source badges.
- Flinger (https://github.com/iamjosephmj/flinger, 2.1.1, MIT, JitPack `com.github.iamjosephmj:flinger`) added to sharedUi androidMain; `methFlingBehavior()` is Flinger `FlingPresets.iOSStyle()` on Android and `ScrollableDefaults.flingBehavior()` on the desktop JVM. Applied to 83 Lazy/scroll call sites across 58 files; pagers keep Compose's targeted fling (Flinger's pager API returns FlingBehavior, not TargetedFlingBehavior in Compose 1.10).
