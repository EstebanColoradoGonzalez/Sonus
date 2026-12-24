package com.estebancoloradogonzalez.sonus.core.domain.model

/** What the Listener is told once the tracks that failed in a row have been passed over (US-029 RN-06). */
sealed interface SkipNotice {
    /** Only one track failed. [title] is `null` when it has none; [isMissing] tells that its file no longer exists. */
    data class OneTrack(
        val title: String?,
        val isMissing: Boolean,
    ) : SkipNotice

    /** [count] different tracks failed, two or more, whatever the causes. */
    data class SeveralTracks(val count: Int) : SkipNotice

    /** The queue ended and none of its tracks could be played. */
    data object NothingPlayable : SkipNotice
}
