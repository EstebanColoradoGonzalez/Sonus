package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.feature.player.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/**
 * Tells in [notices] that an order could not sound because another app has the audio (US-027 RN-07), and which tracks
 * were passed over because they cannot be played (US-029 RN-06). The latest one replaces the notice still on screen,
 * and none is kept for when the app is opened again.
 */
@Composable
fun PlaybackNotices(
    rejectedOrders: Flow<Unit>,
    skipNotices: Flow<SkipNotice>,
    notices: SnackbarHostState,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(rejectedOrders, skipNotices, notices, context, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            merge(
                rejectedOrders.map { context.getString(R.string.player_order_rejected) },
                skipNotices.map { it.toText(context::getString) },
            ).collectLatest { notices.showLatest(it) }
        }
    }
}

/** Shows [message] in place of the notice on screen, whichever part of the app it came from. */
internal suspend fun SnackbarHostState.showLatest(message: String) {
    currentSnackbarData?.dismiss()
    showSnackbar(message)
}

/** What the Listener reads about the tracks that were passed over; [getString] resolves each resource. */
internal fun SkipNotice.toText(getString: (id: Int, args: Array<out Any>) -> String): String =
    when (this) {
        is SkipNotice.OneTrack -> {
            val shownTitle = title?.takeIf { it.isNotBlank() } ?: getString(R.string.player_no_title, emptyArray())
            val message = if (isMissing) R.string.player_skipped_missing else R.string.player_skipped_unplayable
            getString(message, arrayOf(shownTitle))
        }
        is SkipNotice.SeveralTracks -> getString(R.string.player_skipped_several, arrayOf(count))
        SkipNotice.NothingPlayable -> getString(R.string.player_nothing_playable, emptyArray())
    }
