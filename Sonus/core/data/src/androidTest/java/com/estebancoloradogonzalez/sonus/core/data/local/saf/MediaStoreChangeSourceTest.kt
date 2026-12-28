package com.estebancoloradogonzalez.sonus.core.data.local.saf

import android.content.Context
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The notices that arrive, without any permission, when another app changes the audio files (US-044). */
@RunWith(AndroidJUnit4::class)
class MediaStoreChangeSourceTest {
    private val source = MediaStoreChangeSource(ApplicationProvider.getApplicationContext<Context>())
    private val scope = CoroutineScope(Dispatchers.Default)
    private val notices = Channel<Unit>(Channel.UNLIMITED)

    @Before
    fun setUp() {
        shell("rm -rf $FOLDER")
        shell("mkdir -p $FOLDER/Rock")
        shell("cp $ANY_FILE $FOLDER/Rock/old.mp3")
        scope.launch { source.changes.collect { notices.send(it) } }
        settle()
    }

    @After
    fun tearDown() {
        scope.cancel()
        shell("rm -rf $FOLDER")
    }

    @Test
    fun tellsThatAFileArrivedInTheFolder() {
        // Arrange - the folder of setUp

        // Act
        val hasNotice = isToldAfter("cp $ANY_FILE $FOLDER/new.mp3")

        // Assert
        assertThat(hasNotice).isTrue()
    }

    @Test
    fun tellsThatAFileArrivedInASubfolder() {
        // Arrange - the folder of setUp

        // Act
        val hasNotice = isToldAfter("cp $ANY_FILE $FOLDER/Rock/new.mp3")

        // Assert
        assertThat(hasNotice).isTrue()
    }

    /** Android does not notice by itself that a file was written again (RN-15): the app that did it must tell. */
    @Test
    fun tellsThatAFileChanged() {
        // Arrange
        shell("cp $OTHER_FILE $FOLDER/Rock/old.mp3")
        settle()

        // Act
        val hasNotice =
            isToldAfter("$SCAN_FILE $SCANNED_FOLDER/Rock/old.mp3")

        // Assert
        assertThat(hasNotice).isTrue()
    }

    @Test
    fun tellsThatAFileWasRenamed() {
        // Arrange - the folder of setUp

        // Act
        val hasNotice = isToldAfter("mv $FOLDER/Rock/old.mp3 $FOLDER/Rock/renamed.mp3")

        // Assert
        assertThat(hasNotice).isTrue()
    }

    @Test
    fun tellsThatAFileWasDeleted() {
        // Arrange - the folder of setUp

        // Act
        val hasNotice = isToldAfter("rm $FOLDER/Rock/old.mp3")

        // Assert
        assertThat(hasNotice).isTrue()
    }

    /** Whether a notice arrives after running [command]. */
    private fun isToldAfter(command: String): Boolean {
        val start = System.nanoTime()
        shell(command)
        val notice = runBlocking { withTimeoutOrNull(LIMIT_MS) { notices.receive() } }
        Log.i("SonusChanges", "$command: ${(System.nanoTime() - start) / NANOS_PER_MS} ms, received: ${notice != null}")
        return notice != null
    }

    /** Waits until the notices of what was prepared are over. */
    private fun settle() =
        runBlocking {
            delay(SETTLE_MS)
            while (notices.tryReceive().isSuccess) {
                delay(SETTLE_MS)
            }
        }

    /** Runs [command] as another app, and returns once it ends. */
    private fun shell(command: String) {
        val output = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() }
    }

    private companion object {
        const val FOLDER = "/sdcard/Music/SonusChanges"
        const val SCANNED_FOLDER = "/storage/emulated/0/Music/SonusChanges"
        const val SCAN_FILE = "content call --uri content://media --method scan_file --arg"
        const val ANY_FILE = "/system/etc/hosts"
        const val OTHER_FILE = "/system/etc/cgroups.json"
        const val LIMIT_MS = 5_000L
        const val SETTLE_MS = 2_000L
        const val NANOS_PER_MS = 1_000_000L
    }
}
