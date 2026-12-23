package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode

/** In-memory [SkipEngine]. [onCued] lets the test answer whether each cued track can be played. */
class FakeSkipEngine(
    override var itemCount: Int,
) : SkipEngine {
    override var currentIndex: Int = 0
    override var currentPositionMs: Long = 0
    override var durationMs: Long = 3_600_000
    override var isReady: Boolean = true
    override var isSeekable: Boolean = true
    override var repeatMode: RepeatMode = RepeatMode.OFF
    override var shuffledOrder: QueueOrder? = null
    override var endsWithCurrent: Boolean = false
    override val isPlayRequested: Boolean
        get() = isPlaying
    var isSilent: Boolean = false
    var isPlaying: Boolean = true

    /** Tracks that fail when prepared, unknown to the catalog. */
    var damaged: Set<Int> = emptySet()

    /** Nothing is loaded but the queue, as after a stop. */
    var isIdle: Boolean = false
        private set
    var onCued: (Int) -> Unit = {}

    /** Every start with sound, as `index to positionMs`. */
    var started: List<Pair<Int, Long>> = emptyList()
        private set
    var cued: List<Int> = emptyList()
        private set

    /** `uri` of every track added. */
    var inserted: List<String> = emptyList()
        private set

    /** How many times a track was moved. */
    var moveCount: Int = 0
        private set

    /** Every position moved to within a track. */
    var sought: List<Long> = emptyList()
        private set

    override fun silence() {
        isSilent = true
    }

    override fun restoreSound() {
        isSilent = false
    }

    override fun seekTo(positionMs: Long) {
        currentPositionMs = positionMs
        sought += positionMs
    }

    override fun insert(
        insertion: QueueInsertion,
        uri: String,
    ) {
        itemCount++
        currentIndex = insertion.relocate(currentIndex)
        damaged = damaged.map(insertion::relocate).toSet()
        shuffledOrder = shuffledOrder?.let { insertion.order }
        inserted += uri
    }

    override fun remove(removal: QueueRemoval) {
        check(isIdle || removal.index != currentIndex) { "The engine would choose another track by itself" }
        itemCount--
        currentIndex = removal.relocate(currentIndex) ?: currentIndex
        damaged = damaged.mapNotNull(removal::relocate).toSet()
        shuffledOrder = shuffledOrder?.let { removal.order }
    }

    override fun move(move: QueueMove) {
        moveCount++
        currentIndex = move.relocate(currentIndex)
        damaged = damaged.map(move::relocate).toSet()
        shuffledOrder = shuffledOrder?.let { move.order }
    }

    override fun clear() {
        stop()
        endsWithCurrent = false
        itemCount = 0
        currentIndex = 0
        currentPositionMs = 0
    }

    override fun cue(index: Int) {
        moveTo(index, positionMs = 0)
        cued += index
        onCued(index)
    }

    override fun play() {
        isPlaying = true
    }

    override fun start(
        index: Int,
        positionMs: Long,
        play: Boolean,
    ) {
        moveTo(index, positionMs)
        isSilent = false
        isPlaying = play
        started += index to positionMs
    }

    override fun stop() {
        isIdle = true
        isReady = false
        isSilent = false
        isPlaying = false
    }

    override fun finish(
        index: Int,
        isPrepared: Boolean,
    ) {
        moveTo(index, positionMs = 0)
        isIdle = !isPrepared
        isSilent = false
        isPlaying = false
    }

    private fun moveTo(
        index: Int,
        positionMs: Long,
    ) {
        isIdle = false
        currentIndex = index
        currentPositionMs = positionMs
    }
}
