package com.umy.elaporprambanan.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "elapor_session_prefs")

class SessionDataStore(private val context: Context) {
    companion object {
        val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val KEY_USER_ROLE = stringPreferencesKey("user_role") // PELAPOR | OFFICER
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_REMEMBER_ME = booleanPreferencesKey("remember_me")
        val KEY_IS_LOCAL_MODE = booleanPreferencesKey("is_local_mode")

        private const val LOCAL_HOTSPOT_URL = "http://10.0.2.2:3000/api/"
        private const val CLOUD_BASE_URL = "https://api-elapor-prambanan.up.railway.app/api/"
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_ACCESS_TOKEN] }
    val refreshTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_REFRESH_TOKEN] }
    val userRoleFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_ROLE] }
    val userNameFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_NAME] }
    val userIdFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_ID] }
    val rememberMeFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_REMEMBER_ME] ?: true }

    suspend fun getBaseUrl(): String {
        val isLocal = context.dataStore.data.map { it[KEY_IS_LOCAL_MODE] ?: true }.firstOrNull() ?: true
        return if (isLocal) LOCAL_HOTSPOT_URL else CLOUD_BASE_URL
    }

    suspend fun setLocalDemoMode(isLocal: Boolean) {
        context.dataStore.edit { it[KEY_IS_LOCAL_MODE] = isLocal }
    }

    suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        role: String,
        name: String,
        userId: String,
        rememberMe: Boolean = true
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
            prefs[KEY_USER_ROLE] = role
            prefs[KEY_USER_NAME] = name
            prefs[KEY_USER_ID] = userId
            prefs[KEY_REMEMBER_ME] = rememberMe
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            val keepLocalMode = prefs[KEY_IS_LOCAL_MODE] ?: true
            prefs.clear()
            prefs[KEY_IS_LOCAL_MODE] = keepLocalMode
        }
    }
}