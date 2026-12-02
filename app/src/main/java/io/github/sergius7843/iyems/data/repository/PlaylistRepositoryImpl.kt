package io.github.sergius7843.iyems.data.repository

import io.github.sergius7843.iyems.data.local.db.dao.PlaylistDao
import io.github.sergius7843.iyems.data.local.db.dao.SongStatsDao
import io.github.sergius7843.iyems.data.local.db.entity.PlaylistEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaylistSongCrossRef
import io.github.sergius7843.iyems.domain.model.Playlist
import io.github.sergius7843.iyems.domain.model.SmartPlaylistType
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.domain.repository.MusicRepository
import io.github.sergius7843.iyems.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepositoryImpl @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val songStatsDao: SongStatsDao,
    private val musicRepository: MusicRepository
) : PlaylistRepository {

    override val playlists: Flow<List<Playlist>> = combine(
        playlistDao.observePlaylistsWithMeta(),
        musicRepository.allScannedSongs
    ) { rows, allSongs ->
        val songsById = allSongs.associateBy { it.id }
        rows.map { row ->
            val coverSong = row.firstSongId?.let { songsById[it] }
            Playlist(
                id = row.id,
                name = row.name,
                songCount = row.songCount,
                createdAt = row.createdAt,
                coverSongUri = coverSong?.contentUri,
                coverAlbumId = coverSong?.albumId ?: 0L
            )
        }
    }

    override val favoriteSongIds: Flow<Set<Long>> = songStatsDao.observeFavoriteSongIds()
        .map { it.toSet() }

    override fun observePlaylist(playlistId: Long): Flow<Playlist?> {
        return playlists.map { list -> list.firstOrNull { it.id == playlistId } }
    }

    override fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> {
        return combine(
            playlistDao.observeSongIdsForPlaylist(playlistId),
            musicRepository.allScannedSongs
        ) { ids, allSongs ->
            val songsById = allSongs.associateBy { it.id }
            ids.mapNotNull { songsById[it] }
        }
    }

    override fun observeSmartPlaylistSongs(type: SmartPlaylistType): Flow<List<Song>> {
        return when (type) {
            SmartPlaylistType.FAVORITES -> combine(
                songStatsDao.observeFavoriteSongIds(),
                musicRepository.allScannedSongs
            ) { favIds, allSongs ->
                val songsById = allSongs.associateBy { it.id }
                favIds.mapNotNull { songsById[it] }
            }

            SmartPlaylistType.RECENTLY_ADDED -> musicRepository.songs.map { filtered ->
                filtered
                    .sortedByDescending { it.dateAdded }
                    .take(SMART_PLAYLIST_LIMIT)
            }

            SmartPlaylistType.MOST_PLAYED -> combine(
                songStatsDao.observeMostPlayed(SMART_PLAYLIST_LIMIT),
                musicRepository.allScannedSongs
            ) { stats, allSongs ->
                val songsById = allSongs.associateBy { it.id }
                stats.mapNotNull { songsById[it.songId] }
            }
        }
    }

    override suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty())
        return playlistDao.insertPlaylist(
            PlaylistEntity(
                name = trimmed,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            playlistDao.renamePlaylist(playlistId, trimmed)
        }
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val nextPosition = (playlistDao.getMaxPosition(playlistId) ?: -1) + 1
        playlistDao.insertPlaylistSong(
            PlaylistSongCrossRef(
                playlistId = playlistId,
                songId = songId,
                position = nextPosition,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    override suspend fun toggleFavorite(songId: Long): Boolean {
        return songStatsDao.toggleFavorite(songId)
    }

    companion object {
        private const val SMART_PLAYLIST_LIMIT = 50
    }
}
