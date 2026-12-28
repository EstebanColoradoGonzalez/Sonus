package com.estebancoloradogonzalez.sonus.core.domain.error

/**
 * Typed failure contract of the domain (interfaces_contract §3.1). Travels inside
 * [com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult.Failure].
 *
 * There is no `message` field: the human-readable text is resolved in the presentation layer from
 * [code] (i18n decoupled from data, §3.0 P5). Only the subtypes required so far are declared; the
 * hierarchy grows story by story.
 */
sealed class DomainError(
    val code: String,
    val severity: Severity,
    val recoverable: Boolean,
) {
    abstract val details: ErrorDetails?

    /** The OS did not grant the persistable permission over the `treeUri` (`TRG-LIB-01`, §3.2). */
    data object PermissionDenied : DomainError(
        code = "ERR_PERMISSION_DENIED",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /** The `treeUri` was already registered as a source folder (`TRG-LIB-01`, §3.2). */
    data object DuplicateSourceFolder : DomainError(
        code = "ERR_DUPLICATE_SOURCE_FOLDER",
        severity = Severity.WARNING,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /** The referenced entity id does not exist (`TRG-LIB-02`, §3.2). */
    data class EntityNotFound(
        val kind: String,
        val id: Long,
    ) : DomainError(
            code = "ERR_ENTITY_NOT_FOUND",
            severity = Severity.ERROR,
            recoverable = true,
        ) {
        override val details: ErrorDetails = ErrorDetails.Entity(kind, id)
    }

    /**
     * A source folder lost its persisted SAF permission or became inaccessible mid-operation
     * (§3.2). During a scan it travels wrapped inside [ScanAborted].
     */
    data object PermissionRevoked : DomainError(
        code = "ERR_PERMISSION_REVOKED",
        severity = Severity.WARNING,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /**
     * The foundational scan was interrupted (revoked permission or unreachable folder,
     * `TRG-LIB-03`/`TRG-LIB-04`, §3.2). Wraps the underlying [cause]; the last coherent catalog is
     * preserved.
     */
    data class ScanAborted(
        val cause: DomainError,
    ) : DomainError(
            code = "ERR_SCAN_ABORTED",
            severity = Severity.WARNING,
            recoverable = true,
        ) {
        override val details: ErrorDetails = ErrorDetails.Cause(cause)
    }

    /**
     * Persisting a setting into the `AppSettings` singleton failed at the storage border
     * (`TRG-CFG-01/02`, §3.2). WARNING and recoverable: the operation is idempotent and retriable, so
     * the caller degrades gracefully without aborting its flow (P3).
     */
    data object SettingsPersistenceFailed : DomainError(
        code = "ERR_SETTINGS_PERSISTENCE_FAILED",
        severity = Severity.WARNING,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Io(IoCauseCode.WRITE_FAILED)
    }

    /**
     * No track of the requested context is `AVAILABLE`, so playback cannot start (`TRG-PLAY-01`,
     * §3.2). The engine never enters `PREPARING` and the previous active session is left untouched
     * (US-013 Escenario 9).
     */
    data object EmptyPlayableQueue : DomainError(
        code = "ERR_EMPTY_PLAYABLE_QUEUE",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /** The order requested is not the current content with one item moved, which changed (`TRG-QUEUE-03`, §3.2). */
    data object ReorderMismatch : DomainError(
        code = "ERR_REORDER_MISMATCH",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /** A file was asked to be deleted without the confirmation of the Listener (`TRG-FILE-01`, Invariant 5). */
    data object ConfirmationRequired : DomainError(
        code = "ERR_CONFIRMATION_REQUIRED",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /**
     * The file of the track no longer exists. When editing, the track becomes `MISSING` (`TRG-META-01`, US-031 Scenario
     * 11); when deleting, it has already left the library (`TRG-FILE-01`, US-038 Scenario 9).
     */
    data object FileUnavailable : DomainError(
        code = "ERR_FILE_UNAVAILABLE",
        severity = Severity.WARNING,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Io(IoCauseCode.NOT_FOUND)
    }

    /** The tags could not be written; the file and the catalog stay as they were (`TRG-META-01`, US-031 RN-06). */
    data object TagWriteFailed : DomainError(
        code = "ERR_TAG_WRITE_FAILED",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Io(IoCauseCode.WRITE_FAILED)
    }

    /** The image chosen as artwork cannot be opened (`TRG-META-01`, US-043 Scenario 9). */
    data object ImageUnreadable : DomainError(
        code = "ERR_IMAGE_UNREADABLE",
        severity = Severity.WARNING,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Io(IoCauseCode.DECODE_FAILED)
    }

    /** There is no room to save the changes; everything stays as it was (`TRG-META-01`, US-031 Scenario 10). */
    data object StorageFull : DomainError(
        code = "ERR_STORAGE_FULL",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Io(IoCauseCode.WRITE_FAILED)
    }

    /**
     * The current track keeps its file open, so its tags and its artwork cannot be written (`TRG-META-01`, US-031
     * Scenario 8).
     */
    data object TrackInUse : DomainError(
        code = "ERR_TRACK_IN_USE",
        severity = Severity.WARNING,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /** The library is being scanned, so nothing can be edited (`TRG-META-01`, US-031 Scenario 12). */
    data object ScanInProgress : DomainError(
        code = "ERR_SCAN_IN_PROGRESS",
        severity = Severity.WARNING,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }

    /** The name of a playlist is blank (`TRG-PLST-01`, US-032 Scenario 3). */
    data object ValidationBlankName : DomainError(
        code = "ERR_VALIDATION_BLANK_NAME",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Field(name = "name", constraint = "not_blank")
    }

    /** The local storage failed for a reason with no code of its own (`TRG-PLST-01`, US-032 Scenario 8). */
    data object StorageIo : DomainError(
        code = "ERR_STORAGE_IO",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Io(IoCauseCode.UNKNOWN_LOCAL)
    }

    /** The file was deleted, but its track is still in the library (`TRG-FILE-01`, US-038 Scenario 11). */
    data object CatalogNotUpdated : DomainError(
        code = "ERR_CATALOG_NOT_UPDATED",
        severity = Severity.ERROR,
        recoverable = true,
    ) {
        override val details: ErrorDetails = ErrorDetails.Io(IoCauseCode.WRITE_FAILED)
    }

    /** The engine has no queue loaded, so there is nothing to add a track to (`TRG-QUEUE-01`, US-020 Scenario 9). */
    data object NoActiveSession : DomainError(
        code = "ERR_NO_ACTIVE_SESSION",
        severity = Severity.INFO,
        recoverable = true,
    ) {
        override val details: ErrorDetails? = null
    }
}

/** Determines the notification channel of a failure (interfaces_contract §3.1). */
enum class Severity {
    INFO,
    WARNING,
    ERROR,
}

/** Typed, bounded failure context. Never carries network or telemetry identifiers ([RNF-06]). */
sealed interface ErrorDetails {
    data class Entity(val kind: String, val id: Long) : ErrorDetails

    data class Field(val name: String, val constraint: String) : ErrorDetails

    data class Io(val cause: IoCauseCode) : ErrorDetails

    data class Cause(val error: DomainError) : ErrorDetails
}

/** Bounded local I/O cause code (never a remote stacktrace, §3.1). */
enum class IoCauseCode {
    NOT_FOUND,
    ACCESS_DENIED,
    WRITE_FAILED,
    DECODE_FAILED,
    UNKNOWN_LOCAL,
}
