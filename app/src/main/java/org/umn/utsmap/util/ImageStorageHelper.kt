package org.umn.utsmap.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {
    private const val UPLOADS_DIR = "uploads"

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
        return when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
    }
}
