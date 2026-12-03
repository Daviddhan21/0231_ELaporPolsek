package com.umy.elaporprambanan.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficerDashboardScreen(
    officerName: String,
    onLogout: () -> Unit
) {
    val navy = Color(0xFF1B365D)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Dashboard SPKT / Officer", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text("Personel: $officerName", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelSmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = navy),
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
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
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Antrean Prioritas Aduan (CRITICAL -> LOW)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = navy
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Autentikasi Role OFFICER aktif. Modul verifikasi & upload foto TKP siap diintegrasikan pada Minggu 4.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}