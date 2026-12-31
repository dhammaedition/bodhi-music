<div align="center">
  <img src="assets/bodhi/bodhi-icon.png" width="160" height="160" alt="BODHI MUSIC — golden Bodhi leaf with concentric acoustic sound waves on obsidian glass">
  <h1>BODHI MUSIC</h1>
  <p><strong>Made With Heart in India</strong></p>
  <p>An independent, open-source Android music player developed and maintained by <strong>Dhamma Edition</strong> (Developer: <strong>Arisu</strong>), built on the <a href="https://github.com/zblehbleh/Meth">METH</a> codebase with an iOS-inspired Liquid Glass visual language.</p>
  <p>
    <a href="https://github.com/dhammaedition/bodhi-music/releases"><img alt="Download for Android" src="https://img.shields.io/badge/Download-Android-0C0D0F?style=for-the-badge&amp;logo=android&amp;logoColor=E5C158"></a>
    <a href="https://github.com/dhammaedition/bodhi-music/stargazers"><img alt="GitHub stars" src="https://img.shields.io/github/stars/dhammaedition/bodhi-music?style=for-the-badge&amp;logo=github&amp;label=Stars&amp;color=E5C158"></a>
    <a href="LICENSE"><img alt="GPL-3.0 License" src="https://img.shields.io/badge/License-GPL--3.0-2A2931?style=for-the-badge"></a>
  </p>
  <p>
    <a href="#features">Features</a> ·
    <a href="#music-services">Services</a> ·
    <a href="#liquid-glass-design--themes">Design</a> ·
    <a href="#installation">Install</a> ·
    <a href="#build-from-source">Build</a> ·
    <a href="#credits--license">Credits</a>
  </p>
</div>

---

## Overview

**BODHI MUSIC** (`com.dhammaedition.bodhimusic`) is a native Android music player crafted in Kotlin and Jetpack Compose / Compose Multiplatform. It preserves the complete architecture, playback engine, integrations, and features of METH while delivering a complete rebrand, Bodhi leaf acoustic identity, expanded themes and Liquid Glass personalisation, and a dedicated About & Support experience.

- **Application name:** BODHI MUSIC
- **Tagline:** Made With Heart in India
- **Developer:** Arisu
- **Organisation:** Dhamma Edition
- **Package ID:** `com.dhammaedition.bodhimusic`
- **License:** GNU General Public License v3.0 (GPL-3.0)

## Features

All working features from the upstream METH foundation are preserved:

| Area | Capabilities |
| --- | --- |
| **Streaming & Discovery** | YouTube Music streaming, search (songs, artists, albums, playlists), recommendations, mood filters, artist & album pages, radio, autoplay, and customisable Home sections. |
| **Optional Spotify / Myspoti** | Preserves the separately packaged optional `spotify.kxt` extension for account-connected playlists, albums, artists, liked songs, search, podcasts, recommendations, and listen mirroring. |
| **Local Library & Downloads** | Local device audio folders, WebDAV and SMB shares, offline playback, supported downloads, playlist sync, and smart audio filtering. |
| **Advanced Audio Engine** | Media3/ExoPlayer, gapless playback, crossfade, experimental AutoMix editor, 7-band + dynamic tone equalizer, loudness normalization, skip silence, speed & pitch, spatial audio, Dolby Atmos where supported, and bit-perfect USB/AAudio output options. |
| **Lyrics & Experience** | Synced line & syllable lyrics (with Spicy Lyrics renderer, translation, offset tuning, and Genius meanings), shareable lyric cards, animated canvas artwork, sleep timer, and full-screen player layouts. |
| **Social & Backup** | Listen Together synced rooms, listening history, Replay statistics & shareable year/month cards, Discord Rich Presence, optional Google Drive backup & cross-device sync, JSON export/import, and sanitized diagnostics export. |
| **Android Integration** | Background playback, MediaSession & lock-screen controls, notification controls, Bluetooth/headset controls, audio focus handling, Android Auto metadata, and home-screen widgets (2×2, 4×2, 4×1). |

## Music Services

### YouTube Music (Built-in)
YouTube Music is integrated directly through `MusicHub`, supporting streaming, search, browse/explore, artist/album/playlist pages, radio, autoplay, liked songs (when signed in), history, queue management, and supported offline downloads.

### Spotify / Myspoti (Optional Extension)
> **Important disclosure:** The official Spotify Web API does **not** provide unrestricted full-track music streaming.

BODHI MUSIC preserves METH's optional **Myspoti** extension (`extension-spotify/` → `spotify.kxt`), signed with the build's ECDSA key and loaded via **Settings → Extensions**. When installed and connected with your own Spotify account session in **Settings → Accounts**, it surfaces playlists, albums, artists, liked songs, search, podcasts, recommendations, and optional listen mirroring. Direct audio playback, DRM/licence availability, and audio quality depend on your account tier, region, and Spotify's service requirements. YouTube Music and local playback remain fully available independently.

### Unified Source Routing
Open **Settings → Sources** to independently configure where Home, Search, Likes, Explore, Radio, Autoplay recommendations, Artist pages, and playback resolve from (YouTube Music, Spotify/Myspoti extension, Monochrome, or local library).

## Liquid Glass Design & Themes

Inspired by iOS Liquid Glass aesthetics while remaining 100% native Android:

- **Real translucent glass engine** using `RenderEffect` blur, vibrancy controls, directional specular highlights, shadows, and optional lens refraction (Android 12+ / API 31+, graceful frosted fallback below).
- **Live tuning sliders:** Adjustable **font size** (85%–125%), **blur intensity** (40%–180%), **glass tint opacity** (15%–75%), and **card corner radius** (12–28 dp).
- **5 Themes:** System Default, Light (Pearl Alabaster), Dark (Obsidian), **AMOLED Black**, and **Pure Black**.
- **10 Accent Colours:** **Gold** (default), White, Blue, Green, Purple, Red, Orange, Amber, Pink, and **Custom HSV colour picker**.
- **8 Adaptive Launcher Icons:** Obsidian Gold (default), Sapphire, Liquid Silver, Pearl Light, Cosmic Violet, Emerald, Heritage Gold, and Silver Glass, plus monochrome themed icon support.
- **Performance & Accessibility:** Reduced motion, reduced dynamic blur, glass performance mode, battery-saving preset, and optional high-refresh-rate mode.

## Installation

1. Download the APK matching your device from [BODHI MUSIC Releases](https://github.com/dhammaedition/bodhi-music/releases) (the universal APK supports both `arm64-v8a` and `armeabi-v7a` Android phones, Android 8.0+).
2. Verify the SHA-256 checksum included with the release.
3. Install the APK on your Android device.
4. *(Optional)* To add Spotify/Myspoti integration, download the matching `spotify.kxt` from the same release and add it under **Settings → Extensions**.

## Compatibility & Notes

- **Minimum Android version:** Android 8.0 (API 26)
- **Target SDK:** 36 (Compile SDK 37, per InnerTubeX requirement)
- **ABIs:** `arm64-v8a`, `armeabi-v7a`
- Real-time Liquid Glass blur requires Android 12 (API 31) or newer; lens refraction uses Android 13 (API 33+).
- Online services require an internet connection and comply with respective platform terms.

## Build from Source

Prerequisites:
- JDK 17 (or compatible toolchain)
- Android SDK with `platforms;android-36`, `platforms;android-37.0` (copied as `android-37`), `build-tools;36.0.0`, `ndk;27.0.12077973`, and `cmake;3.22.1` (see [`.github/workflows/android.yml`](.github/workflows/android.yml))

```sh
# Shared Kotlin & Compose unit tests
./gradlew :shared:jvmTest :sharedUi:jvmTest

# App & extension unit tests
./gradlew :app:testProdDebugUnitTest :extension-spotify:test

# Build debug APKs
./gradlew :app:assembleProdDebug

# Build release APKs and matching Spotify extension
./gradlew :app:assembleProdRelease :extension-spotify:packageExtension

# Verify release R8 compatibility with the extension
python3 scripts/check_extension_release.py prod
```

Release signing keys are supplied locally via gitignored `keystore.properties` or via repository CI secrets — never committed to Git.

## Privacy & Support

- Zero telemetry, analytics, or advertising SDKs.
- Listening history, Replay stats, playlists, and preferences stay local on your device unless you explicitly opt into external services or Google Drive backup.
- Report bugs or submit diagnostics (**Settings → About → Export diagnostics**) via [GitHub Issues](https://github.com/dhammaedition/bodhi-music/issues).

## Credits & License

**BODHI MUSIC** is developed by **Arisu** / **Dhamma Edition** and distributed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)).

It stands on the shoulders of extraordinary open-source work:
- [METH](https://github.com/zblehbleh/Meth) — core codebase, MusicHub, extension host, and playback architecture
- [BitChord](https://github.com/kushagrasinghx/BitChord) — original upstream Android music player
- [Myspoti](https://github.com/kota-zo/myspoti) — optional Spotify extension foundation
- [Mochy Music](https://github.com/realidkroo/Mochy-Music) — Monochrome lossless source & AutoMix/Discord inspirations
- [Melo](https://github.com/aarush-io/melo) — Spotify library edits reference

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for full upstream copyright and license notices.
