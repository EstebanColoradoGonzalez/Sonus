package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.model.UnchangedReason

/** Test Data Builder for [AlbumArtworkPlan]: four tracks to change, unless told otherwise. */
class AlbumArtworkPlanBuilder {
    private var entries = (1L..4L).map { AlbumArtworkEntry(it, "P$it", exclusion = null) }

    fun withExclusion(
        trackId: Long,
        reason: UnchangedReason,
    ) = apply { entries = entries.map { if (it.trackId == trackId) it.copy(exclusion = reason) else it } }

    fun build() = AlbumArtworkPlan(entries)
}
