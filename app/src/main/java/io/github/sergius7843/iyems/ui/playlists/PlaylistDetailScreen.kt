package io.github.sergius7843.iyems.ui.playlists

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.core.util.TimeFormatter
import io.github.sergius7843.iyems.domain.model.SmartPlaylistType
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.ui.components.AlbumArt
import io.github.sergius7843.iyems.ui.components.DeletePlaylistDialog
import io.github.sergius7843.iyems.ui.components.PlaylistNameDialog
import io.github.sergius7843.iyems.ui.components.SongRow

@Composable
fun PlaylistDetailScreen(
    customPlaylistId: Long? = null,
    smartType: SmartPlaylistType? = null,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onSongMoreClick: (song: Song, onRemoveFromThisPlaylist: (() -> Unit)?) -> Unit,
    viewModel: PlaylistsViewModel = hiltViewModel()
) {
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val playlistFlow = remember(customPlaylistId) {
        if (customPlaylistId != null) viewModel.observePlaylist(customPlaylistId) else null
    }
    val customPlaylist = if (playlistFlow != null) {
        playlistFlow.collectAsStateWithLifecycle(initialValue = null).value
    } else {
        null
    }

    val songsFlow = remember(customPlaylistId, smartType) {
        when {
            customPlaylistId != null -> viewModel.observePlaylistSongs(customPlaylistId)
            smartType != null -> viewModel.observeSmartPlaylistSongs(smartType)
            else -> viewModel.observeSmartPlaylistSongs(SmartPlaylistType.FAVORITES)
        }
    }
    val songs by songsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val title = when {
        customPlaylist != null -> customPlaylist.name
        smartType == SmartPlaylistType.FAVORITES -> stringResource(R.string.playlist_smart_favorites)
        smartType == SmartPlaylistType.RECENTLY_ADDED -> stringResource(R.string.playlist_smart_recently_added)
        smartType == SmartPlaylistType.MOST_PLAYED -> stringResource(R.string.playlist_smart_most_played)
        else -> stringResource(R.string.playlists_title)
    }

    val emptyDesc = when {
        customPlaylistId != null -> stringResource(R.string.playlist_detail_empty_custom)
        smartType == SmartPlaylistType.FAVORITES -> stringResource(R.string.playlist_detail_empty_favorites)
        smartType == SmartPlaylistType.MOST_PLAYED -> stringResource(R.string.playlist_detail_empty_most_played)
        else -> stringResource(R.string.playlist_detail_empty_recent)
    }

    val emblemIcon = when (smartType) {
        SmartPlaylistType.FAVORITES -> Icons.Rounded.Favorite
        SmartPlaylistType.RECENTLY_ADDED -> Icons.Rounded.Schedule
        SmartPlaylistType.MOST_PLAYED -> Icons.AutoMirrored.Rounded.TrendingUp
        null -> Icons.AutoMirrored.Rounded.QueueMusic
    }

    val totalDuration = remember(songs) { songs.sumOf { it.durationMs } }
    val leadSong = songs.firstOrNull()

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back_cd),
                    tint = colors.textPrimary
                )
            }

            if (customPlaylist != null) {
                Row {
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_rename),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = colors.dangerSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (songs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
                    .padding(bottom = bottomContentPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.hairlineBorder, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = emblemIcon,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = title,
                        style = IYemsTextStyles.PlayerTitle,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.playlist_detail_empty_title),
                        style = IYemsTextStyles.SongRowTitle,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = emptyDesc,
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 8.dp,
                    end = 8.dp,
                    bottom = bottomContentPadding + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item(key = "playlist_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (leadSong != null) {
                                AlbumArt(
                                    songUri = leadSong.contentUri,
                                    albumId = leadSong.albumId,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.size(84.dp),
                                    placeholderIconSize = 28.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = IYemsTextStyles.PlayerTitle,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val countLabel = pluralStringResource(
                                    R.plurals.songs_count,
                                    songs.size,
                                    songs.size
                                )
                                Text(
                                    text = "$countLabel · ${TimeFormatter.formatDuration(totalDuration)}",
                                    style = IYemsTextStyles.TabularTimestamp,
                                    color = colors.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.accent)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.playSongs(songs, 0)
                                    }
                                    .padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_play_all),
                                    style = IYemsTextStyles.SongRowTitle.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onAccent
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.dp, colors.hairlineBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.shuffleSongs(songs)
                                    }
                                    .padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_shuffle),
                                    style = IYemsTextStyles.SongRowTitle.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                itemsIndexed(
                    items = songs,
                    key = { _, song -> song.id }
                ) { index, song ->
                    val removeCallback: (() -> Unit)? = if (customPlaylistId != null) {
                        { viewModel.removeSongFromPlaylist(customPlaylistId, song.id) }
                    } else {
                        null
                    }
                    SongRow(
                        song = song,
                        isActive = song.id == playbackState.currentSong?.id,
                        isPlaying = playbackState.isPlaying,
                        onClick = { viewModel.playSongs(songs, index) },
                        onMoreClick = { onSongMoreClick(song, removeCallback) }
                    )
                }
            }
        }
    }

    if (showRenameDialog && customPlaylist != null) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_rename_title),
            confirmLabel = stringResource(R.string.action_save),
            initialValue = customPlaylist.name,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.renamePlaylist(customPlaylist.id, newName)
                showRenameDialog = false
            }
        )
    }

    if (showDeleteDialog && customPlaylist != null) {
        DeletePlaylistDialog(
            playlistName = customPlaylist.name,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                viewModel.deletePlaylist(customPlaylist.id)
                showDeleteDialog = false
                onBack()
            }
        )
    }
}
