package com.estebancoloradogonzalez.sonus.core.domain.model

/** The numbers that [otherTracks] already use in [album], without the track that is being edited (US-042). */
data class AlbumNumbering(
    val album: AlbumKey,
    val otherTracks: List<AlbumTrackNumber>,
) {
    /** The lowest valid number that no other track uses, or `null` when all are taken (RN-04). */
    val freeNumber: Int? =
        otherTracks.mapNotNull { it.number }.toSet().let { used -> validNumbers.find { it !in used } }

    /** The tracks that already use the number written in [text]. None when it is not a valid one (RN-06). */
    fun tracksWithNumber(text: String): List<AlbumTrackNumber> {
        val number = TagField.TRACK_NUMBER.normalize(text).takeIf { TagField.TRACK_NUMBER.isValid(it) }?.toIntOrNull()
        return if (number == null) emptyList() else otherTracks.filter { it.number == number }
    }

    private companion object {
        val validNumbers = 1..MAX_TRACK_NUMBER
    }
}
