package com.estebancoloradogonzalez.sonus.di

import com.estebancoloradogonzalez.sonus.core.data.repository.QueueSourceResolverImpl
import com.estebancoloradogonzalez.sonus.core.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.port.QueueSourceResolver
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import com.estebancoloradogonzalez.sonus.service.playback.ServicePlaybackController
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Binds the playback domain ports to their implementations across `:core:data` (queue source + durable
 * session, US-013) and `:service:playback` (the Media3 engine bridge), and provides
 * the randomness of shuffle (US-019). Lives in `:app` (composition root): the only module that knows both the
 * contracts and the impls.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackModule {
    @Binds
    abstract fun bindQueueSourceResolver(impl: QueueSourceResolverImpl): QueueSourceResolver

    @Binds
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    @Singleton
    abstract fun bindPlaybackController(impl: ServicePlaybackController): PlaybackController

    companion object {
        @Provides
        fun provideRandom(): Random = Random.Default
    }
}
