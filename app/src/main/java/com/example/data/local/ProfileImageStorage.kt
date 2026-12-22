package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Safely copies user-selected gallery photos into app-private internal storage
 * so profile pictures persist offline across app restarts without requiring any
 * broad storage permissions.
 */
object ProfileImageStorage {
    private const val TAG = "ProfileImageStorage"
    private const val PROFILE_DIR = "profile"
    private const val MAX_DIMENSION_PX = 768
    private const val JPEG_QUALITY = 88

    suspend fun copyFromUri(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val dir = File(appContext.filesDir, PROFILE_DIR).apply { mkdirs() }
        val targetFile = File(dir, "profile_${System.currentTimeMillis()}.jpg")

        try {
            val bytes = appContext.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null

            val savedBitmap = decodeAndNormalizeBitmap(bytes, targetFile)
            if (!savedBitmap) {
                FileOutputStream(targetFile).use { out ->
                    out.write(bytes)
                }
            }

            if (targetFile.exists() && targetFile.length() > 0L) {
                targetFile.absolutePath
            } else {
                targetFile.delete()
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save profile image from URI", e)
            targetFile.delete()
            null
        }
    }

    suspend fun copyFromBytes(context: Context, bytes: ByteArray, extension: String = "jpg"): String? =
        withContext(Dispatchers.IO) {
            if (bytes.isEmpty()) return@withContext null
            val dir = File(context.applicationContext.filesDir, PROFILE_DIR).apply { mkdirs() }
            val safeExt = extension.lowercase().replace(Regex("[^a-z0-9]"), "").ifEmpty { "jpg" }
            val targetFile = File(dir, "profile_${System.currentTimeMillis()}.$safeExt")
            try {
                FileOutputStream(targetFile).use { out -> out.write(bytes) }
                if (targetFile.exists() && targetFile.length() > 0L) targetFile.absolutePath else null
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save profile image bytes", e)
                targetFile.delete()
                null
            }
        }

    fun deleteIfOwned(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val ownedDir = File(context.applicationContext.filesDir, PROFILE_DIR).canonicalFile
            val file = File(path).canonicalFile
            if (file.path.startsWith(ownedDir.path + File.separator) && file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not remove old profile image: $path", e)
        }
    }

    fun decodeScaledBitmap(path: String?, maxDimPx: Int = 512): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() == 0L) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                var sampleSize = 1
                while ((width / sampleSize) > maxDimPx * 2 || (height / sampleSize) > maxDimPx * 2) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode profile bitmap", e)
            null
        }
    }

    private fun decodeAndNormalizeBitmap(bytes: ByteArray, targetFile: File): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val origW = bounds.outWidth
            val origH = bounds.outHeight
            if (origW <= 0 || origH <= 0) return false

            var sampleSize = 1
            while ((origW / sampleSize) > MAX_DIMENSION_PX * 2 || (origH / sampleSize) > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return false

            val maxSide = maxOf(decoded.width, decoded.height)
            val scaled = if (maxSide > MAX_DIMENSION_PX) {
                val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                val newW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val newH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                decoded.scale(newW, newH, filter = true)
            } else {
                decoded
            }

            // Read orientation safely via ExifInterface if available
            val oriented = applyExifRotationIfNeeded(bytes, scaled)

            FileOutputStream(targetFile).use { out ->
                oriented.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            if (oriented !== scaled && oriented !== decoded) oriented.recycle()
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Bitmap normalization failed, falling back to raw copy", e)
            false
        }
    }

    private fun applyExifRotationIfNeeded(bytes: ByteArray, bitmap: Bitmap): Bitmap {
        return try {
            val exif = android.media.ExifInterface(bytes.inputStream())
            val orientation = exif.getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }
}
