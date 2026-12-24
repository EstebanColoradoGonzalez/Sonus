package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import javax.inject.Inject

/** Leaves every file whole when the app starts, if it was closed while saving (US-031 Scenario 13). */
class RecoverInterruptedEditsUseCase
    @Inject
    constructor(
        private val metadataEditor: MetadataEditor,
        private val libraryWriteLock: LibraryWriteLock,
    ) {
        suspend operator fun invoke() = libraryWriteLock.whenFree { metadataEditor.recoverInterrupted() }
    }
