package com.estebancoloradogonzalez.sonus.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.estebancoloradogonzalez.sonus.feature.player.presentation.MiniPlayerActions
import com.estebancoloradogonzalez.sonus.feature.player.presentation.MiniPlayerBar
import com.estebancoloradogonzalez.sonus.feature.player.presentation.MiniPlayerUiState

/**
 * Places the mini-player under a main screen (US-023), hidden without a session or while the keyboard is open. The
 * bar takes the bottom inset for itself, so [content] ends right above it (RN-07). While [isCovered] by the scan
 * overlay, which already takes the touches, the bar is also out of reach of the screen reader.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MiniPlayerScaffold(
    state: MiniPlayerUiState?,
    isCovered: Boolean,
    actions: MiniPlayerActions,
    content: @Composable () -> Unit,
) {
    val visibleState = state.takeUnless { WindowInsets.isImeVisible }
    val contentModifier =
        if (visibleState != null) {
            Modifier.consumeWindowInsets(
                WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom),
            )
        } else {
            Modifier
        }
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).then(contentModifier)) {
            content()
        }
        if (visibleState != null) {
            MiniPlayerBar(
                state = visibleState,
                actions = actions,
                modifier = if (isCovered) Modifier.clearAndSetSemantics {} else Modifier,
            )
        }
    }
}
