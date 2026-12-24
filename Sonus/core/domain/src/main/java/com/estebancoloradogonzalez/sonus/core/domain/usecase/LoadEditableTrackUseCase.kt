package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/** Reads what can be corrected of a track, to fill in its form (US-031). */
class LoadEditableTrackUseCase
    @Inject
    constructor(
        private val metadataEditor: MetadataEditor,
    ) {
        suspend operator fun invoke(trackId: TrackId): OperationResult<EditableTrack> = metadataEditor.load(trackId)
    }
