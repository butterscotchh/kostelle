package org.umn.utsmap.ui.screen.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.ui.components.AuthRoleSelector
import org.umn.utsmap.ui.components.EmailTextField
import org.umn.utsmap.ui.components.MessageBanner
import org.umn.utsmap.ui.components.PasswordTextField
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.EarthyBrownDark
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: AuthViewModel = viewModel(),
    onBackClick: () -> Unit,
    onNavigateToLogin: (UserRole) -> Unit,
    onRegisterSuccess: (UserRole) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    val isOwner = state.role == UserRole.OWNER

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isOwner) "Daftar Mitra Pemilik" else "Daftar Pencari Kos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("register_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isOwner) MutedGreen.copy(alpha = 0.16f) else EarthyBrown.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (isOwner) "Portal Mitra Pemilik" else "Akun Pencari Kos",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOwner) MutedGreenDark else EarthyBrown
                        )
                    }
                    Text(
                        text = if (isOwner) "Daftar sebagai Pemilik Kos" else "Buat Akun Pencari Kos",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EarthyBrownDark
                    )
                    Text(
                        text = if (isOwner) {
                            "Kelola properti, ketersediaan kamar, dan tagihan penghuni lebih terstruktur."
                        } else {
                            "Simpan kos favorit, ajukan sewa, dan pantau tagihan bulanan dengan mudah."
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AuthRoleSelector(
                    selectedRole = state.role,
                    onRoleSelected = { viewModel.updateRole(it) },
                    tenantTag = "tab_register_role_tenant",
                    ownerTag = "tab_register_role_owner"
                )

                state.errorMessage?.let { MessageBanner(message = it, isError = true) }
                state.infoMessage?.let { MessageBanner(message = it, isError = false) }

                OutlinedTextField(
                    value = state.fullName,
                    onValueChange = { viewModel.updateFullName(it) },
                    label = { Text("Nama Lengkap") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = EarthyBrown) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EarthyBrown,
                        unfocusedBorderColor = OutlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_name_input")
                )

                EmailTextField(
                    value = state.email,
                    onValueChange = { viewModel.updateEmail(it) },
                    modifier = Modifier.testTag("register_email_input")
                )

                PasswordTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        viewModel.clearMessages()
                    },
                    label = "Kata Sandi (min. 6 karakter)",
                    modifier = Modifier.testTag("register_password_input")
                )

                PasswordTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        viewModel.clearMessages()
                    },
                    label = "Konfirmasi Kata Sandi",
                    modifier = Modifier.testTag("register_confirm_password_input")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        viewModel.register(password, confirmPassword) { role ->
                            password = ""
                            confirmPassword = ""
                            onRegisterSuccess(role)
                        }
                    },
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_register_submit"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Mendaftarkan...",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    } else {
                        Text(
                            text = if (isOwner) "Daftar Mitra Pemilik" else "Buat Akun",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sudah punya akun?",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { onNavigateToLogin(state.role) },
                        modifier = Modifier.testTag("btn_go_to_login")
                    ) {
                        Text("Masuk di sini", color = EarthyBrown, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
