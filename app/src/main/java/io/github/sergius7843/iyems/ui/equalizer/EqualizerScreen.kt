package io.github.sergius7843.iyems.ui.equalizer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.domain.model.EqPreset
import io.github.sergius7843.iyems.domain.model.EqPresetCurves
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    viewModel: EqualizerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back_cd),
                    tint = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.eq_title),
                style = IYemsTextStyles.PlayerTitle,
                color = colors.textPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Discreet hardware degradation notice if OEM ROM restricts any AudioEffect
            if (state.hasHardwareError) {
                NoticeBanner(
                    icon = Icons.Rounded.WarningAmber,
                    text = stringResource(R.string.eq_hardware_notice),
                    accentColor = colors.dangerSoft
                )
            } else if (state.eqEnabled && !state.isBound) {
                NoticeBanner(
                    icon = Icons.Rounded.Info,
                    text = stringResource(R.string.eq_start_playback_hint),
                    accentColor = colors.textSecondary
                )
            }

            // Master Equalizer Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.hairlineBorder, cardShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = if (state.eqEnabled) colors.accent else colors.textMuted,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.eq_master_toggle_title),
                        style = IYemsTextStyles.SongRowTitle,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.eq_master_toggle_desc),
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = state.eqEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.setEqEnabled(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceHighlight,
                        uncheckedBorderColor = Color.Transparent,
                        checkedBorderColor = Color.Transparent
                    )
                )
            }

            // Presets + Dynamic Frequency Bands
            val eqSectionAlpha = if (state.eqEnabled && state.isEqualizerAvailable) 1f else 0.45f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(eqSectionAlpha)
                    .clip(cardShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.hairlineBorder, cardShape)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.eq_presets_section).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        val selected = state.preset == preset
                        val chipShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(
                                    if (selected) colors.accent.copy(alpha = 0.16f)
                                    else colors.background
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) colors.accent else colors.hairlineBorder,
                                    shape = chipShape
                                )
                                .clickable(enabled = state.eqEnabled && state.isEqualizerAvailable) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.selectPreset(preset)
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = eqPresetLabel(preset),
                                style = IYemsTextStyles.SongRowSubtitle.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) colors.accent else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.eq_bands_section).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                state.bands.forEach { band ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = EqPresetCurves.formatFrequency(band.centerFreqHz),
                            style = IYemsTextStyles.TabularTimestamp,
                            color = colors.textSecondary,
                            modifier = Modifier.width(62.dp)
                        )

                        Slider(
                            value = band.levelMb.toFloat(),
                            onValueChange = { raw ->
                                viewModel.setBandLevel(band.index, raw.roundToInt())
                            },
                            valueRange = state.minBandLevelMb.toFloat()..state.maxBandLevelMb.toFloat(),
                            enabled = state.eqEnabled && state.isEqualizerAvailable,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = colors.surfaceHighlight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                        )

                        Text(
                            text = EqPresetCurves.formatDecibels(band.levelMb),
                            style = IYemsTextStyles.TabularTimestamp,
                            color = if (band.levelMb != 0) colors.accent else colors.textMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(64.dp)
                        )
                    }
                }
            }

            // BassBoost & LoudnessEnhancer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (state.eqEnabled) 1f else 0.45f)
                    .clip(cardShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.hairlineBorder, cardShape)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.eq_enhancements_section).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Bass Boost (0..100%)
                val bassPercent = (state.bassBoostStrength / 10).coerceIn(0, 100)
                LabeledSliderRow(
                    title = stringResource(R.string.eq_bass_boost_title),
                    valueText = "$bassPercent%",
                    value = state.bassBoostStrength.toFloat(),
                    valueRange = 0f..1000f,
                    enabled = state.eqEnabled && state.isBassBoostAvailable,
                    onValueChange = { viewModel.setBassBoostStrength(it.roundToInt()) }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Loudness Enhancer (0.0 .. +15.0 dB)
                LabeledSliderRow(
                    title = stringResource(R.string.eq_loudness_title),
                    valueText = EqPresetCurves.formatDecibels(state.loudnessGainMb),
                    value = state.loudnessGainMb.toFloat(),
                    valueRange = 0f..1500f,
                    enabled = state.eqEnabled && state.isLoudnessAvailable,
                    onValueChange = { viewModel.setLoudnessGainMb(it.roundToInt()) }
                )
            }

            // Speed & Pitch (PlaybackParameters — always active independently of hardware AudioFX!)
            val isDefaultPlaybackParams = abs(state.playbackSpeed - 1.0f) < 0.01f &&
                abs(state.playbackPitch - 1.0f) < 0.01f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.hairlineBorder, cardShape)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.eq_playback_section).uppercase(),
                        style = IYemsTextStyles.SectionLabel,
                        color = colors.textMuted
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (!isDefaultPlaybackParams) colors.accent.copy(alpha = 0.14f)
                                else colors.background
                            )
                            .border(
                                width = 1.dp,
                                color = if (!isDefaultPlaybackParams) colors.accent.copy(alpha = 0.45f)
                                else colors.hairlineBorder,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = !isDefaultPlaybackParams) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.resetSpeedAndPitch()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = if (!isDefaultPlaybackParams) colors.accent else colors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.eq_reset_speed_pitch),
                            style = IYemsTextStyles.TabularTimestamp,
                            color = if (!isDefaultPlaybackParams) colors.accent else colors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LabeledSliderRow(
                    title = stringResource(R.string.eq_speed_title),
                    valueText = String.format(Locale.US, "%.2fx", state.playbackSpeed),
                    value = state.playbackSpeed,
                    valueRange = 0.5f..2.0f,
                    enabled = true,
                    onValueChange = { viewModel.setPlaybackSpeed(it) }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)
                Spacer(modifier = Modifier.height(12.dp))

                LabeledSliderRow(
                    title = stringResource(R.string.eq_pitch_title),
                    valueText = String.format(Locale.US, "%.2fx", state.playbackPitch),
                    value = state.playbackPitch,
                    valueRange = 0.5f..2.0f,
                    enabled = true,
                    onValueChange = { viewModel.setPlaybackPitch(it) }
                )
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val colors = IYemsTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = IYemsTextStyles.SongRowTitle,
                color = colors.textPrimary
            )
            Text(
                text = valueText,
                style = IYemsTextStyles.TabularCounter.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) colors.accent else colors.textMuted
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceHighlight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
        )
    }
}

@Composable
private fun NoticeBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accentColor: Color
) {
    val colors = IYemsTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, accentColor.copy(alpha = 0.35f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = IYemsTextStyles.SongRowSubtitle,
            color = colors.textSecondary
        )
    }
}

@Composable
fun eqPresetLabel(preset: EqPreset): String = when (preset) {
    EqPreset.FLAT -> stringResource(R.string.eq_preset_flat)
    EqPreset.BASS_BOOST -> stringResource(R.string.eq_preset_bass_boost)
    EqPreset.ROCK -> stringResource(R.string.eq_preset_rock)
    EqPreset.ELECTRONIC -> stringResource(R.string.eq_preset_electronic)
    EqPreset.VOCAL -> stringResource(R.string.eq_preset_vocal)
    EqPreset.CUSTOM -> stringResource(R.string.eq_preset_custom)
}
