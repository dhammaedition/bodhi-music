package com.meth.music.ui.spicy.lyrics

/**
 * What the lyrics view shows in place of lines. Ported from Spicy Lyrics Mobile; the host app has
 * its own messaging, so only the kinds the renderer's own paths raise are kept, and the ported
 * renderer needs nothing else from them (title and body are the reference's text).
 */
enum class NoticeKind(
    val slug: String,
    val title: String,
    val body: String,
    val retry: Boolean = false,
    val report: Boolean = false,
) {
    NoLyrics(
        "no-lyrics", "No lyrics for this song yet",
        "We couldn't find lyrics for this track in any of your sources. New lyrics are added all the time, so check back later.",
    ),
    NoSources("no-sources", "No lyric sources", "No source is enabled for lyrics."),
    UnknownTrack("unknown-track", "Unknown track", "The player didn't report a title and artist."),
    Failed("failed", "Lyrics failed", "The source could not answer.", retry = true),
}
