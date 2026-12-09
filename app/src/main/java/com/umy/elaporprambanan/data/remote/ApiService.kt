package com.umy.elaporprambanan.data.remote

import com.umy.elaporprambanan.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // --- AUTH ---
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<AuthResponse>

    // --- REPORTS (WARGA & PETUGAS) ---
    @GET("reports/active-map")
    suspend fun getActiveMapReports(): Response<ReportListResponse>

    @GET("reports")
    suspend fun getAllReports(
        @Query("search") search: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("status") status: String? = null,
        @Query("mine") mine: Boolean? = null
    ): Response<ReportListResponse>

    @GET("reports/{id}")
    suspend fun getReportDetail(@Path("id") reportId: String): Response<ReportDetailResponse>

    @Multipart
    @POST("reports")
    suspend fun createReport(
        @Part("category_id") categoryId: RequestBody,
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody,
        @Part("priority_level") priorityLevel: RequestBody,
        @Part("incident_location") incidentLocation: RequestBody,
        @Part("latitude") latitude: RequestBody,
        @Part("longitude") longitude: RequestBody,
        @Part("is_anonymous") isAnonymous: RequestBody,
        @Part("force_submit") forceSubmit: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): Response<CreateReportResponse>

    @Multipart
    @PUT("reports/{id}")
    suspend fun updateReport(
        @Path("id") reportId: String,
        @Part("category_id") categoryId: RequestBody,
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody,
        @Part("priority_level") priorityLevel: RequestBody,
        @Part("incident_location") incidentLocation: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): Response<BasicResponse>

    @DELETE("reports/{id}")
    suspend fun deleteReport(@Path("id") reportId: String): Response<BasicResponse>

    // --- OFFICER RESPONSE ---
    @Multipart
    @POST("reports/{id}/respond")
    suspend fun respondToReport(
        @Path("id") reportId: String,
        @Part("status") status: RequestBody,
        @Part("notes") notes: RequestBody,
        @Part proofImage: MultipartBody.Part? = null
    ): Response<BasicResponse>
}