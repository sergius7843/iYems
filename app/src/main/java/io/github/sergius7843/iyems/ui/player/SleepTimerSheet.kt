package io.github.sergius7843.iyems.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.core.util.TimeFormatter
import io.github.sergius7843.iyems.domain.model.PlaybackState
import io.github.sergius7843.iyems.ui.components.SheetDragHandle

private val SLEEP_TIMER_PRESETS_MIN = listOf(15, 30, 45, 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    playbackState: PlaybackState,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onToggleEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit
) {
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = if (playbackState.hasAnySleepTimer) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.sleep_timer_title),
                    style = IYemsTextStyles.PlayerTitle,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.sleep_timer_subtitle),
                style = IYemsTextStyles.SongRowSubtitle,
                color = colors.textSecondary
            )

            if (playbackState.isSleepTimerActive) {
                Spacer(modifier = Modifier.height(14.dp))
                val bannerShape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(bannerShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), bannerShape)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.sleep_timer_active_remaining,
                            TimeFormatter.formatDuration(playbackState.sleepTimerRemainingMs)
                        ),
                        style = IYemsTextStyles.TabularCounter.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4 Preset Chips (15 / 30 / 45 / 60 min) in tabular numerals
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SLEEP_TIMER_PRESETS_MIN.forEach { minutes ->
                    val chipShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(chipShape)
                            .background(colors.background)
                            .border(1.dp, colors.hairlineBorder, chipShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectMinutes(minutes)
                                onDismiss()
                            }
                            .padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_timer_minutes, minutes),
                            style = IYemsTextStyles.TabularCounter.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)
            Spacer(modifier = Modifier.height(8.dp))

            // End of current track option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (playbackState.stopAfterCurrentTrack) colors.surfaceHighlight
                        else colors.surfaceElevated
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleEndOfTrack()
                        onDismiss()
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.StopCircle,
                        contentDescription = null,
                        tint = if (playbackState.stopAfterCurrentTrack) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.sleep_timer_end_of_track),
                        style = IYemsTextStyles.SongRowTitle,
                        color = if (playbackState.stopAfterCurrentTrack) colors.accent else colors.textPrimary
                    )
                }
                if (playbackState.stopAfterCurrentTrack) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (playbackState.hasAnySleepTimer) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCancelTimer()
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = colors.dangerSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.sleep_timer_cancel),
                        style = IYemsTextStyles.SongRowTitle.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.dangerSoft
                    )
                }
            }
        }
    }
}
