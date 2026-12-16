package com.umy.elaporprambanan.data.model

import com.google.gson.annotations.SerializedName

data class ReportListResponse(
    val success: Boolean,
    val message: String? = null,
    val data: List<ReportDto> = emptyList()
)

data class ReportDetailResponse(
    val success: Boolean,
    val message: String? = null,
    val data: ReportDetailDto? = null
)

data class CreateReportResponse(
    val success: Boolean,
    val code: String? = null,
    val message: String? = null,
    val data: CreatedReportData? = null,
    @SerializedName("existing_report") val existingReport: DuplicateReportInfo? = null
)

data class BasicResponse(
    val success: Boolean,
    val message: String? = null
)

data class CreatedReportData(
    @SerializedName("report_id") val reportId: String,
    val status: String,
    @SerializedName("out_of_jurisdiction") val outOfJurisdiction: Boolean,
    @SerializedName("image_url") val imageUrl: String?
)

data class DuplicateReportInfo(
    @SerializedName("report_id") val reportId: String,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    @SerializedName("created_at") val createdAt: String
)

data class ReportDto(
    @SerializedName("report_id") val reportId: String,
    @SerializedName("user_id") val userId: String,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("category_name") val categoryName: String,
    @SerializedName("icon_code") val iconCode: String? = null,
    val title: String,
    val description: String,
    @SerializedName("priority_level") val priorityLevel: String,
    @SerializedName("incident_location") val incidentLocation: String,
    val latitude: Double,
    val longitude: Double,
    @SerializedName("image_url") val imageUrl: String? = null,
    val status: String,
    @SerializedName("is_anonymous") val isAnonymous: Boolean = false,
    @SerializedName("out_of_jurisdiction") val outOfJurisdiction: Boolean = false,
    @SerializedName("reporter_name") val reporterName: String? = null,
    @SerializedName("reporter_nik") val reporterNik: String? = null,
    @SerializedName("created_at") val createdAt: String
)

data class ReportDetailDto(
    @SerializedName("report_id") val reportId: String,
    @SerializedName("user_id") val userId: String,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("category_name") val categoryName: String,
    @SerializedName("icon_code") val iconCode: String? = null,
    val title: String,
    val description: String,
    @SerializedName("priority_level") val priorityLevel: String,
    @SerializedName("incident_location") val incidentLocation: String,
    val latitude: Double,
    val longitude: Double,
    @SerializedName("image_url") val imageUrl: String? = null,
    val status: String,
    @SerializedName("is_anonymous") val isAnonymous: Boolean = false,
    @SerializedName("out_of_jurisdiction") val outOfJurisdiction: Boolean = false,
    @SerializedName("reporter_name") val reporterName: String? = null,
    @SerializedName("reporter_nik") val reporterNik: String? = null,
    @SerializedName("created_at") val createdAt: String,
    val timeline: List<ReportResponseItemDto> = emptyList()
)

data class ReportResponseItemDto(
    @SerializedName("response_id") val responseId: String? = null,
    @SerializedName("report_id") val reportId: String,
    @SerializedName("officer_id") val officerId: String,
    @SerializedName("officer_name") val officerName: String? = null,
    @SerializedName("badge_number") val badgeNumber: String? = null,
    @SerializedName("unit_name") val unitName: String? = null,
    @SerializedName(
        value = "status_after",
        alternate = ["new_status", "status", "status_to", "updated_status"]
    ) val statusAfter: String? = null,
    @SerializedName(
        value = "notes",
        alternate = ["officer_notes", "action_notes", "note", "response_notes", "description", "comment"]
    ) val notes: String? = null,
    @SerializedName(
        value = "proof_image_url",
        alternate = ["image_url", "documentation_url", "photo_url"]
    ) val proofImageUrl: String? = null,
    @SerializedName("created_at") val createdAt: String
)