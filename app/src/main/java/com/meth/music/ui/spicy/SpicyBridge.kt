package com.meth.music.ui.spicy

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.meth.music.R
import com.meth.music.data.lyrics.LyricAlignment
import com.meth.music.data.lyrics.LyricLine
import com.meth.music.data.lyrics.LyricWord
import com.meth.music.ui.lyrics.SpicyLook
import com.meth.music.ui.spicy.canvas.ActiveLineDirection
import com.meth.music.ui.spicy.canvas.DynamicBackgroundView
import com.meth.music.ui.spicy.canvas.LyricsView
import com.meth.music.ui.spicy.canvas.LyricsViewState
import com.meth.music.ui.spicy.models.Line
import com.meth.music.ui.spicy.models.LineRole
import com.meth.music.ui.spicy.models.LyricsFooter
import com.meth.music.ui.spicy.models.LyricsType
import com.meth.music.ui.spicy.models.Word
import com.meth.music.ui.spicy.models.buildDisplayTimeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The bridge between the host's lyrics (a line per [LyricLine] with optional word timings) and
 * the ported renderer ([com.meth.music.ui.spicy.canvas.LyricsView]).
 *
 * Ported from Spicy Lyrics Mobile (https://github.com/spicylyrics/mobile), AGPL-3.0; this app is
 * GPL-3.0 and keeps the notices (see THIRD_PARTY_NOTICES.md). The renderer itself is unchanged
 * apart from package names and the font family; what is written here is the adapter.
 *
 * Two shapes of input. A **word-synced** line keeps the source's own tokens and their times, glued
 * where the line's text has no space (see [gluedWhereSpacesAre]) — the common case here, since the
 * catalogues time by syllable. A **line-synced** line (Spotify's colour-lyrics, an LRC) has no word
 * times, so its words are split by length across the line's span and its letters split too, which
 * gives the sweep something to fill.
 */
fun List<LyricLine>.toSpicyLines(translations: List<LyricLine>? = null): List<Line> {
    val subs = translations?.takeIf { it.size == size }
    val out = ArrayList<Line>(size)
    forEachIndexed { i, l ->
        val fallbackEnd = getOrNull(i + 1)?.timeMs?.takeIf { it > l.timeMs } ?: (l.timeMs + 4_000L)
        val knownEnd = l.words.isNotEmpty() || l.sungUntilMs != null ||
            l.background?.let { it.words.isNotEmpty() || it.sungUntilMs != null } == true
        val end = if (knownEnd) l.endMs.coerceAtLeast(l.timeMs + 1) else fallbackEnd
        out.add(
            Line(
                words = l.toSpicyWords(end),
                startMs = l.timeMs,
                endMs = end,
                translation = subs?.getOrNull(i)?.text?.trim()?.takeIf { it.isNotEmpty() },
                lineTimed = l.words.isEmpty(),
                oppositeAligned = l.alignment == LyricAlignment.End,
            ),
        )
        l.background?.let { bg ->
            val bgEnd = if (bg.words.isNotEmpty() || bg.sungUntilMs != null) {
                bg.endMs.coerceAtLeast(bg.timeMs + 1)
            } else end
            out.add(
                Line(
                    words = bg.toSpicyWords(bgEnd),
                    startMs = bg.timeMs,
                    endMs = bgEnd,
                    role = LineRole.BACKGROUND,
                    groupId = i,
                    oppositeAligned = bg.alignment == LyricAlignment.End,
                    lineTimed = bg.words.isEmpty(),
                ),
            )
        }
    }
    return out
}

/**
 * A word-synced line's words. Sources time words by *syllable* (AMLL/Apple TTML, NetEase, the
 * reference's own community syncs), and a syllable that touches the next one is part of the same
 * word: the renderer draws [Word.isPartOfWord] tokens with no gap, which is what keeps "eighteen"
 * from being drawn as "eight teen". The letter split is left to the renderer, which knows the
 * config in force; this adapter only carries the text and the timing.
 */
private fun LyricLine.toSpicyWords(endMs: Long): List<Word> {
    val timed = words.filter { it.text.isNotBlank() }
    if (timed.isEmpty()) return synthesized(text, timeMs, endMs)
    val glued = gluedWhereSpacesAre(text, timed)
    return timed.mapIndexed { i, w ->
        val stop = w.endMs.takeIf { it > w.startMs }
            ?: timed.getOrNull(i + 1)?.startMs?.takeIf { it > w.startMs }
            ?: endMs
        Word(text = w.text.trim(), startMs = w.startMs, endMs = stop, isPartOfWord = glued[i])
    }
}

/**
 * For each token, whether it continues the one before it: true when the line's own text has no
 * whitespace between them. Each token's text is found in [line] in order, so it holds whoever put
 * the spaces where (on the token before, the one after, or nowhere). If the texts don't line up,
 * the tokens' own spacing decides instead.
 */
private fun gluedWhereSpacesAre(line: String, words: List<LyricWord>): BooleanArray {
    val glued = BooleanArray(words.size)
    var at = 0
    for (i in words.indices) {
        val t = words[i].text.trim()
        if (t.isEmpty()) continue
        val found = line.indexOf(t, at)
        if (found < 0) return BooleanArray(words.size) { j ->
            j > 0 && !words[j - 1].text.last().isWhitespace() && !words[j].text.first().isWhitespace()
        }
        glued[i] = i > 0 && line.substring(at, found).none { it.isWhitespace() }
        at = found + t.length
    }
    return glued
}

/**
 * Words that share [fromMs, toMs] by their length. No letters: this is a *line*-synced line (one
 * time for the whole sentence), so it sweeps word by word and nothing animates a letter — the
 * After-Effects pop is only for lines timed word by word.
 */
private fun synthesized(text: String, fromMs: Long, toMs: Long): List<Word> {
    val parts = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (parts.isEmpty()) return emptyList()
    val chars = parts.sumOf { it.length }.coerceAtLeast(1)
    val span = (toMs - fromMs).coerceAtLeast(1L)
    var acc = 0.0
    return parts.map { p ->
        val start = fromMs + (acc * span).toLong()
        acc += p.length.toDouble() / chars
        val stop = (fromMs + (acc * span).toLong()).coerceAtLeast(start + 1)
        Word(text = p, startMs = start, endMs = stop)
    }
}

/**
 * The host's lyrics, drawn by the ported renderer. `positionMs` and `visible` are read per frame by
 * the renderer (never Compose state), which is what keeps it smooth — the reference's own rule.
 */
@Composable
fun SpicyLyricsCanvas(
    lines: List<LyricLine>,
    subLines: List<LyricLine>? = null,
    positionMs: () -> Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    coverUrl: String? = null,
    modifier: Modifier = Modifier,
    fontSizeScale: Float = 1f,
    visible: () -> Boolean = { true },
    config: RenderConfig = RenderConfig.FULL,
) {
    val spicyLines = remember(lines, subLines, config.isMinimal, config.isBloom) {
        buildDisplayTimeline(
            lines = lines.toSpicyLines(subLines),
            minimalMode = config.isMinimal,
            holdThroughShortGaps = config.isMinimal || config.isBloom,
        )
    }
    LaunchedEffect(lines.size, coverUrl, SpicyLook.background) {
        com.meth.music.data.TrackLog.i("Spicy", "canvas composed lines=${spicyLines.size} background=${SpicyLook.background}")
        println("SpicyDbg canvas composed lines=${spicyLines.size} background=${SpicyLook.background}")
    }
    // The reference's Kawarp: the blurred cover drifting behind the words (a setting).
    val context = LocalContext.current
    val background = SpicyLook.background
    val cover by produceState<Bitmap?>(null, coverUrl, background) {
        value = if (background && !coverUrl.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val request = ImageRequest.Builder(context)
                        .data(coverUrl)
                        .allowHardware(false)
                        .build()
                    (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
                }.getOrNull()
            }
        } else null
    }
    // Shared with the "back to the line playing" button: the renderer writes which way the sung
    // line lies while it is out of view, and the button sends the view back to it.
    val viewState = remember { LyricsViewState() }
    Box(modifier.fillMaxSize().clipToBounds()) {
        if (cover != null) DynamicBackgroundView(cover, Modifier.matchParentSize(), animate = isPlaying && visible())
        LyricsView(
            lines = spicyLines,
            documentId = "",
            footer = LyricsFooter(),
            currentTimeMs = positionMs,
            onSeekWord = onSeek,
            viewState = viewState,
            modifier = Modifier.fillMaxSize(),
            fontSizeScale = fontSizeScale * SpicyLook.scale,
            focusAnchorFraction = 0.5f,
            restTopFraction = 0.25f,
            config = config.let { base ->
                val look = SpicyLook.config()
                base.copy(
                    bloom = look.bloom,
                    glowEnabled = look.glowEnabled,
                    distanceBlurEnabled = look.distanceBlurEnabled,
                    wordMotionBoost = look.wordMotionBoost,
                    gradientAlphaBright = look.gradientAlphaBright,
                    scroll = look.scroll,
                )
            },
            lyricsType = LyricsType.Syllable,
            isPlaying = isPlaying,
            visible = visible,
        )
        // Scrolled off the sung line: an arrow back to it, up or down, over the words.
        BackToLineButton(viewState, Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp))
    }
}

/**
 * The arrow shown once the line being sung has been scrolled out of view: up when it lies above,
 * down when below. Tapping it slides the view back to that line.
 */
@Composable
private fun BackToLineButton(viewState: LyricsViewState, modifier: Modifier = Modifier) {
    val direction = viewState.activeLineDirection
    AnimatedVisibility(
        visible = direction != null,
        modifier = modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
                .clickable { viewState.scrollToActive() },
        ) {
            Icon(
                imageVector = if (direction == ActiveLineDirection.Above) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.lyrics_back_to_line),
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
