package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort

/** The search and the sort that a list shows: with others it is another list, whose rows are not followed. */
data class ContentOrder(
    val textFilter: String? = null,
    val sort: TrackSort = TrackSort.TITLE_ASC,
)
