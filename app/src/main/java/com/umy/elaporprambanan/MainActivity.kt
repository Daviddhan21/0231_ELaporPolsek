package com.umy.elaporprambanan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import com.umy.elaporprambanan.data.local.SessionDataStore
import com.umy.elaporprambanan.data.remote.ApiService
import com.umy.elaporprambanan.data.remote.RetrofitClient
import com.umy.elaporprambanan.data.repository.AuthRepository
import com.umy.elaporprambanan.ui.auth.AuthViewModel
import com.umy.elaporprambanan.ui.auth.AuthViewModelFactory
import com.umy.elaporprambanan.ui.navigation.AppNavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionDataStore = SessionDataStore(applicationContext)
        val apiService = RetrofitClient.getRetrofit(sessionDataStore).create(ApiService::class.java)
        val authRepository = AuthRepository(apiService, sessionDataStore)
        val authFactory = AuthViewModelFactory(authRepository)

        setContent {
            MaterialTheme {
                Surface {
                    val authViewModel: AuthViewModel = viewModel(factory = authFactory)
                    AppNavGraph(
                        authViewModel = authViewModel,
                        sessionPrefs = sessionDataStore
                    )
                }
            }
        }
    }
}