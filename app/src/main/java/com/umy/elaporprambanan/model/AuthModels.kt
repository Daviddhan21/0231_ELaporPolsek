package com.umy.elaporprambanan.data.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val identifier: String,
    val password: String,
    @SerializedName("login_as") val loginAs: String
)

data class RegisterRequest(
    val nik: String,
    @SerializedName("full_name") val fullName: String,
    val email: String,
    @SerializedName("phone_number") val phoneNumber: String,
    val password: String
)

data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class AuthResponse(
    val success: Boolean,
    val message: String?,
    val data: AuthData?
)

data class AuthData(
    val user: UserDto,
    val accessToken: String,
    val refreshToken: String
)

data class UserDto(
    @SerializedName("user_id") val userId: String,
    val nik: String?,
    @SerializedName("full_name") val fullName: String,
    val email: String?,
    @SerializedName("phone_number") val phoneNumber: String?,
    val role: String,
    @SerializedName("badge_number") val badgeNumber: String?,
    @SerializedName("unit_name") val unitName: String?
)