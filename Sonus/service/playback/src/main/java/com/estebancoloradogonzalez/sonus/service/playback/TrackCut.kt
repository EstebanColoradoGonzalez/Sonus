package com.estebancoloradogonzalez.sonus.service.playback

/** Exact point at which the track at queue position [index] was left. */
data class TrackCut(
    val index: Int,
    val positionMs: Long,
)
