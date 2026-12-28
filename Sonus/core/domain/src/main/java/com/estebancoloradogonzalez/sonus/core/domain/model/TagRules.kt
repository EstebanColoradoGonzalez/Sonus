package com.estebancoloradogonzalez.sonus.core.domain.model

internal const val MAX_TRACK_NUMBER = 999
private const val MAX_YEAR = 9999

/**
 * What is written in the file when the Listener leaves [text] in this field: without the spaces around it (US-031
 * RN-03), and a number without the zeros before it. Empty when the tag must be removed.
 */
fun TagField.normalize(text: String): String {
    val trimmed = text.trim()
    return if (limit == null || trimmed.isEmpty() || !trimmed.all { it in '0'..'9' }) {
        trimmed
    } else {
        trimmed.trimStart('0').ifEmpty { "0" }
    }
}

/** Whether [text] can be saved in this field: numbers only have digits and a limit (US-031 RN-04). */
fun TagField.isValid(text: String): Boolean {
    val limit = limit ?: return true
    val normalized = normalize(text)
    val isNumber = normalized.length <= limit.toString().length && normalized.all { it in '0'..'9' }
    return normalized.isEmpty() || isNumber && normalized.toInt() in 1..limit
}

/**
 * The tags that [edited] changes with respect to [original], with the value to write, or `null` to remove the tag. The
 * ones that say the same are left out, so the file keeps them as they are (US-031 RN-02).
 */
fun tagChanges(
    original: Map<TagField, String>,
    edited: Map<TagField, String>,
): Map<TagField, String?> =
    TagField.entries
        .filter { it.normalize(edited[it].orEmpty()) != it.normalize(original[it].orEmpty()) }
        .associateWith { it.normalize(edited[it].orEmpty()).ifEmpty { null } }

/** Highest number that the field admits, or `null` when it is a text. */
private val TagField.limit: Int?
    get() =
        when (this) {
            TagField.TRACK_NUMBER -> MAX_TRACK_NUMBER
            TagField.YEAR -> MAX_YEAR
            TagField.TITLE, TagField.ARTIST, TagField.ALBUM, TagField.GENRE -> null
        }
