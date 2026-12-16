# Verification

- Baseline `d2bd120` fetched and clean at branch creation.
- No runtime results were recorded for the collaborator patches. Neither battery nor frame-time gains have been measured.
- Shared JVM: `env -u ANDROID_HOME -u ANDROID_SDK_ROOT ./gradlew --offline :shared:jvmTest :sharedUi:jvmTest`, Java 17, cached dependencies. Passed at `dff99a7`: shared 230, sharedUi 119, 0 failures/errors/skips.
- Intro: `ffprobe` found 576×1024, H.264, 24 fps, six seconds, silent. `ffmpeg -v error -i app/src/main/res/raw/meth_welcome_bg.mp4 -f null -` decoded cleanly at `0b36cf0`.
- Android target: local stock API 37.0 package required `compileSdkVersion("android-37.0")` in a disposable init script. It resolved the platform. Targeted tests initially could not resolve uncached Android dependencies; proxy retry in progress. No release or device result yet.
- Baseline GitHub release workflow passed at `d2bd120` ([run 49742898093](https://github.com/zblehbleh/Meth/actions/runs/49742898093)). This is collaborator baseline evidence, separate from follow-up verification.
- Android build reached extension Kotlin compilation and app debug Kotlin compilation after configuring Java to trust the workspace proxy. Follow-up result is pending. The local test override and SDK setup are outside the repository.
