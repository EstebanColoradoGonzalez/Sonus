package com.estebancoloradogonzalez.sonus.core.domain.model

/** Where a track is added to the active queue (`TRG-QUEUE-01`). */
enum class EnqueueMode {
    /** Right after the current track, before the ones added earlier the same way (US-020 RN-02). */
    PLAY_NEXT,

    /** After every other track. */
    APPEND,
}
