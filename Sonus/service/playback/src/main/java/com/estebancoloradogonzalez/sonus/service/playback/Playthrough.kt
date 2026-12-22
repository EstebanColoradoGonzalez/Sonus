package com.estebancoloradogonzalez.sonus.service.playback

/** One run of the track at queue position [index]; restarting the track is another run, with another [id]. */
data class Playthrough(
    val id: Long,
    val index: Int,
)
