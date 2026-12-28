package com.estebancoloradogonzalez.sonus.core.data.artwork

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.IOException
import java.io.InputStream

private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f

/** The image at [uri] as the gallery shows it, reduced if it is too large, or an `IOException` when it is damaged. */
internal fun ContentResolver.decodeUpright(uri: Uri): Bitmap =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeWithDecoder(uri) else decodeWithFactory(uri)

/** It turns the image by itself, and fails when it is incomplete. */
@RequiresApi(Build.VERSION_CODES.P)
internal fun ContentResolver.decodeWithDecoder(uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(this, uri)) { decoder, info, _ ->
        // The ones in the memory of the graphics card cannot be drawn on another.
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        decoder.setTargetSampleSize(sampleSizeFor(maxOf(info.size.width, info.size.height)))
    }

/** For Android 8, which has no [ImageDecoder]. */
internal fun ContentResolver.decodeWithFactory(uri: Uri): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open(uri) { BitmapFactory.decodeStream(it, null, bounds) }
    val options =
        BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(maxOf(bounds.outWidth, bounds.outHeight))
            inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        }
    val image =
        open(uri) { BitmapFactory.decodeStream(it, null, options) } ?: throw IOException("It is not an image")
    val orientation =
        open(uri) {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    val upright = Matrix().apply { undo(orientation) }
    return Bitmap.createBitmap(image, 0, 0, image.width, image.height, upright, true)
}

private fun <T> ContentResolver.open(
    uri: Uri,
    read: (InputStream) -> T,
): T {
    val stream = openInputStream(uri) ?: throw IOException("The image cannot be opened")
    // What it reads may be null, as when only the size is asked.
    return stream.use(read)
}

/** Turns the image from how the camera was held to how it is seen. */
private fun Matrix.undo(orientation: Int) {
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(HALF_TURN)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            postRotate(QUARTER_TURN)
            postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(QUARTER_TURN)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            postRotate(-QUARTER_TURN)
            postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-QUARTER_TURN)
    }
}
