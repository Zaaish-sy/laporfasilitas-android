package com.saidtudio.laporfasilitas.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageCompressionException(message: String) : IOException(message)

/**
 * Shrinks a picked photo to a JPEG well under the upload limit. The result is a temporary file
 * in the cache directory, so the caller must delete it after the upload.
 */
class ImageCompressor(private val context: Context) {

    suspend fun compress(uri: Uri): File = withContext(Dispatchers.IO) {
        val rotation = readRotationDegrees(uri)
        val edges = generateSequence(ApiConfig.MAX_IMAGE_EDGE_PX) { (it * ApiConfig.EDGE_SHRINK_FACTOR).toInt() }
            .takeWhile { it >= ApiConfig.MIN_IMAGE_EDGE_PX }

        for (edge in edges) {
            val bitmap = decode(uri, edge, rotation)
            val bytes = try {
                encode(bitmap)
            } finally {
                bitmap.recycle()
            }
            if (bytes.size <= ApiConfig.UPLOAD_HARD_LIMIT_BYTES) return@withContext writeToCache(bytes)
        }
        throw ImageCompressionException("Foto tidak bisa diperkecil sampai batas upload")
    }

    private fun decode(uri: Uri, maxEdge: Int, rotationDegrees: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        val longestEdge = maxOf(bounds.outWidth, bounds.outHeight)
        if (longestEdge <= 0) throw ImageCompressionException("Foto tidak bisa dibaca")

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(longestEdge, maxEdge) }
        val sampled = openStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw ImageCompressionException("Foto tidak bisa dibaca")

        val scale = maxEdge.toFloat() / maxOf(sampled.width, sampled.height)
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        }
        if (matrix.isIdentity) return sampled

        val transformed = Bitmap.createBitmap(sampled, 0, 0, sampled.width, sampled.height, matrix, true)
        if (transformed !== sampled) sampled.recycle()
        return transformed
    }

    private fun sampleSizeFor(longestEdge: Int, maxEdge: Int): Int {
        var sample = 1
        while (longestEdge / (sample * 2) >= maxEdge) sample *= 2
        return sample
    }

    // Re-encoding drops the EXIF orientation, so it has to be applied to the pixels.
    private fun readRotationDegrees(uri: Uri): Int = runCatching {
        openStream(uri).use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }
    }.getOrDefault(0)

    private fun encode(bitmap: Bitmap): ByteArray {
        var quality = ApiConfig.JPEG_QUALITY_START
        while (true) {
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            val bytes = output.toByteArray()
            if (bytes.size <= ApiConfig.UPLOAD_TARGET_BYTES || quality <= ApiConfig.JPEG_QUALITY_MIN) return bytes
            quality = maxOf(quality - ApiConfig.JPEG_QUALITY_STEP, ApiConfig.JPEG_QUALITY_MIN)
        }
    }

    private fun writeToCache(bytes: ByteArray): File =
        File.createTempFile("upload_", ".jpg", context.cacheDir).also { it.writeBytes(bytes) }

    private fun openStream(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw ImageCompressionException("Foto tidak bisa dibuka")
}
