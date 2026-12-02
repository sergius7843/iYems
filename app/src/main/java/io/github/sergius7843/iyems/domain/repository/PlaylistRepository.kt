package io.github.sergius7843.iyems.domain.repository

import io.github.sergius7843.iyems.domain.model.Playlist
import io.github.sergius7843.iyems.domain.model.SmartPlaylistType
import io.github.sergius7843.iyems.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    val playlists: Flow<List<Playlist>>
    val favoriteSongIds: Flow<Set<Long>>

    fun observePlaylist(playlistId: Long): Flow<Playlist?>
    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>>
    fun observeSmartPlaylistSongs(type: SmartPlaylistType): Flow<List<Song>>

    suspend fun createPlaylist(name: String): Long
    suspend fun renamePlaylist(playlistId: Long, newName: String)
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long)
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)
    suspend fun toggleFavorite(songId: Long): Boolean
}
