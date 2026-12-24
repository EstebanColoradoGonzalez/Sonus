package com.estebancoloradogonzalez.sonus.core.data.edit

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType

/**
 * An edit whose file may be left halfway. [contentType] is the type chosen at the same time, or `null` when it does not
 * change. [isUndone] tells that the original must be put back instead of finishing it (US-031 RN-06).
 */
data class PendingTagEdit(
    val trackId: Long,
    val uri: String,
    val contentType: ContentType?,
    val isUndone: Boolean = false,
)
