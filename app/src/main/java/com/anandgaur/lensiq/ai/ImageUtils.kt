package com.anandgaur.lensiq.ai

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy

/**
 * Converts a CameraX [ImageProxy] (configured for RGBA_8888 output) into an
 * upright ARGB [Bitmap]. Rotating here means every downstream pipeline sees a
 * correctly-oriented frame, so bounding-box coordinates need no rotation math.
 */
fun ImageProxy.toUprightBitmap(): Bitmap {
    val plane = planes[0]
    val buffer = plane.buffer
    val pixelStride = plane.pixelStride
    val rowStride = plane.rowStride
    val rowPadding = rowStride - pixelStride * width

    // Create a bitmap wide enough to include any row padding, then crop it out.
    val padded = Bitmap.createBitmap(
        width + rowPadding / pixelStride,
        height,
        Bitmap.Config.ARGB_8888
    )
    buffer.rewind()
    padded.copyPixelsFromBuffer(buffer)

    val cropped = if (rowPadding == 0) padded else {
        Bitmap.createBitmap(padded, 0, 0, width, height).also { padded.recycle() }
    }

    val rotation = imageInfo.rotationDegrees
    if (rotation == 0) return cropped

    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)
        .also { if (it != cropped) cropped.recycle() }
}
