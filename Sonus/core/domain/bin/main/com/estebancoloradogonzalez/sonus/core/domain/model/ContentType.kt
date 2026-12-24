package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * Semantic nature of a [Track] (domain_and_state_model §4). Persisted by stable name, never by
 * ordinal. Every track starts as [UNKNOWN]: it is never inferred (Invariant 4), and only the Listener
 * changes it (US-031 RN-11).
 */
enum class ContentType {
    MUSIC,
    PODCAST,
    UNKNOWN,
}
