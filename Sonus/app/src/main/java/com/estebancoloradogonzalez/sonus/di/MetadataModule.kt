package com.estebancoloradogonzalez.sonus.di

import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeStore
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeStoreImpl
import com.estebancoloradogonzalez.sonus.core.data.edit.TagEditJournal
import com.estebancoloradogonzalez.sonus.core.data.edit.TagEditJournalImpl
import com.estebancoloradogonzalez.sonus.core.data.id3.TagWriterDataSource
import com.estebancoloradogonzalez.sonus.core.data.id3.TagWriterDataSourceImpl
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSourceImpl
import com.estebancoloradogonzalez.sonus.core.data.repository.MetadataEditorImpl
import com.estebancoloradogonzalez.sonus.core.data.repository.TrackTypeRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackFileReservation
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackTypeRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.TypeWriteKeeper
import com.estebancoloradogonzalez.sonus.service.indexer.WorkManagerTypeWriteKeeper
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackFileReservation
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds what correcting the tags of a track needs (US-031) across `:core:data` and the services. */
@Module
@InstallIn(SingletonComponent::class)
abstract class MetadataModule {
    @Binds
    abstract fun bindMetadataEditor(impl: MetadataEditorImpl): MetadataEditor

    @Binds
    abstract fun bindTrackFileReservation(impl: PlaybackFileReservation): TrackFileReservation

    @Binds
    abstract fun bindTagEditJournal(impl: TagEditJournalImpl): TagEditJournal

    @Binds
    abstract fun bindTagWriterDataSource(impl: TagWriterDataSourceImpl): TagWriterDataSource

    @Binds
    abstract fun bindAudioFileDataSource(impl: AudioFileDataSourceImpl): AudioFileDataSource

    @Binds
    abstract fun bindTrackTypeRepository(impl: TrackTypeRepositoryImpl): TrackTypeRepository

    @Binds
    abstract fun bindPendingTypeStore(impl: PendingTypeStoreImpl): PendingTypeStore

    @Binds
    abstract fun bindTypeWriteKeeper(impl: WorkManagerTypeWriteKeeper): TypeWriteKeeper
}
