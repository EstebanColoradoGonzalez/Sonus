package com.estebancoloradogonzalez.sonus.di

import com.estebancoloradogonzalez.sonus.core.data.repository.ArtworkRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.usecase.LoadArtworkUseCase
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkLoader
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Joins the reading of the artwork, in `:core:data`, with the one that keeps it in memory and draws it, in `:core:ui`
 * (US-040). Lives in `:app` (composition root): the only module that knows both.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ArtworkModule {
    @Binds
    abstract fun bindArtworkRepository(impl: ArtworkRepositoryImpl): ArtworkRepository

    companion object {
        /** Part of the memory of the app that the images may take. */
        private const val MEMORY_SHARE = 8

        @Provides
        @Singleton
        fun provideArtworkLoader(
            loadArtwork: LoadArtworkUseCase,
            dispatcherProvider: DispatcherProvider,
        ): ArtworkLoader =
            ArtworkLoader(
                read = { uri -> loadArtwork(uri) },
                dispatcher = dispatcherProvider.default,
                maxBytes = Runtime.getRuntime().maxMemory() / MEMORY_SHARE,
            )
    }
}
