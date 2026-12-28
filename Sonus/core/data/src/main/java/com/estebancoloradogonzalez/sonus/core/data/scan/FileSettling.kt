package com.estebancoloradogonzalez.sonus.core.data.scan

import com.estebancoloradogonzalez.sonus.core.data.local.saf.DiscoveredFile
import com.estebancoloradogonzalez.sonus.core.data.local.saf.FileStamp
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tells when a new or changed file is complete, so that one still being copied is not read (US-044 RN-10): neither its
 * size nor its date have changed for 3 seconds. One that cannot be read is given 30 seconds before believing it.
 *
 * Remembers the files that must wait, between one scan and the next.
 */
@Singleton
class FileSettling
    @Inject
    constructor(
        private val timeProvider: TimeProvider,
    ) {
        private val waiting = ConcurrentHashMap<String, Observation>()

        /** The files that were left out. */
        val waitingUris: Set<String> get() = waiting.keys.toSet()

        /** Whether [file] can be read now. An automatic update does not read again too soon one that it could not. */
        fun canRead(
            file: DiscoveredFile,
            isManual: Boolean,
        ): Boolean {
            val observation = observe(file.uri, file.stamp)
            return observation.isSettled() && (isManual || observation.isWorthReading())
        }

        /**
         * Whether what was read of [file] can be saved, being [after] what it is like once read, or `null` when it does
         * not answer. A file whose copy went on meanwhile is not complete.
         */
        fun accepts(
            file: DiscoveredFile,
            after: FileStamp?,
            isUnreadable: Boolean,
            isManual: Boolean,
        ): Boolean {
            val observation = observe(file.uri, file.stamp)
            val hasFailedLongEnough =
                observation.isWatchedFor(UNREADABLE_MS) || (isManual && !observation.stamp.isNewerThan(UNREADABLE_MS))
            return when {
                after == null -> {
                    forget(file.uri)
                    false
                }
                after != file.stamp -> {
                    observe(file.uri, after)
                    false
                }
                isUnreadable && !hasFailedLongEnough -> {
                    waiting[file.uri] = observation.copy(isUnreadable = true)
                    false
                }
                else -> {
                    forget(file.uri)
                    true
                }
            }
        }

        /** Whether the file at [uri], left out before, can be read now that it is like [stamp]. */
        fun isReady(
            uri: String,
            stamp: FileStamp,
        ): Boolean {
            val observation = observe(uri, stamp)
            return observation.isSettled() && observation.isWorthReading()
        }

        /** Only the files of [uris] are left to be read: no other one is waited for, or it would be so forever. */
        fun waitOnlyFor(uris: Set<String>) {
            waiting.keys.retainAll(uris)
        }

        fun forget(uri: String) {
            waiting.remove(uri)
        }

        private fun observe(
            uri: String,
            stamp: FileStamp,
        ): Observation {
            val previous = waiting[uri]
            val observation =
                previous?.takeIf { it.stamp == stamp }
                    ?: Observation(stamp, sinceMs = timeProvider.nowMs(), hasChanged = previous != null)
            waiting[uri] = observation
            return observation
        }

        /** The date of the file is enough, unless it was seen changing: some copies set it to that of the original. */
        private fun Observation.isSettled(): Boolean =
            !stamp.isNewerThan(SETTLED_MS) && (!hasChanged || isWatchedFor(SETTLED_MS))

        private fun Observation.isWorthReading(): Boolean = !isUnreadable || isWatchedFor(UNREADABLE_MS)

        private fun Observation.isWatchedFor(durationMs: Long): Boolean = timeProvider.nowMs() - sinceMs >= durationMs

        /** A date in the future says nothing. */
        private fun FileStamp.isNewerThan(ageMs: Long): Boolean = timeProvider.nowMs() - lastModifiedMs in 0 until ageMs

        /** The file is like [stamp] since [sinceMs], after being seen different when it [hasChanged]. */
        private data class Observation(
            val stamp: FileStamp,
            val sinceMs: Long,
            val hasChanged: Boolean,
            val isUnreadable: Boolean = false,
        )

        private companion object {
            const val SETTLED_MS = 3_000L
            const val UNREADABLE_MS = 30_000L
        }
    }
