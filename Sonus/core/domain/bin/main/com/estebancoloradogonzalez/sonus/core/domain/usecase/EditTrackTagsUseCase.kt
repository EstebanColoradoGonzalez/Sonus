package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject

/**
 * Corrects the tags and the type of a track (`TRG-META-01`, US-031). 1:1 with the trigger (blueprint §3). The type
 * alone does not wait for the file (US-046 RN-08).
 */
class EditTrackTagsUseCase
    @Inject
    constructor(
        private val metadataEditor: MetadataEditor,
        private val typeWrites: TypeWriteCoordinator,
    ) {
        suspend operator fun invoke(command: MetadataCommand.EditTags): OperationResult<Unit> =
            command.typeAlone?.let { typeWrites.change(command.trackId, it) } ?: metadataEditor.edit(command)
    }
