package com.meth.music.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
private const val DHAMMA_INSTAGRAM_URL = "https://www.instagram.com/dhammaedition/"
private const val DHAMMA_YOUTUBE_URL = "https://www.youtube.com/@dhammaedition"

private data class OpenSourceNotice(
    val name: String,
    val license: String,
    val attribution: String,
    val url: String? = null,
)

/** Verified open-source attributions sourced directly from THIRD_PARTY_NOTICES.md. */
private val VERIFIED_OPEN_SOURCE_NOTICES = listOf(
    OpenSourceNotice(
        name = "METH",
        license = "GPL-3.0",
        attribution = "Copyright (c) zblehbleh and METH contributors. Upstream base for BODHI MUSIC, preserving all original copyright notices, third-party attributions, and extension architecture.",
        url = "https://github.com/zblehbleh/Meth",
    ),
    OpenSourceNotice(
        name = "BitChord",
        license = "GPL-3.0",
        attribution = "Copyright (c) kushagrasinghx and BitChord contributors. Original upstream Android player foundation (base revision 2135620).",
        url = "https://github.com/kushagrasinghx/BitChord",
    ),
    OpenSourceNotice(
        name = "Myspoti",
        license = "GPL-3.0",
        attribution = "Copyright (c) Myspoti authors and contributors. Separate optional Spotify extension (spotify.kxt), podcast integration, Genius lyrics-meaning lookup, and playlist recommendation references.",
        url = "https://github.com/kota-zo/myspoti",
    ),
    OpenSourceNotice(
        name = "Melo",
        license = "GPL-3.0",
        attribution = "Copyright (c) aarush-io. Reference for Spotify extension account edits (likes, saves, playlist management).",
        url = "https://github.com/aarush-io/melo",
    ),
    OpenSourceNotice(
        name = "Mochy Music",
        license = "GPL-3.0",
        attribution = "Copyright (c) realidkroo. Adapted for Monochrome lossless source, Discord presence card concepts, Edit song flow, and Edit AutoMix presets.",
        url = "https://github.com/realidkroo/Mochy-Music",
    ),
    OpenSourceNotice(
        name = "Spicy Lyrics Mobile",
        license = "AGPL-3.0 / GPL-3.0",
        attribution = "Ported lyrics renderer redistributed under GPL-3.0 with notices retained. App sans font is used instead of fonts from that project.",
        url = "https://github.com/spicylyrics/mobile",
    ),
    OpenSourceNotice(
        name = "Open-Unmix",
        license = "MIT",
        attribution = "Copyright (c) Inria, sigsep contributors. Vocals model used optionally by AI Sing.",
        url = "https://github.com/sigsep/open-unmix-pytorch",
    ),
    OpenSourceNotice(
        name = "Freeverb",
        license = "Public Domain",
        attribution = "By Jezar at Dreampoint. Reverb algorithm used in Speed & pitch.",
    ),
    OpenSourceNotice(
        name = "Flinger",
        license = "MIT",
        attribution = "Scroll fling physics for Jetpack Compose list and page scrolling on Android.",
        url = "https://github.com/iamjosephmj/flinger",
    ),
    OpenSourceNotice(
        name = "BitChord-X",
        license = "GPL-3.0",
        attribution = "Studied for architectural ideas (Sing, Monochrome server list). No code copied.",
        url = "https://github.com/AnGorRoc/BitChord-X",
    ),
    OpenSourceNotice(
        name = "cies2exist's METH maintenance notes",
        license = "GPL-3.0",
        attribution = "Notes informing playback upgrades, listen tracking, relinked tracks, extension error handling, and Discord presence.",
        url = "https://codeberg.org/cies2exist/meth",
    ),
    OpenSourceNotice(
        name = "SponsorBlock",
        license = "CC BY-NC-SA 4.0",
        attribution = "Ajay Ramachandran and contributors. Segment skip data for music videos.",
        url = "https://sponsor.ajay.app",
    ),
    OpenSourceNotice(
        name = "MusicBrainz & Wikidata",
        license = "CC0",
        attribution = "Public metadata sources used for artist genres and YouTube Music mix artist linking.",
    ),
    OpenSourceNotice(
        name = "Mixkit (clip 51134)",
        license = "Mixkit Free License",
        attribution = "Edited welcome screen video and poster used under the Mixkit Stock Video Free License.",
        url = "https://mixkit.co/license/#videoFree",
    ),
)

/**
 * Dedicated Liquid Glass brand About screen for BODHI MUSIC.
 * Public identity: Dhamma Edition · Developer: ARISU.
 */
@Composable
internal fun AboutPageContent() {
    val context = LocalContext.current
    val glassOpacity by AppSettings.glassOpacity.collectAsStateWithLifecycle()
    val cornerRadius by AppSettings.cardCornerRadiusDp.collectAsStateWithLifecycle()
    var showLicensesBrowser by rememberSaveable { mutableStateOf(false) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showGplDialog by rememberSaveable { mutableStateOf(false) }
    var showSpotifyInfo by rememberSaveable { mutableStateOf(false) }

    val cardRadius = cornerRadius.coerceIn(18f, 26f).dp
    val surfaceAlpha = (glassOpacity * 0.85f).coerceIn(0.24f, 0.72f)
    val accent = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground
    val onMuted = MaterialTheme.colorScheme.onSurfaceVariant

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            Toast.makeText(context, context.getString(R.string.couldnt_open_link), Toast.LENGTH_SHORT).show()
        }
    }

    // 1. Hero / Brand Section
    val heroShape = RoundedCornerShape(cardRadius + 4.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET, vertical = 10.dp)
            .clip(heroShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = surfaceAlpha),
                        MaterialTheme.colorScheme.surface.copy(alpha = (surfaceAlpha + 0.14f).coerceAtMost(0.92f)),
                    ),
                ),
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        onBg.copy(alpha = 0.22f),
                        accent.copy(alpha = 0.18f),
                        onBg.copy(alpha = 0.06f),
                    ),
                ),
                shape = heroShape,
            )
            .padding(horizontal = 22.dp, vertical = 28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.24f),
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            ),
                        ),
                    )
                    .border(
                        width = 0.9.dp,
                        color = onBg.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(24.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.meth_welcome_mark),
                    contentDescription = "BODHI MUSIC",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(66.dp),
                )
            }

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.75.dp, accent.copy(alpha = 0.36f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(R.string.bodhi_about_hero_org),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = accent,
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "BODHI MUSIC",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.6.sp,
                ),
                color = onBg,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.bodhi_about_hero_dev),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = onBg.copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.bodhi_tagline),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                ),
                color = accent,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(onBg.copy(alpha = 0.06f))
                    .border(0.6.dp, onBg.copy(alpha = 0.12f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp,
                    ),
                    color = onMuted,
                )
            }
        }
    }

    // 2. About BODHI MUSIC
    AboutSectionHeader(text = "ABOUT BODHI MUSIC")
    AboutGlassCard(cornerRadius = cardRadius, surfaceAlpha = surfaceAlpha) {
        Text(
            text = stringResource(R.string.bodhi_about_description),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = onBg.copy(alpha = 0.88f),
        )
    }

    // 3. Brand Identity
    AboutSectionHeader(text = stringResource(R.string.bodhi_about_brand_header))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .padding(horizontal = GROUP_INSET),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandIdentityTile(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            badge = "DE",
            role = "ORGANISATION",
            name = "Dhamma Edition",
            description = "The organisation and platform behind BODHI MUSIC.",
            cornerRadius = cardRadius,
            surfaceAlpha = surfaceAlpha,
            accent = accent,
        )
        BrandIdentityTile(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            badge = "AR",
            role = "DEVELOPER",
            name = "ARISU",
            description = "The developer identity behind the app's design and engineering.",
            cornerRadius = cardRadius,
            surfaceAlpha = surfaceAlpha,
            accent = accent,
        )
    }

    // 4. Connect with Dhamma Edition (official accounts only)
    AboutSectionHeader(
        text = stringResource(R.string.bodhi_about_connect_header),
        subtitle = stringResource(R.string.bodhi_about_connect_sub),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SocialPlatformCard(
            platform = "Instagram",
            handle = "@dhammaedition",
            cornerRadius = cardRadius,
            surfaceAlpha = surfaceAlpha,
            icon = { InstagramMark(size = 36.dp) },
            onClick = { openUrl(DHAMMA_INSTAGRAM_URL) },
        )
        SocialPlatformCard(
            platform = "YouTube",
            handle = "@dhammaedition",
            cornerRadius = cardRadius,
            surfaceAlpha = surfaceAlpha,
            icon = { YouTubePlatformMark(size = 36.dp) },
            onClick = { openUrl(DHAMMA_YOUTUBE_URL) },
        )
    }

    // 5. Project Credits
    AboutSectionHeader(text = stringResource(R.string.bodhi_about_credits_header))
    AboutGlassCard(cornerRadius = cardRadius, surfaceAlpha = surfaceAlpha, paddingHorizontal = 0.dp, paddingVertical = 4.dp) {
        AboutInfoRow(label = "Project", value = "BODHI MUSIC")
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = "Developed by", value = "ARISU")
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = "Organisation", value = "Dhamma Edition")
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = "Tagline", value = stringResource(R.string.bodhi_tagline))
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = stringResource(R.string.bodhi_about_platform), value = "Android")
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        Text(
            text = "Built upon the open-source METH foundation and upstream projects including BitChord, Myspoti, Mochy Music, Melo, and others under GPL-3.0 and compatible licences. All original upstream copyright notices and licence terms are preserved.",
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
            color = onMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }

    // 6. Open-Source Acknowledgements
    SettingsGroup(header = stringResource(R.string.bodhi_about_project_header)) {
        SettingsRow(
            icon = SfIcons.Sparkles,
            title = stringResource(R.string.bodhi_about_credits),
            subtitle = "${VERIFIED_OPEN_SOURCE_NOTICES.size} verified upstream & library notices",
            onClick = { showLicensesBrowser = true },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Info,
            title = stringResource(R.string.bodhi_about_license),
            subtitle = "GNU General Public License v3.0",
            onClick = { showGplDialog = true },
        )
        RowDivider()
        SettingsRow(
            icon = SfIcons.Link,
            title = stringResource(R.string.bodhi_about_github),
            subtitle = "dhammaedition/bodhi-music",
            onClick = { openUrl(BODHI_REPO_URL) },
        )
    }

    // 7. App Information (sourced from BuildConfig)
    AboutSectionHeader(text = stringResource(R.string.bodhi_about_identity_header))
    AboutGlassCard(cornerRadius = cardRadius, surfaceAlpha = surfaceAlpha, paddingHorizontal = 0.dp, paddingVertical = 4.dp) {
        AboutInfoRow(label = stringResource(R.string.bodhi_about_version), value = BuildConfig.VERSION_NAME)
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = stringResource(R.string.bodhi_about_version_code), value = BuildConfig.VERSION_CODE.toString())
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = stringResource(R.string.bodhi_about_developer), value = "ARISU")
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = stringResource(R.string.bodhi_about_organisation), value = "Dhamma Edition")
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = stringResource(R.string.bodhi_about_platform), value = "Android")
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(label = stringResource(R.string.bodhi_about_package), value = context.packageName)
        HairlineDivider(Modifier.padding(horizontal = 16.dp))
        AboutInfoRow(
            label = stringResource(R.string.bodhi_about_device),
            value = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}",
        )
    }

    // 8. Privacy & Support (verified destinations and in-app pages only)
    SettingsGroup(header = stringResource(R.string.diagnostics_support)) {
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
        RowDivider()
        DiagnosticsSetting()
        RowDivider()
        SettingsRow(
            icon = SfIcons.Link,
            title = stringResource(R.string.bodhi_about_report_bug),
            subtitle = stringResource(R.string.bodhi_about_report_bug_sub),
            onClick = { openUrl(BODHI_ISSUES_URL) },
        )
    }

    // 9. Signature Footer
    Spacer(Modifier.height(14.dp))
    val footerShape = RoundedCornerShape(cardRadius)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET, vertical = 8.dp)
            .clip(footerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = surfaceAlpha * 0.72f),
                        accent.copy(alpha = 0.08f),
                    ),
                ),
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        onBg.copy(alpha = 0.14f),
                        accent.copy(alpha = 0.16f),
                    ),
                ),
                shape = footerShape,
            )
            .padding(horizontal = 20.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.meth_welcome_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "BODHI MUSIC",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                ),
                color = onBg,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.bodhi_about_footer_dev),
                style = MaterialTheme.typography.bodySmall,
                color = onMuted,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.bodhi_about_footer_org),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = onBg.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.bodhi_tagline),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                ),
                color = accent,
                textAlign = TextAlign.Center,
            )
        }
    }

    Spacer(Modifier.height(28.dp))

    if (showLicensesBrowser) {
        OpenSourceLicensesDialog(
            onDismiss = { showLicensesBrowser = false },
            onOpenUrl = ::openUrl,
        )
    }

    if (showPrivacy) {
        MethAlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(stringResource(R.string.bodhi_about_privacy)) },
            text = {
                Text(
                    "BODHI MUSIC does not collect analytics, telemetry, or advertising identifiers.\n\n" +
                        "Listening history, Replay stats, playlists, and settings stay stored locally on your device.\n\n" +
                        "Optional connected services (YouTube Music, Spotify/Myspoti, Last.fm, ListenBrainz, Discord, and Google Drive backup) connect directly from your device to those services when you choose to enable them.\n\n" +
                        "Diagnostic reports are generated only when you tap Export diagnostics, and exclude credentials, tokens, and listening history.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) { Text(stringResource(R.string.got_it)) }
            },
        )
    }

    if (showGplDialog) {
        MethAlertDialog(
            onDismissRequest = { showGplDialog = false },
            title = { Text(stringResource(R.string.bodhi_about_license)) },
            text = {
                Text(
                    "BODHI MUSIC is free software distributed under the GNU General Public License v3.0 (GPL-3.0).\n\n" +
                        "Complete corresponding source code, original upstream copyright notices, and third-party attributions are published in the official GitHub repository (dhammaedition/bodhi-music).",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showGplDialog = false
                    openUrl(BODHI_LICENSE_URL)
                }) { Text(stringResource(R.string.open)) }
            },
            dismissButton = {
                TextButton(onClick = { showGplDialog = false }) { Text(stringResource(R.string.close)) }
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
                        "BODHI MUSIC preserves METH's optional Myspoti extension (spotify.kxt). When installed and connected with your own account session, it surfaces Spotify playlists, albums, artists, liked songs, search, podcasts, and recommendations.\n\n" +
                        "Direct playback, audio quality, and DRM/licence availability depend on your Spotify account tier, region, and service restrictions. YouTube Music and local music remain available independently.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showSpotifyInfo = false }) { Text(stringResource(R.string.got_it)) }
            },
        )
    }
}

@Composable
private fun AboutSectionHeader(
    text: String,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = GROUP_INSET + 4.dp, end = GROUP_INSET + 4.dp, top = 22.dp, bottom = 8.dp),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun AboutGlassCard(
    cornerRadius: Dp,
    surfaceAlpha: Float,
    paddingHorizontal: Dp = 18.dp,
    paddingVertical: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val onBg = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = surfaceAlpha))
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        onBg.copy(alpha = 0.16f),
                        onBg.copy(alpha = 0.05f),
                    ),
                ),
                shape = shape,
            )
            .padding(horizontal = paddingHorizontal, vertical = paddingVertical),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun BrandIdentityTile(
    modifier: Modifier = Modifier,
    badge: String,
    role: String,
    name: String,
    description: String,
    cornerRadius: Dp,
    surfaceAlpha: Float,
    accent: Color,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val onBg = MaterialTheme.colorScheme.onBackground
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = surfaceAlpha),
                    ),
                ),
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        onBg.copy(alpha = 0.18f),
                        onBg.copy(alpha = 0.05f),
                    ),
                ),
                shape = shape,
            )
            .padding(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(0.75.dp, accent.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                color = accent,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = role,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            ),
            color = accent,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = onBg,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SocialPlatformCard(
    platform: String,
    handle: String,
    cornerRadius: Dp,
    surfaceAlpha: Float,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val onBg = MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = surfaceAlpha))
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        onBg.copy(alpha = 0.18f),
                        onBg.copy(alpha = 0.05f),
                    ),
                ),
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = platform,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = onBg,
            )
            Text(
                text = handle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = SfIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

@Composable
private fun OpenSourceLicensesDialog(
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    var expandedIndex by rememberSaveable { mutableStateOf<Int?>(0) }
    val accent = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground
    val onMuted = MaterialTheme.colorScheme.onSurfaceVariant

    MethAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bodhi_about_credits)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Verified notices from THIRD_PARTY_NOTICES.md. Tap any entry to read its attribution details.",
                    style = MaterialTheme.typography.bodySmall,
                    color = onMuted,
                )
                VERIFIED_OPEN_SOURCE_NOTICES.forEachIndexed { index, notice ->
                    val expanded = expandedIndex == index
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(0.6.dp, onBg.copy(alpha = 0.1f), shape)
                            .clickable { expandedIndex = if (expanded) null else index }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = notice.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = onBg,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            Text(
                                text = notice.license,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = accent,
                            )
                        }
                        AnimatedVisibility(
                            visible = expanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                Text(
                                    text = notice.attribution,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                    color = onMuted,
                                )
                                if (notice.url != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = notice.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        modifier = Modifier.clickable { onOpenUrl(notice.url) },
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "Core libraries including AndroidX Media3 / ExoPlayer, Jetpack Compose, Kotlin, Coil, Ktor, OkHttp, and native audio decoders carry their own notices in the repository (THIRD_PARTY_NOTICES.md and native/third_party/README.md).",
                    style = MaterialTheme.typography.labelSmall,
                    color = onMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
        dismissButton = {
            TextButton(onClick = { onOpenUrl("$BODHI_REPO_URL/blob/main/THIRD_PARTY_NOTICES.md") }) {
                Text(stringResource(R.string.open))
            }
        },
    )
}

/** Crisp vector Instagram camera icon. */
@Composable
private fun InstagramMark(size: Dp = 36.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.28f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF833AB4),
                    Color(0xFFE1306C),
                    Color(0xFFF77737),
                    Color(0xFFFCAF45),
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            ),
            cornerRadius = CornerRadius(corner, corner),
        )
        val inset = w * 0.22f
        val strokeW = w * 0.075f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2f, h - inset * 2f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = strokeW),
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.14f,
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = strokeW),
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.042f,
            center = Offset(w * 0.67f, h * 0.33f),
        )
    }
}

/** Crisp vector YouTube play icon. */
@Composable
private fun YouTubePlatformMark(size: Dp = 36.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barH = h * 0.72f
        val top = (h - barH) / 2f
        val corner = barH * 0.28f
        drawRoundRect(
            color = Color(0xFFFF0000),
            topLeft = Offset(0f, top),
            size = Size(w, barH),
            cornerRadius = CornerRadius(corner, corner),
        )
        val play = Path().apply {
            moveTo(w * 0.41f, h * 0.34f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.41f, h * 0.66f)
            close()
        }
        drawPath(play, color = Color.White)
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
