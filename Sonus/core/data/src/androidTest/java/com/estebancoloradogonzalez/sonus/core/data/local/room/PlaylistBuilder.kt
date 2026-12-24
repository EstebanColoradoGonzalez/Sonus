package com.estebancoloradogonzalez.sonus.core.data.local.room

import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist

/** Test Data Builder for [Playlist]. */
class PlaylistBuilder {
    private var createdAtMs: Long = 1L

    fun withCreatedAtMs(createdAtMs: Long) = apply { this.createdAtMs = createdAtMs }

    fun build(): Playlist = Playlist(name = "Para correr", createdAtMs = createdAtMs, updatedAtMs = createdAtMs)
}
