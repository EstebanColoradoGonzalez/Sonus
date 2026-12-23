package com.estebancoloradogonzalez.sonus.service.playback

/**
 * One position of the engine queue, holding [trackId]. [queueItemId] is its persisted `QueueItem`, or `null` until it
 * is saved.
 */
class LoadedEntry(
    val trackId: Long,
    var queueItemId: Long?,
)
