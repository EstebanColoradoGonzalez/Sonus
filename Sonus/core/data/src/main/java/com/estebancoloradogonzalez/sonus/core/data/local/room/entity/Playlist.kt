package com.estebancoloradogonzalez.sonus.core.data.local.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room `@Entity` of a playlist (domain_and_state_model §2, US-032). [name] can be repeated: the identity is [id]. It
 * belongs to no source folder nor track: neither scanning nor removing a folder changes it, only its tracks
 * ([PlaylistTrackCrossRef]).
 */
@Entity(tableName = "playlist")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)
