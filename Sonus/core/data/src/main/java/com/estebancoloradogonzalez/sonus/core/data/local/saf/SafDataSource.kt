package com.estebancoloradogonzalez.sonus.core.data.local.saf

/** An audio file discovered while traversing a source folder via SAF. */
data class DiscoveredFile(
    val uri: String,
    val mimeType: String,
    val lastModifiedMs: Long,
    val sizeBytes: Long = 0L,
) {
    val stamp: FileStamp get() = FileStamp(sizeBytes, lastModifiedMs)
}

/**
 * Storage discovery port over SAF (ADR-003, canal C5). The single storage-access mechanism: no
 * `MediaStore`, no media-runtime permissions, no network (Invariant 1). A folder that does not answer, or whose
 * permission was revoked, is not a failure but a listing that is not complete.
 */
interface SafDataSource {
    suspend fun listAudioFiles(treeUri: String): FolderListing

    /** What the file at [uri] is like now, or `null` when it is gone or does not answer. */
    suspend fun stampOf(uri: String): FileStamp?

    /**
     * Whether the file at [uri], found by [listAudioFiles], no longer exists. Only `true` when its source folder can be
     * read and the file is not in it: without access, or with the folder gone, nothing is known (US-029 RN-03).
     */
    suspend fun isMissing(uri: String): Boolean
}
