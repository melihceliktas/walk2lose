package com.example.walk2lose.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Compresses optional user profile pictures into compact square JPEG Base64 strings
 * suitable for direct Firestore storage (no Cloud Storage bucket required) and caches
 * decoded bitmaps in memory for smooth list scrolling.
 */
object ProfilePhotoHelper {
    const val MAX_BASE64_LENGTH = 44_000

    private val bitmapCache = LruCache<String, Bitmap>(48)

    fun uriToAvatarBase64(context: Context, uri: Uri): String? {
        var decoded: Bitmap? = null
        var rotated: Bitmap? = null
        var cropped: Bitmap? = null
        var scaled: Bitmap? = null
        return try {
            val resolver = context.contentResolver

            val orientation = resolver.openInputStream(uri)?.use { stream ->
                try {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } catch (_: Exception) {
                    ExifInterface.ORIENTATION_NORMAL
                }
            } ?: ExifInterface.ORIENTATION_NORMAL

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (min(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) >= 640) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val matrix = exifOrientationMatrix(orientation)
            rotated = if (!matrix.isIdentity) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } else {
                decoded
            }

            val side = min(rotated.width, rotated.height)
            val offsetX = (rotated.width - side) / 2
            val offsetY = (rotated.height - side) / 2
            cropped = if (rotated.width != rotated.height) {
                Bitmap.createBitmap(rotated, offsetX, offsetY, side, side)
            } else {
                rotated
            }

            scaled = if (cropped.width != 160 || cropped.height != 160) {
                Bitmap.createScaledBitmap(cropped, 160, 160, true)
            } else {
                cropped
            }

            var bytes = compressJpeg(scaled, quality = 72)
            if (bytes.size > 24_000) {
                bytes = compressJpeg(scaled, quality = 55)
            }
            if (bytes.size > 31_000) {
                val smaller = Bitmap.createScaledBitmap(scaled, 128, 128, true)
                bytes = compressJpeg(smaller, quality = 50)
                if (smaller !== scaled) smaller.recycle()
            }

            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > MAX_BASE64_LENGTH) null else encoded
        } catch (_: Exception) {
            null
        } finally {
            if (scaled != null && scaled !== cropped && scaled !== rotated && scaled !== decoded) {
                scaled.recycle()
            }
            if (cropped != null && cropped !== rotated && cropped !== decoded) {
                cropped.recycle()
            }
            if (rotated != null && rotated !== decoded) {
                rotated.recycle()
            }
            decoded?.recycle()
        }
    }

    fun decodeAvatarBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = "${base64.length}_${base64.hashCode()}"
        bitmapCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            bitmapCache.put(key, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun decodeAvatarImageBitmap(base64: String): ImageBitmap? {
        return decodeAvatarBitmap(base64)?.asImageBitmap()
    }

    private fun compressJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    private fun exifOrientationMatrix(orientation: Int): Matrix {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
        }
        return matrix
    }
}
