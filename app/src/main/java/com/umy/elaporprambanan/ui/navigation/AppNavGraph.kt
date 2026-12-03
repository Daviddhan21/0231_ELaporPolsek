package com.umy.elaporprambanan.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.umy.elaporprambanan.data.local.SessionDataStore
import com.umy.elaporprambanan.ui.auth.AuthViewModel
import com.umy.elaporprambanan.ui.auth.LoginScreen
import com.umy.elaporprambanan.ui.auth.RegisterScreen
import com.umy.elaporprambanan.ui.dashboard.OfficerDashboardScreen
import com.umy.elaporprambanan.ui.dashboard.WargaMainScreen
import kotlinx.coroutines.flow.firstOrNull

@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel,
    sessionPrefs: SessionDataStore
) {
    val navController = rememberNavController()
    var startDest by remember { mutableStateOf<String?>(null) }
    val userName by sessionPrefs.userNameFlow.collectAsState(initial = "Pengguna")

    LaunchedEffect(Unit) {
        val token = sessionPrefs.accessTokenFlow.firstOrNull()
        val role = sessionPrefs.userRoleFlow.firstOrNull()
        startDest = when {
            !token.isNullOrBlank() && role == "OFFICER" -> "officer_dashboard"
            !token.isNullOrBlank() && role == "PELAPOR" -> "warga_home"
            else -> "login"
        }
    }

    if (startDest == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    NavHost(navController = navController, startDestination = startDest!!) {
        composable("login") {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate("register") },
                onLoginSuccess = { role ->
                    val target = if (role == "OFFICER") "officer_dashboard" else "warga_home"
                    navController.navigate(target) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("register") {
            RegisterScreen(
                viewModel = authViewModel,
                onBackToLogin = { navController.popBackStack() }
            )
        }
        composable("warga_home") {
            WargaMainScreen(
                userName = userName ?: "Warga",
                onLogout = {
                    authViewModel.logout {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable("officer_dashboard") {
            OfficerDashboardScreen(
                officerName = userName ?: "Petugas Polsek",
                onLogout = {
                    authViewModel.logout {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
    }
}