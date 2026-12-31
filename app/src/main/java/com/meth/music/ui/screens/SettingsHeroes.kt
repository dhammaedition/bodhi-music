package com.meth.music.ui.screens

import android.content.Context
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import com.meth.music.R
import com.meth.music.data.settings.AppSettings
import com.meth.music.download.Downloads
import com.meth.music.extension.ExtensionHost
import com.meth.music.playback.AudioCache
import com.meth.music.ui.icons.SfIcons
import com.meth.music.ui.rememberIsForeground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The one line under each page's big title. */
internal val SettingsCategory.lead: Int
    get() = when (this) {
        SettingsCategory.SOUND -> R.string.meth_lead_sound
        SettingsCategory.PLAYBACK -> R.string.meth_lead_playback
        SettingsCategory.PLAYER -> R.string.meth_lead_player
        SettingsCategory.LYRICS -> R.string.meth_lead_lyrics
        SettingsCategory.SERVICES -> R.string.meth_lead_services
        SettingsCategory.STORAGE -> R.string.meth_lead_storage
        SettingsCategory.LOCAL_MUSIC -> R.string.meth_lead_local
        SettingsCategory.CONNECTED -> R.string.meth_lead_connected
        SettingsCategory.BACKUP -> R.string.meth_lead_backup
        SettingsCategory.LOOK -> R.string.meth_lead_look
        SettingsCategory.BETA -> R.string.meth_lead_beta
        SettingsCategory.LIBRARY -> R.string.meth_customise_library_lead
        SettingsCategory.NAV_BAR -> R.string.meth_navbar_lead
        SettingsCategory.ABOUT -> R.string.bodhi_about_lead
    }

/** YouTube Music's mark: a red disc, a ring and the play triangle. */
@Composable
internal fun YouTubeMusicMark(size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawCircle(Color(0xFFFF0000))
        drawCircle(Color.White, radius = r * 0.6f, style = Stroke(width = r * 0.1f))
        val p = Path().apply {
            moveTo(center.x - r * 0.2f, center.y - r * 0.3f)
            lineTo(center.x + r * 0.32f, center.y)
            lineTo(center.x - r * 0.2f, center.y + r * 0.3f)
            close()
        }
        drawPath(p, Color.White)
    }
}

/** Spotify's mark: a green disc with three arcs. */
@Composable
internal fun SpotifyMark(size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawCircle(Color(0xFF1ED760))
        val ink = Color(0xFF121212)
        listOf(Triple(-0.28f, 1.0f, 0.13f), Triple(0.02f, 0.82f, 0.11f), Triple(0.3f, 0.64f, 0.09f)).forEach { (dy, wide, stroke) ->
            val w = r * wide * 1.3f
            val y = center.y + r * dy
            val p = Path().apply {
                moveTo(center.x - w / 2, y)
                quadraticTo(center.x, y - r * 0.28f, center.x + w / 2, y + r * 0.06f)
            }
            drawPath(p, ink, style = Stroke(width = r * stroke * 1.6f, cap = StrokeCap.Round))
        }
    }
}

/** Both marks, overlapped, for "Both". */
@Composable
internal fun BothMarks(size: Dp = 22.dp) {
    Box {
        YouTubeMusicMark(size)
        Box(Modifier.offset(x = size * 0.62f).clip(CircleShape).border(2.dp, cardColor(), CircleShape)) { SpotifyMark(size) }
    }
    Spacer(Modifier.width(size * 0.62f))
}

// ---- Storage ----------------------------------------------------------------

/** What METH keeps on the phone, read off the disk. */
internal class StorageUse(val downloads: Long, val songs: Long, val pictures: Long, val free: Long) {
    val total get() = downloads + songs + pictures
}

@Composable
internal fun rememberStorageUse(): StorageUse? {
    val context = LocalContext.current
    val cacheChanges by AudioCache.contentsChanged.collectAsStateWithLifecycle()
    val saved by Downloads.saved.collectAsStateWithLifecycle()
    val use by produceState<StorageUse?>(null, cacheChanges, saved.size) {
        value = withContext(Dispatchers.IO) { readStorageUse(context) }
    }
    return use
}

private suspend fun readStorageUse(context: Context): StorageUse = StorageUse(
    downloads = runCatching { Downloads.usedBytes(context) }.getOrDefault(0L),
    songs = runCatching { AudioCache.usedBytes() }.getOrDefault(0L),
    pictures = runCatching { SingletonImageLoader.get(context).diskCache?.size ?: 0L }.getOrDefault(0L),
    free = runCatching { StatFs(context.filesDir.path).availableBytes }.getOrDefault(0L),
)

@Composable
private fun storageColors() = listOf(
    MaterialTheme.colorScheme.primary,
    Color(0xFF5DCAA5),
    Color(0xFFEF9F27),
)

/** The coloured bar: downloads, song cache and pictures, each as wide as the room it takes. */
@Composable
internal fun StorageBar(use: StorageUse?, height: Dp, modifier: Modifier = Modifier) {
    val colors = storageColors()
    val parts = listOf(use?.downloads ?: 0L, use?.songs ?: 0L, use?.pictures ?: 0L)
    // The bar is measured against METH's use plus the free room, with a floor so a tiny
    // cache still shows as a sliver.
    val whole = ((use?.total ?: 0L) + (use?.free ?: 0L)).coerceAtLeast(1L).toFloat()
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f)),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        parts.forEachIndexed { i, bytes ->
            if (bytes > 0) {
                val share = (bytes / whole).coerceAtLeast(0.02f)
                Box(Modifier.fillMaxHeight().weight(share).background(colors[i]))
            }
        }
        val used = parts.sumOf { (it / whole).toDouble().coerceAtLeast(if (it > 0) 0.02 else 0.0) }.toFloat()
        if (used < 1f) Spacer(Modifier.weight(1f - used))
    }
}

// ---- Tile drawings ----------------------------------------------------------

/** "Aa" in each font's own cut. */
@Composable
internal fun FontArt(font: com.meth.music.data.settings.AppFont) {
    Text(
        "Aa",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = if (font == com.meth.music.data.settings.AppFont.DEFAULT) FontWeight.Normal else FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

/** METH: a service's own logo (or both overlapped) for the Home source tiles. */
@Composable
internal fun HomeSourceArt(source: com.meth.music.data.settings.HomeSource, extensionName: String?) {
    when (source) {
        com.meth.music.data.settings.HomeSource.YOUTUBE_MUSIC ->
            com.meth.music.ui.components.SourceMark(com.meth.music.data.model.Provider.YOUTUBE_MUSIC, size = 30.dp)
        com.meth.music.data.settings.HomeSource.EXTENSIONS ->
            com.meth.music.ui.components.SourceMark(com.meth.music.data.model.Provider.EXTENSION, extensionName, size = 30.dp)
        com.meth.music.data.settings.HomeSource.BOTH -> Box(Modifier.width(48.dp)) {
            com.meth.music.ui.components.SourceMark(com.meth.music.data.model.Provider.YOUTUBE_MUSIC, size = 30.dp)
            Box(
                Modifier
                    .padding(start = 18.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            ) { com.meth.music.ui.components.SourceMark(com.meth.music.data.model.Provider.EXTENSION, extensionName, size = 30.dp) }
        }
    }
}

/** METH: the Spotify card's head on the Accounts page: logo, name, connected dot, what it gives. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SpotifyProfileHead(connected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.meth.music.ui.components.SourceMark(com.meth.music.data.model.Provider.EXTENSION, "Spotify", size = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.spotify), style = MaterialTheme.typography.titleLarge, color = colors.onBackground)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (connected) Color(0xFF1ED760) else colors.onSurfaceVariant.copy(alpha = 0.5f)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(if (connected) R.string.connected else R.string.tap_to_connect),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Icon(SfIcons.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
        if (connected) {
            Spacer(Modifier.height(12.dp))
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    R.string.meth_sp_gives_library,
                    R.string.meth_sp_gives_extension,
                    R.string.meth_sp_gives_canvas,
                    R.string.meth_sp_gives_listens,
                ).forEach { label ->
                    Text(
                        stringResource(label),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(wellColor())
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/**
 * METH: the accent colour, as a grid of circles. The picked one has a ring; "Song" is a
 * rainbow circle (it takes the playing cover's colour), "White" is the app's old plain look.
 */
@Composable
internal fun AccentPicker() {
    val key by AppSettings.accentColor.collectAsStateWithLifecycle()
    val customArgb by AppSettings.customAccentArgb.collectAsStateWithLifecycle()
    val picked = com.meth.music.ui.theme.AccentChoice.of(key)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val ring = MaterialTheme.colorScheme.onBackground
    val choices = com.meth.music.ui.theme.AccentChoice.entries
    var showCustomDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp)) {
        choices.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                row.forEach { choice ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                if (choice == com.meth.music.ui.theme.AccentChoice.CUSTOM) {
                                    showCustomDialog = true
                                } else {
                                    AppSettings.setAccentColor(choice.key)
                                }
                            }
                            .padding(vertical = 6.dp),
                    ) {
                        val on = choice == picked
                        val swatchBrush = when (choice) {
                            com.meth.music.ui.theme.AccentChoice.WHITE -> androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.onBackground)
                            com.meth.music.ui.theme.AccentChoice.CUSTOM -> androidx.compose.ui.graphics.Brush.sweepGradient(
                                listOf(
                                    Color(0xFFE5C158),
                                    Color(0xFFEC4899),
                                    Color(0xFFA78BFA),
                                    Color(0xFF3B82F6),
                                    Color(0xFF1ED760),
                                    Color(0xFFE5C158),
                                ),
                            )
                            else -> androidx.compose.ui.graphics.SolidColor(choice.color!!)
                        }
                        val swatchTint = when (choice) {
                            com.meth.music.ui.theme.AccentChoice.WHITE -> MaterialTheme.colorScheme.background
                            com.meth.music.ui.theme.AccentChoice.GOLD -> Color.Black
                            com.meth.music.ui.theme.AccentChoice.CUSTOM -> com.meth.music.ui.theme.onAccent(Color(customArgb))
                            else -> Color.White
                        }
                        Box(
                            Modifier
                                .size(38.dp)
                                .border(2.dp, if (on) ring else Color.Transparent, CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (choice == com.meth.music.ui.theme.AccentChoice.CUSTOM && on) {
                                        androidx.compose.ui.graphics.SolidColor(Color(customArgb))
                                    } else {
                                        swatchBrush
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (on) {
                                Icon(
                                    SfIcons.Check,
                                    contentDescription = null,
                                    tint = swatchTint,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(
                                when (choice) {
                                    com.meth.music.ui.theme.AccentChoice.GOLD -> R.string.bodhi_accent_gold
                                    com.meth.music.ui.theme.AccentChoice.BLUE -> R.string.meth_accent_blue
                                    com.meth.music.ui.theme.AccentChoice.GREEN -> R.string.meth_accent_green
                                    com.meth.music.ui.theme.AccentChoice.PURPLE -> R.string.meth_accent_purple
                                    com.meth.music.ui.theme.AccentChoice.RED -> R.string.meth_accent_red
                                    com.meth.music.ui.theme.AccentChoice.ORANGE -> R.string.bodhi_accent_orange
                                    com.meth.music.ui.theme.AccentChoice.AMBER -> R.string.meth_accent_amber
                                    com.meth.music.ui.theme.AccentChoice.PINK -> R.string.meth_accent_pink
                                    com.meth.music.ui.theme.AccentChoice.WHITE -> R.string.meth_accent_white
                                    com.meth.music.ui.theme.AccentChoice.CUSTOM -> R.string.bodhi_accent_custom
                                },
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            color = if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomAccentColorDialog(
            initialArgb = customArgb,
            onDismiss = { showCustomDialog = false },
            onSave = { argb ->
                AppSettings.setCustomAccentArgb(argb)
                showCustomDialog = false
            },
        )
    }
}
