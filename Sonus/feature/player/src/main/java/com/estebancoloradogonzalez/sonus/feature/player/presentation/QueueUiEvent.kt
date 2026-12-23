package com.estebancoloradogonzalez.sonus.feature.player.presentation

/** One-shot events of the queue screen. Never part of [QueueUiState] (coding-standards §4.2). */
sealed interface QueueUiEvent {
    /** A track was removed from the queue. */
    data object TrackRemoved : QueueUiEvent
}
