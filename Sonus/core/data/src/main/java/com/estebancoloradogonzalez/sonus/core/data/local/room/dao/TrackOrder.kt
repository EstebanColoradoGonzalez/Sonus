package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

/**
 * `ORDER BY` of a list of tracks sorted by `:sort` (US-012), over `track t`, `artist ar` and `album al`. The list on
 * screen and the queue played from it share it, so both have the same order (US-041 Scenario 5).
 *
 * An absent field is placed last (ascending) or first (`TITLE_DESC`), then the criterion column with its own direction;
 * unmatched `CASE` branches yield `NULL` and act as a no-op. A stable title/id tail keeps ties deterministic.
 */
internal const val TRACK_ORDER =
    "ORDER BY " +
        "CASE :sort " +
        "WHEN 'TITLE_ASC' THEN t.title IS NULL " +
        "WHEN 'TITLE_DESC' THEN t.title IS NOT NULL " +
        "WHEN 'ALBUM_ASC' THEN t.albumId = 1 " +
        "WHEN 'ARTIST_ASC' THEN t.artistId = 1 " +
        "WHEN 'TRACK_NUMBER_ASC' THEN t.trackNumber IS NULL " +
        "ELSE 0 END, " +
        "CASE WHEN :sort = 'TITLE_ASC' THEN t.title END COLLATE NOCASE ASC, " +
        "CASE WHEN :sort = 'ALBUM_ASC' THEN al.name END COLLATE NOCASE ASC, " +
        "CASE WHEN :sort = 'ARTIST_ASC' THEN ar.name END COLLATE NOCASE ASC, " +
        "CASE WHEN :sort = 'TRACK_NUMBER_ASC' THEN t.trackNumber END ASC, " +
        "CASE WHEN :sort = 'DATE_ADDED_DESC' THEN t.dateAddedMs END DESC, " +
        "CASE WHEN :sort = 'TITLE_DESC' THEN t.title END COLLATE NOCASE DESC, " +
        "t.title COLLATE NOCASE, t.id"
