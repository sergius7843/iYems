package io.github.sergius7843.iyems.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.domain.model.PlaybackState
import io.github.sergius7843.iyems.domain.model.Playlist
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.ui.player.FullPlayerScreen
import io.github.sergius7843.iyems.ui.player.QueueSheet
import io.github.sergius7843.iyems.ui.player.SleepTimerSheet
import kotlinx.coroutines.launch

val MINI_PLAYER_HEIGHT = 66.dp
val MINI_PLAYER_HORIZONTAL_MARGIN = 8.dp
val MINI_PLAYER_BOTTOM_GAP = 8.dp

/**
 * Continuously morphing sheet transitioning smoothly from the floating Mini-Player (0f)
 * to the Full-Screen Player (1f) via tap or vertical drag gestures.
 * Owns QueueSheet, SleepTimerSheet, and AddToPlaylistSheet with clean layered BackHandler support.
 */
@Composable
fun MorphingPlayerSheet(
    playbackState: PlaybackState,
    favoriteSongIds: Set<Long>,
    playlists: List<Playlist>,
    isEqActive: Boolean,
    bottomNavInset: Dp,
    expandRequestCount: Int,
    onExpansionChanged: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleStopAfterTrack: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenEqualizer: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onAddSongToPlaylist: (playlistId: Long, songId: Long, playlistName: String) -> Unit,
    onCreatePlaylistAndAddSong: (playlistName: String, songId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!playbackState.hasActiveTrack) {
        LaunchedEffect(Unit) { onExpansionChanged(0f) }
        return
    }

    val colors = IYemsTheme.colors
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val expansion = remember { Animatable(0f) }
    val sheetSpring = remember {
        spring<Float>(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    LaunchedEffect(expansion.value) {
        onExpansionChanged(expansion.value)
    }

    LaunchedEffect(expandRequestCount) {
        if (expandRequestCount > 0) {
            expansion.animateTo(1f, animationSpec = sheetSpring)
        }
    }

    // Layered BackHandler: close inner modal sheets first, otherwise collapse Full Player
    BackHandler(
        enabled = showQueueSheet || showSleepTimerSheet || playlistTargetSong != null || expansion.value > 0.25f
    ) {
        when {
            showQueueSheet -> showQueueSheet = false
            showSleepTimerSheet -> showSleepTimerSheet = false
            playlistTargetSong != null -> playlistTargetSong = null
            else -> scope.launch { expansion.animateTo(0f, animationSpec = sheetSpring) }
        }
    }

    val currentSong = playbackState.currentSong
    val isCurrentFavorite = currentSong != null && currentSong.id in favoriteSongIds

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalHeight = maxHeight
        val collapsedBottomPadding = bottomNavInset + MINI_PLAYER_BOTTOM_GAP
        val dragTravelPx = with(density) {
            (totalHeight - MINI_PLAYER_HEIGHT - collapsedBottomPadding).coerceAtLeast(1.dp).toPx()
        }

        val fraction = expansion.value.coerceIn(0f, 1f)
        val currentHeight = lerp(MINI_PLAYER_HEIGHT, totalHeight, fraction)
        val currentHorizontalPadding = lerp(MINI_PLAYER_HORIZONTAL_MARGIN, 0.dp, fraction)
        val currentBottomPadding = lerp(collapsedBottomPadding, 0.dp, fraction)
        val currentCornerRadius = lerp(16.dp, 0.dp, fraction)
        val containerShape = RoundedCornerShape(currentCornerRadius)
        val containerColor = lerp(colors.surfaceElevated, colors.background, fraction)
        val borderColor = colors.hairlineBorder.copy(alpha = colors.hairlineBorder.alpha * (1f - fraction))

        val miniAlpha = (1f - fraction * 3.4f).coerceIn(0f, 1f)
        val fullAlpha = ((fraction - 0.18f) / 0.65f).coerceIn(0f, 1f)

        val draggableState = rememberDraggableState { deltaPx ->
            scope.launch {
                val updated = (expansion.value - (deltaPx / dragTravelPx)).coerceIn(0f, 1f)
                expansion.snapTo(updated)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = currentHorizontalPadding,
                    end = currentHorizontalPadding,
                    bottom = currentBottomPadding
                )
                .height(currentHeight)
                .clip(containerShape)
                .background(containerColor)
                .border(width = 1.dp, color = borderColor, shape = containerShape)
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocityPx ->
                        scope.launch {
                            val target = when {
                                velocityPx < -900f -> 1f
                                velocityPx > 900f -> 0f
                                expansion.value >= 0.40f -> 1f
                                else -> 0f
                            }
                            expansion.animateTo(target, animationSpec = sheetSpring)
                        }
                    }
                )
        ) {
            if (fraction > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = fullAlpha
                            translationY = (1f - fullAlpha) * 32f
                        }
                ) {
                    FullPlayerScreen(
                        playbackState = playbackState,
                        isCurrentSongFavorite = isCurrentFavorite,
                        isEqActive = isEqActive,
                        onCollapse = {
                            scope.launch {
                                expansion.animateTo(0f, animationSpec = sheetSpring)
                            }
                        },
                        onTogglePlayPause = onTogglePlayPause,
                        onSeekTo = onSeekTo,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onToggleFavorite = {
                            currentSong?.let { onToggleFavorite(it.id) }
                        },
                        onOpenAddToPlaylist = {
                            playlistTargetSong = currentSong
                        },
                        onOpenEqualizer = {
                            scope.launch {
                                expansion.animateTo(0f, animationSpec = sheetSpring)
                            }
                            onOpenEqualizer()
                        },
                        onOpenQueue = { showQueueSheet = true },
                        onOpenSleepTimer = { showSleepTimerSheet = true }
                    )
                }
            }

            if (miniAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MINI_PLAYER_HEIGHT)
                        .align(Alignment.TopCenter)
                        .graphicsLayer { alpha = miniAlpha }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = fraction < 0.25f
                        ) {
                            scope.launch {
                                expansion.animateTo(1f, animationSpec = sheetSpring)
                            }
                        }
                ) {
                    MiniPlayerContent(
                        playbackState = playbackState,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipNext = onSkipNext
                    )
                }
            }
        }
    }

    if (showQueueSheet) {
        QueueSheet(
            queue = playbackState.queue,
            currentIndex = playbackState.currentIndex,
            isPlaying = playbackState.isPlaying,
            onDismiss = { showQueueSheet = false },
            onPlayIndex = onPlayQueueItem,
            onMoveItem = onMoveQueueItem,
            onRemoveItem = onRemoveQueueItem
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            playbackState = playbackState,
            onDismiss = { showSleepTimerSheet = false },
            onSelectMinutes = onSetSleepTimer,
            onToggleEndOfTrack = onToggleStopAfterTrack,
            onCancelTimer = onCancelSleepTimer
        )
    }

    val targetForPlaylist = playlistTargetSong
    if (targetForPlaylist != null) {
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = { playlistTargetSong = null },
            onSelectPlaylist = { playlist ->
                onAddSongToPlaylist(playlist.id, targetForPlaylist.id, playlist.name)
            },
            onCreateAndAdd = { name ->
                onCreatePlaylistAndAddSong(name, targetForPlaylist.id)
            }
        )
    }
}
