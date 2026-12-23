package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Brings back the outcome of each change of the queue (`TRG-QUEUE-01`, `TRG-QUEUE-02`). Orders reach [PlaybackService]
 * as intents, which keep their order but have no answer, so each one carries the id under which it is answered here.
 */
@Singleton
class QueueRequests
    @Inject
    constructor() {
        private val lastId = AtomicLong()
        private val pending = ConcurrentHashMap<Long, CompletableDeferred<OperationResult<Unit>>>()

        /** Sends an order through [send], which receives its id, and waits for its outcome. */
        suspend fun request(send: (Long) -> Unit): OperationResult<Unit> {
            val id = lastId.incrementAndGet()
            val outcome = CompletableDeferred<OperationResult<Unit>>()
            pending[id] = outcome
            return try {
                send(id)
                outcome.await()
            } finally {
                pending.remove(id)
            }
        }

        /** Answers the order [id]; ignored when nobody waits for it. */
        fun complete(
            id: Long,
            result: OperationResult<Unit>,
        ) {
            pending[id]?.complete(result)
        }

        /** The session is gone with the service: nothing will answer what is still pending. */
        fun abandonAll() = pending.keys.forEach { complete(it, OperationResult.Failure(DomainError.NoActiveSession)) }
    }
