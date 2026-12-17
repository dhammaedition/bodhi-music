package com.meth.music.ui.components

import com.meth.music.ui.motion.methFlingBehavior
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.meth.music.R
import com.meth.music.ui.icons.SfIcons
import com.meth.music.ui.lyrics.SpicyLinePref
import com.meth.music.ui.lyrics.SpicyLook
import com.meth.music.ui.screens.RowDivider
import com.meth.music.ui.screens.SettingsGroup
import com.meth.music.ui.screens.SettingsPageTitle
import com.meth.music.ui.screens.SettingsRow
import com.meth.music.ui.screens.SliderRow

/**
 * The renderer's own settings: the knobs the reference keeps in SpicyLook, edited here instead of
 * in its app. Reachable from Settings → Lyrics, so a user can tune the look without leaving the
 * song.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpicySettingsDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val on = SpicyLinePref.on
    val scale = SpicyLook.scale
    MethModalSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState(), flingBehavior = methFlingBehavior())
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            SettingsPageTitle(stringResource(R.string.spicy_settings_title))
            SettingsGroup {
                SettingsRow(
                    icon = SfIcons.Font,
                    title = stringResource(R.string.spicy_lyrics_title),
                    trailing = {
                        IosSwitch(checked = on, onCheckedChange = { SpicyLinePref.set(context, it) })
                    },
                    onClick = { SpicyLinePref.set(context, !on) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Font,
                    title = stringResource(R.string.spicy_setting_letters),
                    trailing = {
                        IosSwitch(checked = SpicyLook.letters, onCheckedChange = { SpicyLook.setLetters(context, it) })
                    },
                    onClick = { SpicyLook.setLetters(context, !SpicyLook.letters) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = stringResource(R.string.spicy_setting_background),
                    trailing = {
                        IosSwitch(checked = SpicyLook.background, onCheckedChange = { SpicyLook.setBackground(context, it) })
                    },
                    onClick = { SpicyLook.setBackground(context, !SpicyLook.background) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Brightness,
                    title = stringResource(R.string.spicy_setting_glow),
                    trailing = {
                        IosSwitch(checked = SpicyLook.glow, onCheckedChange = { SpicyLook.setGlow(context, it) })
                    },
                    onClick = { SpicyLook.setGlow(context, !SpicyLook.glow) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.BlurOn,
                    title = stringResource(R.string.spicy_setting_blur),
                    trailing = {
                        IosSwitch(checked = SpicyLook.blur, onCheckedChange = { SpicyLook.setBlur(context, it) })
                    },
                    onClick = { SpicyLook.setBlur(context, !SpicyLook.blur) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Waves,
                    title = stringResource(R.string.spicy_setting_smooth),
                    trailing = {
                        IosSwitch(checked = SpicyLook.smooth, onCheckedChange = { SpicyLook.setSmooth(context, it) })
                    },
                    onClick = { SpicyLook.setSmooth(context, !SpicyLook.smooth) },
                )
                RowDivider()
                SettingsRow(
                    icon = SfIcons.Waves,
                    title = stringResource(R.string.spicy_setting_motion),
                    subtitle = stringResource(R.string.spicy_setting_motion_sub),
                    trailing = {
                        IosSwitch(checked = SpicyLook.motion, onCheckedChange = { SpicyLook.setMotion(context, it) })
                    },
                    onClick = { SpicyLook.setMotion(context, !SpicyLook.motion) },
                )
                RowDivider()
                SliderRow(
                    icon = SfIcons.Font,
                    title = stringResource(R.string.spicy_setting_size),
                    value = stringResource(R.string.spicy_setting_scale, (scale * 100).toInt()),
                    sliderValue = scale,
                    onSliderValue = { SpicyLook.setScale(context, it) },
                    valueRange = 0.85f..1.3f,
                    steps = 0,
                )
            }
        }
    }
}

/**
 * The renderer's text size (0.85x–1.3x) on a slider, the way the Immersive settings pages do their
 * own. Written on release, not on every pixel of the drag, so the lyrics aren't re-measured mid-drag.
 */
@Composable
fun SpicySizeSlider(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var value by remember { mutableFloatStateOf(SpicyLook.scale) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.spicy_setting_size),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.spicy_setting_scale, (value * 100).toInt()),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { SpicyLook.setScale(context, value) },
            valueRange = 0.85f..1.3f,
        )
    }
}
