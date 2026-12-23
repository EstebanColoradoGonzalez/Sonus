package com.estebancoloradogonzalez.sonus.service.playback

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tells the screens that the system did not let an order of theirs sound (US-027 RN-07). An event and not a state: it
 * is lost when no screen is visible, so it never appears later.
 */
@Singleton
class RejectedOrderBus
    @Inject
    constructor() {
        private val _orders = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val orders: Flow<Unit> = _orders.asSharedFlow()

        fun report() {
            _orders.tryEmit(Unit)
        }
    }
