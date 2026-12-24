package com.estebancoloradogonzalez.sonus.core.data.edit

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import java.io.IOException

/** How the platform tells that the storage is full, wrapped or not. */
private const val NO_SPACE = "ENOSPC"

/** What the Listener is told when saving a track fails (US-031 Scenario 10). */
internal fun IOException.toDomainError(): DomainError {
    val causes = generateSequence<Throwable>(this) { it.cause }
    val isStorageFull = causes.any { it is StorageFullException || it.message.orEmpty().contains(NO_SPACE) }
    return if (isStorageFull) DomainError.StorageFull else DomainError.TagWriteFailed
}
