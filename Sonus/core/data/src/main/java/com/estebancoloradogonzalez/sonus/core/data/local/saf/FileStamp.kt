package com.estebancoloradogonzalez.sonus.core.data.local.saf

/** What tells whether a file has been written since it was looked at. */
data class FileStamp(
    val sizeBytes: Long,
    val lastModifiedMs: Long,
)
