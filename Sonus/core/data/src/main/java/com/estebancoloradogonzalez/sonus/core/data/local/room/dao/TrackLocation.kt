package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

/** Minimal `track` projection used to find the tracks whose file is gone. */
data class TrackLocation(
    val id: Long,
    val uri: String,
    val sourceFolderId: Long,
)
