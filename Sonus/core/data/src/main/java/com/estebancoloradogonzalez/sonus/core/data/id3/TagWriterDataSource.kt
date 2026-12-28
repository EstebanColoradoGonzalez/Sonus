package com.estebancoloradogonzalez.sonus.core.data.id3

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import java.io.File

/** Writes the tags of the audio files (ADR-004). Purely local, like [Id3DataSource]. */
interface TagWriterDataSource {
    /**
     * Applies [changes] to the tags of [file], where `null` removes the tag; the others and the audio stay as they are
     * (US-031 RN-02). [artwork] changes all its images, or none when it is `null` (US-043 RN-05). Throws `IOException`
     * when it cannot, and then the file may be left halfway.
     */
    fun write(
        file: File,
        format: AudioFormat,
        changes: Map<TagField, String?>,
        artwork: ArtworkChange? = null,
    )
}
