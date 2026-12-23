package com.estebancoloradogonzalez.sonus.core.data.local.room

import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.QueueItem

/** Test Data Builder for [QueueItem]: the first track of the queue by default. */
class QueueItemBuilder {
    private var trackId: Long = 1
    private var position: Int = 0

    fun withTrackId(trackId: Long) = apply { this.trackId = trackId }

    /** Same place in both orders, as a queue is built. */
    fun withPosition(position: Int) = apply { this.position = position }

    fun build(): QueueItem = QueueItem(trackId = trackId, originalPosition = position, playbackPosition = position)
}
