package com.example.androidapp.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT

// Author: Tai Yu Ko
interface ProfileApiService {

    @GET("api/profile/me")
    suspend fun getProfile(
        @Header("Authorization") authorization: String
    ): Response<ProfileResponse>

    @PUT("api/profile/me")
    suspend fun saveProfile(
        @Header("Authorization") authorization: String,
        @Body request: UpdateProfileRequest
    ): Response<ProfileResponse>
}

// Authors: Tai Yu Ko and f11620196-cell
data class ProfileResponse(
    val profileId: Int,
    val displayName: String?,
    val heightCm: Double?,
    val weightKg: Double?,
    val sleepGoalHours: Double,
    val exerciseGoalMinutes: Int,
    val nutritionGoalCalories: Int
)

// Authors: Tai Yu Ko and f11620196-cell
data class UpdateProfileRequest(
    val displayName: String?,
    val heightCm: Double?,
    val weightKg: Double?,
    val sleepGoalHours: Double,
    val exerciseGoalMinutes: Int,
    val nutritionGoalCalories: Int
)
