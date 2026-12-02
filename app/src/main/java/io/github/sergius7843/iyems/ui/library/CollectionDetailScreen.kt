package io.github.sergius7843.iyems.ui.library

import android.net.Uri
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
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import io.github.sergius7843.iyems.core.util.TimeFormatter
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.ui.components.AlbumArt
import io.github.sergius7843.iyems.ui.components.SongRow

enum class CollectionType {
    ALBUM,
    ARTIST,
    FOLDER
}

@Composable
fun CollectionDetailScreen(
    type: CollectionType,
    albumId: Long = -1L,
    artistName: String = "",
    folderPath: String = "",
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onSongMoreClick: (Song) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current
    val rootFolderLabel = stringResource(R.string.root_folder_name)

    val songs = remember(uiState.filteredSongs, type, albumId, artistName, folderPath) {
        when (type) {
            CollectionType.ALBUM -> uiState.filteredSongs.filter { it.albumId == albumId }
            CollectionType.ARTIST -> uiState.filteredSongs.filter { it.artist == artistName }
            CollectionType.FOLDER -> uiState.filteredSongs.filter { it.folderPath == folderPath }
        }
    }

    val title = when (type) {
        CollectionType.ALBUM -> songs.firstOrNull()?.album ?: stringResource(R.string.unknown_album)
        CollectionType.ARTIST -> artistName.ifBlank { stringResource(R.string.unknown_artist) }
        CollectionType.FOLDER -> folderPath.trimEnd('/').substringAfterLast('/').ifBlank { rootFolderLabel }
    }

    val subtitle = when (type) {
        CollectionType.ALBUM -> songs.firstOrNull()?.artist.orEmpty()
        CollectionType.ARTIST -> pluralStringResource(
            R.plurals.albums_count,
            songs.map { it.albumId }.distinct().size,
            songs.map { it.albumId }.distinct().size
        )
        CollectionType.FOLDER -> folderPath
    }

    val coverSong = songs.firstOrNull()
    val totalDuration = remember(songs) { songs.sumOf { it.durationMs } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Top navigation row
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
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 8.dp,
                end = 8.dp,
                bottom = bottomContentPadding + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item(key = "collection_header") {
                CollectionHeader(
                    title = title,
                    subtitle = subtitle,
                    songCount = songs.size,
                    totalDurationMs = totalDuration,
                    coverUri = coverSong?.contentUri,
                    coverAlbumId = coverSong?.albumId ?: 0L,
                    isFolder = type == CollectionType.FOLDER,
                    onPlayAll = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.playSongs(songs, 0)
                    },
                    onShuffle = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.shuffleSongs(songs)
                    }
                )
            }

            itemsIndexed(
                items = songs,
                key = { _, song -> song.id }
            ) { index, song ->
                SongRow(
                    song = song,
                    isActive = song.id == uiState.activeSongId,
                    isPlaying = uiState.isPlaying,
                    onClick = { viewModel.playSongs(songs, index) },
                    onMoreClick = { onSongMoreClick(song) }
                )
            }
        }
    }
}

@Composable
fun CollectionHeader(
    title: String,
    subtitle: String,
    songCount: Int,
    totalDurationMs: Long,
    coverUri: Uri?,
    coverAlbumId: Long,
    isFolder: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit
) {
    val colors = IYemsTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isFolder && coverUri != null) {
                AlbumArt(
                    songUri = coverUri,
                    albumId = coverAlbumId,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(88.dp),
                    placeholderIconSize = 30.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.hairlineBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(36.dp)
                    )
                }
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
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = if (isFolder) IYemsTextStyles.TechnicalMeta else IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val countLabel = pluralStringResource(R.plurals.songs_count, songCount, songCount)
                val durationLabel = TimeFormatter.formatDuration(totalDurationMs)
                Text(
                    text = "$countLabel · $durationLabel",
                    style = IYemsTextStyles.TabularTimestamp,
                    color = colors.textMuted
                )
            }
        }

        if (songCount > 0) {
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
                        .clickable(onClick = onPlayAll)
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
                        .clickable(onClick = onShuffle)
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
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
