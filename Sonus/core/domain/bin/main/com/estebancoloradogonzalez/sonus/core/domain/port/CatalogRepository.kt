package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanSummary
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.model.WaitingFiles
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/**
 * Catalog write port (blueprint C-04, coding-standards §2.1 `Catalog`). Implemented in `:core:data`,
 * where SAF traversal, ID3 extraction and the deterministic Room synchronization live.
 */
interface CatalogRepository {
    /**
     * Recursively scans [sourceFolders], extracts ID3 tags and synchronizes the catalog according to
     * [mode]. Publishes `Scanning`/`Syncing` progress through the scan-state channel while running.
     *
     * Returns [ScanSummary] on success. A folder that cannot be read whole keeps its tracks and is told in the summary
     * (US-044 RN-07). Fails with `ScanAborted`, preserving the last coherent catalog (§5.3), when the catalog cannot be
     * written, or when none of the folders of a [ScanMode.FULL] scan can be read. Absent metadata is represented with
     * the `id = 1` sentinel or `NULL`, never inferred (Invariant 4).
     */
    suspend fun synchronize(
        sourceFolders: List<SourceFolder>,
        mode: ScanMode,
    ): OperationResult<ScanSummary>

    /**
     * Brings into the library what changed in [sourceFolders], little by little and without publishing any progress
     * (US-044). What was already saved stays when it is cancelled or fails. Returns the folders that could not be read
     * whole, which keep their tracks.
     */
    suspend fun update(sourceFolders: List<SourceFolder>): OperationResult<Set<FolderId>>

    /** Looks again only at the files that [synchronize] and [update] left out because they were not complete. */
    suspend fun waitingFiles(): WaitingFiles
}
