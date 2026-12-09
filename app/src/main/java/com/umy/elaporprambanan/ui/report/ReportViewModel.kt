package com.umy.elaporprambanan.ui.report

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.umy.elaporprambanan.data.model.DuplicateReportInfo
import com.umy.elaporprambanan.data.model.ReportDetailDto
import com.umy.elaporprambanan.data.model.ReportDto
import com.umy.elaporprambanan.data.repository.CreateReportOutcome
import com.umy.elaporprambanan.data.repository.ReportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReportUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val activeMapReports: List<ReportDto> = emptyList(),
    val reports: List<ReportDto> = emptyList(),
    val selectedDetail: ReportDetailDto? = null,
    val duplicateAlert: DuplicateReportInfo? = null,
    val duplicateMessage: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ReportViewModel(private val repository: ReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    fun loadActiveMapReports() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getActiveMapReports()
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoading = false, activeMapReports = list) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun loadReports(
        search: String? = null,
        categoryId: Int? = null,
        status: String? = null,
        mine: Boolean? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getReports(search = search, categoryId = categoryId, status = status, mine = mine)
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoading = false, reports = list) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun loadReportDetail(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, selectedDetail = null) }
            repository.getReportDetail(reportId)
                .onSuccess { detail ->
                    _uiState.update { it.copy(isLoading = false, selectedDetail = detail) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun submitReport(
        context: Context,
        categoryId: Int,
        title: String,
        description: String,
        priorityLevel: String,
        incidentLocation: String,
        latitude: Double,
        longitude: Double,
        isAnonymous: Boolean,
        forceSubmit: Boolean = false,
        imageUri: Uri? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (title.isBlank() || description.isBlank() || incidentLocation.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Judul, kronologi, dan lokasi kejadian wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    errorMessage = null,
                    successMessage = null,
                    duplicateAlert = null,
                    duplicateMessage = null
                )
            }
            when (
                val outcome = repository.createReport(
                    context = context,
                    categoryId = categoryId,
                    title = title,
                    description = description,
                    priorityLevel = priorityLevel,
                    incidentLocation = incidentLocation,
                    latitude = latitude,
                    longitude = longitude,
                    isAnonymous = isAnonymous,
                    forceSubmit = forceSubmit,
                    imageUri = imageUri
                )
            ) {
                is CreateReportOutcome.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = outcome.message
                        )
                    }
                    onSuccess()
                }
                is CreateReportOutcome.DuplicateDetected -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            duplicateAlert = outcome.existing,
                            duplicateMessage = outcome.message
                        )
                    }
                }
                is CreateReportOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = outcome.message
                        )
                    }
                }
            }
        }
    }

    fun updateReport(
        context: Context,
        reportId: String,
        categoryId: Int,
        title: String,
        description: String,
        priorityLevel: String,
        incidentLocation: String,
        imageUri: Uri? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            repository.updateReport(
                context = context,
                reportId = reportId,
                categoryId = categoryId,
                title = title,
                description = description,
                priorityLevel = priorityLevel,
                incidentLocation = incidentLocation,
                imageUri = imageUri
            ).onSuccess { msg ->
                _uiState.update { it.copy(isSubmitting = false, successMessage = msg) }
                onSuccess()
            }.onFailure { err ->
                _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
            }
        }
    }

    fun deleteReport(reportId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            repository.deleteReport(reportId)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isSubmitting = false, successMessage = msg) }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun respondToReport(
        context: Context,
        reportId: String,
        status: String,
        notes: String,
        proofImageUri: Uri? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (notes.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Catatan tindakan petugas wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            repository.respondToReport(
                context = context,
                reportId = reportId,
                status = status,
                notes = notes,
                proofImageUri = proofImageUri
            ).onSuccess { msg ->
                _uiState.update { it.copy(isSubmitting = false, successMessage = msg) }
                loadReportDetail(reportId)
                onSuccess()
            }.onFailure { err ->
                _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
            }
        }
    }

    fun dismissDuplicateDialog() {
        _uiState.update { it.copy(duplicateAlert = null, duplicateMessage = null) }
    }
    fun clearSelectedDetail() {
        _uiState.update { it.copy(selectedDetail = null) }
    }
    fun clearFeedback() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}

class ReportViewModelFactory(private val repository: ReportRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ReportViewModel(repository) as T
    }
}