package io.github.sergius7843.iyems.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "song_stats")
data class SongStatsEntity(
    @PrimaryKey val songId: Long,
    val playCount: Int = 0,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L
)
