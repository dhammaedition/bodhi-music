# Verification

- Baseline `d2bd120` fetched and clean at branch creation.
- No runtime results were recorded for the collaborator patches. Neither battery nor frame-time gains have been measured.
- Shared JVM: `env -u ANDROID_HOME -u ANDROID_SDK_ROOT ./gradlew --offline :shared:jvmTest :sharedUi:jvmTest`, Java 17, cached dependencies. Passed at `dff99a7`: shared 230, sharedUi 119, 0 failures/errors/skips.
- Intro: `ffprobe` found 576×1024, H.264, 24 fps, six seconds, silent. `ffmpeg -v error -i app/src/main/res/raw/meth_welcome_bg.mp4 -f null -` decoded cleanly at `0b36cf0`.
- Baseline GitHub release workflow passed at `d2bd120` ([run 49742898093](https://github.com/zblehbleh/Meth/actions/runs/49742898093)).
- Local SDK mapping: app and extension build against the stock API 37.0 platform in a disposable Gradle init script. Repository SDK settings are unchanged. Local Java truststore includes the workspace proxy CA.
- Android unit suite through `56c264c`: 1,570 passed, one Genius case skipped. Extension debug suite: 67 passed. Debug APK built, verified using APK Signature Scheme v2 and contains the arm64-v8a native ABI. Packaged `spotify.kxt` passed ZIP integrity.
- Shared JVM rerun through `99a30ba`: 230 shared and 119 sharedUi tests passed with zero failures or skips.
- The earlier local unsigned release produced an arm64 APK after separating lint from packaging. Device runtime and full Settings audit remain open.
- Android debug rerun on 99a30ba passed again: 1,570 tests passed, one Genius live-network test skipped by default. The latest arm64 debug APK passed signature verification.
- R8 mapping check resolved all 207 app method references used by the packaged KXT. Authenticated playback still needs a device run.
- Initial full lint failure came from AGP 8.10.1's SimplePlatformLookup parsing AndroidVersion.ApiLevel=37.0 as an integer. Isolated shared lint ran with an integer-only SDK layout and reported Kotlin metadata diagnostics from dependencies. The full lint run reached source analysis with the temporary SDK workaround and reported 1,275 errors, starting with an API-level diagnostic in unchanged BitPerfectOutput.kt. Full lint remains open.
- Device verification sequence: compare signed baseline and repair builds on identical hardware/OS. Measure 30 minutes of screen-off playback, visible Home scrolling/player/queue, paused idle and poor-network recovery. Capture playback interruptions, CPU/wakeups, energy/thermal, heap and 60/120 Hz frame timing. Check 2 s and 15+ s AutoMix, live Views album identity, autoplay after queue exhaustion and a KXT sign-in/listen-sync session. No Android device is attached.
- Follow-up debug run finished before the user requested code only. It built the app and KXT. Shared suites passed 350 tests including artwork selection, and the app passed 1,572 tests with one skipped live-network test, including the fragment range regressions. The extension suite in that run passed 67 tests before the latest follow-up.
- The release rerun was stopped at the user's request. The newest artwork-lifecycle and relay-expiry changes have no build or runtime result. The previous 207-method release check applies to the earlier extension; rerun it against the new paired APK and KXT.
- Connectivity recovery (363c49e) and AutoMix tempo ownership (9de4ea3) were reviewed in the source diff. The user requested manual testing, so no build or automated test was run for this checkpoint. Check reconnect after pause/skip and same-slot track replacement during tempo easing.
