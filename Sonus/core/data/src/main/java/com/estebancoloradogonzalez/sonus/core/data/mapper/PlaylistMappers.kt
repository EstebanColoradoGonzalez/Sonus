package com.estebancoloradogonzalez.sonus.core.data.mapper

import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView

/** Pure mapping functions between the Room `@Entity` and the domain model (blueprint §3). */

fun Playlist.toView(): PlaylistView = PlaylistView(id = id, name = name)
