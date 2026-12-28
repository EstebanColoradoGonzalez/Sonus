package com.estebancoloradogonzalez.sonus.core.data.local.room

import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId

/** The [uris] of all the audio files of a source folder that could be read whole: its other tracks are gone. */
data class FolderContent(
    val folderId: FolderId,
    val uris: Set<String>,
)
