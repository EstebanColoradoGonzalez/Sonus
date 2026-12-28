package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/** The image of a form that is not saved, in the private storage of the app (US-043 RN-14). */
@RunWith(AndroidJUnit4::class)
class ArtworkDraftRepositoryImplTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dispatchers =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val default: CoroutineDispatcher = Dispatchers.Default
            override val main: CoroutineDispatcher = Dispatchers.Main
        }
    private val image =
        ByteArrayOutputStream().let {
            Bitmap.createBitmap(30, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
            PreparedArtwork(it.toByteArray(), width = 30, height = 20)
        }

    /** A new one each time, as after the system closes the app. */
    private fun drafts() = ArtworkDraftRepositoryImpl(context, dispatchers)

    @After
    fun tearDown() = runTest { drafts().clear() }

    @Test
    fun givesTheSameImageBackAfterTheAppIsClosed() =
        runTest {
            // Arrange
            drafts().save(image)

            // Act
            val restored = drafts().load()

            // Assert
            assertThat(restored?.bytes).isEqualTo(image.bytes)
            assertThat(restored?.width to restored?.height).isEqualTo(30 to 20)
        }

    @Test
    fun leavesNoFileWhenItIsCleared() =
        runTest {
            // Arrange
            val before = context.noBackupFilesDir.list().orEmpty().toList()
            drafts().save(image)

            // Act
            drafts().clear()

            // Assert
            assertThat(context.noBackupFilesDir.list().orEmpty().toList()).isEqualTo(before)
            assertThat(drafts().load()).isNull()
        }
}
