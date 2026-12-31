package com.meth.music.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meth.music.BuildConfig
import com.meth.music.R
import com.meth.music.data.settings.AppSettings
import com.meth.music.data.stats.ListeningStats
import com.meth.music.ui.components.MethAlertDialog
import com.meth.music.ui.icons.SfIcons
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val BODHI_REPO_URL = "https://github.com/dhammaedition/bodhi-music"
private const val BODHI_ISSUES_URL = "https://github.com/dhammaedition/bodhi-music/issues/new"
private const val BODHI_LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

/**
 * Full dedicated About page for BODHI MUSIC (Dhamma Edition · Developer: Arisu).
 */
@Composable
internal fun AboutPageContent() {
    val context = LocalContext.current
    var showCredits by rememberSaveable { mutableStateOf(false) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showLicense by rememberSaveable { mutableStateOf(false) }
    var showSpotifyInfo by rememberSaveable { mutableStateOf(false) }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(context, context.getString(R.string.couldnt_open_link), Toast.LENGTH_SHORT).show()
        }
    }

    // Hero glass card with Bodhi leaf emblem and brand identity
    val heroShape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET, vertical = 8.dp)
            .clip(heroShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    ),
                ),
            )
            .border(
                width = 0.8.dp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f),
                shape = heroShape,
            )
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.meth_welcome_mark),
                contentDescription = "BODHI MUSIC",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(84.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "BODHI MUSIC",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.bodhi_tagline),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.bodhi_about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    // Identity & build details
    SettingsGroup(header = stringResource(R.string.bodhi_about_identity_header)) {
        SettingsRow(
            icon = SfIcons.Person,
            title = stringResource(R.string.bodhi_about_developer),
            value = "Arisu",
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Album,
            title = stringResource(R.string.bodhi_about_organisation),
            value = "Dhamma Edition",
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Info,
            title = stringResource(R.string.bodhi_about_version),
            value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Phone,
            title = stringResource(R.string.bodhi_about_device),
            subtitle = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Link,
            title = stringResource(R.string.bodhi_about_package),
            subtitle = context.packageName,
        )
    }

    // Links, licence & transparency
    SettingsGroup(header = stringResource(R.string.bodhi_about_project_header)) {
        SettingsRow(
            icon = SfIcons.Link,
            title = stringResource(R.string.bodhi_about_github),
            subtitle = "dhammaedition/bodhi-music",
            onClick = { openUrl(BODHI_REPO_URL) },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Info,
            title = stringResource(R.string.bodhi_about_license),
            subtitle = "GNU General Public License v3.0",
            onClick = { showLicense = true },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Sparkles,
            title = stringResource(R.string.bodhi_about_credits),
            subtitle = stringResource(R.string.bodhi_about_credits_sub),
            onClick = { showCredits = true },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Info,
            title = stringResource(R.string.bodhi_about_privacy),
            subtitle = stringResource(R.string.bodhi_about_privacy_sub),
            onClick = { showPrivacy = true },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Link,
            title = stringResource(R.string.bodhi_about_spotify_notice),
            subtitle = stringResource(R.string.bodhi_about_spotify_notice_sub),
            onClick = { showSpotifyInfo = true },
        )
    }

    // Support & Diagnostics
    SettingsGroup(header = stringResource(R.string.diagnostics_support)) {
        DiagnosticsSetting()
        RowDivider()
        SettingsRow(
            icon = SfIcons.Link,
            title = stringResource(R.string.bodhi_about_report_bug),
            subtitle = stringResource(R.string.bodhi_about_report_bug_sub),
            onClick = { openUrl(BODHI_ISSUES_URL) },
        )
    }

    Spacer(Modifier.height(24.dp))

    if (showCredits) {
        MethAlertDialog(
            onDismissRequest = { showCredits = false },
            title = { Text(stringResource(R.string.bodhi_about_credits)) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "BODHI MUSIC is built upon open-source software and preserves all upstream copyright and licence notices under GPL-3.0.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "• METH (zblehbleh/Meth) — core architecture, MusicHub, extension host, and playback foundation (GPL-3.0).\n" +
                            "• BitChord (kushagrasinghx/BitChord) — original upstream Android player foundation (GPL-3.0).\n" +
                            "• Myspoti (kota-zo/myspoti) — optional Spotify extension engine and playlist/browse modules (GPL-3.0).\n" +
                            "• Mochy Music (realidkroo/Mochy-Music) — Monochrome lossless integration, AutoMix presets, and Discord card concepts (GPL-3.0).\n" +
                            "• Melo (aarush-io/melo) — Spotify library mutation references (GPL-3.0).\n" +
                            "• Kyant0/backdrop & Chris Banes Haze — Liquid Glass and frosted blur rendering.\n" +
                            "• AndroidX Media3 / ExoPlayer, InnerTubeX, NewPipeExtractor, Coil 3, Ktor, Kotlin & Compose Multiplatform.\n" +
                            "• Spicy Lyrics Mobile — synced lyrics renderer (notices preserved in THIRD_PARTY_NOTICES.md).\n" +
                            "• Flinger — smooth scroll physics (MIT).\n" +
                            "• Open-Unmix, Freeverb, Signalsmith Stretch & Beat This! — audio analysis and DSP components.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCredits = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    if (showPrivacy) {
        MethAlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(stringResource(R.string.bodhi_about_privacy)) },
            text = {
                Text(
                    "BODHI MUSIC does not collect analytics, telemetry, or advertising identifiers.\n\n" +
                        "• Listening history, Replay stats, playlists, and settings stay stored locally on your device.\n" +
                        "• Optional accounts (YouTube Music, Spotify/Myspoti, Last.fm, ListenBrainz, Discord, Google Drive backup) connect directly from your device to those respective services.\n" +
                        "• Diagnostic reports are created only when you choose Export diagnostics, and exclude credentials, tokens, and listening history.\n" +
                        "• Developed publicly under the identity Arisu · Dhamma Edition.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) { Text(stringResource(R.string.got_it)) }
            },
        )
    }

    if (showLicense) {
        MethAlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text(stringResource(R.string.bodhi_about_license)) },
            text = {
                Text(
                    "BODHI MUSIC is free software distributed under the GNU General Public License v3.0 (GPL-3.0).\n\n" +
                        "Complete corresponding source code, original upstream copyright notices, and third-party attributions are published in the GitHub repository.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLicense = false
                    openUrl(BODHI_LICENSE_URL)
                }) { Text(stringResource(R.string.open)) }
            },
            dismissButton = {
                TextButton(onClick = { showLicense = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    if (showSpotifyInfo) {
        MethAlertDialog(
            onDismissRequest = { showSpotifyInfo = false },
            title = { Text(stringResource(R.string.bodhi_about_spotify_notice)) },
            text = {
                Text(
                    "The official Spotify Web API does not provide unrestricted full-track music streaming.\n\n" +
                        "BODHI MUSIC preserves METH's optional Myspoti extension (spotify.kxt). When installed and connected with your own account session:\n" +
                        "• It surfaces Spotify playlists, albums, artists, liked songs, search, podcasts, and recommendations.\n" +
                        "• Direct playback, audio quality, and DRM/licence availability depend on your Spotify account tier, region, and service restrictions.\n" +
                        "• YouTube Music and local music remain available independently at all times.\n" +
                        "• Please comply with applicable service terms.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showSpotifyInfo = false }) { Text(stringResource(R.string.got_it)) }
            },
        )
    }
}

/**
 * Interactive HSV sliders for custom accent colour selection.
 */
@Composable
internal fun CustomAccentColorDialog(
    initialArgb: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val initHsv = remember(initialArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialArgb, it) }
    }
    var hue by remember { mutableFloatStateOf(initHsv[0]) }
    var sat by remember { mutableFloatStateOf(initHsv[1].coerceAtLeast(0.15f)) }
    var value by remember { mutableFloatStateOf(initHsv[2].coerceAtLeast(0.35f)) }
    val preview = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val hex = remember(preview) {
        String.format("#%06X", 0xFFFFFF and preview.toArgb())
    }

    MethAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bodhi_accent_custom_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(preview)
                            .border(2.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f), CircleShape),
                    )
                    Text(
                        text = hex,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text("Hue (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = hue,
                    onValueChange = { hue = it },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = preview, activeTrackColor = preview),
                )
                Text("Saturation (${(sat * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = sat,
                    onValueChange = { sat = it },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = preview, activeTrackColor = preview),
                )
                Text("Brightness (${(value * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0.25f..1f,
                    colors = SliderDefaults.colors(thumbColor = preview, activeTrackColor = preview),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(preview.toArgb()) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/**
 * Sliders for font size, Liquid Glass blur intensity, glass opacity, and card corner radius.
 */
@Composable
internal fun LiquidGlassPersonalisationGroup() {
    val fontScale by AppSettings.fontScale.collectAsStateWithLifecycle()
    val blurIntensity by AppSettings.glassBlurIntensity.collectAsStateWithLifecycle()
    val glassOpacity by AppSettings.glassOpacity.collectAsStateWithLifecycle()
    val cornerRadius by AppSettings.cardCornerRadiusDp.collectAsStateWithLifecycle()

    SettingsGroup(
        header = stringResource(R.string.bodhi_glass_tuning_header),
        footer = stringResource(R.string.bodhi_glass_tuning_footer),
    ) {
        Column(Modifier.padding(horizontal = ROW_INSET, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.bodhi_font_size), style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${(fontScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = fontScale,
                onValueChange = AppSettings::setFontScale,
                valueRange = 0.85f..1.25f,
            )
            HairlineDivider(Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.bodhi_blur_intensity), style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${(blurIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = blurIntensity,
                onValueChange = AppSettings::setGlassBlurIntensity,
                valueRange = 0.4f..1.8f,
            )
            HairlineDivider(Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.bodhi_glass_transparency), style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${(glassOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = glassOpacity,
                onValueChange = AppSettings::setGlassOpacity,
                valueRange = 0.15f..0.75f,
            )
            HairlineDivider(Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.bodhi_card_corners), style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${cornerRadius.roundToInt()} dp",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = cornerRadius,
                onValueChange = AppSettings::setCardCornerRadiusDp,
                valueRange = 12f..28f,
            )
        }
    }
}

/**
 * Privacy & Reset actions: Clear listening history and Reset all settings.
 */
@Composable
internal fun PrivacyAndResetGroup() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmResetSettings by remember { mutableStateOf(false) }

    SettingsGroup(header = stringResource(R.string.bodhi_privacy_reset_header)) {
        SettingsRow(
            icon = SfIcons.History,
            title = stringResource(R.string.bodhi_clear_history),
            subtitle = stringResource(R.string.bodhi_clear_history_sub),
            onClick = { confirmClearHistory = true },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Trash,
            title = stringResource(R.string.bodhi_reset_settings),
            subtitle = stringResource(R.string.bodhi_reset_settings_sub),
            onClick = { confirmResetSettings = true },
        )
    }

    if (confirmClearHistory) {
        MethAlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text(stringResource(R.string.bodhi_clear_history)) },
            text = { Text(stringResource(R.string.bodhi_clear_history_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearHistory = false
                    scope.launch {
                        runCatching { ListeningStats.importAll(emptyList()) }
                        Toast.makeText(context, context.getString(R.string.bodhi_history_cleared), Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.clear), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (confirmResetSettings) {
        MethAlertDialog(
            onDismissRequest = { confirmResetSettings = false },
            title = { Text(stringResource(R.string.bodhi_reset_settings)) },
            text = { Text(stringResource(R.string.bodhi_reset_settings_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmResetSettings = false
                    AppSettings.resetSettings()
                    Toast.makeText(context, context.getString(R.string.bodhi_settings_reset_done), Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.reset_to_default), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetSettings = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
