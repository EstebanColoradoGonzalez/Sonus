package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView

/** Test Data Builder for [PlaylistView]. */
class PlaylistViewBuilder {
    private var id: Long = 50
    private var name: String = "Soledad"
    private var trackCount: Int = 0

    fun withId(id: Long) = apply { this.id = id }

    fun withName(name: String) = apply { this.name = name }

    fun withTrackCount(trackCount: Int) = apply { this.trackCount = trackCount }

    fun build(): PlaylistView = PlaylistView(id, name, trackCount)
}
