package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

/**
 * One-shot events of the library screen (channel C2, ephemeral). Travel through a `Channel`, never in
 * `UiState`, so they are not re-emitted on recomposition (coding-standards §4.2). US-013 Slice A: the
 * successful tap-to-play navigates to the full player; an empty playable context surfaces a
 * non-blocking notice (`ERR_EMPTY_PLAYABLE_QUEUE`, Escenario 9).
 */
sealed interface LibraryUiEvent {
    data object NavigateToPlayer : LibraryUiEvent

    data object PlaybackUnavailable : LibraryUiEvent
}
