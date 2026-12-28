package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Semantic nature of a [Track] (domain_and_state_model §4). Persisted by stable name, never by ordinal. Every track
 * starts as [UNKNOWN]: it is never inferred (Invariant 4). Only the Listener changes it, or the file when Sonus wrote
 * it there before (US-046 RN-03). Until then the track is in no genre, artist or album list (US-041 RN-02).
 */
enum class ContentType {
    MUSIC,
    PODCAST,
    UNKNOWN,
}
