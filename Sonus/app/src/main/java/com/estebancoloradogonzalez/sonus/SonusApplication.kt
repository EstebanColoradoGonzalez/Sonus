package com.estebancoloradogonzalez.sonus

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RecoverInterruptedEditsUseCase
import com.estebancoloradogonzalez.sonus.service.playback.PlaybackNotificationManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Application entry point that hosts the Hilt dependency graph (ADR-008) and configures WorkManager
 * on-demand with the [HiltWorkerFactory], so `@HiltWorker` workers (the `LibraryScanWorker`, US-003)
 * receive their injected dependencies.
 */
@HiltAndroidApp
class SonusApplication :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var playbackNotifications: PlaybackNotificationManager

    @Inject
    lateinit var recoverInterruptedEdits: RecoverInterruptedEditsUseCase

    @Inject
    lateinit var dispatcherProvider: DispatcherProvider

    /** Until the interrupted edits are recovered, the engine opens no file (US-031 Scenario 13). */
    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + dispatcherProvider.default).launch { recoverInterruptedEdits() }
        playbackNotifications.onProcessStarted()
    }

    override val workManagerConfiguration: Configuration
        get() =
            Configuration.Builder()
                .setWorkerFactory(workerFactory)
                .build()
}
