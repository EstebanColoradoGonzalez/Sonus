package com.estebancoloradogonzalez.sonus.core.data.edit

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType

/**
 * An edit whose file may be left halfway. [contentType] is the type that the library takes with it, or `null` when it
 * does not change, even if the one it already had is written in the file (US-046). [isUndone] tells that the original
 * must be put back instead of finishing it (US-031 RN-06).
 */
data class PendingTagEdit(
    val trackId: Long,
    val uri: String,
    val contentType: ContentType?,
    val isUndone: Boolean = false,
)
