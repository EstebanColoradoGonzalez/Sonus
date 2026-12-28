package com.estebancoloradogonzalez.sonus.core.data.local.room

import androidx.sqlite.db.SupportSQLiteDatabase
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry

/*
 * Writes that touch the whole queue, many rows in each statement: one by one, the thousands of a whole library take
 * longer than a track may take to sound (US-041 RN-12). To be called within a transaction.
 */

/** Adds [entries] to the queue. */
internal fun SupportSQLiteDatabase.insertQueue(entries: List<QueueEntry>) =
    entries.chunked(ROWS_PER_STATEMENT).forEach { rows ->
        execSQL(
            "INSERT INTO queue_item (trackId, originalPosition, playbackPosition) VALUES " +
                rows.joinToString { "(?, ?, ?)" },
            rows.flatMap { listOf<Any>(it.trackId, it.originalPosition, it.playbackPosition) }.toTypedArray(),
        )
    }

/**
 * Makes the queue play in the order of [ids] (`[F-3]`), which lists all of it; an id that is no longer in the
 * queue is ignored. `playbackPosition` is unique, so every row leaves its position before any takes a new one.
 */
internal fun SupportSQLiteDatabase.reorderPlayback(ids: List<Long>) {
    ids.chunked(ROWS_PER_STATEMENT).forEach { rows ->
        execSQL(
            "UPDATE queue_item SET playbackPosition = -1 - playbackPosition WHERE id IN (${rows.joinToString { "?" }})",
            rows.toTypedArray(),
        )
    }
    ids.withIndex().chunked(ROWS_PER_STATEMENT).forEach { rows ->
        execSQL(
            "UPDATE queue_item SET playbackPosition = CASE id ${rows.joinToString(" ") { "WHEN ? THEN ?" }} END " +
                "WHERE id IN (${rows.joinToString { "?" }})",
            (rows.flatMap { listOf<Any>(it.value, it.index) } + rows.map { it.value }).toTypedArray(),
        )
    }
}

/** SQLite takes up to 999 values in a statement, and each row has at most three. */
private const val ROWS_PER_STATEMENT = 333
