package com.umy.elaporprambanan.data.remote

import com.umy.elaporprambanan.data.local.SessionDataStore
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val sessionDataStore: SessionDataStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        val token: String? = runBlocking {
            sessionDataStore.accessTokenFlow.firstOrNull()
        }

        val requestBuilder = originalRequest.newBuilder()
        if (!token.isNullOrBlank()) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }

        val response = chain.proceed(requestBuilder.build())

        val isAuthEndpoint = path.endsWith("/login") || path.endsWith("/register") || path.endsWith("/refresh")
        if (response.code == 401 && !isAuthEndpoint && !token.isNullOrBlank()) {
            runBlocking {
                sessionDataStore.clearSession()
            }
        }

        return response
    }
}