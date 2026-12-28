package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanSummary
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.model.WaitingFiles
import com.estebancoloradogonzalez.sonus.core.domain.port.CatalogRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/**
 * Fake [CatalogRepository] returning a preconfigured [result] and recording the arguments it was
 * called with (fakes over mocks for ports — coding-standards §5.3). Holds no business rule.
 */
class FakeCatalogRepository(
    private val result: OperationResult<ScanSummary> =
        OperationResult.Success(ScanSummary(added = 0, purged = 0, unsupported = 0, orphanDimsPurged = 0)),
) : CatalogRepository {
    var receivedFolders: List<SourceFolder>? = null
    var receivedMode: ScanMode? = null

    /** The folders of every automatic update that started, in order. */
    var updates: List<List<SourceFolder>> = emptyList()
        private set

    /** What an automatic update answers, and what happens meanwhile. */
    var onUpdate: suspend () -> OperationResult<Set<FolderId>> = { OperationResult.Success(emptySet()) }

    /** What is known of the files left out. */
    var waiting = WaitingFiles.NONE
    var waitingCheckCount = 0
        private set

    override suspend fun synchronize(
        sourceFolders: List<SourceFolder>,
        mode: ScanMode,
    ): OperationResult<ScanSummary> {
        receivedFolders = sourceFolders
        receivedMode = mode
        return result
    }

    override suspend fun update(sourceFolders: List<SourceFolder>): OperationResult<Set<FolderId>> {
        updates = updates + listOf(sourceFolders)
        return onUpdate()
    }

    override suspend fun waitingFiles(): WaitingFiles {
        waitingCheckCount++
        return waiting
    }
}
