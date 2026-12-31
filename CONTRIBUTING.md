# Contributing to BODHI MUSIC

Thank you for contributing to **BODHI MUSIC** (Dhamma Edition · Developer: Arisu)!

## Guidelines

1. **Preserve licensing & attribution.** This project is distributed under **GPL-3.0**. Keep all existing copyright and license headers and record new upstream attributions in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
2. **Respect privacy.** Never commit personal names, signing keys, `keystore.properties`, `*.jks`, `extension-signing.key`, API secrets, or `local.properties`. Use only public identities.
3. **Preserve compatibility.** Route music service requests through `MusicHub`, keep extensions optional and time-limited, and avoid breaking stored preference keys without a migration.
4. **Verify your changes:**
   ```sh
   ./gradlew :shared:jvmTest :sharedUi:jvmTest
   ./gradlew :app:testProdDebugUnitTest :extension-spotify:test
   ./gradlew :app:assembleProdDebug
   ```
5. **Extension contract changes:** If you modify `ExtensionApi`, update the implementation, `ExtensionCalls`, and waiting proxy in `ExtensionHost` together, then run `python3 scripts/check_extension_release.py prod` after a release build.
6. **Pull Requests:** Describe what changed, why, how it was tested, and attach screenshots for UI updates.
