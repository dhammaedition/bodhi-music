# Changelog

All notable changes to **BODHI MUSIC** (Dhamma Edition · Developer: Arisu) are documented here.

## [1.0.0] - 2026-12-31 (versionCode 48)

> Initial BODHI MUSIC release built on METH (preserving upstream tags `v0.0.4`–`v0.0.7` and `versionCode` monotonicity past `47`).

### Added
- **Brand Identity & Assets:** Complete rebrand to **BODHI MUSIC** (`com.dhammaedition.bodhimusic`), tagline *"Made With Heart in India"*, developer identity **Arisu**, organisation **Dhamma Edition**.
- **Original Bodhi Leaf Acoustic Icon Suite:** 8 adaptive launcher icons (Obsidian Gold default, Sapphire, Liquid Silver, Pearl Light, Cosmic Violet, Emerald, Heritage Gold, Silver Glass) plus Android 13+ monochrome themed icon and custom vector `ic_logo.xml`.
- **Serene Splash Screen:** Animated cold-start splash overlay with Bodhi leaf emblem and tagline (respects reduced motion).
- **Dedicated About Screen:** Identity, package/version/device info, GitHub repository, GPL-3.0 licence dialog, third-party credits dialog, privacy policy dialog, transparent Spotify/Myspoti notes, bug report link, and diagnostics export.
- **Expanded Theme & Accent System:** Added **AMOLED Black** and **Pure Black** themes alongside System, Light (Pearl Alabaster), and Dark (Obsidian). Added **Gold** (default), **Orange**, and **Custom HSV colour picker** accents.
- **Liquid Glass Personalisation Controls:** Persisted live sliders for **Font size** (85%–125%), **Blur intensity** (40%–180%), **Glass tint opacity** (15%–75%), and **Card corner radius** (12–28 dp).
- **Privacy & Reset Controls:** Added **Clear listening history** and **Reset settings** actions with confirmation dialogs (preserving accounts and downloaded files).
- **Repository Governance:** Updated `README.md`, `THIRD_PARTY_NOTICES.md`, `CONTRIBUTING.md`, `SECURITY.md`, issue templates, and GitHub Actions workflow with SHA-256 checksums.

### Changed
- Enabled **Liquid Glass** by default on supported Android 12+ devices and **Gold** as the default accent colour.
- Updated HTTP User-Agents, backup filename prefix, diagnostics header/filename, Spotify Connect device name, and release repository URL to `dhammaedition/bodhi-music`.
- Updated 638 user-facing strings across all 39 locale resource files.

### Preserved
- Complete METH architecture (`MusicHub`, Media3 playback engine, native DSP/AutoMix/bit-perfect output, YouTube Music, optional Myspoti `spotify.kxt` extension, local music, WebDAV/SMB, lyrics renderers, Replay, Listen Together, Discord Rich Presence, Google Drive backup, Android Auto, and widgets).
- Original copyright notices, GPL-3.0 license, and internal storage/compatibility identifiers.
