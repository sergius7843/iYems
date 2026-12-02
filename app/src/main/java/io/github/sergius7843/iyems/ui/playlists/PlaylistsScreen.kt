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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import io.github.sergius7843.iyems.domain.model.Playlist
import io.github.sergius7843.iyems.domain.model.SmartPlaylistType
import io.github.sergius7843.iyems.ui.components.AlbumArt
import io.github.sergius7843.iyems.ui.components.DeletePlaylistDialog
import io.github.sergius7843.iyems.ui.components.PlaylistNameDialog

@Composable
fun PlaylistsScreen(
    bottomContentPadding: Dp,
    onSmartPlaylistClick: (SmartPlaylistType) -> Unit,
    onCustomPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IYemsTheme.colors

    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Header with "+ New Playlist" pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.playlists_title),
                style = IYemsTextStyles.ScreenTitle,
                color = colors.textPrimary
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.hairlineBorder, RoundedCornerShape(10.dp))
                    .clickable { showCreateDialog = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.playlists_new_button),
                    style = IYemsTextStyles.SongRowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomContentPadding + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "smart_header") {
                Text(
                    text = stringResource(R.string.playlists_section_smart).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )
            }

            item(key = "smart_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartPlaylistCard(
                        icon = Icons.Rounded.Favorite,
                        title = stringResource(R.string.playlist_smart_favorites),
                        count = uiState.favoritesCount,
                        highlightAccent = true,
                        onClick = { onSmartPlaylistClick(SmartPlaylistType.FAVORITES) }
                    )
                    SmartPlaylistCard(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(R.string.playlist_smart_recently_added),
                        count = uiState.recentlyAddedCount,
                        highlightAccent = false,
                        onClick = { onSmartPlaylistClick(SmartPlaylistType.RECENTLY_ADDED) }
                    )
                    SmartPlaylistCard(
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        title = stringResource(R.string.playlist_smart_most_played),
                        count = uiState.mostPlayedCount,
                        highlightAccent = false,
                        onClick = { onSmartPlaylistClick(SmartPlaylistType.MOST_PLAYED) }
                    )
                }
            }

            item(key = "custom_header") {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.playlists_section_custom).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )
            }

            if (uiState.customPlaylists.isEmpty()) {
                item(key = "empty_custom") {
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.hairlineBorder, shape)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.playlist_empty_custom_title),
                            style = IYemsTextStyles.SongRowTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.playlist_empty_custom_desc),
                            style = IYemsTextStyles.SongRowSubtitle,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                items(
                    items = uiState.customPlaylists,
                    key = { "custom_${it.id}" }
                ) { playlist ->
                    CustomPlaylistRow(
                        playlist = playlist,
                        onClick = { onCustomPlaylistClick(playlist.id) },
                        onRename = { renameTarget = playlist },
                        onDelete = { deleteTarget = playlist }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_create_title),
            confirmLabel = stringResource(R.string.action_create),
            initialValue = "",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreateDialog = false
            }
        )
    }

    val renaming = renameTarget
    if (renaming != null) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_rename_title),
            confirmLabel = stringResource(R.string.action_save),
            initialValue = renaming.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                viewModel.renamePlaylist(renaming.id, newName)
                renameTarget = null
            }
        )
    }

    val deleting = deleteTarget
    if (deleting != null) {
        DeletePlaylistDialog(
            playlistName = deleting.name,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deletePlaylist(deleting.id)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun SmartPlaylistCard(
    icon: ImageVector,
    title: String,
    count: Int,
    highlightAccent: Boolean,
    onClick: () -> Unit
) {
    val colors = IYemsTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.hairlineBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (highlightAccent) colors.accent.copy(alpha = 0.14f)
                    else colors.surfaceHighlight
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlightAccent) colors.accent else colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IYemsTextStyles.SongRowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = pluralStringResource(R.plurals.songs_count, count, count),
                style = IYemsTextStyles.TabularTimestamp,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun CustomPlaylistRow(
    playlist: Playlist,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = IYemsTheme.colors
    val shape = RoundedCornerShape(14.dp)
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.hairlineBorder, shape)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (playlist.coverSongUri != null) {
            AlbumArt(
                songUri = playlist.coverSongUri,
                albumId = playlist.coverAlbumId,
                cornerRadius = 10.dp,
                modifier = Modifier.size(48.dp),
                placeholderIconSize = 20.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceHighlight)
                    .border(1.dp, colors.hairlineBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = IYemsTextStyles.SongRowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = pluralStringResource(
                    R.plurals.songs_count,
                    playlist.songCount,
                    playlist.songCount
                ),
                style = IYemsTextStyles.TabularTimestamp,
                color = colors.textMuted
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.action_more_cd),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = colors.surfaceHighlight
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.action_rename),
                            style = IYemsTextStyles.SongRowTitle,
                            color = colors.textPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.action_delete),
                            style = IYemsTextStyles.SongRowTitle,
                            color = colors.dangerSoft
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = colors.dangerSoft,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}
