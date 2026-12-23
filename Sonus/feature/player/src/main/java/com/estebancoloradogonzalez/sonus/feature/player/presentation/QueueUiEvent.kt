package com.estebancoloradogonzalez.sonus.feature.player.presentation

/** One-shot events of the queue screen. Never part of [QueueUiState] (coding-standards §4.2). */
sealed interface QueueUiEvent {
    /** A track was removed from the queue. */
    data object TrackRemoved : QueueUiEvent

    /** A track was moved with the actions of the screen reader, to the [place] of [total], counting from one. */
    data class TrackMoved(
        val place: Int,
        val total: Int,
    ) : QueueUiEvent
}
