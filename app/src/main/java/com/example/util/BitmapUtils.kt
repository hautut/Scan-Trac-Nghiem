package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_IMAGE_DIMENSION = 1600
private const val MAX_JPEG_BYTES = 3_500_000
private const val MIN_DOWNSCALE_DIMENSION = 480

object BitmapUtils {

    fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val rotation = imageProxy.imageInfo.rotationDegrees
        val bitmap = imageProxy.toBitmap()
        return rotateAndScaleBitmap(bitmap, rotation.toFloat())
    }

    fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val width = info.size.width
                    val height = info.size.height
                    val longest = max(width, height)
                    if (longest > MAX_IMAGE_DIMENSION) {
                        val scale = MAX_IMAGE_DIMENSION.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (width * scale).roundToInt().coerceAtLeast(1),
                            (height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return null
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
                val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (longest / sampleSize > MAX_IMAGE_DIMENSION * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                    ?: return null
                val orientation = bytes.inputStream().use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
                val rotationDegrees = when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
                rotateAndScaleBitmap(decoded, rotationDegrees)
            }
            scaleDownIfNeeded(rawBitmap)
        } catch (e: Exception) {
            null
        }
    }

    fun rotateAndScaleBitmap(source: Bitmap, rotationDegrees: Float): Bitmap {
        val longest = max(source.width, source.height)
        val scale = if (longest > MAX_IMAGE_DIMENSION) {
            MAX_IMAGE_DIMENSION.toFloat() / longest.toFloat()
        } else {
            1f
        }
        if (rotationDegrees == 0f && scale == 1f) {
            return source
        }
        val matrix = Matrix().apply {
            if (rotationDegrees != 0f) {
                postRotate(rotationDegrees)
            }
            if (scale != 1f) {
                postScale(scale, scale)
            }
        }
        val transformed = Bitmap.createBitmap(
            source,
            0,
            0,
            source.width,
            source.height,
            matrix,
            true
        )
        if (transformed !== source) {
            source.recycle()
        }
        return transformed
    }

    private fun scaleDownIfNeeded(source: Bitmap): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= MAX_IMAGE_DIMENSION) return source
        val scale = MAX_IMAGE_DIMENSION.toFloat() / longest.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        if (scaled !== source) {
            source.recycle()
        }
        return scaled
    }

    fun ensureJpegUnderLimit(bitmap: Bitmap): Bitmap {
        var current = bitmap
        val stream = ByteArrayOutputStream()
        repeat(4) {
            stream.reset()
            current.compress(Bitmap.CompressFormat.JPEG, 88, stream)
            val longest = max(current.width, current.height)
            if (stream.size() <= MAX_JPEG_BYTES || longest <= MIN_DOWNSCALE_DIMENSION) {
                return current
            }
            val targetW = (current.width * 0.8f).roundToInt().coerceAtLeast(1)
            val targetH = (current.height * 0.8f).roundToInt().coerceAtLeast(1)
            val next = Bitmap.createScaledBitmap(current, targetW, targetH, true)
            if (current !== bitmap && current !== next) {
                current.recycle()
            }
            current = next
        }
        return current
    }
}
