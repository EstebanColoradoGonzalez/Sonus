package com.estebancoloradogonzalez.sonus.core.data.edit

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField

/**
 * Lets a file be written over without the risk of leaving it halfway (US-031 RN-06): keeps the original and the edited
 * one apart, and remembers what was being done if the system closes the app. Failures are thrown as `IOException`.
 */
interface TagEditJournal {
    /** The edits that were neither finished nor undone. Forgets the ones that had not touched their file. */
    fun pending(): List<PendingTagEdit>

    /**
     * Prepares the copies with [changes], [artwork] and the type [writtenType] applied, checks that the edited one is
     * as good as the original, and registers [edit]. The file is not touched yet, but from now on the edit is pending.
     */
    fun prepare(
        edit: PendingTagEdit,
        changes: Map<TagField, String?>,
        artwork: ArtworkChange? = null,
        writtenType: ContentType? = null,
    )

    /** Writes the edited copy over the file. */
    fun apply(edit: PendingTagEdit)

    /** Puts the original back, and remembers that it must be done in case it fails. */
    fun undo(edit: PendingTagEdit)

    /** The edit is no longer pending: its copies are deleted. */
    fun close(edit: PendingTagEdit)
}
