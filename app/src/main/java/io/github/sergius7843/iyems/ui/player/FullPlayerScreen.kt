package io.github.sergius7843.iyems.ui.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.core.util.TimeFormatter
import io.github.sergius7843.iyems.domain.model.PlaybackState
import io.github.sergius7843.iyems.domain.model.RepeatMode
import io.github.sergius7843.iyems.ui.components.AlbumArt
import io.github.sergius7843.iyems.ui.components.AuraBackground

@Composable
fun FullPlayerScreen(
    playbackState: PlaybackState,
    isCurrentSongFavorite: Boolean,
    isEqActive: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenAddToPlaylist: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playbackState.currentSong ?: return
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current

    // Design System §5.2: Album art spring physics (Playing: 1.0f / 1.0f, Paused: 0.90f / 0.82f)
    val artSpringSpec = remember {
        spring<Float>(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        )
    }
    val artworkScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.90f,
        animationSpec = artSpringSpec,
        label = "artwork_scale"
    )
    val artworkAlpha by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.82f,
        animationSpec = artSpringSpec,
        label = "artwork_alpha"
    )

    var isScrubbing by remember(song.id) { mutableStateOf(false) }
    var scrubPositionFraction by remember(song.id) { mutableFloatStateOf(0f) }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val displayedFraction = if (isScrubbing) {
        scrubPositionFraction
    } else {
        playbackState.progressFraction
    }
    val displayedPositionMs = if (isScrubbing) {
        (scrubPositionFraction * durationMs).toLong()
    } else {
        playbackState.currentPositionMs
    }

    val audioBadge = remember(song.mimeType, song.bitrate, song.sizeBytes, song.durationMs) {
        TimeFormatter.formatAudioBadge(
            mimeType = song.mimeType,
            bitrate = song.bitrate,
            sizeBytes = song.sizeBytes,
            durationMs = song.durationMs
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        AuraBackground(auraColor = colors.accent)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle drag indicator handle
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textMuted.copy(alpha = 0.45f))
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.player_collapse_cd),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.player_now_playing),
                        style = IYemsTextStyles.SectionLabel,
                        color = colors.textSecondary
                    )
                    if (playbackState.queueSize > 0 && playbackState.currentIndex >= 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.player_queue_position,
                                playbackState.currentIndex + 1,
                                playbackState.queueSize
                            ),
                            style = IYemsTextStyles.TabularTimestamp,
                            color = colors.textMuted
                        )
                    }
                }

                // Balanced right action: Add to Playlist
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenAddToPlaylist()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = stringResource(R.string.player_add_playlist_cd),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Hero Artwork with spring scale/alpha physics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 352.dp)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                        alpha = artworkAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                AlbumArt(
                    songUri = song.contentUri,
                    albumId = song.albumId,
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxSize(),
                    placeholderIconSize = 64.dp
                )
            }

            Spacer(modifier = Modifier.weight(0.65f))

            // Song title (basicMarquee when overflowing), artist, technical badge + Favorite button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = song.title,
                        style = IYemsTextStyles.PlayerTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 1500
                            )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${song.artist} · ${song.album}",
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (audioBadge != null) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = audioBadge,
                            style = IYemsTextStyles.TechnicalMeta,
                            color = colors.textMuted,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleFavorite()
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = if (isCurrentSongFavorite) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.FavoriteBorder
                        },
                        contentDescription = stringResource(R.string.player_favorite_cd),
                        tint = if (isCurrentSongFavorite) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Interactive SeekBar + Tabular timestamps (tnum)
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = displayedFraction,
                    onValueChange = { value ->
                        isScrubbing = true
                        scrubPositionFraction = value
                    },
                    onValueChangeFinished = {
                        val targetMs = (scrubPositionFraction * durationMs).toLong()
                        isScrubbing = false
                        onSeekTo(targetMs)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.surfaceHighlight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = TimeFormatter.formatDuration(displayedPositionMs),
                        style = IYemsTextStyles.TabularTimestamp,
                        color = colors.textSecondary
                    )
                    Text(
                        text = TimeFormatter.formatDuration(playbackState.durationMs),
                        style = IYemsTextStyles.TabularTimestamp,
                        color = colors.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Transport Controls (Shuffle | Prev | Play/Pause | Next | Repeat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ModeControlButton(
                    isActive = playbackState.shuffleEnabled,
                    activeColor = colors.accent,
                    contentDescription = stringResource(
                        if (playbackState.shuffleEnabled) R.string.player_shuffle_on_cd
                        else R.string.player_shuffle_off_cd
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShuffle()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = if (playbackState.shuffleEnabled) colors.accent else colors.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipPrevious()
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.player_previous_cd),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center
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
                        tint = colors.onAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipNext()
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.player_next_cd),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                val repeatActive = playbackState.repeatMode != RepeatMode.OFF
                val repeatIcon = when (playbackState.repeatMode) {
                    RepeatMode.ONE -> Icons.Rounded.RepeatOne
                    else -> Icons.Rounded.Repeat
                }
                val repeatCdRes = when (playbackState.repeatMode) {
                    RepeatMode.OFF -> R.string.player_repeat_off_cd
                    RepeatMode.ALL -> R.string.player_repeat_all_cd
                    RepeatMode.ONE -> R.string.player_repeat_one_cd
                }

                ModeControlButton(
                    isActive = repeatActive,
                    activeColor = colors.accent,
                    contentDescription = stringResource(repeatCdRes),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleRepeat()
                    }
                ) {
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = null,
                        tint = if (repeatActive) colors.accent else colors.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Bottom utility bar: Sleep Timer | Equalizer shortcut | Editable Queue
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SleepTimerUtilityPill(
                    playbackState = playbackState,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSleepTimer()
                    }
                )

                EqualizerUtilityButton(
                    isActive = isEqActive,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenEqualizer()
                    }
                )

                QueueUtilityPill(
                    queueSize = playbackState.queueSize,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenQueue()
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ModeControlButton(
    isActive: Boolean,
    activeColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(44.dp)
                .semantics { semanticsContentDescription = contentDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (isActive) activeColor else Color.Transparent)
        )
    }
}

@Composable
private fun SleepTimerUtilityPill(
    playbackState: PlaybackState,
    onClick: () -> Unit
) {
    val colors = IYemsTheme.colors
    val active = playbackState.hasAnySleepTimer
    val shape = RoundedCornerShape(50)
    val bgColor = if (active) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated
    val borderColor = if (active) colors.accent.copy(alpha = 0.45f) else colors.hairlineBorder
    val contentTint = if (active) colors.accent else colors.textSecondary

    val label = when {
        playbackState.isSleepTimerActive -> TimeFormatter.formatDuration(playbackState.sleepTimerRemainingMs)
        playbackState.stopAfterCurrentTrack -> stringResource(R.string.sleep_timer_end_of_track_short)
        else -> stringResource(R.string.sleep_timer_title)
    }

    Row(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Bedtime,
            contentDescription = stringResource(R.string.player_sleep_timer_cd),
            tint = contentTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = IYemsTextStyles.TabularCounter,
            color = contentTint,
            maxLines = 1
        )
    }
}

@Composable
private fun EqualizerUtilityButton(
    isActive: Boolean,
    onClick: () -> Unit
) {
    val colors = IYemsTheme.colors
    val shape = CircleShape
    val bgColor = if (isActive) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated
    val borderColor = if (isActive) colors.accent.copy(alpha = 0.45f) else colors.hairlineBorder

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Equalizer,
            contentDescription = stringResource(R.string.player_eq_cd),
            tint = if (isActive) colors.accent else colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun QueueUtilityPill(
    queueSize: Int,
    onClick: () -> Unit
) {
    val colors = IYemsTheme.colors
    val shape = RoundedCornerShape(50)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(width = 1.dp, color = colors.hairlineBorder, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = stringResource(R.string.player_queue_cd),
            tint = colors.textSecondary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = if (queueSize > 0) queueSize.toString() else stringResource(R.string.queue_sheet_title),
            style = IYemsTextStyles.TabularCounter,
            color = colors.textSecondary,
            maxLines = 1
        )
    }
}
