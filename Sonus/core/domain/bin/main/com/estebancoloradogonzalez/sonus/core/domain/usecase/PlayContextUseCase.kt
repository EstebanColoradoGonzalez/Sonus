package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.PlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.port.QueueSourceResolver
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import javax.inject.Inject
import kotlin.random.Random

/**
 * Builds the Playback Queue from a context and starts playback (`TRG-PLAY-01`, [RF-07]/[RF-08]).
 * 1:1 with the trigger (blueprint §3). Pure orchestration over the ports — all I/O lives in their
 * `:core:data`/`:service:playback` implementations, so this is fully unit-testable.
 *
 * Contract enforced (US-013 Slice A):
 * - No `AVAILABLE` track in the context ⇒ `Failure(EmptyPlayableQueue)`; the engine never prepares
 *   and the previous session is untouched (Escenario 9).
 * - The queue keeps **every** resolved track with a contiguous double order; `playbackPosition`
 *   equals `originalPosition` (`[F-3]`/`[F-8]`). The engine shuffles it when loading it, because it holds
 *   the most recent mode (US-019).
 * - The start pointer is `startTrackId` (or the first track); if that position is not `AVAILABLE`,
 *   it advances to the next `AVAILABLE` one, wrapping if needed (Escenario 10 / [RF-09]).
 * - Shuffled from the start and without a start track, it is a random `AVAILABLE` one (US-019 Scenario 4).
 * - A `PODCAST` start track resumes from its `PlaybackProgress` marker; otherwise from 0 ms
 *   (Escenario 6). The point of the `PODCAST` that is left is saved before reading it, since both may be the same one
 *   (US-024 RN-03/RN-04).
 * - Queue + pointer are persisted in a single transaction, replacing any prior queue (Scenario 7) and turning
 *   repetition off (US-041 RN-09).
 */
class PlayContextUseCase
    @Inject
    constructor(
        private val queueSourceResolver: QueueSourceResolver,
        private val sessionRepository: SessionRepository,
        private val playbackController: PlaybackController,
        private val random: Random,
    ) {
        suspend operator fun invoke(command: PlayerCommand.PlayContext): OperationResult<Unit> {
            val resolved = queueSourceResolver.resolve(command.source)
            if (resolved.none { it.availability == TrackAvailability.AVAILABLE }) {
                return OperationResult.Failure(DomainError.EmptyPlayableQueue)
            }

            val entries =
                resolved.mapIndexed { index, track ->
                    QueueEntry(
                        trackId = track.trackId,
                        originalPosition = index,
                        playbackPosition = index,
                    )
                }

            val startIndex =
                if (command.startShuffled && command.startTrackId == null) {
                    resolved.indices.filter { resolved[it].isPlayable() }.random(random)
                } else {
                    resolveStartIndex(resolved, command.startTrackId)
                }
            val startTrack = resolved[startIndex]
            playbackController.saveListeningPoint()
            val startPositionMs =
                if (startTrack.contentType == ContentType.PODCAST) {
                    sessionRepository.resumePositionMsFor(startTrack.trackId)
                } else {
                    0L
                }

            sessionRepository.replaceActiveQueue(
                entries = entries,
                startPlaybackPosition = startIndex,
                startPositionMs = startPositionMs,
            )
            playbackController.prepareAndPlay(command.startShuffled)
            return OperationResult.Success(Unit)
        }

        /**
         * First `AVAILABLE` position at or after the requested one, wrapping to the start if the tail
         * has none (Escenario 10). The caller guarantees at least one `AVAILABLE` track exists.
         */
        private fun resolveStartIndex(
            resolved: List<ResolvedTrack>,
            startTrackId: Long?,
        ): Int {
            val requested =
                startTrackId
                    ?.let { id -> resolved.indexOfFirst { it.trackId == id } }
                    ?.takeIf { it >= 0 }
                    ?: 0
            val forward = (requested until resolved.size).firstOrNull { resolved[it].isPlayable() }
            return forward ?: (0 until requested).first { resolved[it].isPlayable() }
        }

        private fun ResolvedTrack.isPlayable(): Boolean = availability == TrackAvailability.AVAILABLE
    }
