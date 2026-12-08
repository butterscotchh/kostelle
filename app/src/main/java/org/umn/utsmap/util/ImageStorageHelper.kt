package org.umn.utsmap.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {
    private const val UPLOADS_DIR = "uploads"
    private const val CAMERA_DIR = "camera"

    suspend fun copyUriToInternalStorage(
        context: Context,
        sourceUri: Uri,
        prefix: String
    ): String? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val dir = File(appContext.filesDir, UPLOADS_DIR).apply {
            if (!exists()) mkdirs()
        }
        val extension = resolveExtension(appContext, sourceUri)
        val destination = File(dir, "${prefix}_${UUID.randomUUID()}.$extension")

        runCatching {
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destination).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            if (destination.exists() && destination.length() > 0L) {
                destination.absolutePath
            } else {
                destination.delete()
                null
            }
        }.getOrElse {
            destination.delete()
            null
        }
    }

    fun createCameraTempImageFile(context: Context, prefix: String): File {
        val dir = File(context.applicationContext.cacheDir, CAMERA_DIR).apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
    }

    fun cleanupTempFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    fun isPdfFile(pathOrUri: String): Boolean {
        val clean = pathOrUri.trim().substringBefore('?').substringBefore('#').lowercase()
        return clean.endsWith(".pdf")
    }

    fun extractFileName(pathOrUri: String): String {
        val clean = pathOrUri.trim().substringBefore('?').substringBefore('#')
        return clean.substringAfterLast('/').ifBlank { "dokumen_ktp" }
    }

    fun resolveImageModel(pathOrUri: String): Any? {
        val trimmed = pathOrUri.trim()
        if (trimmed.isEmpty()) return null
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("/") -> {
                val file = File(trimmed)
                if (file.exists()) file else null
            }
            else -> Uri.parse(trimmed)
        }
    }

    private fun resolveExtension(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        if (mime.contains("pdf")) return "pdf"
        if (mime.contains("png")) return "png"
        if (mime.contains("webp")) return "webp"
        if (mime.contains("jpeg") || mime.contains("jpg")) return "jpg"

        val displayName = queryDisplayName(context, uri).orEmpty().lowercase()
        return when {
            displayName.endsWith(".pdf") -> "pdf"
            displayName.endsWith(".png") -> "png"
            displayName.endsWith(".webp") -> "webp"
            else -> "jpg"
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
