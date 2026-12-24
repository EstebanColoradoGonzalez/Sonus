package com.estebancoloradogonzalez.sonus.core.domain.model

import java.text.Normalizer
import java.util.Locale

/** Longest name of a playlist, in characters as they are seen (US-032 RN-02). */
const val MAX_PLAYLIST_NAME_LENGTH = 100

private val LINE_BREAK = Regex("\r\n|[\n\u000B\u000C\r\u0085\u2028\u2029]")

/** A character as it is seen: an emoji is one, however many code points it has. */
private val VISIBLE_CHARACTER = Regex("\\X")

/** Accents and the like, once they are apart from their letter. */
private val COMBINING_MARK = Regex("[\u0300-\u036F]")

private const val DECOMPOSED_ENYE = "n\u0303"

/** Goes after any other letter that may follow an "n", so that "ñ" is a letter between "n" and "o". */
private const val ENYE_KEY = "n\uFFFF"

/**
 * What the field of the name keeps of [text]: in one line, and only its first [MAX_PLAYLIST_NAME_LENGTH] characters,
 * without splitting an emoji (US-032 RN-01, RN-02).
 */
fun limitPlaylistName(text: String): String {
    val line = text.replace(LINE_BREAK, " ")
    return VISIBLE_CHARACTER.findAll(line).take(MAX_PLAYLIST_NAME_LENGTH).joinToString("") { it.value }
}

/** The name that is saved when the Listener leaves [text] in the field. Blank when it is not valid (US-032 RN-01). */
fun normalizePlaylistName(text: String): String = limitPlaylistName(text).trim()

/**
 * Alphabetical order in Spanish: ignores case and accents, and "ñ" goes after "n". Between equal names, the one created
 * before goes first (US-032 RN-04).
 */
fun List<PlaylistView>.sortedByName(): List<PlaylistView> =
    map { it to it.name.toSortKey() }
        .sortedWith(compareBy({ (_, key) -> key }, { (playlist, _) -> playlist.id }))
        .map { (playlist, _) -> playlist }

private fun String.toSortKey(): String =
    Normalizer
        .normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(DECOMPOSED_ENYE, ENYE_KEY)
        .replace(COMBINING_MARK, "")
