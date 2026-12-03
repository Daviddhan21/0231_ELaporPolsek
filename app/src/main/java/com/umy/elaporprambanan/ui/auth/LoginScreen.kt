package com.umy.elaporprambanan.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.umy.elaporprambanan.data.remote.ApiConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
    onLoginSuccess: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLocalServer by remember { mutableStateOf(ApiConfig.isLocalDemoMode) }
    val navy = Color(0xFF1B365D)

    LaunchedEffect(state.loggedInRole) {
        state.loggedInRole?.let { onLoginSuccess(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isOfficerMode) "Portal Petugas Polsek Prambanan"
                        else "E-Lapor Polsek Prambanan",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = navy),
                actions = {
                    // REQ-AUTH-03: Tombol ikon kecil Officer di pojok kanan atas
                    IconButton(onClick = {
                        identifier = ""
                        password = ""
                        viewModel.toggleOfficerMode()
                    }) {
                        Icon(
                            imageVector = if (state.isOfficerMode) Icons.Default.Person else Icons.Default.Security,
                            contentDescription = "Switch Mode Officer/Warga",
                            tint = Color.White
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (state.isOfficerMode) "Login Anggota Polsek (NRP)" else "Login Pelapor (Warga)",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = navy
            )
            Text(
                text = "Resor Kota Klaten — Layanan Pengaduan & Tanggap Darurat",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(if (state.isOfficerMode) "NRP Petugas" else "Email Warga") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            state.errorMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { viewModel.login(identifier, password) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = navy),
                enabled = !state.isLoading
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                } else {
                    Text("Masuk")
                }
            }

            Spacer(Modifier.height(10.dp))
            // REQ-AUTH-05: Quick Demo Data Switcher
            OutlinedButton(
                onClick = {
                    if (state.isOfficerMode) {
                        identifier = "89040231"
                        password = "password123"
                    } else {
                        identifier = "warga.prambanan@gmail.com"
                        password = "password123"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.isOfficerMode) "Auto-Fill Demo Petugas" else "Auto-Fill Demo Warga")
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLocalServer) "Server: Local Hotspot" else "Server: Cloud Hosting",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.DarkGray
                )
                Switch(
                    checked = isLocalServer,
                    onCheckedChange = {
                        isLocalServer = it
                        ApiConfig.isLocalDemoMode = it
                    }
                )
            }

            if (!state.isOfficerMode) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        viewModel.clearMessages()
                        onNavigateToRegister()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Belum punya akun? Daftar Warga (NIK)")
                }
            }
        }
    }
}