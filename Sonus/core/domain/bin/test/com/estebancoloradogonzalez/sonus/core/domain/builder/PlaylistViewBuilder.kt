package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView

/** Test Data Builder for [PlaylistView]. */
class PlaylistViewBuilder {
    private var id: Long = 1
    private var name: String = "Para correr"

    fun withId(id: Long) = apply { this.id = id }

    fun withName(name: String) = apply { this.name = name }

    fun build(): PlaylistView = PlaylistView(id, name)
}
