package com.estebancoloradogonzalez.sonus.core.data.id3

private val YEAR_OF_DATE = Regex("^(\\d{4})\\D.*$", RegexOption.DOT_MATCHES_ALL)

/** The year that [text] says, which may be a whole date like `1994-05-03`, or `null` when it says none. */
internal fun yearOf(text: String?): Int? {
    val trimmed = text?.trim().orEmpty()
    return trimmed.toIntOrNull() ?: YEAR_OF_DATE.find(trimmed)?.groupValues?.get(1)?.toInt()
}
