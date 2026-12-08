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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AuthViewModel = viewModel(),
    onBackClick: () -> Unit,
    onNavigateToRegister: (UserRole) -> Unit,
    onLoginSuccess: (UserRole) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var password by remember { mutableStateOf("") }
    var showForgotPasswordSheet by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetNewPassword by remember { mutableStateOf("") }
    var resetConfirmPassword by remember { mutableStateOf("") }
    val isOwner = state.role == UserRole.OWNER

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isOwner) "Masuk Mitra Pemilik" else "Masuk Pencari Kos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("login_back_btn")) {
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
                        text = if (isOwner) "Masuk ke Portal Pemilik" else "Masuk ke Kostelle",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EarthyBrownDark
                    )
                    Text(
                        text = if (isOwner) {
                            "Kelola kamar, setujui pengajuan sewa, dan pantau pembayaran penghuni."
                        } else {
                            "Masuk untuk mengajukan sewa kamar dan memantau tagihan bulanan Anda."
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AuthRoleSelector(
                    selectedRole = state.role,
                    onRoleSelected = { viewModel.updateRole(it) },
                    tenantTag = "tab_login_role_tenant",
                    ownerTag = "tab_login_role_owner"
                )

                state.errorMessage?.let { MessageBanner(message = it, isError = true) }
                state.infoMessage?.let { MessageBanner(message = it, isError = false) }

                EmailTextField(
                    value = state.email,
                    onValueChange = { viewModel.updateEmail(it) },
                    modifier = Modifier.testTag("login_email_input")
                )

                PasswordTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        viewModel.clearMessages()
                    },
                    modifier = Modifier.testTag("login_password_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            resetEmail = state.email
                            resetNewPassword = ""
                            resetConfirmPassword = ""
                            viewModel.clearResetError()
                            showForgotPasswordSheet = true
                        },
                        modifier = Modifier.testTag("btn_forgot_password")
                    ) {
                        Text(
                            text = "Lupa Kata Sandi?",
                            color = EarthyBrown,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }

                Button(
                    onClick = {
                        viewModel.login(password) { role ->
                            password = ""
                            onLoginSuccess(role)
                        }
                    },
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_login_submit"),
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
                            text = "Memproses...",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    } else {
                        Text(
                            text = if (isOwner) "Masuk ke Dashboard" else "Masuk",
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
                        text = "Belum punya akun?",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { onNavigateToRegister(state.role) },
                        modifier = Modifier.testTag("btn_go_to_register")
                    ) {
                        Text("Daftar di sini", color = EarthyBrown, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showForgotPasswordSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                if (!state.isResettingPassword) {
                    showForgotPasswordSheet = false
                }
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Atur Ulang Kata Sandi",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EarthyBrownDark
                )
                Text(
                    text = "Masukkan email akun Anda dan tentukan kata sandi baru secara langsung.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                state.resetPasswordError?.let { MessageBanner(message = it, isError = true) }

                EmailTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        viewModel.clearResetError()
                    },
                    modifier = Modifier.testTag("reset_email_input")
                )

                PasswordTextField(
                    value = resetNewPassword,
                    onValueChange = {
                        resetNewPassword = it
                        viewModel.clearResetError()
                    },
                    label = "Kata Sandi Baru",
                    modifier = Modifier.testTag("reset_new_password_input")
                )

                PasswordTextField(
                    value = resetConfirmPassword,
                    onValueChange = {
                        resetConfirmPassword = it
                        viewModel.clearResetError()
                    },
                    label = "Konfirmasi Kata Sandi Baru",
                    modifier = Modifier.testTag("reset_confirm_password_input")
                )

                Button(
                    onClick = {
                        viewModel.resetPasswordDirect(
                            email = resetEmail,
                            newPassword = resetNewPassword,
                            confirmPassword = resetConfirmPassword
                        ) {
                            password = ""
                            resetNewPassword = ""
                            resetConfirmPassword = ""
                            showForgotPasswordSheet = false
                        }
                    },
                    enabled = !state.isResettingPassword,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_reset_password_submit"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                ) {
                    if (state.isResettingPassword) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Menyimpan...", fontWeight = FontWeight.Bold, color = Color.White)
                    } else {
                        Text("Simpan Kata Sandi Baru", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                TextButton(
                    onClick = { showForgotPasswordSheet = false },
                    enabled = !state.isResettingPassword,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
