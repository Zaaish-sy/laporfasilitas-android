package com.saidtudio.laporfasilitas.data.repository

import android.net.Uri
import com.saidtudio.laporfasilitas.data.api.ApiCaller
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.api.LaporFasilitasApi
import com.saidtudio.laporfasilitas.data.image.ImageCompressor
import com.saidtudio.laporfasilitas.data.model.MediaUpload
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

class MediaRepository(
    private val api: LaporFasilitasApi,
    private val caller: ApiCaller,
    private val compressor: ImageCompressor,
) {
    /** Compresses the photo, uploads it, and removes the temporary file either way. */
    suspend fun upload(uri: Uri): ApiResult<MediaUpload> {
        val file = try {
            compressor.compress(uri)
        } catch (e: IOException) {
            return ApiResult.Failure(ApiError.InvalidImage)
        } catch (e: SecurityException) {
            return ApiResult.Failure(ApiError.InvalidImage)
        }

        try {
            val part = MultipartBody.Part.createFormData(FORM_FIELD, file.name, file.asRequestBody(JPEG))
            return caller.call { api.uploadMedia(part).data }
        } finally {
            file.delete()
        }
    }

    private companion object {
        const val FORM_FIELD = "file"
        val JPEG = "image/jpeg".toMediaType()
    }
}
