package io.github.sergius7843.iyems.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.github.sergius7843.iyems.data.local.db.entity.PlaybackQueueEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaybackSessionEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaylistEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaylistSongCrossRef
import kotlinx.coroutines.flow.Flow

data class PlaylistMetaRow(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val songCount: Int,
    val firstSongId: Long?
)

@Dao
interface PlaylistDao {

    @Query(
        """
        SELECT p.id, p.name, p.createdAt,
               COUNT(ps.songId) AS songCount,
               (SELECT ps2.songId FROM playlist_songs ps2
                WHERE ps2.playlistId = p.id
                ORDER BY ps2.position ASC, ps2.addedAt ASC LIMIT 1) AS firstSongId
        FROM playlists p
        LEFT JOIN playlist_songs ps ON p.id = ps.playlistId
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylistsWithMeta(): Flow<List<PlaylistMetaRow>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?>

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC, addedAt ASC")
    fun observeSongIdsForPlaylist(playlistId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT MAX(position) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSong(crossRef: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)
}

@Dao
interface PlaybackSessionDao {

    @Query("SELECT * FROM playback_queue ORDER BY position ASC")
    suspend fun getQueue(): List<PlaybackQueueEntity>

    @Query("SELECT * FROM playback_session WHERE id = 0 LIMIT 1")
    suspend fun getSession(): PlaybackSessionEntity?

    @Query("DELETE FROM playback_queue")
    suspend fun clearQueue()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQueue(items: List<PlaybackQueueEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: PlaybackSessionEntity)

    @Transaction
    suspend fun saveFullSession(
        items: List<PlaybackQueueEntity>,
        session: PlaybackSessionEntity
    ) {
        clearQueue()
        if (items.isNotEmpty()) {
            insertQueue(items)
        }
        upsertSession(session)
    }

    @Query(
        """
        UPDATE playback_session
        SET currentIndex = :currentIndex,
            positionMs = :positionMs,
            shuffleEnabled = :shuffleEnabled,
            repeatMode = :repeatMode,
            updatedAt = :updatedAt
        WHERE id = 0
        """
    )
    suspend fun updatePosition(
        currentIndex: Int,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: Int,
        updatedAt: Long
    )
}
