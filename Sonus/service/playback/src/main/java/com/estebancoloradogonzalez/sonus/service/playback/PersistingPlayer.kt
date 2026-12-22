package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * [ForwardingPlayer] that persists the exact cut whenever the engine is paused (`TRG-PLAY-02`, §5.1).
 * The [androidx.media3.session.MediaSession] is built on this wrapper, so a pause reaching the player
 * from **any** surface — the Full Player toggle relayed by [SonusPlayer] (C1) or a
 * notification/lockscreen media button routed by the session (C3) — funnels through the same
 * [PauseStatePersister]. Resuming (`play`) is a transient transition and is **not** persisted
 * ([RNF-05]); it just delegates.
 *
 * The persistence is fired on [scope] after delegating, reading the cut position/index up front so the
 * value is the exact moment of the pause. A pause while already paused is skipped (idempotent —
 * coalescence, contract §4.1).
 */
class PersistingPlayer(
    delegate: Player,
    private val persister: PauseStatePersister,
    private val scope: CoroutineScope,
) : ForwardingPlayer(delegate) {
    override fun pause() {
        val wasActive = playWhenReady
        val positionMs = currentPosition
        val currentIndex = currentMediaItemIndex
        super.pause()
        if (wasActive) {
            scope.launch { persister.persist(positionMs = positionMs, currentIndex = currentIndex) }
        }
    }
}
