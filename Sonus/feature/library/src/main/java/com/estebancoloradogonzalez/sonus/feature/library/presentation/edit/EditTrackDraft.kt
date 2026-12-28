package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField

/** What the form shows but is not saved, so that it is still there if the system closes the app (US-043 RN-14). */
internal class EditTrackDraft(
    private val savedState: SavedStateHandle,
    private val artwork: EditTrackArtworkUseCases,
) {
    fun keep(edited: EditableTrack) {
        savedState[KEY_TAGS] = HashMap(edited.tags.mapKeys { it.key.name })
        savedState[KEY_TYPE] = edited.contentType.name
    }

    /** [track] as it was in the form, or as it is when nothing was changed. */
    fun restore(track: EditableTrack): EditableTrack {
        val tags = savedState.get<HashMap<String, String>>(KEY_TAGS)
        val contentType = savedState.get<String>(KEY_TYPE)
        return track.copy(
            tags = tags?.mapKeys { TagField.valueOf(it.key) } ?: track.tags,
            contentType = contentType?.let(ContentType::valueOf) ?: track.contentType,
        )
    }

    /** The image is too large for the state that the system keeps, so it goes apart. */
    suspend fun keep(change: ArtworkChange?) {
        when (change) {
            is ArtworkChange.Replace -> {
                artwork.keepDraft(change.image)
                savedState[KEY_ARTWORK] = REPLACED
            }
            ArtworkChange.Remove -> {
                savedState[KEY_ARTWORK] = REMOVED
                artwork.discardDraft()
            }
            null -> {
                savedState.remove<String>(KEY_ARTWORK)
                artwork.discardDraft()
            }
        }
    }

    suspend fun restoreArtwork(): ArtworkChange? =
        when (savedState.get<String>(KEY_ARTWORK)) {
            REPLACED -> artwork.restoreDraft()?.let(ArtworkChange::Replace)
            REMOVED -> ArtworkChange.Remove
            else -> null
        }

    /** The form is about to be closed. */
    suspend fun discard() = artwork.discardDraft()

    private companion object {
        const val KEY_TAGS = "draftTags"
        const val KEY_TYPE = "draftType"
        const val KEY_ARTWORK = "draftArtwork"
        const val REPLACED = "replaced"
        const val REMOVED = "removed"
    }
}
