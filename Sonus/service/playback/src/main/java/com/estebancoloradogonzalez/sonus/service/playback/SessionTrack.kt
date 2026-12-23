package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus

/**
 * What the surfaces of the system show about the current track (US-025 RN-03), as the full player does. [uri] is its
 * file, or `null` when it is no longer in the library.
 */
internal data class SessionTrack(
    val title: String,
    val artistName: String,
    val uri: String?,
)

/** Track to show for this state, or `null` without a session. The labels are only shown, never saved (Invariant 4). */
internal fun NowPlayingState.toSessionTrack(
    noTitle: String,
    noArtist: String,
): SessionTrack? {
    if (status == PlaybackStatus.IDLE) {
        return null
    }
    return SessionTrack(
        title = currentTrack?.title.orEmpty().ifBlank { noTitle },
        artistName = currentTrack?.artistName.orEmpty().ifBlank { noArtist },
        uri = currentTrack?.uri,
    )
}
