package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-wide holder of the real-time [NowPlayingState] (`TRG-OBS-01`). The [PlaybackService] writes
 * it as the engine transitions; `PlaybackControllerImpl` exposes it to presentation. A single owner of
 * the runtime state (coding-standards §4.2): the durable state lives in Room, this is the in-memory
 * projection.
 */
@Singleton
class NowPlayingBus
    @Inject
    constructor() {
        private val _state = MutableStateFlow(NowPlayingState.IDLE)
        val state: StateFlow<NowPlayingState> = _state.asStateFlow()

        fun update(state: NowPlayingState) {
            _state.value = state
        }

        /** Whether there is a session is not known until the saved one is read (US-030 RN-09). */
        fun awaitRestoration() = _state.update { it.copy(isRestoring = true) }

        /** Nothing is going to be restored. */
        fun endRestoration() = _state.update { it.copy(isRestoring = false) }

        /** What the library says of the current track has changed. Ignored when it is already another one (US-040). */
        fun refreshTrack(track: TrackView) {
            _state.update { if (it.currentTrack?.id == track.id) it.copy(currentTrack = track) else it }
        }

        /** Advances the position of the current track, leaving the rest untouched. */
        fun updatePosition(positionMs: Long) {
            _state.update { it.copy(positionMs = positionMs) }
        }
    }
