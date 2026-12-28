package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumNumbering
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.model.albumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.isValid
import com.estebancoloradogonzalez.sonus.core.domain.model.normalize
import com.estebancoloradogonzalez.sonus.core.domain.model.tagChanges

/**
 * State of the form of a track (US-031). [original] is what the track had when the form was opened, or `null` while it
 * is being read, and [edited] what the form shows. [error] is why it could not be saved.
 *
 * [numbering] is the last one that arrived (US-042), which may still be the one of the album written before.
 *
 * [typeFileState] tells whether the type of the library is already in the file (US-046).
 *
 * [artworkChange] is what saving would do with the artwork, or `null` when it stays as it is (US-043).
 */
data class EditTrackUiState(
    val original: EditableTrack? = null,
    val edited: EditableTrack? = null,
    val isSaving: Boolean = false,
    val isAskingToDiscard: Boolean = false,
    val error: DomainError? = null,
    val numbering: AlbumNumbering? = null,
    val isNumberingUnavailable: Boolean = false,
    val areAllAlbumTracksShown: Boolean = false,
    val artworkChange: ArtworkChange? = null,
    val isPreparingArtwork: Boolean = false,
    val typeFileState: TypeFileState = TypeFileState.UP_TO_DATE,
) {
    /** Only the tags that would be written, with `null` for the ones to remove. */
    val tagChanges: Map<TagField, String?>
        get() = tagChanges(original?.tags.orEmpty(), edited?.tags.orEmpty())

    val isTypeChanged: Boolean
        get() = original?.contentType != edited?.contentType

    val hasChanges: Boolean
        get() = tagChanges.isNotEmpty() || isTypeChanged || artworkChange != null

    /** What the file already had is not an error of the Listener (RN-05). */
    val invalidFields: Set<TagField>
        get() = tagChanges.keys.filterNot { it.isValid(textOf(it)) }.toSet()

    val canSave: Boolean
        get() = !isSaving && !isPreparingArtwork && hasChanges && invalidFields.isEmpty()

    /** Whether the form shows an image of the Listener, which can be removed. */
    val hasArtwork: Boolean
        get() =
            when (artworkChange) {
                is ArtworkChange.Replace -> true
                ArtworkChange.Remove -> false
                null -> original?.artwork != null
            }

    val canChangeArtwork: Boolean
        get() = !isSaving && !isPreparingArtwork

    /** The album written in the form, or `null` when there is no help to give. */
    val album: AlbumKey?
        get() = edited?.albumKey()

    val isAlbumHelpShown: Boolean
        get() = album != null && !isNumberingUnavailable

    val shownNumbering: AlbumNumbering?
        get() = numbering.takeIf { isAlbumHelpShown }

    private val isNumberingCurrent: Boolean
        get() = shownNumbering != null && shownNumbering?.album == album

    /** The other tracks with the number written. Unknown until the numbering of the album written arrives. */
    val tracksWithSameNumber: List<AlbumTrackNumber>
        get() = shownNumbering?.takeIf { isNumberingCurrent }?.tracksWithNumber(textOf(TagField.TRACK_NUMBER)).orEmpty()

    /** The free number, unless the field already has it. */
    val offeredNumber: Int?
        get() =
            shownNumbering?.freeNumber?.takeIf {
                it.toString() != TagField.TRACK_NUMBER.normalize(textOf(TagField.TRACK_NUMBER))
            }

    val canUseOfferedNumber: Boolean
        get() = !isSaving && isNumberingCurrent && offeredNumber != null

    val visibleAlbumTracks: List<AlbumTrackNumber>
        get() {
            val tracks = shownNumbering?.otherTracks.orEmpty()
            return if (areAllAlbumTracksShown) tracks else tracks.take(FOLDED_TRACKS)
        }

    val canFoldAlbumTracks: Boolean
        get() = shownNumbering?.otherTracks.orEmpty().size > FOLDED_TRACKS

    fun textOf(field: TagField): String = edited?.tags?.get(field).orEmpty()

    private companion object {
        /** Tracks of the album that are seen without asking for all (US-042 Scenario 7). */
        const val FOLDED_TRACKS = 5
    }
}
