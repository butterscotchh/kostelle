package org.umn.utsmap.ui.screen.owner

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.ui.components.EditProfileBottomSheet
import org.umn.utsmap.ui.components.NotificationPermissionPromptCard
import org.umn.utsmap.ui.components.OwnerBottomBar
import org.umn.utsmap.ui.components.ProfileAvatar
import org.umn.utsmap.ui.components.ProfileInfoRow
import org.umn.utsmap.ui.components.StatSummaryCard
import org.umn.utsmap.ui.components.rememberImageUploadLauncher
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerAccountScreen(
    viewModel: OwnerAccountViewModel = viewModel(),
    onLogoutClick: () -> Unit,
    onTabSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditProfileSheet by remember { mutableStateOf(false) }

    val pickAvatar = rememberImageUploadLauncher(
        folder = "avatars",
        prefix = "pfp_owner",
        errorMessage = "Gagal menyimpan foto profil"
    ) { uploaded ->
        viewModel.updateProfileImage(uploaded.displayPathOrUrl)
        val msg = if (uploaded.uploadedToRemote) {
            "Foto profil pemilik berhasil diunggah ke cloud"
        } else {
            "Foto profil pemilik disimpan secara lokal"
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Akun Pemilik", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            OwnerBottomBar(selectedTab = 3, onTabSelected = onTabSelected)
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
                        isOwner = true,
                        size = 60.dp,
                        showEditBadge = true,
                        onClick = pickAvatar,
                        modifier = Modifier.testTag("owner_profile_avatar")
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = state.ownerName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            text = state.ownerEmail,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.phoneNumber.isNotBlank()) {
                            Text(
                                text = state.phoneNumber,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MutedGreen.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Mitra Pemilik Kos",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MutedGreenDark
                            )
                        }
                    }
                    IconButton(
                        onClick = { showEditProfileSheet = true },
                        modifier = Modifier.testTag("btn_owner_edit_profile")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profil Pemilik",
                            tint = EarthyBrown
                        )
                    }
                }
            }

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
                        Text("Profil Pengelola", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        TextButton(
                            onClick = { showEditProfileSheet = true },
                            modifier = Modifier.testTag("btn_owner_edit_profile_text")
                        ) {
                            Text("Ubah Profil", color = EarthyBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider(color = OutlineBorder)
                    ProfileInfoRow("No. Telepon", state.phoneNumber.ifBlank { "Belum diisi" })
                    ProfileInfoRow("Alamat Pengelola", state.address.ifBlank { "Belum diisi" })
                    ProfileInfoRow("Nama Usaha", state.occupationOrBusiness.ifBlank { "Belum diisi" })
                    ProfileInfoRow("Rekening Pencairan", state.emergencyOrBankInfo.ifBlank { "Belum diisi" })
                    if (state.bio.isNotBlank()) {
                        ProfileInfoRow("Catatan", state.bio)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatSummaryCard(
                    label = "Properti",
                    value = state.totalProperties.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatSummaryCard(
                    label = "Total Kamar",
                    value = state.totalRooms.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatSummaryCard(
                    label = "Menunggu ACC",
                    value = state.pendingApplications.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ringkasan Kemitraan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        text = "Total pemasukan terverifikasi: ${formatRupiah(state.totalRevenue)}",
                        fontSize = 13.sp,
                        color = EarthyBrown,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Akun Mitra Pemilik terpisah dari akun Pencari Kos demi keamanan data properti dan pencatatan transaksi.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp
                    )
                }
            }

            NotificationPermissionPromptCard()

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    viewModel.logout()
                    onLogoutClick()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_owner_account_logout"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.size(8.dp))
                Text("Keluar Akun", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showEditProfileSheet) {
        EditProfileBottomSheet(
            role = UserRole.OWNER,
            email = state.ownerEmail,
            initialFullName = state.ownerName,
            initialPhoneNumber = state.phoneNumber,
            initialAddress = state.address,
            initialOccupationOrBusiness = state.occupationOrBusiness,
            initialEmergencyOrBankInfo = state.emergencyOrBankInfo,
            initialBio = state.bio,
            initialProfileImageUri = state.profileImageUri,
            onDismiss = { showEditProfileSheet = false },
            onSave = { name, phone, address, business, bank, bio, profileImageUri ->
                viewModel.updateProfile(
                    fullName = name,
                    phoneNumber = phone,
                    address = address,
                    occupationOrBusiness = business,
                    emergencyOrBankInfo = bank,
                    bio = bio,
                    profileImageUri = profileImageUri
                )
                showEditProfileSheet = false
                Toast.makeText(context, "Profil pemilik kos berhasil diperbarui", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
