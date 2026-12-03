package com.umy.elaporprambanan.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WargaMainScreen(
    userName: String,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val navy = Color(0xFF1B365D)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("E-Lapor Polsek Prambanan", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text("Pelapor: $userName", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelSmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = navy),
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Map, contentDescription = "Peta") },
                    label = { Text("Peta Aktif") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = "Riwayat") },
                    label = { Text("Riwayat") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Warning, contentDescription = "Emergency SOS") },
                    label = { Text("SOS 110") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val label = when (selectedTab) {
                0 -> "Peta Insiden Aktif Polsek Prambanan (-7.7547, 110.4912)\n(Siap integrasi Map SDK pada Minggu 4)"
                1 -> "Riwayat Laporan & Timeline Audit Trail\n(Siap integrasi CRUDS pada Minggu 4)"
                else -> "Emergency SOS Quick-Dial (SPKT Polsek Prambanan / 110)\n(Siap integrasi Intent ACTION_DIAL pada Minggu 4)"
            }
            Text(text = label, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
        }
    }
}