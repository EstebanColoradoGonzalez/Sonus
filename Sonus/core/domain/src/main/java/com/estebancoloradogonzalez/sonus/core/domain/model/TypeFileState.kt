package com.estebancoloradogonzalez.sonus.core.domain.model

/** Whether the file of a track already keeps the type that the library has (US-046 Scenario 7). */
enum class TypeFileState {
    /** There is nothing left to write, also when the format has no place for the type. */
    UP_TO_DATE,

    /** It will be written as soon as it can be. */
    PENDING,

    /** It cannot be written until the Listener adds the folder again. */
    NO_PERMISSION,
}
