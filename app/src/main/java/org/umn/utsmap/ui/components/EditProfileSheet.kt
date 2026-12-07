package org.umn.utsmap.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.util.ImageStorageHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileBottomSheet(
    role: UserRole,
    email: String,
    initialFullName: String,
    initialPhoneNumber: String,
    initialAddress: String,
    initialOccupationOrBusiness: String,
    initialEmergencyOrBankInfo: String,
    initialBio: String,
    initialProfileImageUri: String = "",
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phoneNumber: String,
        address: String,
        occupationOrBusiness: String,
        emergencyOrBankInfo: String,
        bio: String,
        profileImageUri: String
    ) -> Unit
) {
    val isOwner = role == UserRole.OWNER
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var fullName by remember(initialFullName) { mutableStateOf(initialFullName) }
    var phoneNumber by remember(initialPhoneNumber) { mutableStateOf(initialPhoneNumber) }
    var address by remember(initialAddress) { mutableStateOf(initialAddress) }
    var occupationOrBusiness by remember(initialOccupationOrBusiness) {
        mutableStateOf(initialOccupationOrBusiness)
    }
    var emergencyOrBankInfo by remember(initialEmergencyOrBankInfo) {
        mutableStateOf(initialEmergencyOrBankInfo)
    }
    var bio by remember(initialBio) { mutableStateOf(initialBio) }
    var profileImageUri by remember(initialProfileImageUri) { mutableStateOf(initialProfileImageUri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val uploaded = org.umn.utsmap.data.remote.ImageRepository.saveAndUploadImage(
                    context = context,
                    sourceUri = uri,
                    folder = "avatars",
                    prefix = "pfp"
                )
                if (uploaded != null) {
                    profileImageUri = uploaded.displayPathOrUrl
                } else {
                    Toast.makeText(context, "Gagal memproses foto profil", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val isPhoneValid = phoneNumber.isBlank() || (phoneNumber.length >= 9 && phoneNumber.all { it.isDigit() })
    val canSave = fullName.isNotBlank() && isPhoneValid

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isOwner) "Edit Profil Pemilik Kos" else "Edit Profil Pencari Kos",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProfileAvatar(
                    imageUri = profileImageUri,
                    isOwner = isOwner,
                    size = 68.dp,
                    showEditBadge = true,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OutlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("btn_pick_profile_photo")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = EarthyBrown,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (profileImageUri.isBlank()) "Upload Foto Profil" else "Ganti Foto Profil",
                            color = EarthyBrown,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (profileImageUri.isNotBlank()) {
                        TextButton(
                            onClick = { profileImageUri = "" },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Text("Hapus foto profil", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = { Text("Email Akun") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Nama Lengkap *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_edit_full_name"),
                shape = RoundedCornerShape(12.dp),
                isError = fullName.isBlank(),
                supportingText = {
                    if (fullName.isBlank()) {
                        Text("Nama lengkap tidak boleh kosong", color = MaterialTheme.colorScheme.error)
                    }
                },
                singleLine = true
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { input ->
                    if (input.all { it.isDigit() }) phoneNumber = input
                },
                label = { Text("Nomor Telepon / WhatsApp") },
                placeholder = { Text("Contoh: 081234567890") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_edit_phone"),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = !isPhoneValid,
                supportingText = {
                    if (!isPhoneValid) {
                        Text("Minimal 9 digit angka", color = MaterialTheme.colorScheme.error)
                    }
                },
                singleLine = true
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(if (isOwner) "Alamat Pengelola / Kantor" else "Alamat Domisili / Kota Asal") },
                placeholder = { Text("Contoh: Jl. Kaliurang, Sleman") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_edit_address"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = occupationOrBusiness,
                onValueChange = { occupationOrBusiness = it },
                label = { Text(if (isOwner) "Nama Usaha / Brand Kos" else "Pekerjaan / Kampus") },
                placeholder = { Text(if (isOwner) "Contoh: Kostella Properti" else "Contoh: Mahasiswa UMN") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_edit_occupation"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = emergencyOrBankInfo,
                onValueChange = { emergencyOrBankInfo = it },
                label = { Text(if (isOwner) "Rekening Pencairan Sewa" else "Kontak Darurat") },
                placeholder = { Text(if (isOwner) "Contoh: BCA 8808012345" else "Contoh: Orang Tua · 0813...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_edit_extra"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio / Catatan Tambahan") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_edit_bio"),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        onSave(
                            fullName,
                            phoneNumber,
                            address,
                            occupationOrBusiness,
                            emergencyOrBankInfo,
                            bio,
                            profileImageUri
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_save_profile"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                ) {
                    Text("Simpan Profil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
