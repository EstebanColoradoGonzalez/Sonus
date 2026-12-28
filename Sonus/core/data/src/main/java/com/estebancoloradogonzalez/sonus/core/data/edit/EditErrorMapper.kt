package com.estebancoloradogonzalez.sonus.core.data.edit

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import java.io.IOException

/** How the platform tells that the storage is full, wrapped or not. */
private const val NO_SPACE = "ENOSPC"

/** What the Listener is told when saving a track fails (US-031 Scenario 10). */
internal fun IOException.toDomainError(): DomainError {
    val causes = generateSequence<Throwable>(this) { it.cause }
    val isStorageFull = causes.any { it is StorageFullException || it.message.orEmpty().contains(NO_SPACE) }
    return if (isStorageFull) DomainError.StorageFull else DomainError.TagWriteFailed
}

/** Tells as a value why [operation], which corrects a track, could not be done (principle P1). */
@Suppress("SwallowedException") // Translated to a value at this border.
internal inline fun <T> returningEditFailures(operation: () -> OperationResult<T>): OperationResult<T> =
    try {
        operation()
    } catch (error: SecurityException) {
        OperationResult.Failure(DomainError.PermissionRevoked)
    } catch (error: IOException) {
        OperationResult.Failure(error.toDomainError())
    } catch (error: SQLiteException) {
        OperationResult.Failure(DomainError.TagWriteFailed)
    }
