package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueOrder
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode

/**
 * What the coordinators of tracks, seeks, stops, repetition and shuffle need from the audio engine. Keeps their
 * orchestration independent from Media3 so it can be verified on the JVM (coding-standards §5.3). Main thread only.
 *
 * The engine holds the queue in its original order, and every index refers to it whatever [order] it plays in.
 */
@Suppress("TooManyFunctions") // One function per operation of the engine.
interface SkipEngine {
    val currentIndex: Int

    val currentPositionMs: Long

    val itemCount: Int

    /** Duration of the current track, or `0` when unknown. */
    val durationMs: Long

    /** The current track is prepared and can be played. */
    val isReady: Boolean

    /** The current file allows moving within it. */
    val isSeekable: Boolean

    /** Playing, or about to as soon as the engine can. */
    val isPlayRequested: Boolean

    /**
     * Playing is requested, but the system keeps it silent until another app finishes (US-027). Meanwhile neither
     * [play] nor [start] claims the audio back; [pause] first to do it.
     */
    val isInterrupted: Boolean

    /**
     * What follows the end of a track. The engine applies it on its own, without a gap; changing it neither
     * plays, pauses nor moves.
     */
    var repeatMode: RepeatMode

    /**
     * Random order the whole queue plays in, or `null` when shuffle is off. The engine follows it on its own,
     * without a gap; changing it neither plays, pauses nor moves.
     */
    var shuffledOrder: QueueOrder?

    /**
     * The engine stops at the end of the current track instead of going on by itself, because nothing follows it
     * (US-021 RN-11) or what follows does not start from the beginning (US-024 RN-02).
     */
    var endsWithCurrent: Boolean

    /** Order the queue plays in. */
    val order: QueueOrder
        get() = shuffledOrder ?: QueueOrder.sequential(itemCount)

    /** Takes the tracks at [uris] as its queue, at the start of the one at [index], without opening any file. */
    fun load(
        uris: List<String>,
        index: Int,
    )

    /** Stops emitting sound without pausing, so the service keeps its foreground state. */
    fun silence()

    /** Undoes [silence]. */
    fun restoreSound()

    /** Moves to [positionMs] within the current track, without playing or pausing. */
    fun seekTo(positionMs: Long)

    /**
     * Adds the track at [uri] to the queue as [insertion] says, without playing, pausing or moving. The current track
     * keeps being the same one, even if its index changes.
     */
    fun insert(
        insertion: QueueInsertion,
        uri: String,
    )

    /**
     * Takes a track out of the queue as [removal] says, without playing, pausing or moving. It must not be the current
     * one, unless the engine is stopped.
     */
    fun remove(removal: QueueRemoval)

    /**
     * Takes a track to another place of the queue as [move] says, without playing, pausing or seeking. The current
     * track keeps being the same one, even if its index changes.
     */
    fun move(move: QueueMove)

    /**
     * Forgets what was read ahead of the track at [index], whose file at [uri] is changing, without playing, pausing or
     * moving. It must not be the current one.
     */
    fun reload(
        index: Int,
        uri: String,
    )

    /** Moves to [index] and prepares it; whether it can be played is reported later as an engine event. */
    fun cue(index: Int)

    /** Plays from where it is, without changing whether it is silenced. */
    fun play()

    /** Stays where it is, without playing and without changing whether it is silenced. */
    fun pause()

    /**
     * Stops holding the audio of the device once paused, which [pause] alone does not do. The volume is full again if
     * another app had lowered it (US-028 RN-07). Neither the track nor its position change.
     */
    fun releaseAudio()

    /**
     * Moves to [index] at [positionMs] with sound on, playing or paused according to [play]. The system may not let it
     * play: then [isPlayRequested] is `false` right after.
     */
    fun start(
        index: Int,
        positionMs: Long,
        play: Boolean,
    )

    /**
     * Stops with sound restored, releasing the audio output and everything loaded but the queue. The engine
     * stays idle until it is moved to a track.
     */
    fun stop()

    /**
     * Stops playback with sound restored, leaving the engine at the start of [index]. Unless [isPrepared], it stays
     * idle there, without opening the file.
     */
    fun finish(
        index: Int,
        isPrepared: Boolean = true,
    )

    /** Stops with sound restored and drops the whole queue. The repeat mode and shuffle stay as they are. */
    fun clear()
}
