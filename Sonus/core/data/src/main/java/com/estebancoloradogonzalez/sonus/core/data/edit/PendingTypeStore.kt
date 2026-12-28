package com.estebancoloradogonzalez.sonus.core.data.edit

import kotlinx.coroutines.flow.Flow

/**
 * Remembers the tracks whose type is in the library but not in their file yet (US-046 RN-05), also when the app is
 * closed. The type itself is not kept here: the one of the library is the good one (RN-06).
 */
interface PendingTypeStore {
    fun trackIds(): Set<Long>

    fun observe(): Flow<Set<Long>>

    /** Throws `IOException` when it cannot be remembered. */
    fun add(trackId: Long)

    fun remove(trackId: Long)
}
