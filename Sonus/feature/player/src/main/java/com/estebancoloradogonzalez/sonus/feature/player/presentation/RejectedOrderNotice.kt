package com.estebancoloradogonzalez.sonus.feature.player.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.estebancoloradogonzalez.sonus.feature.player.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/**
 * Tells in [notices] that an order could not sound because another app has the audio (US-027 RN-07). The latest one
 * replaces the notice still on screen, and none is kept for when the app is opened again.
 */
@Composable
fun RejectedOrderNotice(
    rejectedOrders: Flow<Unit>,
    notices: SnackbarHostState,
) {
    val message = stringResource(R.string.player_order_rejected)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(rejectedOrders, notices, message, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            rejectedOrders.collectLatest { notices.showSnackbar(message) }
        }
    }
}
