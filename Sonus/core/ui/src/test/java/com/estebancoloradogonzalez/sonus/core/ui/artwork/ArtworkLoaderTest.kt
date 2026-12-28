package com.estebancoloradogonzalez.sonus.core.ui.artwork

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArtworkLoaderTest {
    private val files = mutableMapOf<String, ByteArray?>()
    private val reads = mutableListOf<String>()

    /** Set to make every read wait for it. */
    private var gate: CompletableDeferred<Unit>? = null

    private fun request(
        track: Int,
        version: Long = 1,
    ) = ArtworkRequest(ArtworkKey("track$track", version), targetPx = 10, isWhole = false)

    /** The size of each image is its only byte, and an empty one is damaged. */
    private fun TestScope.loader() =
        ArtworkLoader(
            read = { uri ->
                reads += uri
                gate?.await()
                files[uri]
            },
            decode = { bytes, _ -> bytes.firstOrNull()?.let { FakeImageBitmap(it.toInt()) } },
            dispatcher = StandardTestDispatcher(testScheduler),
            maxBytes = 1_000_000,
        )

    @Test
    fun `reads the file only once when the image is still in memory`() =
        runTest {
            // Arrange
            files["track1"] = byteArrayOf(10)
            val loader = loader()

            // Act
            val first = loader.load(request(1))
            val second = loader.load(request(1))

            // Assert
            assertThat(first).isNotNull()
            assertThat(second).isSameInstanceAs(first)
            assertThat(loader.cached(request(1))).isSameInstanceAs(first)
            assertThat(reads).hasSize(1)
        }

    @Test
    fun `opens an image without reading any file when it is in none yet`() =
        runTest {
            // Arrange
            val loader = loader()

            // Act
            val image = loader.open(byteArrayOf(10), targetPx = 10)
            val damaged = loader.open(byteArrayOf(), targetPx = 10)

            // Assert
            assertThat(image?.width).isEqualTo(10)
            assertThat(damaged).isNull()
            assertThat(reads).isEmpty()
        }

    @Test
    fun `reads the file again when it has changed`() =
        runTest {
            // Arrange
            files["track1"] = byteArrayOf(10)
            val loader = loader()
            loader.load(request(1, version = 1))
            files["track1"] = byteArrayOf(20)

            // Act
            val cached = loader.cached(request(1, version = 2))
            val changed = loader.load(request(1, version = 2))

            // Assert
            assertThat(cached).isNull()
            assertThat(changed?.width).isEqualTo(20)
        }

    @Test
    fun `gives nothing when the file has no image or it is damaged`() =
        runTest {
            // Arrange
            files["track1"] = null
            files["track2"] = byteArrayOf()
            val loader = loader()

            // Act
            val images = listOf(loader.load(request(1)), loader.load(request(2)))

            // Assert
            assertThat(images).containsExactly(null, null)
        }

    @Test
    fun `tries again when the image could not be read the last time`() =
        runTest {
            // Arrange
            val loader = loader()
            loader.load(request(1))
            files["track1"] = byteArrayOf(10)

            // Act
            val image = loader.load(request(1))

            // Assert
            assertThat(image).isNotNull()
        }

    @Test
    fun `reads only a few files at a time when many images are requested`() =
        runTest {
            // Arrange
            gate = CompletableDeferred()
            val loader = loader()

            // Act
            repeat(10) { track -> backgroundScope.launch { loader.load(request(track)) } }
            runCurrent()
            val whileWaiting = reads.size
            gate?.complete(Unit)
            runCurrent()

            // Assert
            assertThat(whileWaiting).isEqualTo(ArtworkLoader.MAX_READS)
            assertThat(reads).hasSize(10)
        }

    @Test
    fun `reads nothing when the row is scrolled past before its turn`() =
        runTest {
            // Arrange
            gate = CompletableDeferred()
            val loader = loader()
            val rows = List(5) { track -> backgroundScope.launch { loader.load(request(track)) } }
            runCurrent()

            // Act
            rows[3].cancel()
            gate?.complete(Unit)
            runCurrent()

            // Assert
            assertThat(reads).containsExactly("track0", "track1", "track2", "track4")
        }
}
