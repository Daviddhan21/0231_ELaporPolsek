package com.umy.elaporprambanan.data.repository

import com.umy.elaporprambanan.data.local.SessionDataStore
import com.umy.elaporprambanan.data.model.AuthResponse
import com.umy.elaporprambanan.data.model.LoginRequest
import com.umy.elaporprambanan.data.model.RefreshTokenRequest
import com.umy.elaporprambanan.data.model.RegisterRequest
import com.umy.elaporprambanan.data.remote.ApiService
import kotlinx.coroutines.flow.firstOrNull
import org.json.JSONObject

class AuthRepository(
    private val apiService: ApiService,
    private val sessionDataStore: SessionDataStore
) {
    suspend fun login(
        identifier: String,
        password: String,
        isOfficerMode: Boolean,
        rememberMe: Boolean = true
    ): Result<AuthResponse> {
        return try {
            val request = LoginRequest(
                identifier = identifier.trim(),
                password = password,
                loginAs = if (isOfficerMode) "OFFICER" else "PELAPOR"
            )
            val response = apiService.login(request)
            if (response.isSuccessful && response.body()?.success == true) {
                val body = response.body()!!
                val authData = body.data!!
                sessionDataStore.saveSession(
                    accessToken = authData.accessToken,
                    refreshToken = authData.refreshToken,
                    role = authData.user.role,
                    name = authData.user.fullName,
                    userId = authData.user.userId,
                    rememberMe = rememberMe
                )
                Result.success(body)
            } else {
                val errMsg = parseErrorMessage(response.errorBody()?.string(), "Login gagal (${response.code()})")
                Result.failure(Exception(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Koneksi server gagal: ${e.localizedMessage}"))
        }
    }

    /**
     * Dipanggil saat aplikasi baru dibuka:
     * - Jika rememberMe == false -> hapus sesi lama & kembalikan null (masuk ke Login).
     * - Jika rememberMe == true -> hit POST auth/refresh untuk memperbarui accessToken & refreshToken.
     */
    suspend fun refreshSessionOnStartup(): String? {
        val rememberMe = sessionDataStore.rememberMeFlow.firstOrNull() ?: true
        val savedRefreshToken = sessionDataStore.refreshTokenFlow.firstOrNull()
        val savedRole = sessionDataStore.userRoleFlow.firstOrNull()

        if (!rememberMe || savedRefreshToken.isNullOrBlank() || savedRole.isNullOrBlank()) {
            sessionDataStore.clearSession()
            return null
        }

        return try {
            val res = apiService.refreshToken(RefreshTokenRequest(savedRefreshToken))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                val newData = res.body()!!.data!!
                sessionDataStore.saveSession(
                    accessToken = newData.accessToken,
                    refreshToken = newData.refreshToken,
                    role = newData.user.role,
                    name = newData.user.fullName,
                    userId = newData.user.userId,
                    rememberMe = true
                )
                newData.user.role
            } else {
                // Token kedaluwarsa atau dicabut server -> paksa login ulang
                sessionDataStore.clearSession()
                null
            }
        } catch (_: Exception) {
            // Jika server sedang offline saat startup tapi sesi masih tersimpan, tetap izinkan masuk offline-view
            savedRole
        }
    }

    suspend fun register(
        nik: String,
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String
    ): Result<AuthResponse> {
        return try {
            val request = RegisterRequest(
                nik = nik.trim(),
                fullName = fullName.trim(),
                email = email.trim(),
                phoneNumber = phoneNumber.trim(),
                password = password
            )
            val response = apiService.register(request)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(response.body()!!)
            } else {
                val errMsg = parseErrorMessage(response.errorBody()?.string(), "Registrasi gagal (${response.code()})")
                Result.failure(Exception(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Koneksi server gagal: ${e.localizedMessage}"))
        }
    }

    suspend fun logout() {
        sessionDataStore.clearSession()
    }

    private fun parseErrorMessage(errorJson: String?, fallback: String): String {
        if (errorJson.isNullOrBlank()) return fallback
        return try {
            JSONObject(errorJson).optString("message", fallback)
        } catch (_: Exception) {
            fallback
        }
    }
}