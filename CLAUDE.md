# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

METH is an ARM (arm64-v8a and armeabi-v7a) Android music player (YouTube Music, local files, configurable playback sources) plus an optional, separately packaged Spotify extension (`spotify.kxt`). Read `AGENTS.md` too; its rules apply here.

## Commands

Use `gradlew.bat` on Windows. JDK 17.

```sh
# Shared Kotlin/Compose tests (no Android SDK needed) — run these for any change in shared/ or sharedUi/
./gradlew :shared:jvmTest :sharedUi:jvmTest

# One test class / method
./gradlew :shared:jvmTest --tests "com.meth.music.data.lyrics.SomeTest"
./gradlew :app:testProdDebugUnitTest --tests "com.meth.music.AddonSourceTest.someMethod"

# App unit tests (JVM, stub android.jar with isReturnDefaultValues = true)
./gradlew :app:testProdDebugUnitTest
./gradlew :extension-spotify:test

# APKs, one per ABI plus a universal one (output: app/build/outputs/apk/<flavor>/<buildType>/)
./gradlew :app:assembleProdDebug :app:assembleProdRelease
./gradlew installDevDebug          # dev flavor installs beside prod (com.meth.music.dev)
./gradlew installDevBenchmark      # release-like R8 build, debug-signed, own package

# Extension and the release compatibility check (same as CI)
./gradlew :extension-spotify:packageExtension   # -> extension-spotify/build/outputs/extension/spotify.kxt
python scripts/check_extension_release.py prod  # after a release build; needs dexdump in ANDROID_HOME
```

Version is set with `-PmethVersionName=X.Y.Z -PmethVersionCode=N` (defaults in root `build.gradle.kts`).

`:app` and `:extension-spotify` are only included when an Android SDK is found (`local.properties` `sdk.dir`, `ANDROID_HOME` or `ANDROID_SDK_ROOT`); otherwise only `:shared` and `:sharedUi` configure. The app needs compileSdk 37, NDK 27.0.12077973 and CMake 3.22.1 (see `.github/workflows/android.yml` for the exact SDK setup, including the `android-37` platform copy workaround).

CI (`android.yml`) is manual (`workflow_dispatch`) only: it builds prod debug + release APKs and the extension, runs the extension check, and publishes a GitHub release. There is no lint or PR test workflow.

## Modules

- `shared/` — Kotlin Multiplatform (android + jvm). `commonMain` holds models, settings, `MusicHub`, and the extension contract (`com.meth.music.extension`). `jvmSharedMain` (used by both android and jvm) holds networking (Ktor, InnerTubeX, NewPipe), lyrics providers, Spotify reading, Discord RPC (`com.my.kizzy`).
- `sharedUi/` — Compose Multiplatform UI shared by Android and a JVM desktop target; the player (`ui/player`) is the bulk of it. Strings live in `commonMain/composeResources/values*`. Compose versions are pinned deliberately (see the comment at the top of `sharedUi/build.gradle.kts`) — do not bump them casually.
- `app/` — the Android phone app (`com.meth.music`): Media3 playback service, sources, downloads, auth, DJ, widgets. Flavors `dev`/`prod` × build types `debug`/`release`/`benchmark`.
- `extension-spotify/` — Android app module whose dex is repackaged into a signed `.kxt` zip by `packageExtension`. It depends on `:shared` as `compileOnly`: at runtime it uses the host app's classes.
- `native/` + `app/src/main/cpp/` — C/C++ via CMake: Automix analysis (tempo/key/mel/vocal spectrograms for ONNX models), loop mix (Signalsmith Stretch), DSD/DST decoder, bit-perfect USB/AAudio exclusive output (Oboe, libusb fetched at build time with pinned SHA-256). C++ tests in `app/src/main/cpp/tests` and `bitperfect/tests` are plain `assert` host programs.

## Architecture notes

- **MusicHub** (`shared/.../data/hub/MusicHub.kt`) decides which provider (YouTube Music or the extension) answers each request and where writes go, from Settings → Sources. It is pure and instant (no I/O). Screens and the player must ask the hub rather than pick a service themselves.
- **Playback sources**: `app/.../data/sources/` — `SourceRegistry`/`SourceResolver` choose among `YouTubeSource`, `MonochromeSource` (lossless), `ExtensionSource`, addon and module sources. `playback/PlaybackService.kt` and `QueueCoordinator` drive Media3.
- **Extensions**: the contract `ExtensionApi` is in `shared`. The app loads `.kxt` files in `app/.../extension/ExtensionHost.kt` only if they are signed with the key from `extension-signing.key` (generated on first build, gitignored; the public half is baked into `BuildConfig.EXTENSION_PUBLIC_KEY`). When changing `ExtensionApi`, update the implementation, `ExtensionCalls`, and the waiting proxy in `ExtensionHost` together. Extensions stay optional and their calls time-limited.
- **R8 and the extension**: release builds run R8 with `-dontobfuscate`, but R8 can still change method shapes the extension calls, which fails at runtime with `NoSuchMethodError`. After touching app classes the extension uses, build release + extension and run `check_extension_release.py`; fix breaks with `-keep` rules in `app/proguard-rules.pro`.
- **Build quirks worth knowing**: the root build pins R8 8.13.23 to avoid a debug-dex miscompile of `NowPlayingScreen`; `app/src/main/java` carries a patched copy of NewPipe's `Utils` class and the build strips the library's copy before dexing.

## Conventions

- Internal identifiers inherited from upstream (`bitchord_*` SharedPreferences names, `X-BitChord-Token`, keystore alias `bitchord`, "Kilex" names) are load-bearing: renaming them loses users' stored settings, logins or signing continuity. Keep them unless you add a migration.
- Keep existing copyright/license headers in source files and record upstream attribution in `THIRD_PARTY_NOTICES.md` (GPL-3.0; native parts have their own notices in `native/third_party/README.md` and `app/src/main/cpp/dsd/dst/NOTICE.md`).
- Never commit `keystore.properties`, `*.jks`, `extension-signing.key` or `local.properties`.
