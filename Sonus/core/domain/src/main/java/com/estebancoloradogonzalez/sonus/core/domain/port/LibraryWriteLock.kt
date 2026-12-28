package com.estebancoloradogonzalez.sonus.core.domain.port

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lets only one scan or one edit work on the files and the catalog at a time (US-031 RN-10). What the Listener asks for
 * goes before the automatic update, which gives up its turn (US-044 RN-12). Not reentrant.
 */
@Singleton
class LibraryWriteLock
    @Inject
    constructor() {
        /** Held by what the Listener asked for, also while the automatic update leaves. */
        private val orders = Mutex()

        /** Held by whoever is working. */
        private val files = Mutex()

        private val isOrderPending = MutableStateFlow(false)

        /** Runs [block] in its turn. */
        suspend fun <T> whenFree(block: suspend () -> T): T = orders.withLock { beforeTheUpdate(block) }

        /** Runs [block], or returns `null` when something else that the Listener asked for is working. */
        suspend fun <T : Any> ifFree(block: suspend () -> T): T? {
            if (!orders.tryLock()) {
                return null
            }
            return try {
                beforeTheUpdate(block)
            } finally {
                orders.unlock()
            }
        }

        private suspend fun <T> beforeTheUpdate(block: suspend () -> T): T {
            isOrderPending.value = true
            return try {
                files.withLock { block() }
            } finally {
                isOrderPending.value = false
            }
        }

        /**
         * Runs [block] when nothing else is working, and cancels it as soon as the Listener asks for something. Returns
         * `null` when it was cancelled like that, so that it can be tried again.
         */
        @Suppress("SwallowedException") // Giving up its turn is a value here.
        suspend fun <T : Any> yielding(block: suspend () -> T): T? {
            isOrderPending.first { !it }
            return files.withLock {
                coroutineScope {
                    val work = async { block() }
                    val watch =
                        launch {
                            isOrderPending.first { it }
                            work.cancel()
                        }
                    try {
                        work.await()
                    } catch (error: CancellationException) {
                        // Whoever asked for the update may have been cancelled instead.
                        ensureActive()
                        null
                    } finally {
                        watch.cancel()
                    }
                }
            }
        }
    }
