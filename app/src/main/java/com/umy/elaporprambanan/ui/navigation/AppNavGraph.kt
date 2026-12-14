package com.umy.elaporprambanan.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.umy.elaporprambanan.data.local.SessionDataStore
import com.umy.elaporprambanan.data.remote.ApiService
import com.umy.elaporprambanan.data.remote.RetrofitClient
import com.umy.elaporprambanan.data.repository.ReportRepository
import com.umy.elaporprambanan.ui.auth.AuthViewModel
import com.umy.elaporprambanan.ui.auth.LoginScreen
import com.umy.elaporprambanan.ui.auth.RegisterScreen
import com.umy.elaporprambanan.ui.dashboard.OfficerDashboardScreen
import com.umy.elaporprambanan.ui.dashboard.WargaMainScreen
import com.umy.elaporprambanan.ui.report.ReportViewModel
import com.umy.elaporprambanan.ui.report.ReportViewModelFactory

@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel,
    sessionPrefs: SessionDataStore
) {
    val navController = rememberNavController()
    var startDest by remember { mutableStateOf<String?>(null) }
    val userName by sessionPrefs.userNameFlow.collectAsState(initial = "Pengguna")
    val userId by sessionPrefs.userIdFlow.collectAsState(initial = "")
    val accessToken by sessionPrefs.accessTokenFlow.collectAsState(initial = "LOADING")

    val reportViewModel: ReportViewModel = viewModel(
        factory = remember(sessionPrefs) {
            val apiService = RetrofitClient.getRetrofit(sessionPrefs).create(ApiService::class.java)
            ReportViewModelFactory(ReportRepository(apiService))
        }
    )

    LaunchedEffect(Unit) {
        authViewModel.restoreAndRefreshSession { activeRole ->
            startDest = when (activeRole) {
                "OFFICER" -> "officer_dashboard"
                "PELAPOR" -> "warga_home"
                else -> "login"
            }
        }
    }

    // Otomatis kembali ke layar Login apabila token dihapus / sesi berakhir di tengah penggunaan
    LaunchedEffect(startDest, accessToken) {
        if (startDest != null && accessToken != "LOADING" && accessToken.isNullOrBlank()) {
            authViewModel.resetAuthState()
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (currentRoute != null && currentRoute != "login" && currentRoute != "register") {
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                }
            }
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
                currentUserId = userId ?: "",
                reportViewModel = reportViewModel,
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
                reportViewModel = reportViewModel,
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