package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.isValid
import com.estebancoloradogonzalez.sonus.core.domain.model.tagChanges

/**
 * State of the form of a track (US-031). [original] is what the track had when the form was opened, or `null` while it
 * is being read, and [edited] what the form shows. [error] is why it could not be saved.
 */
data class EditTrackUiState(
    val original: EditableTrack? = null,
    val edited: EditableTrack? = null,
    val isSaving: Boolean = false,
    val isAskingToDiscard: Boolean = false,
    val error: DomainError? = null,
) {
    /** Only the tags that would be written, with `null` for the ones to remove. */
    val tagChanges: Map<TagField, String?>
        get() = tagChanges(original?.tags.orEmpty(), edited?.tags.orEmpty())

    val isTypeChanged: Boolean
        get() = original?.contentType != edited?.contentType

    val hasChanges: Boolean
        get() = tagChanges.isNotEmpty() || isTypeChanged

    /** What the file already had is not an error of the Listener (RN-05). */
    val invalidFields: Set<TagField>
        get() = tagChanges.keys.filterNot { it.isValid(textOf(it)) }.toSet()

    val canSave: Boolean
        get() = !isSaving && hasChanges && invalidFields.isEmpty()

    fun textOf(field: TagField): String = edited?.tags?.get(field).orEmpty()
}
