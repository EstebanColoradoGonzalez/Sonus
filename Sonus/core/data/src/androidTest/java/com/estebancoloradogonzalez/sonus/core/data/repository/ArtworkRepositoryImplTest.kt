package com.estebancoloradogonzalez.sonus.core.data.repository

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

/** What [ArtworkRepositoryImpl] reads with the platform from real files (US-040 Scenarios 6 and 7). */
@RunWith(AndroidJUnit4::class)
class ArtworkRepositoryImplTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = File(context.cacheDir, "artwork_test")
    private val dispatchers =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val default: CoroutineDispatcher = Dispatchers.Default
            override val main: CoroutineDispatcher = Dispatchers.Main
        }
    private val repository = ArtworkRepositoryImpl(context, dispatchers)
    private val image = ByteArray(5_000) { (it % 100).toByte() }

    @Before
    fun setUp() {
        folder.mkdirs()
    }

    @After
    fun tearDown() {
        folder.deleteRecursively()
    }

    private fun sampleBytes(): ByteArray =
        InstrumentationRegistry.getInstrumentation().context.assets.open("tone.mp3").use { it.readBytes() }

    private fun fileWith(
        name: String,
        bytes: ByteArray,
    ): String = Uri.fromFile(File(folder, name).apply { writeBytes(bytes) }).toString()

    /** An ID3v2.3 tag with [image] as its front cover, to go before the audio. */
    private fun coverTag(): ByteArray {
        val content = byteArrayOf(0) + "image/jpeg".toByteArray() + byteArrayOf(0, 3, 0) + image
        val frame = "APIC".toByteArray() + sizeOf(content.size, bits = 8) + byteArrayOf(0, 0) + content
        return ByteArrayOutputStream().apply {
            write("ID3".toByteArray() + byteArrayOf(3, 0, 0) + sizeOf(frame.size, bits = 7) + frame)
        }.toByteArray()
    }

    private fun sizeOf(
        size: Int,
        bits: Int,
    ) = ByteArray(4) { (size shr (bits * (3 - it)) and ((1 shl bits) - 1)).toByte() }

    @Test
    fun readsTheImageInTheFile() =
        runTest {
            // Arrange
            val uri = fileWith("cover.mp3", coverTag() + sampleBytes())

            // Act
            val read = repository.read(uri)

            // Assert
            assertThat(read).isEqualTo(image)
        }

    @Test
    fun givesNothing_whenTheFileHasNoImageOrCannotBeRead() =
        runTest {
            // Arrange
            val uris =
                listOf(
                    fileWith("plain.mp3", sampleBytes()),
                    fileWith("damaged.mp3", ByteArray(100)),
                    Uri.fromFile(File(folder, "absent.mp3")).toString(),
                    "content://com.example.absent/1",
                )

            // Act
            val images = uris.map { repository.read(it) }

            // Assert
            assertThat(images.distinct()).containsExactly(null)
        }
}
