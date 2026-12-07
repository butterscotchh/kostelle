package org.umn.utsmap.data.remote

import android.content.Context
import android.net.Uri
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.umn.utsmap.util.ImageStorageHelper
import java.io.File
import java.util.UUID

data class ImageUploadResult(
    val displayPathOrUrl: String,
    val localPath: String,
    val remoteUrl: String? = null,
    val uploadedToRemote: Boolean = false
)

object ImageRepository {
    suspend fun saveAndUploadImage(
        context: Context,
        sourceUri: Uri,
        folder: String,
        prefix: String
    ): ImageUploadResult? = withContext(Dispatchers.IO) {
        val localPath = ImageStorageHelper.copyUriToInternalStorage(context, sourceUri, prefix)
            ?: return@withContext null

        val remoteUrl = uploadLocalFileToSupabase(localPath = localPath, folder = folder, fileKey = prefix)
        ImageUploadResult(
            displayPathOrUrl = remoteUrl ?: localPath,
            localPath = localPath,
            remoteUrl = remoteUrl,
            uploadedToRemote = remoteUrl != null
        )
    }

    suspend fun uploadLocalFileToSupabase(
        localPath: String,
        folder: String,
        fileKey: String
    ): String? = withContext(Dispatchers.IO) {
        val trimmed = localPath.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return@withContext trimmed.takeIf { it.isNotEmpty() }
        }
        val file = File(trimmed)
        if (!file.exists() || file.length() <= 0L) return@withContext null

        val client = SupabaseConfig.clientOrNull ?: return@withContext null
        val userId = client.auth.currentUserOrNull()?.id ?: "shared"
        val ext = file.extension.ifBlank { "jpg" }
        val storagePath = "$folder/$userId/${fileKey}_${UUID.randomUUID()}.$ext"

        runCatching {
            val bytes = file.readBytes()
            val bucket = client.storage.from(SupabaseConfig.STORAGE_BUCKET)
            bucket.upload(storagePath, bytes) {
                upsert = true
            }
            bucket.publicUrl(storagePath)
        }.getOrNull()
    }
}
