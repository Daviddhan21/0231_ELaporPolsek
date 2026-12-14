package com.umy.elaporprambanan.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.umy.elaporprambanan.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isOfficerMode: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val loggedInRole: String? = null
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun toggleOfficerMode() {
        _uiState.update {
            it.copy(
                isOfficerMode = !it.isOfficerMode,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun login(identifier: String, password: String, rememberMe: Boolean = true) {
        if (identifier.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Email/NRP dan password wajib diisi.") }
            return
        }
        val officerMode = _uiState.value.isOfficerMode
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.login(identifier, password, officerMode, rememberMe)
            result.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loggedInRole = res.data?.user?.role,
                        successMessage = res.message
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message
                    )
                }
            }
        }
    }

    fun restoreAndRefreshSession(onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val activeRole = repository.refreshSessionOnStartup()
            onResult(activeRole)
        }
    }

    fun register(
        nik: String,
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        onRegistered: () -> Unit = {}
    ) {
        if (nik.length != 16 || !nik.all { it.isDigit() }) {
            _uiState.update { it.copy(errorMessage = "NIK wajib 16 digit angka.") }
            return
        }
        if (fullName.isBlank() || email.isBlank() || phoneNumber.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Semua kolom wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.register(nik, fullName, email, phoneNumber, password)
            result.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        successMessage = res.message ?: "Registrasi berhasil, silakan login."
                    )
                }
                onRegistered()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message
                    )
                }
            }
        }
    }

    fun resetAuthState() {
        _uiState.value = AuthUiState()
    }

    fun logout(onLoggedOut: () -> Unit = {}) {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState()
            onLoggedOut()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}

class AuthViewModelFactory(private val repository: AuthRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return AuthViewModel(repository) as T
    }
}