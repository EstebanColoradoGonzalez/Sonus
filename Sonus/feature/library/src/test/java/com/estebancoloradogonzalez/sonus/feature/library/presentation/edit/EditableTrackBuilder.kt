package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField

/** Test Data Builder for [EditableTrack] with valid defaults: music with a title and artwork. */
class EditableTrackBuilder {
    private var artwork: ArtworkSource? = ArtworkSource("content://doc/5", fileLastModifiedMs = 1)

    fun withoutArtwork() = apply { artwork = null }

    fun build() =
        EditableTrack(
            trackId = 5L,
            tags = mapOf(TagField.TITLE to "Old"),
            contentType = ContentType.MUSIC,
            areTagsEditable = true,
            artwork = artwork,
        )
}
