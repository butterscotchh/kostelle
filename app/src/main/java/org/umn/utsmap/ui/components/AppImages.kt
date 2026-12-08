package org.umn.utsmap.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import org.umn.utsmap.data.remote.ImageRepository
import org.umn.utsmap.data.remote.ImageUploadResult
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.util.ImageStorageHelper
import java.io.File

@Composable
fun KosPhoto(
    kosId: Int,
    imageRes: String,
    imageUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val fallbackResId = resolveKosImageRes(kosId, imageRes)
    KosImagePreview(
        imageUri = imageUri,
        fallbackResId = fallbackResId,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}

@Composable
fun KosImagePreview(
    imageUri: String,
    @DrawableRes fallbackResId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val model = remember(imageUri) { ImageStorageHelper.resolveImageModel(imageUri) }
    if (model != null) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(model)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            placeholder = painterResource(id = fallbackResId),
            error = painterResource(id = fallbackResId),
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Image(
            painter = painterResource(id = fallbackResId),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
fun ProfileAvatar(
    imageUri: String,
    isOwner: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val model = remember(imageUri) { ImageStorageHelper.resolveImageModel(imageUri) }
    val baseModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }

    Box(
        modifier = baseModifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = EarthyBrown.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, OutlineBorder),
            modifier = Modifier.fillMaxSize()
        ) {
            if (model != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(model)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Foto Profil",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (isOwner) Icons.Default.Business else Icons.Default.Person,
                        contentDescription = "Foto Profil",
                        tint = EarthyBrown,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
        }

        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(EarthyBrown)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Ubah Foto Profil",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun rememberImageUploadLauncher(
    folder: String,
    prefix: String,
    errorMessage: String,
    onUploaded: (ImageUploadResult) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val uploaded = ImageRepository.saveAndUploadImage(
                    context = context,
                    sourceUri = uri,
                    folder = folder,
                    prefix = prefix
                )
                if (uploaded != null) {
                    onUploaded(uploaded)
                } else {
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    return {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

@Composable
fun rememberDocumentUploadLauncher(
    folder: String,
    prefix: String,
    mimeTypes: Array<String> = arrayOf("image/*", "application/pdf"),
    errorMessage: String,
    onUploaded: (ImageUploadResult) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val uploaded = ImageRepository.saveAndUploadImage(
                    context = context,
                    sourceUri = uri,
                    folder = folder,
                    prefix = prefix
                )
                if (uploaded != null) {
                    onUploaded(uploaded)
                } else {
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    return {
        runCatching {
            launcher.launch(mimeTypes)
        }.onFailure {
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun rememberCameraCaptureLauncher(
    folder: String,
    prefix: String,
    errorMessage: String,
    onPermissionDenied: () -> Unit = {},
    onUploaded: (ImageUploadResult) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var pendingCapturePath by rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedPath = pendingCapturePath
        pendingCapturePath = null
        if (success && !capturedPath.isNullOrBlank()) {
            coroutineScope.launch {
                val uploaded = ImageRepository.saveAndUploadImage(
                    context = context,
                    sourceUri = Uri.fromFile(File(capturedPath)),
                    folder = folder,
                    prefix = prefix
                )
                ImageStorageHelper.cleanupTempFile(capturedPath)
                if (uploaded != null) {
                    onUploaded(uploaded)
                } else {
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            ImageStorageHelper.cleanupTempFile(capturedPath)
        }
    }

    fun launchCameraInternal() {
        runCatching {
            val tempFile = ImageStorageHelper.createCameraTempImageFile(context, prefix)
            pendingCapturePath = tempFile.absolutePath
            val authority = "${context.packageName}.fileprovider"
            val outputUri = FileProvider.getUriForFile(context, authority, tempFile)
            takePictureLauncher.launch(outputUri)
        }.onFailure {
            ImageStorageHelper.cleanupTempFile(pendingCapturePath)
            pendingCapturePath = null
            Toast.makeText(context, "Kamera tidak tersedia pada perangkat ini", Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraInternal()
        } else {
            onPermissionDenied()
        }
    }

    return {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraInternal()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
}
