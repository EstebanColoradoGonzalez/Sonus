package com.estebancoloradogonzalez.sonus.core.domain.command

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Intentions of the Listener over the metadata of a track (channel C1, interfaces_contract §2.2). */
sealed interface MetadataCommand {
    /**
     * Corrects a track (`TRG-META-01`). [tagChanges] only has the tags that change, with `null` for the ones to remove,
     * and [contentType] is `null` when it does not change. The type is kept in the file too, if its format allows it,
     * and when nothing else changes it is written afterwards (US-046). [artwork] is `null` when the images of the file
     * do not change (US-043 RN-07).
     */
    data class EditTags(
        val trackId: TrackId,
        val tagChanges: Map<TagField, String?>,
        val contentType: ContentType?,
        val artwork: ArtworkChange? = null,
    ) : MetadataCommand {
        /** The new type when nothing else changes, or `null`. */
        val typeAlone: ContentType?
            get() = contentType.takeIf { tagChanges.isEmpty() && artwork == null }
    }
}
