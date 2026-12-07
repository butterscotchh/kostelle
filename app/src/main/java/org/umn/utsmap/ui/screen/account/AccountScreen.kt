package org.umn.utsmap.ui.screen.account

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.ui.components.EditProfileBottomSheet
import org.umn.utsmap.ui.components.KostellaBottomBar
import org.umn.utsmap.ui.components.ProfileAvatar
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.WarmOchre
import org.umn.utsmap.ui.theme.WarmOchreDark
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import org.umn.utsmap.data.remote.ImageRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    viewModel: AccountViewModel = viewModel(),
    onKosClick: (Int) -> Unit,
    onLoginClick: () -> Unit = {},
    onRegisterClick: () -> Unit = {},
    onLogoutClick: () -> Unit,
    onTabSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditProfileSheet by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val uploaded = ImageRepository.saveAndUploadImage(
                    context = context,
                    sourceUri = uri,
                    folder = "avatars",
                    prefix = "pfp"
                )
                if (uploaded != null) {
                    viewModel.updateProfileImage(uploaded.displayPathOrUrl)
                    val msg = if (uploaded.uploadedToRemote) {
                        "Foto profil berhasil diunggah ke cloud"
                    } else {
                        "Foto profil disimpan secara lokal"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Gagal menyimpan foto profil", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Akun Pencari Kos", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            KostellaBottomBar(selectedTab = 3, onTabSelected = onTabSelected)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(
                        imageUri = state.profileImageUri,
                        isOwner = false,
                        size = 60.dp,
                        showEditBadge = !state.isGuest,
                        onClick = {
                            if (state.isGuest) {
                                Toast.makeText(
                                    context,
                                    "Masuk akun terlebih dahulu untuk mengubah foto profil.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        modifier = Modifier.testTag("tenant_profile_avatar")
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = state.userName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            text = state.userEmail,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!state.isGuest && state.phoneNumber.isNotBlank()) {
                            Text(
                                text = state.phoneNumber,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (state.isGuest) WarmOchre.copy(alpha = 0.16f) else MutedGreen.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (state.isGuest) "Guest · Pencari Kos" else "Pencari Kos",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.isGuest) WarmOchreDark else MutedGreenDark
                            )
                        }
                    }
                    if (!state.isGuest) {
                        IconButton(
                            onClick = { showEditProfileSheet = true },
                            modifier = Modifier.testTag("btn_tenant_edit_profile")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profil",
                                tint = EarthyBrown
                            )
                        }
                    }
                }
            }

            if (!state.isGuest) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Informasi Pribadi", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            TextButton(
                                onClick = { showEditProfileSheet = true },
                                modifier = Modifier.testTag("btn_tenant_edit_profile_text")
                            ) {
                                Text("Ubah Profil", color = EarthyBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        HorizontalDivider(color = OutlineBorder)
                        ProfileInfoRow("No. Telepon", state.phoneNumber.ifBlank { "Belum diisi" })
                        ProfileInfoRow("Alamat / Kota", state.address.ifBlank { "Belum diisi" })
                        ProfileInfoRow("Pekerjaan / Kampus", state.occupationOrBusiness.ifBlank { "Belum diisi" })
                        ProfileInfoRow("Kontak Darurat", state.emergencyOrBankInfo.ifBlank { "Belum diisi" })
                        if (state.bio.isNotBlank()) {
                            ProfileInfoRow("Catatan", state.bio)
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (state.isSupabaseConfigured && state.pendingSyncCount == 0) {
                                    Icons.Default.CloudDone
                                } else {
                                    Icons.Default.CloudOff
                                },
                                contentDescription = null,
                                tint = if (state.isSupabaseConfigured && state.pendingSyncCount == 0) MutedGreen else EarthyBrown
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = when {
                                        !state.isSupabaseConfigured -> "Penyimpanan Lokal (Offline)"
                                        state.isSyncing -> "Menyinkronkan ke Supabase..."
                                        state.pendingSyncCount > 0 -> "${state.pendingSyncCount} perubahan menunggu sync"
                                        else -> "Data Tersinkronisasi ke Cloud"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                val sub = state.syncError
                                    ?: state.lastSyncedAtLabel.takeIf { it.isNotBlank() }?.let { "Terakhir sync: $it" }
                                    ?: "Room lokal tetap aktif saat offline"
                                Text(
                                    text = sub,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (state.isSupabaseConfigured) {
                            TextButton(
                                onClick = { viewModel.triggerSyncNow() },
                                enabled = !state.isSyncing,
                                modifier = Modifier.testTag("btn_tenant_sync_now")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = EarthyBrown,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Sync", color = EarthyBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccountStatCard(
                    label = "Favorit",
                    value = state.favoriteKos.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                AccountStatCard(
                    label = "Pengajuan",
                    value = state.activeApplicationCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                AccountStatCard(
                    label = "Tagihan Aktif",
                    value = state.unpaidInvoiceCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = EarthyBrown,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(text = "Kos Favorit Tersimpan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                if (state.favoriteKos.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Text(
                            text = "Belum ada kos favorit. Ketuk ikon hati pada kartu kos di tab Cari.",
                            modifier = Modifier.padding(14.dp),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    state.favoriteKos.forEach { kos ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onKosClick(kos.id) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, OutlineBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(kos.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    val distanceText = state.favoriteDistanceLabels[kos.id]?.let { "$it dari Anda" }
                                        ?: kos.distanceToCampus
                                    Text(
                                        distanceText,
                                        fontSize = 12.sp,
                                        color = if (state.favoriteDistanceLabels[kos.id] != null) MutedGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    kos.price,
                                    fontWeight = FontWeight.Bold,
                                    color = EarthyBrown,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (state.isGuest) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRegisterClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_guest_register"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Daftar Akun Pencari Kos", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onLoginClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_guest_login"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EarthyBrown)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = EarthyBrown)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Masuk ke Akun", color = EarthyBrown, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.logoutToLanding()
                            onLogoutClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_back_to_landing"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Text("Kembali ke Halaman Awal", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Button(
                    onClick = {
                        viewModel.logoutToLanding()
                        onLogoutClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_back_to_landing"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Keluar Akun", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showEditProfileSheet && !state.isGuest) {
        EditProfileBottomSheet(
            role = UserRole.TENANT,
            email = state.userEmail,
            initialFullName = state.userName,
            initialPhoneNumber = state.phoneNumber,
            initialAddress = state.address,
            initialOccupationOrBusiness = state.occupationOrBusiness,
            initialEmergencyOrBankInfo = state.emergencyOrBankInfo,
            initialBio = state.bio,
            initialProfileImageUri = state.profileImageUri,
            onDismiss = { showEditProfileSheet = false },
            onSave = { name, phone, address, occupation, emergency, bio, profileImageUri ->
                viewModel.updateProfile(
                    fullName = name,
                    phoneNumber = phone,
                    address = address,
                    occupationOrBusiness = occupation,
                    emergencyOrBankInfo = emergency,
                    bio = bio,
                    profileImageUri = profileImageUri
                )
                showEditProfileSheet = false
                Toast.makeText(context, "Profil pencari kos berhasil diperbarui", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (value == "Belum diisi") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AccountStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = EarthyBrown)
            Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
