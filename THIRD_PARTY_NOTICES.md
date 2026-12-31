# Third-party notices

**BODHI MUSIC** (package `com.dhammaedition.bodhimusic`, developed by **Arisu** · **Dhamma Edition**, "Made With Heart in India") is a rebranded and redesigned derivative of **METH** and is free software under the **GNU General Public License v3.0** (see `LICENSE`). Its complete source code is published with every release.

## METH (upstream base for BODHI MUSIC)
- https://github.com/zblehbleh/Meth
- Copyright © zblehbleh and METH contributors
- License: GNU General Public License v3.0
- BODHI MUSIC builds upon METH's codebase, preserving all original copyright notices, third-party attributions, and extension architecture.

METH is free software under the **GNU General Public License v3.0**
(see `LICENSE`). Its complete source code is published with every release.

It is built on, and contains code from:

## BitChord
- https://github.com/kushagrasinghx/BitChord
- Copyright © kushagrasinghx and BitChord contributors
- License: GNU General Public License v3.0
- METH uses BitChord as its base. The original upstream revision was
  `2135620`. The source retains BitChord's copyright and license notices.

## Myspoti (via Kilex Music's earlier app)
- https://github.com/kota-zo/myspoti
- Copyright © Myspoti authors and contributors
- License: GNU General Public License v3.0
- Spotify-side code brought in from Kilex Music's Myspoti-based app keeps its
  copyright and license notices and is credited where it is used.
- It now lives only in the separate Spotify extension file (`spotify.kxt`, built from
  `extension-spotify/`), which is GPL-3.0 too; whoever distributes the
  extension must make its complete source available under GPL-3.0.
- The Genius lyrics-meaning lookup (`shared/.../data/genius/GeniusMeaning.kt`) is adapted
  from Myspoti's and keeps its notice.
- Spotify podcasts in the extension (`extension-spotify/.../SpotifyPodcasts.kt`: show episodes and
  the publisher's audio file) are adapted from Myspoti / Orpheon's `SpotifyPodcasts`.
- The listen mirror (`extension-spotify/.../mirror/`: NativeEngine, SpClient, Resolver, Reports,
  Requests, Models, Cluster, Platform, EngineConfig) is Myspoti's native playback engine
  (`base/engine`), ported with its notices; the silent player there is new code following the idea of
  Myspoti's SilentAudioRenderer.
- Revera / Myspoti's `CdnItem` informed the phone player's range reads and fallback between audio
  links for extension playback.
- Playlist suggestions (Spotify's playlist extender, and the radio of a few songs for YouTube Music)
  follow Myspoti / Orpheon's "Recommended songs" (`SpotifyLibrary.recommended`, `YtmAccountApi.recommended`).

## Melo
- https://github.com/aarush-io/melo
- Copyright © aarush-io
- License: GNU General Public License v3.0
- The Spotify extension's account changes (`extension-spotify/.../SpotifyEdits.kt`: likes, saves,
  playlist add/remove/rename/create/delete) follow Melo's requests and are credited in the file.

## Mochy Music
- https://github.com/realidkroo/Mochy-Music
- Copyright © realidkroo
- License: GNU General Public License v3.0
- The built-in Monochrome lossless source (`MonochromeSource`) is adapted from Mochy Music's
  Monochrome module.
- The Discord card settings, picture hosting, rotating artwork and GIF encoder
  (`data/discord/PresenceSettings.kt`, `PresencePictures.kt`, `GifEncoder.kt`, `ui/screens/DiscordCustomize.kt`)
  are adapted from Mochy Music's Discord integration.
- Edit song (`ui/songedit/EditSongSheet.kt`, `data/edits/SongEdits.kt`) follows Mochy Music's
  song edit sheet idea (edits kept per song and laid over it, a cover row, lyrics from a file, a
  picked video). METH's own code, no Mochy files copied.
- Edit AutoMix (`playback/UserTransitions.kt`, `ui/automix/AutoMixPages.kt`) follows Mochy Music's
  Mix It: a transition saved per pair of songs, its Transition editor and DJ presets (names, beats
  and fader shapes), and the effects in `playback/TransitionFx.kt` (reverb wash, lo-fi, 3D orbit,
  tape stop, backspin, loop roll), written for METH's audio chain after Mix It's.

## Open-Unmix
- https://github.com/sigsep/open-unmix-pytorch
- Copyright © Inria, sigsep contributors
- License: MIT
- Sing's AI engine (`playback/AiSing.kt`) runs Open-Unmix's vocals model (optional download).

## Freeverb
- By Jezar at Dreampoint, public domain.
- The reverb in Speed & pitch (`ReverbProcessor`) follows Freeverb.

## BitChord-X
- https://github.com/AnGorRoc/BitChord-X
- License: GNU General Public License v3.0
- Studied for ideas (Sing, Monochrome server list). No code copied.

## cies2exist's METH maintenance notes
- https://codeberg.org/cies2exist/meth
- License: GNU General Public License v3.0
- The notes informed fixes for playback upgrades, listen tracking, relinked tracks, and extension
  error handling, and Discord presence, implemented in the original Kotlin source.

## Services and data
- Monochrome (monochrome.st): lossless streams.
- SponsorBlock (https://sponsor.ajay.app, Ajay Ramachandran and contributors; data CC BY-NC-SA 4.0):
  segments skipped in music videos.
- MusicBrainz (data CC0), Wikidata (data CC0) and Deezer: artist genres for the genre chips;
  Wikidata also links artists for YouTube Music mixes.
- Google Gemini: the AI DJ, with each listener's own key.
- Exportify and TuneMyMusic: the CSV formats METH imports.

## Genius
- Song stories and lyric-line explanations shown in the song's story and lyrics come from
  Genius (https://genius.com) and are credited "From Genius" where shown, with a link to
  Genius. Switch them off in the song's story.

## Mixkit (welcome screen video)
- The welcome clip and poster are edited from Mixkit clip 51134, “Woman takes her headphones to listen to music.”
- The source is used under the [Mixkit Stock Video Free License](https://mixkit.co/license/#videoFree). [Source clip](https://mixkit.co/free-stock-video/woman-takes-her-headphones-to-listen-to-music-51134/)

BitChord's README credits the lyrics providers and other projects it relies on;
those credits apply here too.

Native audio components have their own source and license notices. See the
[native dependencies](native/third_party/README.md) and
[DST decoder notice](app/src/main/cpp/dsd/dst/NOTICE.md).

## Spicy Lyrics Mobile (renderer)
Ported from https://github.com/spicylyrics/mobile — AGPL-3.0. Redistributed here under GPL-3.0,
notices kept. Fonts from that project are not shipped; the app's own sans is used.

METH is an independent app. Its upstream services and trademarks belong to
their respective owners.

## Flinger
- https://github.com/iamjosephmj/flinger
- License: MIT
- Scroll fling physics for Jetpack Compose, used for list and page scrolling on Android.
