package com.estebancoloradogonzalez.sonus.core.domain.model

/** What is known of the files that were left out of the library because they were not complete (US-044 RN-10). */
enum class WaitingFiles {
    /** There are none. */
    NONE,

    /** They are still changing, or it is soon to tell that they cannot be read. */
    WAITING,

    /** At least one can be read now. */
    READY,
}
