package com.estebancoloradogonzalez.sonus.di

import android.content.Context
import com.estebancoloradogonzalez.sonus.MainActivity
import com.estebancoloradogonzalez.sonus.core.data.repository.QueueSourceResolverImpl
import com.estebancoloradogonzalez.sonus.core.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.data.repository.TrackAvailabilityRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.port.QueueSourceResolver
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackAvailabilityRepository
import com.estebancoloradogonzalez.sonus.service.playback.PlayerIntentProvider
import com.estebancoloradogonzalez.sonus.service.playback.ServicePlaybackController
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Binds the playback domain ports to their implementations across `:core:data` (queue source + durable
 * session, US-013) and `:service:playback` (the Media3 engine bridge), and provides
 * the randomness of shuffle (US-019) and the way into the full player (US-025). Lives in `:app` (composition root): the
 * only module that knows both the contracts and the impls.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackModule {
    @Binds
    abstract fun bindQueueSourceResolver(impl: QueueSourceResolverImpl): QueueSourceResolver

    @Binds
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    abstract fun bindTrackAvailabilityRepository(impl: TrackAvailabilityRepositoryImpl): TrackAvailabilityRepository

    @Binds
    @Singleton
    abstract fun bindPlaybackController(impl: ServicePlaybackController): PlaybackController

    companion object {
        @Provides
        fun provideRandom(): Random = Random.Default

        @Provides
        fun providePlayerIntentProvider(
            @ApplicationContext context: Context,
        ): PlayerIntentProvider = PlayerIntentProvider { MainActivity.openPlayerIntent(context) }
    }
}
