package com.estebancoloradogonzalez.sonus.service.playback

/** One position of the engine queue. [queueItemId] is its persisted `QueueItem`, or `null` until it is saved. */
class LoadedEntry(
    var queueItemId: Long?,
)
