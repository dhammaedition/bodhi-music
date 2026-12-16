# METH development

METH builds an Android phone app (arm64-v8a and armeabi-v7a) and a separate Myspoti `.kxt` extension. The shared Kotlin and Compose modules support both pieces.

- Reuse the existing screens and route music sources through `MusicHub`. Keep service-specific implementation in the extension. When changing `ExtensionApi`, update the implementation, `ExtensionCalls`, and the waiting proxy in `ExtensionHost` together.
- Keep extensions optional and their requests time-limited. Preserve stored settings, links, and extension compatibility when changing app branding. Add UI strings to the appropriate Android or Compose resources.
- Run `./gradlew :shared:jvmTest :sharedUi:jvmTest` for shared changes. The Android workflow builds the debug and release APKs with the matching extension and checks the release mapping against that extension.
- Keep signing keys and local configuration out of Git. Preserve source copyright and license notices and record upstream attribution in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
