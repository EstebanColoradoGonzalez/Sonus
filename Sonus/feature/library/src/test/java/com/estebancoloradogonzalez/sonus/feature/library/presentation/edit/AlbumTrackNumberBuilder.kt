package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber

/** Test Data Builder of [AlbumTrackNumber] (coding-standards §5.3). */
class AlbumTrackNumberBuilder {
    private var trackId = 1L
    private var number: Int? = 1
    private var title: String? = "In the Flesh?"

    fun withTrackId(trackId: Long) = apply { this.trackId = trackId }

    fun withNumber(number: Int?) = apply { this.number = number }

    fun withTitle(title: String?) = apply { this.title = title }

    fun build() = AlbumTrackNumber(trackId, number, title)
}
