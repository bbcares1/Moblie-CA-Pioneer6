
package com.example.androidapp.repository

import com.example.androidapp.api.ProfileApiService
import com.example.androidapp.api.ProfileResponse
import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.api.UpdateProfileRequest
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import retrofit2.HttpException
import java.io.IOException

// Author: Tai Yu Ko
class ProfileRepository(
    private val storage: JwtSession,
    private val api: ProfileApiService =
        RetrofitClient.retrofit.create(ProfileApiService::class.java)
) {
    suspend fun getProfile(): ProfileResponse? {
        val response = authorizedCall(storage, api::getProfile)
            ?: throw SessionExpiredException()

        if (response.code() == 404) return null

        if (!response.isSuccessful) {
            throw HttpException(response)
        }

        return response.body()
            ?: throw IOException("Profile response is empty")
    }

    suspend fun saveProfile(
        request: UpdateProfileRequest
    ): ProfileResponse {
        val response = authorizedCall(storage) {
            api.saveProfile(it, request)
        } ?: throw SessionExpiredException()

        if (!response.isSuccessful) {
            throw HttpException(response)
        }

        return response.body()
            ?: throw IOException("Profile response is empty")
    }
}
