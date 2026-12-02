package com.saidtudio.laporfasilitas.data.image

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Temporary files for photos taken with the camera app. They live in the cache directory, which is
 * shared with the camera app through a FileProvider. [DIRECTORY] and [AUTHORITY_SUFFIX] must match
 * res/xml/file_paths.xml and the provider entry in AndroidManifest.xml.
 */
class CameraPhotoStore(private val context: Context) {

    private val authority = context.packageName + AUTHORITY_SUFFIX
    private val directory: File get() = File(context.cacheDir, DIRECTORY).apply { mkdirs() }

    /** An empty file for the camera app to write into, as a URI it is allowed to write to. */
    fun newPhoto(): Uri {
        val file = File.createTempFile(FILE_PREFIX, FILE_SUFFIX, directory)
        return FileProvider.getUriForFile(context, authority, file)
    }

    /** Deletes the file behind [uri] if it is one of ours. Any other URI is left alone. */
    fun delete(uri: Uri) {
        if (uri.authority != authority) return
        val name = uri.lastPathSegment ?: return
        File(directory, name).delete()
    }

    fun clear() {
        directory.listFiles()?.forEach { it.delete() }
    }

    private companion object {
        const val DIRECTORY = "report_photos"
        const val AUTHORITY_SUFFIX = ".fileprovider"
        const val FILE_PREFIX = "report_"
        const val FILE_SUFFIX = ".jpg"
    }
}
