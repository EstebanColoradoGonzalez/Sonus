package com.estebancoloradogonzalez.sonus.core.domain.port

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Lets only one scan or one edit work on the files and the catalog at a time (US-031 RN-10). Not reentrant. */
@Singleton
class LibraryWriteLock
    @Inject
    constructor() {
        private val mutex = Mutex()

        /** Runs [block] in its turn. */
        suspend fun <T> whenFree(block: suspend () -> T): T = mutex.withLock { block() }

        /** Runs [block] right away, or returns `null` when something else is working. */
        suspend fun <T : Any> ifFree(block: suspend () -> T): T? {
            if (!mutex.tryLock()) {
                return null
            }
            return try {
                block()
            } finally {
                mutex.unlock()
            }
        }
    }
