package com.estebancoloradogonzalez.sonus.core.domain.model

/** Beyond this position "previous" restarts the current track instead of going back (US-015 RN-02). */
const val PREVIOUS_RESTART_THRESHOLD_MS: Long = 3_000L

/** Outcome of applying a burst of skips to the queue (see [resolveSkips]) or of resuming it (see [resolveResume]). */
sealed interface SkipResolution {
    /** The outcome depends on whether the track at [index] can be played, which is still unknown. */
    data class NeedsCheck(val index: Int) : SkipResolution

    /** The burst has a definitive destination. */
    sealed interface Settled : SkipResolution

    /** The destination is a track, at queue position [index]. */
    sealed interface Playable : Settled {
        val index: Int
    }

    /**
     * Play the track at [index]. [fromStart] is `true` when it is restarted, so a `PODCAST` ignores its
     * listening point; otherwise the track was reached by moving and a `PODCAST` resumes from it.
     */
    data class PlayTrack(
        override val index: Int,
        val fromStart: Boolean,
    ) : Playable

    /** Continue the stopped track at [index] from the point where it was stopped. */
    data class ContinueTrack(override val index: Int) : Playable

    /** The track at [index] takes over from the beginning, like after the natural end of the previous one. */
    data class EnterTrack(override val index: Int) : Playable

    /** The queue is exhausted; the session stays stopped at the start of [lastPlayableIndex]. */
    data class EndQueue(val lastPlayableIndex: Int) : Settled
}

/**
 * Applies [skips] one by one, in order, from [origin] (US-015 RN-02 to RN-05, repeat off). Pure policy:
 * the engine only checks tracks and applies the result.
 *
 * - Unplayable tracks are passed over in the direction of the movement and do not consume a skip.
 * - The restart threshold is evaluated only for the first skip of the burst.
 * - Moving forward past the end exhausts the queue; moving back past the beginning restarts the track.
 *
 * [playability] holds one entry per queue position: `true`/`false` when known, `null` when the track has
 * not been checked yet. The caller checks the requested track and resolves again.
 */
fun resolveSkips(
    origin: SkipOrigin,
    skips: List<SkipDirection>,
    playability: List<Boolean?>,
): SkipResolution {
    val start: SkipResolution =
        if (origin.isQueueEnded) {
            SkipResolution.EndQueue(origin.index)
        } else {
            SkipResolution.PlayTrack(origin.index, fromStart = false)
        }
    return skips.foldIndexed(start) { position, current, direction ->
        val restarts = position == 0 && origin.positionMs > PREVIOUS_RESTART_THRESHOLD_MS
        when (current) {
            is SkipResolution.NeedsCheck -> current
            is SkipResolution.EndQueue ->
                when (direction) {
                    SkipDirection.NEXT -> current
                    SkipDirection.PREVIOUS -> playability.restartAtOrBefore(current.lastPlayableIndex)
                }
            is SkipResolution.PlayTrack ->
                when (direction) {
                    SkipDirection.NEXT -> playability.moveForward(current.index)
                    SkipDirection.PREVIOUS ->
                        if (restarts) {
                            playability.restartAtOrBefore(current.index)
                        } else {
                            playability.moveBack(current.index)
                        }
                }
            // Not reachable: they only come from resuming.
            is SkipResolution.ContinueTrack, is SkipResolution.EnterTrack -> current
        }
    }
}

/**
 * Resolves resuming a session stopped at queue position [index] (US-017 RN-04/RN-05). The same track
 * continues unless it was stopped at its very end or can no longer be played: then the next playable track
 * takes over, or the queue ends. [playability] works as in [resolveSkips].
 */
fun resolveResume(
    index: Int,
    isAtEnd: Boolean,
    playability: List<Boolean?>,
): SkipResolution =
    when {
        isAtEnd || playability[index] == false -> playability.moveForward(index) { SkipResolution.EnterTrack(it) }
        playability[index] == true -> SkipResolution.ContinueTrack(index)
        else -> SkipResolution.NeedsCheck(index)
    }

private fun List<Boolean?>.moveForward(
    from: Int,
    onFound: (Int) -> SkipResolution = { SkipResolution.PlayTrack(it, fromStart = false) },
): SkipResolution =
    firstPlayable(
        candidates = from + 1..lastIndex,
        onFound = onFound,
        onNone = {
            firstPlayable(
                candidates = from downTo 0,
                onFound = { SkipResolution.EndQueue(it) },
                onNone = { SkipResolution.EndQueue(from) },
            )
        },
    )

private fun List<Boolean?>.moveBack(from: Int): SkipResolution =
    firstPlayable(
        candidates = from - 1 downTo 0,
        onFound = { SkipResolution.PlayTrack(it, fromStart = false) },
        onNone = { restartAtOrBefore(from) },
    )

private fun List<Boolean?>.restartAtOrBefore(from: Int): SkipResolution =
    firstPlayable(
        candidates = from downTo 0,
        onFound = { SkipResolution.PlayTrack(it, fromStart = true) },
        onNone = { SkipResolution.EndQueue(from) },
    )

/** First candidate not known to be unplayable; asks for a check when its playability is unknown. */
private fun List<Boolean?>.firstPlayable(
    candidates: IntProgression,
    onFound: (Int) -> SkipResolution,
    onNone: () -> SkipResolution,
): SkipResolution {
    val index = candidates.firstOrNull { this[it] != false }
    return when {
        index == null -> onNone()
        this[index] == true -> onFound(index)
        else -> SkipResolution.NeedsCheck(index)
    }
}
