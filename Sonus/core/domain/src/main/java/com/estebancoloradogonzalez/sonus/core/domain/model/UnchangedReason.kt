package com.estebancoloradogonzalez.sonus.core.domain.model

/** Why a track of an album keeps the artwork it had (US-043 Scenario 6). */
enum class UnchangedReason {
    IN_PLAYER,
    UNPLAYABLE,
    FORMAT_NOT_EDITABLE,
    NO_PERMISSION,
    STORAGE_FULL,
    GONE,
    NOT_SAVED,

    /** The Listener stopped before its turn (Scenario 7). */
    NOT_REACHED,
}
