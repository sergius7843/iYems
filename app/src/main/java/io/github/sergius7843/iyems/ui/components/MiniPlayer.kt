package io.github.sergius7843.iyems.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.domain.model.PlaybackState

/**
 * Floating Mini-Player bar content rendered inside MorphingPlayerSheet.
 * Features a 2.dp Dynamic Aura top progress bar and subtle 12% ambient glow.
 */
@Composable
fun MiniPlayerContent(
    playbackState: PlaybackState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playbackState.currentSong ?: return
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = 0.12f),
                        colors.accent.copy(alpha = 0.05f),
                        Color.Transparent
                    )
                )
            )
    ) {
        // 2.dp top progress bar tinted with Dynamic Aura
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(colors.hairlineBorder)
                .align(Alignment.TopStart)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(playbackState.progressFraction)
                    .fillMaxHeight()
                    .background(colors.accent)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 6.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(
                songUri = song.contentUri,
                albumId = song.albumId,
                cornerRadius = 10.dp,
                modifier = Modifier.size(46.dp),
                placeholderIconSize = 20.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = song.title,
                    style = IYemsTextStyles.SongRowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = song.artist,
                    style = IYemsTextStyles.SongRowSubtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePlayPause()
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) {
                        Icons.Rounded.Pause
                    } else {
                        Icons.Rounded.PlayArrow
                    },
                    contentDescription = stringResource(
                        if (playbackState.isPlaying) R.string.player_pause_cd
                        else R.string.player_play_cd
                    ),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSkipNext()
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.player_next_cd),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
