package com.estebancoloradogonzalez.sonus.di

import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueSourceDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Provides the playback session DAOs of the single Room database (US-013, C-03). Split from
 * `DatabaseModule` to keep each DI object cohesive: this one owns the queue/session/progress/active
 * DAOs (`TRG-PLAY-01`); `DatabaseModule` keeps the database instance and the catalog DAOs.
 */
@Module
@InstallIn(SingletonComponent::class)
object SessionDaoModule {
    @Provides
    fun provideQueueDao(database: SonusDatabase): QueueDao = database.queueDao()

    @Provides
    fun provideQueueSourceDao(database: SonusDatabase): QueueSourceDao = database.queueSourceDao()

    @Provides
    fun providePlaybackStateDao(database: SonusDatabase): PlaybackStateDao = database.playbackStateDao()

    @Provides
    fun providePlaybackProgressDao(database: SonusDatabase): PlaybackProgressDao = database.playbackProgressDao()

    @Provides
    fun provideActivePlaybackDao(database: SonusDatabase): ActivePlaybackDao = database.activePlaybackDao()
}
