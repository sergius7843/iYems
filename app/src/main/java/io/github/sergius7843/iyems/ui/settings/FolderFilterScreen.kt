package io.github.sergius7843.iyems.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.domain.model.FolderFilterMode

private val DURATION_OPTIONS_SECONDS = listOf(0, 15, 30, 60)

@Composable
fun FolderFilterScreen(
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    viewModel: FolderFilterViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current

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
                text = stringResource(R.string.filter_screen_title),
                style = IYemsTextStyles.PlayerTitle,
                color = colors.textPrimary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Section 1: Minimum Duration Selector
            item(key = "duration_section") {
                val cardShape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.hairlineBorder, cardShape)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.filter_section_duration).uppercase(),
                        style = IYemsTextStyles.SectionLabel,
                        color = colors.textMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.filter_duration_desc),
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DURATION_OPTIONS_SECONDS.forEach { seconds ->
                            val selected = uiState.minDurationSeconds == seconds
                            val chipShape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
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
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setMinDurationSeconds(seconds)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (seconds == 0) {
                                        stringResource(R.string.filter_duration_off)
                                    } else {
                                        stringResource(R.string.filter_duration_seconds, seconds)
                                    },
                                    style = IYemsTextStyles.TabularCounter.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.accent else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: Blacklist vs Whitelist Mode Switch
            item(key = "mode_section") {
                val cardShape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.hairlineBorder, cardShape)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.filter_section_mode).uppercase(),
                        style = IYemsTextStyles.SectionLabel,
                        color = colors.textMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.background)
                            .border(1.dp, colors.hairlineBorder, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ModeChip(
                            label = stringResource(R.string.filter_mode_blacklist),
                            selected = uiState.mode == FolderFilterMode.BLACKLIST,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setMode(FolderFilterMode.BLACKLIST)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            label = stringResource(R.string.filter_mode_whitelist),
                            selected = uiState.mode == FolderFilterMode.WHITELIST,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setMode(FolderFilterMode.WHITELIST)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(
                            if (uiState.mode == FolderFilterMode.BLACKLIST) {
                                R.string.filter_mode_blacklist_desc
                            } else {
                                R.string.filter_mode_whitelist_desc
                            }
                        ),
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary
                    )
                }
            }

            // Section 3: Device Folders Header + Quick Actions
            item(key = "folders_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.filter_section_folders).uppercase(),
                        style = IYemsTextStyles.SectionLabel,
                        color = colors.textMuted
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.filter_select_all),
                            style = IYemsTextStyles.SongRowSubtitle,
                            color = colors.accent,
                            modifier = Modifier.clickable { viewModel.selectAllFolders() }
                        )
                        Text(
                            text = stringResource(R.string.filter_clear_all),
                            style = IYemsTextStyles.SongRowSubtitle,
                            color = colors.textSecondary,
                            modifier = Modifier.clickable { viewModel.clearSelectedFolders() }
                        )
                    }
                }
            }

            if (uiState.folders.isEmpty()) {
                item(key = "no_folders") {
                    Text(
                        text = stringResource(R.string.filter_no_folders),
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textMuted,
                        modifier = Modifier.padding(vertical = 20.dp, horizontal = 4.dp)
                    )
                }
            } else {
                items(
                    items = uiState.folders,
                    key = { it.path }
                ) { folder ->
                    val checked = folder.path in uiState.checkedFolders
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(colors.surfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (checked) colors.accent.copy(alpha = 0.4f) else colors.hairlineBorder,
                                shape = rowShape
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleFolder(folder.path)
                            }
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = if (checked) colors.accent else colors.textMuted,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.displayName,
                                style = IYemsTextStyles.SongRowTitle,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (folder.path.isNotBlank()) {
                                Text(
                                    text = folder.path,
                                    style = IYemsTextStyles.TechnicalMeta,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pluralStringResource(
                                    R.plurals.songs_count,
                                    folder.songCount,
                                    folder.songCount
                                ),
                                style = IYemsTextStyles.TabularTimestamp,
                                color = colors.textSecondary
                            )
                        }

                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleFolder(folder.path)
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.accent,
                                checkmarkColor = colors.onAccent,
                                uncheckedColor = colors.textMuted
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IYemsTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) colors.surfaceHighlight else colors.background)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = IYemsTextStyles.SongRowSubtitle.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) colors.accent else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
