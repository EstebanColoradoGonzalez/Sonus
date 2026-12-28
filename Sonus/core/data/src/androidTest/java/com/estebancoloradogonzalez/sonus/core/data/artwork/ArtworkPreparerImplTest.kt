package com.estebancoloradogonzalez.sonus.core.data.artwork

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.random.Random

/** [ArtworkPreparerImpl] over images made here, as the platform opens them (US-043 RN-02 to RN-04). */
@RunWith(AndroidJUnit4::class)
class ArtworkPreparerImplTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = File(context.cacheDir, "chosen_image")
    private val dispatchers =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val default: CoroutineDispatcher = Dispatchers.Default
            override val main: CoroutineDispatcher = Dispatchers.Main
        }

    @After
    fun tearDown() {
        file.delete()
    }

    private suspend fun prepare() = ArtworkPreparerImpl(context, dispatchers).prepare(Uri.fromFile(file).toString())

    private suspend fun prepared(): PreparedArtwork = (prepare() as OperationResult.Success).data

    private fun PreparedArtwork.decoded(): Bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    private fun Bitmap.write(format: Bitmap.CompressFormat) = file.outputStream().use { compress(format, 95, it) }

    /** Red on the left half, and blue on the right one. */
    private fun twoColors(
        width: Int,
        height: Int,
    ): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { image ->
            Canvas(image).run {
                drawColor(Color.BLUE)
                drawRect(0f, 0f, width / 2f, height.toFloat(), Paint().apply { color = Color.RED })
            }
        }

    /** A photo taken with the phone turned, which tells where it was taken. */
    private fun writePhoto(orientation: Int) {
        twoColors(400, 200).write(Bitmap.CompressFormat.JPEG)
        ExifInterface(file.path).run {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "6/1,15/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            setAttribute(ExifInterface.TAG_MODEL, "Camera")
            saveAttributes()
        }
    }

    private fun isRed(pixel: Int) = Color.red(pixel) > 200 && Color.blue(pixel) < 60

    private fun isBlue(pixel: Int) = Color.blue(pixel) > 200 && Color.red(pixel) < 60

    @Test
    fun turnsAPhotoAndForgetsWhereItWasTaken() =
        runTest {
            // Arrange (QA-20)
            writePhoto(ExifInterface.ORIENTATION_ROTATE_90)

            // Act
            val image = prepared()

            // Assert
            val exif = ExifInterface(image.bytes.inputStream())
            assertThat(listOf(image.width, image.height)).containsExactly(200, 400).inOrder()
            assertThat(isRed(image.decoded().getPixel(100, 50))).isTrue()
            assertThat(isBlue(image.decoded().getPixel(100, 350))).isTrue()
            assertThat(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)).isNull()
            assertThat(exif.getAttribute(ExifInterface.TAG_MODEL)).isNull()
        }

    @Test
    fun turnsAPhotoTheSameWayInAndroid8() =
        runTest {
            // Arrange
            val orientations = (ExifInterface.ORIENTATION_NORMAL..ExifInterface.ORIENTATION_ROTATE_270).toList()

            // Act
            val images =
                orientations.map { orientation ->
                    writePhoto(orientation)
                    val uri = Uri.fromFile(file)
                    context.contentResolver.decodeWithDecoder(uri) to context.contentResolver.decodeWithFactory(uri)
                }

            // Assert
            images.forEach { (expected, actual) ->
                assertThat(actual.width to actual.height).isEqualTo(expected.width to expected.height)
                listOf(20 to 20, expected.width - 20 to expected.height - 20).forEach { (x, y) ->
                    assertThat(isRed(actual.getPixel(x, y))).isEqualTo(isRed(expected.getPixel(x, y)))
                }
            }
        }

    @Test
    fun reducesALargeImageWithoutCroppingIt() =
        runTest {
            // Arrange (QA-02)
            twoColors(4_000, 3_000).write(Bitmap.CompressFormat.JPEG)

            // Act
            val image = prepared()

            // Assert
            assertThat(listOf(image.width, image.height)).containsExactly(1_500, 1_125).inOrder()
            assertThat(isRed(image.decoded().getPixel(10, 560))).isTrue()
            assertThat(isBlue(image.decoded().getPixel(1_490, 560))).isTrue()
        }

    @Test
    fun keepsAHeavyImageWithinTheLimit() =
        runTest {
            // Arrange: noise is the hardest to compress
            val random = Random(1)
            val pixels = IntArray(1_500 * 1_500) { random.nextInt() or Color.BLACK }
            Bitmap
                .createBitmap(pixels, 1_500, 1_500, Bitmap.Config.ARGB_8888)
                .write(Bitmap.CompressFormat.JPEG)

            // Act
            val image = prepared()

            // Assert
            assertThat(image.bytes.size).isAtMost(1_000_000)
            assertThat(image.decoded().width).isEqualTo(image.width)
        }

    @Test
    fun putsWhiteWhereTheImageIsTransparent() =
        runTest {
            // Arrange
            Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888).write(Bitmap.CompressFormat.PNG)

            // Act
            val image = prepared()

            // Assert
            assertThat(image.width).isEqualTo(50)
            assertThat(image.decoded().getPixel(25, 25)).isEqualTo(Color.WHITE)
        }

    @Test
    fun saysThatItCannotBeOpenedWhenItIsDamagedOrMissing() =
        runTest {
            // Arrange (QA-10)
            twoColors(400, 200).write(Bitmap.CompressFormat.JPEG)
            val whole = file.readBytes()

            // Act
            file.writeBytes(whole.copyOf(whole.size / 2))
            val incomplete = prepare()
            file.writeText("not an image")
            val other = prepare()
            file.delete()
            val missing = prepare()

            // Assert
            assertThat(listOf(incomplete, other, missing).distinct())
                .containsExactly(OperationResult.Failure(DomainError.ImageUnreadable))
        }
}
