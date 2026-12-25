package com.estebancoloradogonzalez.sonus.di

import com.estebancoloradogonzalez.sonus.core.data.repository.FileSystemGatewayImpl
import com.estebancoloradogonzalez.sonus.core.data.repository.PlaylistRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.data.repository.SourceFolderRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.data.saf.SafPermissionGatewayImpl
import com.estebancoloradogonzalez.sonus.core.data.time.SystemTimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.FileSystemGateway
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.SafPermissionGateway
import com.estebancoloradogonzalez.sonus.core.domain.port.SourceFolderRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackWithdrawal
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackTrackWithdrawal
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Binds the library/source-folder (US-002), playlist (US-032) and file deletion (US-038) domain ports to their
 * implementations in `:core:data` and `:service:playback`.
 * Lives in `:app` (composition root): the only module that knows both the contracts and the impls.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class LibraryModule {
    @Binds
    abstract fun bindSourceFolderRepository(impl: SourceFolderRepositoryImpl): SourceFolderRepository

    @Binds
    abstract fun bindPlaylistRepository(impl: PlaylistRepositoryImpl): PlaylistRepository

    @Binds
    abstract fun bindFileSystemGateway(impl: FileSystemGatewayImpl): FileSystemGateway

    @Binds
    abstract fun bindTrackWithdrawal(impl: PlaybackTrackWithdrawal): TrackWithdrawal

    @Binds
    abstract fun bindSafPermissionGateway(impl: SafPermissionGatewayImpl): SafPermissionGateway

    @Binds
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider
}
