package com.umy.elaporprambanan.data.remote

import com.google.gson.Gson
import com.umy.elaporprambanan.data.local.SessionDataStore
import com.umy.elaporprambanan.data.model.AuthResponse
import com.umy.elaporprambanan.data.model.RefreshTokenRequest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val sessionDataStore: SessionDataStore
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath.contains("auth/refresh") ||
            response.request.url.encodedPath.contains("auth/login")
        ) {
            runBlocking { sessionDataStore.clearSession() }
            return null
        }

        if (responseCount(response) >= 2) {
            runBlocking { sessionDataStore.clearSession() }
            return null
        }

        val currentRefreshToken = runBlocking {
            sessionDataStore.refreshTokenFlow.firstOrNull()
        }

        if (currentRefreshToken.isNullOrBlank()) {
            runBlocking { sessionDataStore.clearSession() }
            return null
        }

        return synchronized(this) {
            val baseUrl = runBlocking { sessionDataStore.getBaseUrl() }
            val jsonBody = Gson().toJson(RefreshTokenRequest(currentRefreshToken))
            val refreshRequest = Request.Builder()
                .url("${baseUrl.removeSuffix("/")}/auth/refresh")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            try {
                val refreshResponse = OkHttpClient().newCall(refreshRequest).execute()
                val bodyString = refreshResponse.body?.string()

                if (refreshResponse.isSuccessful && !bodyString.isNullOrBlank()) {
                    val parsed = Gson().fromJson(bodyString, AuthResponse::class.java)
                    val newData = parsed?.data
                    if (parsed?.success == true && newData != null) {
                        runBlocking {
                            val keepRemember = sessionDataStore.rememberMeFlow.firstOrNull() ?: true
                            sessionDataStore.saveSession(
                                accessToken = newData.accessToken,
                                refreshToken = newData.refreshToken,
                                role = newData.user.role,
                                name = newData.user.fullName,
                                userId = newData.user.userId,
                                rememberMe = keepRemember
                            )
                        }
                        return@synchronized response.request.newBuilder()
                            .header("Authorization", "Bearer ${newData.accessToken}")
                            .build()
                    }
                }

                runBlocking { sessionDataStore.clearSession() }
                null
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}