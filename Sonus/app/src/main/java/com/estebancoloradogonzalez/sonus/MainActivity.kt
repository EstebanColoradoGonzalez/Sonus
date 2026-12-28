package com.estebancoloradogonzalez.sonus

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.estebancoloradogonzalez.sonus.core.ui.artwork.ArtworkLoader
import com.estebancoloradogonzalez.sonus.core.ui.artwork.LocalArtworkLoader
import com.estebancoloradogonzalez.sonus.navigation.SonusAppViewModel
import com.estebancoloradogonzalez.sonus.navigation.SonusNavHost
import com.estebancoloradogonzalez.sonus.navigation.StartDestinationUiState
import com.estebancoloradogonzalez.sonus.ui.theme.SonusTheme
import com.estebancoloradogonzalez.sonus.ui.theme.isDark
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Single hosting Activity for the app (ADR-005); holds the [SonusNavHost] and the Hilt entry point. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var artworkLoader: ArtworkLoader

    private val appViewModel: SonusAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A restored activity keeps the intent it was created with, already attended.
        if (savedInstanceState == null) {
            attend(intent)
            appViewModel.onOpenedAnew()
        }
        enableEdgeToEdge()
        setContent {
            // Nothing is drawn until the chosen theme is known, not even the empty background (US-039 RN-06).
            val theme by appViewModel.theme.collectAsState()
            theme?.let { ThemedApp(isDark = it.isDark(isSystemInDarkTheme())) }
        }
    }

    /** The whole app, and the icons of the system bars over it, in the visible theme (US-039 RN-02, RN-03). */
    @Composable
    private fun ThemedApp(isDark: Boolean) {
        LaunchedEffect(isDark) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
                navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { isDark },
            )
        }
        SonusTheme(darkTheme = isDark) {
            CompositionLocalProvider(LocalArtworkLoader provides artworkLoader) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SonusApp()
                }
            }
        }
    }

    /** Before anything is drawn, so no screen takes the session that is about to be restored for a lost one. */
    override fun onStart() {
        super.onStart()
        appViewModel.onVisible()
    }

    /** Turning the device creates the activity again, but the app is still on screen. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            appViewModel.onHidden()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        attend(intent)
    }

    /** Opening the app from the recents repeats the intent that created it, which must not open the player again. */
    private fun attend(intent: Intent) {
        val isFromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false) && !isFromRecents) {
            appViewModel.requestPlayer()
        }
    }

    companion object {
        private const val EXTRA_OPEN_PLAYER = "com.estebancoloradogonzalez.sonus.extra.OPEN_PLAYER"

        /** The defaults of [enableEdgeToEdge], only seen where the system does not protect the contrast itself. */
        private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

        /**
         * Opens the full player in the activity that is already open, if any (US-025 RN-05). Otherwise equal to the
         * intent of the launcher, so the icon always finds the task this one may have created.
         */
        fun openPlayerIntent(context: Context): Intent =
            Intent.makeMainActivity(ComponentName(context, MainActivity::class.java))
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
                .putExtra(EXTRA_OPEN_PLAYER, true)
    }
}

/**
 * Gates the navigation graph on the resolved start destination (US-004): the graph is not rendered
 * until `AppSettings.onboardingCompleted` is read, so no onboarding screen flashes before a recurring
 * start settles on the library (Escenario 3). The onboarding is closed on the SCAN → LIBRARY
 * transition via the view model (Escenario 1/4).
 */
@Composable
private fun SonusApp(viewModel: SonusAppViewModel = hiltViewModel()) {
    val startDestination by viewModel.startDestination.collectAsState()
    when (startDestination) {
        StartDestinationUiState.Loading -> Unit
        StartDestinationUiState.Onboarding ->
            SonusNavHost(startAtLibrary = false, viewModel = viewModel)
        StartDestinationUiState.Library ->
            SonusNavHost(startAtLibrary = true, viewModel = viewModel)
    }
}
