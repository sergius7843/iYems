package io.github.sergius7843.iyems.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sergius7843.iyems.BuildConfig
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.domain.model.FolderFilterMode
import io.github.sergius7843.iyems.domain.model.UserPreferences

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onDynamicAuraChanged: (Boolean) -> Unit,
    onTrueBlackOledChanged: (Boolean) -> Unit,
    onOpenFolderFilters: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val colors = IYemsTheme.colors
    val sectionShape = RoundedCornerShape(16.dp)

    val filterSummary = stringResource(
        if (preferences.folderFilterMode == FolderFilterMode.BLACKLIST) {
            R.string.settings_filters_summary_blacklist
        } else {
            R.string.settings_filters_summary_whitelist
        },
        preferences.minDurationSeconds
    )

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

        // Appearance Section
        Text(
            text = stringResource(R.string.settings_section_appearance).uppercase(),
            style = IYemsTextStyles.SectionLabel,
            color = colors.textMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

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
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Library & Anti-Junk Filters Section (Phase 2)
        Text(
            text = stringResource(R.string.settings_section_library).uppercase(),
            style = IYemsTextStyles.SectionLabel,
            color = colors.textMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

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

        Spacer(modifier = Modifier.height(24.dp))

        // Upcoming Phase 3 Modules
        Text(
            text = stringResource(R.string.settings_section_upcoming).uppercase(),
            style = IYemsTextStyles.SectionLabel,
            color = colors.textMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sectionShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.hairlineBorder, sectionShape)
        ) {
            SettingsInfoRow(
                icon = Icons.Rounded.Equalizer,
                title = stringResource(R.string.settings_eq_title),
                subtitle = stringResource(R.string.settings_eq_desc)
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.hairlineBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            SettingsInfoRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_about_desc, BuildConfig.VERSION_NAME)
            )
        }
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

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String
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
            tint = colors.textMuted,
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
    }
}
