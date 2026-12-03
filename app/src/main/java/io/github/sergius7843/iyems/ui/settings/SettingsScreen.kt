package io.github.sergius7843.iyems.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.sergius7843.iyems.BuildConfig
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.core.util.DeviceInfoHelper
import io.github.sergius7843.iyems.domain.model.FolderFilterMode
import io.github.sergius7843.iyems.domain.model.NotificationExtraAction
import io.github.sergius7843.iyems.domain.model.UserPreferences
import io.github.sergius7843.iyems.ui.equalizer.eqPresetLabel

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onDynamicAuraChanged: (Boolean) -> Unit,
    onTrueBlackOledChanged: (Boolean) -> Unit,
    onNotificationExtraActionChanged: (NotificationExtraAction) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenFolderFilters: () -> Unit,
    onOpenAboutSupport: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val colors = IYemsTheme.colors
    val sectionShape = RoundedCornerShape(16.dp)

    var isBatteryUnrestricted by remember {
        mutableStateOf(DeviceInfoHelper.isIgnoringBatteryOptimizations(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isBatteryUnrestricted = DeviceInfoHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val filterSummary = stringResource(
        if (preferences.folderFilterMode == FolderFilterMode.BLACKLIST) {
            R.string.settings_filters_summary_blacklist
        } else {
            R.string.settings_filters_summary_whitelist
        },
        preferences.minDurationSeconds
    )

    val presetName = eqPresetLabel(preferences.eqPreset)
    val eqSummary = if (preferences.eqEnabled) {
        stringResource(R.string.settings_eq_summary_on, presetName, preferences.playbackSpeed)
    } else {
        stringResource(R.string.settings_eq_summary_off, preferences.playbackSpeed)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 16.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = IYemsTextStyles.ScreenTitle,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 14.dp, bottom = 20.dp)
        )

        // 1. Appearance & Controls
        SectionTitle(stringResource(R.string.settings_section_appearance))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sectionShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.hairlineBorder, sectionShape)
        ) {
            SettingsToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.settings_dynamic_aura_title),
                subtitle = stringResource(R.string.settings_dynamic_aura_desc),
                checked = preferences.dynamicAuraEnabled,
                onCheckedChange = onDynamicAuraChanged
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.hairlineBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            SettingsToggleRow(
                icon = Icons.Rounded.DarkMode,
                title = stringResource(R.string.settings_true_black_title),
                subtitle = stringResource(R.string.settings_true_black_desc),
                checked = preferences.trueBlackOled,
                onCheckedChange = onTrueBlackOledChanged
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.hairlineBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            // Notification & 4x2 Widget Extra Button Selector (Shuffle vs Favorite)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_notif_extra_title),
                            style = IYemsTextStyles.SongRowTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_notif_extra_desc),
                            style = IYemsTextStyles.SongRowSubtitle,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.background)
                        .border(1.dp, colors.hairlineBorder, RoundedCornerShape(10.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExtraButtonChip(
                        label = stringResource(R.string.settings_notif_extra_shuffle),
                        selected = preferences.notificationExtraAction == NotificationExtraAction.SHUFFLE,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNotificationExtraActionChanged(NotificationExtraAction.SHUFFLE)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExtraButtonChip(
                        label = stringResource(R.string.settings_notif_extra_favorite),
                        selected = preferences.notificationExtraAction == NotificationExtraAction.FAVORITE,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNotificationExtraActionChanged(NotificationExtraAction.FAVORITE)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 2. Audio & Playback (Equalizer)
        SectionTitle(stringResource(R.string.settings_section_audio))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sectionShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.hairlineBorder, sectionShape)
        ) {
            SettingsNavigationRow(
                icon = Icons.Rounded.Equalizer,
                title = stringResource(R.string.settings_eq_title),
                subtitle = eqSummary,
                onClick = onOpenEqualizer
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 3. Library & Anti-Junk Filters
        SectionTitle(stringResource(R.string.settings_section_library))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sectionShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.hairlineBorder, sectionShape)
        ) {
            SettingsNavigationRow(
                icon = Icons.Rounded.FolderOff,
                title = stringResource(R.string.settings_filters_title),
                subtitle = filterSummary,
                onClick = onOpenFolderFilters
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 4. Background & Battery Optimization (useful on HyperOS/MIUI, OneUI)
        SectionTitle(stringResource(R.string.settings_section_background))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sectionShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.hairlineBorder, sectionShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching {
                            context.startActivity(
                                DeviceInfoHelper.createBatteryOptimizationSettingsIntent(context)
                            )
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = if (isBatteryUnrestricted) colors.accent else colors.dangerSoft,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.settings_battery_title),
                            style = IYemsTextStyles.SongRowTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isBatteryUnrestricted) colors.accent else colors.dangerSoft
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (isBatteryUnrestricted) R.string.settings_battery_unrestricted
                            else R.string.settings_battery_restricted
                        ),
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceHighlight)
                        .border(1.dp, colors.hairlineBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_battery_action),
                        style = IYemsTextStyles.SongRowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 5. About & Support
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sectionShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.hairlineBorder, sectionShape)
        ) {
            SettingsNavigationRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.about_title),
                subtitle = stringResource(R.string.settings_about_desc, BuildConfig.VERSION_NAME),
                onClick = onOpenAboutSupport
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = IYemsTextStyles.SectionLabel,
        color = IYemsTheme.colors.textMuted,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun ExtraButtonChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IYemsTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.surfaceHighlight else colors.background)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = IYemsTextStyles.SongRowSubtitle.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) colors.accent else colors.textSecondary
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = IYemsTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) colors.accent else colors.textMuted,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IYemsTextStyles.SongRowTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = IYemsTextStyles.SongRowSubtitle,
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = IYemsTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IYemsTextStyles.SongRowTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = IYemsTextStyles.TabularCounter,
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
