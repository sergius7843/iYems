package io.github.sergius7843.iyems.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.sergius7843.iyems.data.local.db.dao.PlaybackSessionDao
import io.github.sergius7843.iyems.data.local.db.dao.PlaylistDao
import io.github.sergius7843.iyems.data.local.db.dao.SongStatsDao
import io.github.sergius7843.iyems.data.local.db.entity.PlaybackQueueEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaybackSessionEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaylistEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaylistSongCrossRef
import io.github.sergius7843.iyems.data.local.db.entity.SongStatsEntity

@Database(
    entities = [
        SongStatsEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        PlaybackQueueEntity::class,
        PlaybackSessionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class IYemsDatabase : RoomDatabase() {
    abstract fun songStatsDao(): SongStatsDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playbackSessionDao(): PlaybackSessionDao
}
