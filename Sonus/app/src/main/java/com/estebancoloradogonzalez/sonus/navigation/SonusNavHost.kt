package com.estebancoloradogonzalez.sonus.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryScreen
import com.estebancoloradogonzalez.sonus.feature.library.presentation.edit.EditTrackScreen
import com.estebancoloradogonzalez.sonus.feature.library.presentation.edit.EditTrackViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.scan.ScanProgressOverlay
import com.estebancoloradogonzalez.sonus.feature.library.presentation.scan.ScanProgressViewModel
import com.estebancoloradogonzalez.sonus.feature.library.presentation.scan.ScanScreen
import com.estebancoloradogonzalez.sonus.feature.player.presentation.FullPlayerScreen
import com.estebancoloradogonzalez.sonus.feature.player.presentation.MiniPlayerActions
import com.estebancoloradogonzalez.sonus.feature.player.presentation.PlaybackNotices
import com.estebancoloradogonzalez.sonus.feature.player.presentation.PlayerViewModel
import com.estebancoloradogonzalez.sonus.feature.player.presentation.QueueScreen
import com.estebancoloradogonzalez.sonus.feature.player.presentation.toMiniPlayerUiState
import com.estebancoloradogonzalez.sonus.feature.settings.presentation.onboarding.NotificationPermissionScreen
import com.estebancoloradogonzalez.sonus.feature.settings.presentation.onboarding.SourceFoldersScreen
import com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings.SettingsScreen
import com.estebancoloradogonzalez.sonus.feature.settings.presentation.settings.SettingsSourceFoldersScreen
import kotlinx.coroutines.launch

/** Shorter than the default, so the full player is fully shown within 500 ms (US-023 Scenario 7). */
private const val TRANSITION_MS = 250

/**
 * Single-Activity navigation graph (ADR-005). Starts on the notification-permission onboarding
 * (US-001), advances to the Source Folders selection (US-002), then to the foundational scan
 * (US-003) and finally to the library.
 *
 * The start destination is gated on `AppSettings.onboardingCompleted` (US-004), resolved upstream in
 * [SonusAppViewModel]: on a recurring start [startAtLibrary] is `true` and the graph opens directly
 * on the library, omitting the onboarding steps (Escenario 3). The [viewModel] is told once on
 * the SCAN → LIBRARY transition — the single funnel shared by both US-003 branches (Escenario 1/4) —
 * to close the first-run flow. The library destination renders the taxonomic navigation view
 * (US-010).
 *
 * The graph is wrapped in a [Box] so the global scan-progress overlay (US-009) can be presented on
 * top of the main-app destinations (`SonusRoute.isMain`), blocking navigation while a
 * post-onboarding scan runs; it is gated out of the onboarding routes so it never doubles up with the
 * foundational scan route (US-003).
 *
 * The main screens also carry the mini-player (US-023). The playback state is observed here, even while the bar is
 * not shown, so it never reappears with an outdated track. So are the orders that could not sound (US-027), because
 * one given in the library may be answered once the full player is open, and the tracks passed over (US-029).
 */
@Composable
fun SonusNavHost(
    startAtLibrary: Boolean,
    viewModel: SonusAppViewModel,
) {
    val navController = rememberNavController()
    val startDestination = if (startAtLibrary) SonusRoute.LIBRARY else SonusRoute.ONBOARDING
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val nowPlaying = playerViewModel.uiState.collectAsState()
    val notices = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    PlaybackNotices(playerViewModel.rejectedOrders, playerViewModel.skipNotices, notices)
    // The scan overlay lives outside the destinations: this is the owner of its view model.
    val overlayOwner = checkNotNull(LocalViewModelStoreOwner.current)
    val miniPlayerActions =
        remember(playerViewModel, navController) {
            MiniPlayerActions(
                onOpenPlayer = navController::openPlayer,
                onTogglePlayPause = playerViewModel::onTogglePlayPause,
                onSkipToNext = playerViewModel::onSkipToNext,
            )
        }
    val mainScreen: @Composable (@Composable () -> Unit) -> Unit = { content ->
        val scanProgress by hiltViewModel<ScanProgressViewModel>(overlayOwner).uiState.collectAsState()
        MiniPlayerScaffold(
            state = nowPlaying.value.toMiniPlayerUiState(),
            isCovered = scanProgress.isVisible,
            actions = miniPlayerActions,
            notices = notices,
            content = content,
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { fadeIn(tween(TRANSITION_MS)) },
            exitTransition = { fadeOut(tween(TRANSITION_MS)) },
        ) {
            sonusDestinations(
                navController = navController,
                onOnboardingCompleted = viewModel::completeOnboarding,
                mainScreen = mainScreen,
            )
            settingsDestinations(navController, mainScreen)
            sessionDestinations(navController, notices)
            editDestination(navController, onNotice = { scope.launch { notices.showLatest(it) } })
        }
        MainScanProgressOverlay(navController = navController)
    }
    PlayerRequests(
        navController = navController,
        viewModel = viewModel,
        scanProgress = hiltViewModel<ScanProgressViewModel>(overlayOwner),
    )
}

/**
 * Leaves the screens of a session that is gone and cannot be restored (US-030 Scenario 7), and follows the touches
 * on the playback notification (US-025 RN-05), once it is known whether there is a session.
 */
@Composable
private fun PlayerRequests(
    navController: NavHostController,
    viewModel: SonusAppViewModel,
    scanProgress: ScanProgressViewModel,
) {
    LaunchedEffect(navController, viewModel) {
        viewModel.lostSessions.collect {
            if (SonusRoute.isOfSession(navController.currentDestination?.route)) {
                navController.popBackStack(SonusRoute.LIBRARY, inclusive = false)
            }
        }
    }
    LaunchedEffect(navController, viewModel, scanProgress) {
        viewModel.playerRequests.collect {
            val hasSession = viewModel.hasSession()
            val route = navController.currentDestination?.route
            when (resolvePlayerRequest(route, hasSession, scanProgress.uiState.value.isVisible)) {
                PlayerRequestOutcome.STAY -> Unit
                PlayerRequestOutcome.OPEN_PLAYER -> navController.openPlayer()
                PlayerRequestOutcome.RETURN_TO_PLAYER ->
                    navController.popBackStack(SonusRoute.PLAYER, inclusive = false)
                PlayerRequestOutcome.RETURN_TO_LIBRARY ->
                    navController.popBackStack(SonusRoute.LIBRARY, inclusive = false)
            }
        }
    }
}

/**
 * Declares the Single-Activity destinations (ADR-005). Extracted from [SonusNavHost] so each function
 * stays small: onboarding → source folders → foundational scan → library; the library reaches the
 * [settingsDestinations] and, on tap-to-play, the [sessionDestinations]. [mainScreen] wraps
 * the destinations that show the mini-player (US-023): inside each one, so its list keeps its size, and with it its
 * position, while the full player opens.
 */
private fun NavGraphBuilder.sonusDestinations(
    navController: NavHostController,
    onOnboardingCompleted: () -> Unit,
    mainScreen: @Composable (@Composable () -> Unit) -> Unit,
) {
    composable(SonusRoute.ONBOARDING) {
        NotificationPermissionScreen(
            onNavigateToSourceFolders = {
                navController.navigate(SonusRoute.SOURCE_FOLDERS) {
                    popUpTo(SonusRoute.ONBOARDING) { inclusive = true }
                }
            },
        )
    }
    composable(SonusRoute.SOURCE_FOLDERS) {
        SourceFoldersScreen(
            onNavigateToScan = {
                navController.navigate(SonusRoute.SCAN) {
                    popUpTo(SonusRoute.SOURCE_FOLDERS) { inclusive = true }
                }
            },
        )
    }
    composable(SonusRoute.SCAN) {
        ScanScreen(
            onNavigateToLibrary = {
                onOnboardingCompleted()
                navController.navigate(SonusRoute.LIBRARY) {
                    popUpTo(SonusRoute.SCAN) { inclusive = true }
                }
            },
            onNavigateBackToSourceFolders = {
                navController.navigate(SonusRoute.SOURCE_FOLDERS) {
                    popUpTo(SonusRoute.SCAN) { inclusive = true }
                }
            },
        )
    }
    composable(SonusRoute.LIBRARY) {
        mainScreen {
            LibraryScreen(
                onNavigateToSettings = { navController.navigate(SonusRoute.SETTINGS) { launchSingleTop = true } },
                onNavigateToPlayer = navController::openPlayer,
                onEditTrack = navController::openEditor,
            )
        }
    }
}

/**
 * The settings (US-039) and the source folders they open (US-005). Each one closes only itself, so a repeated touch on
 * its way back does not close the screen under it.
 */
private fun NavGraphBuilder.settingsDestinations(
    navController: NavHostController,
    mainScreen: @Composable (@Composable () -> Unit) -> Unit,
) {
    composable(SonusRoute.SETTINGS) {
        mainScreen {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack(SonusRoute.SETTINGS, inclusive = true) },
                onNavigateToSourceFolders = {
                    navController.navigate(SonusRoute.SETTINGS_SOURCE_FOLDERS) { launchSingleTop = true }
                },
            )
        }
    }
    composable(SonusRoute.SETTINGS_SOURCE_FOLDERS) {
        mainScreen {
            SettingsSourceFoldersScreen(
                onNavigateBack = { navController.popBackStack(SonusRoute.SETTINGS_SOURCE_FOLDERS, inclusive = true) },
            )
        }
    }
}

/** The full player (US-013) and the queue it opens (US-021), which show the [notices] about playback. */
private fun NavGraphBuilder.sessionDestinations(
    navController: NavHostController,
    notices: SnackbarHostState,
) {
    composable(SonusRoute.PLAYER) {
        FullPlayerScreen(
            onNavigateBack = { navController.popBackStack() },
            onNavigateToQueue = { navController.navigate(SonusRoute.QUEUE) { launchSingleTop = true } },
            notices = notices,
        )
    }
    composable(SonusRoute.QUEUE) {
        QueueScreen(
            onNavigateBack = { navController.popBackStack() },
            notices = notices,
        )
    }
}

/** The form of a track (US-031). It goes back to the library as it was, which shows its [onNotice]. */
private fun NavGraphBuilder.editDestination(
    navController: NavHostController,
    onNotice: (String) -> Unit,
) {
    composable(
        route = SonusRoute.EDIT_TRACK,
        arguments = listOf(navArgument(EditTrackViewModel.ARG_TRACK_ID) { type = NavType.LongType }),
    ) {
        EditTrackScreen(
            onClose = { notice ->
                navController.popBackStack(SonusRoute.EDIT_TRACK, inclusive = true)
                notice?.let(onNotice)
            },
        )
    }
}

/** The latest notice takes the place of the one still on screen. */
private suspend fun SnackbarHostState.showLatest(notice: String) {
    currentSnackbarData?.dismiss()
    showSnackbar(notice)
}

/** Opens the form of [trackId] once, however many touches ask for it. */
private fun NavHostController.openEditor(trackId: Long) {
    if (currentDestination?.route == SonusRoute.LIBRARY) {
        navigate(SonusRoute.editTrack(trackId)) { launchSingleTop = true }
    }
}

/** Opens the full player once, however many touches ask for it (US-023 RN-06). */
private fun NavHostController.openPlayer() {
    if (SonusRoute.isMain(currentDestination?.route)) {
        navigate(SonusRoute.PLAYER) { launchSingleTop = true }
    }
}

/**
 * Global scan-progress overlay (US-009): observes the scan-state channel and blocks the main
 * navigation while any post-onboarding scan runs. Gated to the main-app routes so it never collides
 * with the foundational scan route (US-003), which owns progress during onboarding.
 */
@Composable
private fun MainScanProgressOverlay(navController: NavHostController) {
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    if (!SonusRoute.isMain(currentRoute)) {
        return
    }
    ScanProgressOverlay(
        onGoToLibrary = {
            navController.navigate(SonusRoute.LIBRARY) {
                popUpTo(SonusRoute.LIBRARY) { inclusive = true }
                launchSingleTop = true
            }
        },
        onConfigureFolders = {
            navController.navigate(SonusRoute.SETTINGS_SOURCE_FOLDERS) {
                launchSingleTop = true
            }
        },
    )
}
