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

    /**
     * The track at [index] takes over like after the natural end of the previous one: a `PODCAST` starts at its
     * listening point (US-024 RN-02).
     */
    data class EnterTrack(override val index: Int) : Playable

    /** The queue is exhausted; the session stays stopped at the start of [lastPlayableIndex]. */
    data class EndQueue(val lastPlayableIndex: Int) : Settled
}

/**
 * Applies [skips] one by one, in order, from [origin] (US-015 RN-02 to RN-05, US-018 Scenarios 3 to 6). Pure
 * policy: the engine only checks tracks and applies the result.
 *
 * - Unplayable tracks are passed over in the direction of the movement and do not consume a skip.
 * - The restart threshold is evaluated only for the first skip of the burst.
 * - Moving forward past the end exhausts the queue; moving back past the beginning restarts the track. With
 *   [RepeatMode.ALL] the queue is a circle instead, and moving restarts the track when it is the only playable one.
 * - [RepeatMode.ONE] does not affect skips: it only repeats a track that ends.
 * - Moving back from an ended queue restarts the track it ended at. If it can no longer be played, the closest
 *   one before it does, or else the last playable one (US-019 Scenario 9).
 * - Moving forward from an ended queue goes on after the track it ended at if it [SkipOrigin.canContinue]
 *   (US-020 RN-06). When nothing can be played there, or otherwise, only [RepeatMode.ALL] leaves it.
 *
 * Movements follow [order]. [playability] holds one entry per queue position: `true`/`false` when known, `null`
 * when the track has not been checked yet. The caller checks the requested track and resolves again.
 */
fun resolveSkips(
    origin: SkipOrigin,
    skips: List<SkipDirection>,
    playability: List<Boolean?>,
    repeatMode: RepeatMode = RepeatMode.OFF,
    order: QueueOrder = QueueOrder.sequential(playability.size),
): SkipResolution {
    val search = QueueSearch(playability, order, repeatMode)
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
                    SkipDirection.NEXT -> search.leaveEndedQueue(current, origin.canContinue)
                    SkipDirection.PREVIOUS -> search.restartEndedQueue(current.lastPlayableIndex)
                }
            is SkipResolution.PlayTrack ->
                when (direction) {
                    SkipDirection.NEXT -> search.moveForward(current.index)
                    SkipDirection.PREVIOUS ->
                        if (restarts) {
                            search.restartAtOrBefore(current.index)
                        } else {
                            search.moveBack(current.index)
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
 * takes over, or the queue ends. Stopped at its end, [RepeatMode.ONE] repeats it (US-018 RN-08). [playability],
 * [repeatMode] and [order] work as in [resolveSkips].
 */
fun resolveResume(
    index: Int,
    isAtEnd: Boolean,
    playability: List<Boolean?>,
    repeatMode: RepeatMode = RepeatMode.OFF,
    order: QueueOrder = QueueOrder.sequential(playability.size),
): SkipResolution {
    val endsTrack = isAtEnd && repeatMode != RepeatMode.ONE
    return when {
        endsTrack || playability[index] == false ->
            QueueSearch(playability, order, repeatMode).moveForward(index) { SkipResolution.EnterTrack(it) }
        playability[index] == null -> SkipResolution.NeedsCheck(index)
        isAtEnd -> SkipResolution.EnterTrack(index)
        else -> SkipResolution.ContinueTrack(index)
    }
}

/**
 * Resolves which track takes the place of the current one, at [index], when it is removed from the queue (US-021
 * RN-05/RN-07): the first one that follows it or, with [RepeatMode.ALL], from the beginning. Without any, the queue
 * ends at the closest playable one before it, or else at the closest one that remains, looking back first. Only what
 * the catalog already knows counts: a track whose [playability] is `null` is taken as playable. [order] must hold
 * another track besides [index]; the ones that are no longer in the library must be left out of it.
 */
fun resolveSuccessor(
    index: Int,
    playability: List<Boolean?>,
    repeatMode: RepeatMode,
    order: QueueOrder,
): SkipResolution.Settled {
    val before = order.before(index)
    val after = order.after(index)
    val following = if (repeatMode == RepeatMode.ALL) after + before.reversed() else after
    val successor = following.firstOrNull { playability[it] != false }
    return if (successor != null) {
        SkipResolution.PlayTrack(successor, fromStart = false)
    } else {
        SkipResolution.EndQueue(before.firstOrNull { playability[it] != false } ?: order.closestTo(index))
    }
}

/**
 * Resolves the entry of the track at [index], which takes the place of a removed one (US-021 RN-05). If it cannot be
 * played the next one is tried. When none can, the queue ends at the closest playable one before it, or at [fallback].
 * [playability], [repeatMode] and [order] work as in [resolveSkips].
 */
fun resolveEntry(
    index: Int,
    fallback: Int,
    playability: List<Boolean?>,
    repeatMode: RepeatMode,
    order: QueueOrder,
): SkipResolution =
    when (playability[index]) {
        true -> SkipResolution.PlayTrack(index, fromStart = false)
        null -> SkipResolution.NeedsCheck(index)
        false -> {
            val next =
                QueueSearch(playability, order, repeatMode)
                    .moveForward(index) { SkipResolution.PlayTrack(it, fromStart = false) }
            val hasNone = next is SkipResolution.EndQueue && playability[next.lastPlayableIndex] == false
            if (hasNone) SkipResolution.EndQueue(fallback) else next
        }
    }

/**
 * Searches the queue in the order it plays. [playability] is indexed by queue position; [order] tells which ones
 * come before and after each other.
 */
private class QueueSearch(
    private val playability: List<Boolean?>,
    private val order: QueueOrder,
    private val repeatMode: RepeatMode,
) {
    /** What follows the end when it [canContinue]; then, only if the whole queue repeats, its first playable track. */
    fun leaveEndedQueue(
        ended: SkipResolution.EndQueue,
        canContinue: Boolean,
    ): SkipResolution {
        val following = if (canContinue) order.after(ended.lastPlayableIndex) else emptyList()
        return firstPlayable(
            candidates = following + wrapped(order.positions),
            onFound = { SkipResolution.PlayTrack(it, fromStart = it == ended.lastPlayableIndex) },
            onNone = { ended },
        )
    }

    fun moveForward(
        from: Int,
        onFound: (Int) -> SkipResolution = { SkipResolution.PlayTrack(it, fromStart = it == from) },
    ): SkipResolution =
        firstPlayable(
            candidates = order.after(from) + wrapped(order.before(from).reversed() + from),
            onFound = onFound,
            onNone = {
                firstPlayable(
                    candidates = listOf(from) + order.before(from),
                    onFound = { SkipResolution.EndQueue(it) },
                    onNone = { SkipResolution.EndQueue(from) },
                )
            },
        )

    fun moveBack(from: Int): SkipResolution =
        firstPlayable(
            candidates = order.before(from) + wrapped(order.after(from).reversed() + from),
            onFound = { SkipResolution.PlayTrack(it, fromStart = it == from) },
            onNone = { restartAtOrBefore(from) },
        )

    fun restartAtOrBefore(from: Int): SkipResolution =
        restart(listOf(from) + order.before(from) + wrapped(order.after(from).reversed()), from)

    /** Whatever the repeat mode, an ended queue goes on through its end when nothing is left before [from]. */
    fun restartEndedQueue(from: Int): SkipResolution =
        restart(listOf(from) + order.before(from) + order.after(from).reversed(), from)

    private fun restart(
        candidates: List<Int>,
        from: Int,
    ): SkipResolution =
        firstPlayable(
            candidates = candidates,
            onFound = { SkipResolution.PlayTrack(it, fromStart = true) },
            onNone = { SkipResolution.EndQueue(from) },
        )

    /** Positions on the other side of the edge, reachable only when the whole queue repeats. */
    private fun wrapped(positions: List<Int>): List<Int> = if (repeatMode == RepeatMode.ALL) positions else emptyList()

    /** First candidate not known to be unplayable; asks for a check when its playability is unknown. */
    private fun firstPlayable(
        candidates: List<Int>,
        onFound: (Int) -> SkipResolution,
        onNone: () -> SkipResolution,
    ): SkipResolution {
        val index = candidates.firstOrNull { playability[it] != false }
        return when {
            index == null -> onNone()
            playability[index] == true -> onFound(index)
            else -> SkipResolution.NeedsCheck(index)
        }
    }
}
