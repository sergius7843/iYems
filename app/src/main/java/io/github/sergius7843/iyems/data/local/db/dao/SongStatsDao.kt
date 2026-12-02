package io.github.sergius7843.iyems.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.github.sergius7843.iyems.data.local.db.entity.SongStatsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SongStatsDao {

    @Query("SELECT * FROM song_stats WHERE songId = :songId LIMIT 1")
    fun observeStats(songId: Long): Flow<SongStatsEntity?>

    @Query("SELECT * FROM song_stats WHERE songId = :songId LIMIT 1")
    suspend fun getStats(songId: Long): SongStatsEntity?

    @Query("SELECT songId FROM song_stats WHERE isFavorite = 1 ORDER BY lastPlayedAt DESC, songId ASC")
    fun observeFavoriteSongIds(): Flow<List<Long>>

    @Query("SELECT * FROM song_stats WHERE playCount > 0 ORDER BY playCount DESC, lastPlayedAt DESC LIMIT :limit")
    fun observeMostPlayed(limit: Int = 50): Flow<List<SongStatsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: SongStatsEntity)

    @Transaction
    suspend fun toggleFavorite(songId: Long): Boolean {
        val current = getStats(songId)
        val newFavorite = !(current?.isFavorite ?: false)
        val updated = current?.copy(isFavorite = newFavorite)
            ?: SongStatsEntity(
                songId = songId,
                playCount = 0,
                isFavorite = newFavorite,
                lastPlayedAt = 0L
            )
        upsert(updated)
        return newFavorite
    }

    @Transaction
    suspend fun recordPlay(songId: Long, playedAt: Long) {
        val current = getStats(songId)
        val updated = current?.copy(
            playCount = current.playCount + 1,
            lastPlayedAt = playedAt
        ) ?: SongStatsEntity(
            songId = songId,
            playCount = 1,
            isFavorite = false,
            lastPlayedAt = playedAt
        )
        upsert(updated)
    }
}
