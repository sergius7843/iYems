package io.github.sergius7843.iyems.core.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.data.local.db.IYemsDatabase
import io.github.sergius7843.iyems.data.local.db.dao.PlaybackSessionDao
import io.github.sergius7843.iyems.data.local.db.dao.PlaylistDao
import io.github.sergius7843.iyems.data.local.db.dao.SongStatsDao
import io.github.sergius7843.iyems.data.repository.MusicRepositoryImpl
import io.github.sergius7843.iyems.data.repository.PlaylistRepositoryImpl
import io.github.sergius7843.iyems.domain.repository.MusicRepository
import io.github.sergius7843.iyems.domain.repository.PlaylistRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMusicRepository(
        impl: MusicRepositoryImpl
    ): MusicRepository

    @Binds
    @Singleton
    abstract fun bindPlaylistRepository(
        impl: PlaylistRepositoryImpl
    ): PlaylistRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): IYemsDatabase {
        return Room.databaseBuilder(
            context,
            IYemsDatabase::class.java,
            AppConstants.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideSongStatsDao(database: IYemsDatabase): SongStatsDao {
        return database.songStatsDao()
    }

    @Provides
    @Singleton
    fun providePlaylistDao(database: IYemsDatabase): PlaylistDao {
        return database.playlistDao()
    }

    @Provides
    @Singleton
    fun providePlaybackSessionDao(database: IYemsDatabase): PlaybackSessionDao {
        return database.playbackSessionDao()
    }
}
