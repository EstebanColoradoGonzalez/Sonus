package com.estebancoloradogonzalez.sonus.core.domain.model

/** What makes two tracks belong to the same album: its name and its artist, empty when there is none (US-042 RN-01). */
data class AlbumKey(
    val name: String,
    val artistName: String,
)

/** The album that the tags of this track say, or `null` when they say none or cannot be edited (US-042). */
fun EditableTrack.albumKey(): AlbumKey? =
    AlbumKey(
        name = TagField.ALBUM.normalize(tags[TagField.ALBUM].orEmpty()),
        artistName = TagField.ARTIST.normalize(tags[TagField.ARTIST].orEmpty()),
    ).takeIf { areTagsEditable && it.name.isNotEmpty() }
