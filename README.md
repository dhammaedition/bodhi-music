<img src="assets/meth/meth-logo.svg" width="96" alt="METH logo">

# METH (Music experience that hooks)

METH is an open-source Android music player for YouTube Music and the audio on your device. Search, playlists, downloads, and the queue live in one place. The core player works on its own, and you can add the Myspoti extension or configure additional playback sources as needed.

## Listening

- Browse and search for music, make playlists, and find new tracks through mixes and radio.
- Listen to music stored on your device, save tracks for offline playback, and follow synced lyrics where available.
- Use gapless playback, crossfade, or the experimental AutoMix transition editor.
- Set your playback source order in **Settings → Sources**, or choose a source from **Play from** in the player.

## Install

Get the APK for Android phones from [METH Releases](https://github.com/Baraka-kileo/meth-releases/releases).

For the optional Myspoti integration, download the matching `.kxt` file from the same release. In METH, open **Settings → Extensions → Add**, select the file, and connect your account under **Settings → Accounts**.

## Build

Open **Actions → Build Android APKs → Run workflow**. The workflow publishes direct downloads on Releases for the ARM64 debug APK, the signed release APKs (universal, arm64-v8a and armeabi-v7a), and the matching Myspoti `.kxt` extension. Rerunning for the same release replaces those downloads. Publishing requires the existing release signing key in the repository’s Actions secrets. Leave the build inputs blank to use the source defaults. [Android build workflow](.github/workflows/android.yml)

For a local build, set `ANDROID_HOME` or open the repository in Android Studio. Use the Java and Android SDK setup from the [Android workflow](.github/workflows/android.yml).

```sh
./gradlew :app:assembleProdDebug :app:assembleProdRelease
```

Use `gradlew.bat` on Windows. Gradle writes APKs under `app/build/outputs/apk/prod/`. The Android workflow also packages the Myspoti extension.

## Sources and rights

METH is an independently developed player. Playback uses the source selected in the app or audio files on your device. Third-party services operate their own sources, and music, artwork, lyrics, and trademarks belong to their respective rights holders. Use content you have permission to access and follow the terms of the services you connect.

## Credits and license

BitChord is the base for METH. METH adapts the Monochrome lossless source from Mochy Music and draws inspiration from its transition editor. The optional music extension draws on Myspoti. [BitChord](https://github.com/kushagrasinghx/BitChord) · [Mochy Music](https://github.com/realidkroo/Mochy-Music) · [Myspoti](https://github.com/kota-zo/myspoti)

METH is distributed under the GNU General Public License. [License](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md)
