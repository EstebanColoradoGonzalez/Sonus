package com.estebancoloradogonzalez.sonus.core.data.artwork

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.port.ArtworkPreparer
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Opens the images with the platform, only on the device. What it encodes is a new image, so nothing of what the photo
 * told besides its pixels gets to the audio files (US-043 RN-04).
 */
class ArtworkPreparerImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val dispatcherProvider: DispatcherProvider,
    ) : ArtworkPreparer {
        // The platform throws RuntimeException for some damaged images. All of them, a permission that is gone and an
        // image that does not fit in memory mean the same here: another one has to be chosen (US-043 Scenario 9).
        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        override suspend fun prepare(uri: String): OperationResult<PreparedArtwork> =
            withContext(dispatcherProvider.io) {
                try {
                    OperationResult.Success(encode(context.contentResolver.decodeUpright(Uri.parse(uri))))
                } catch (error: IOException) {
                    OperationResult.Failure(DomainError.ImageUnreadable)
                } catch (error: RuntimeException) {
                    OperationResult.Failure(DomainError.ImageUnreadable)
                } catch (error: OutOfMemoryError) {
                    OperationResult.Failure(DomainError.ImageUnreadable)
                }
            }

        private fun encode(image: Bitmap): PreparedArtwork {
            val (saved, bytes) =
                encodeWithinLimits(maxOf(image.width, image.height), image::onWhite, Bitmap::toJpeg)
            return PreparedArtwork(bytes, saved.width, saved.height)
        }
    }

/** This image with [longestSide], whole and with white where it was transparent (US-043 RN-02, RN-03). */
private fun Bitmap.onWhite(longestSide: Int): Bitmap {
    val scale = longestSide.toFloat() / maxOf(width, height)
    val resized =
        Bitmap.createBitmap(
            (width * scale).roundToInt().coerceAtLeast(1),
            (height * scale).roundToInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
    Canvas(resized).run {
        drawColor(Color.WHITE)
        val target = RectF(0f, 0f, resized.width.toFloat(), resized.height.toFloat())
        drawBitmap(this@onWhite, null, target, Paint(Paint.FILTER_BITMAP_FLAG))
    }
    return resized
}

private fun Bitmap.toJpeg(quality: Int): ByteArray =
    ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
