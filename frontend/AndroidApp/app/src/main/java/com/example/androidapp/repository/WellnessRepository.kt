package com.example.androidapp.repository

import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.api.WellnessApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import java.io.IOException
import java.time.OffsetDateTime
import retrofit2.HttpException
import retrofit2.Response

// Session handling for the integrated JWT and retrieval flows.
class SessionExpiredException : IOException()

// Author: f11620196-cell
class WellnessRepository(
    private val storage: JwtSession,
    private val apiService: WellnessApiService = RetrofitClient.retrofit.create(WellnessApiService::class.java)
) {
    suspend fun getToday(offsetMinutes: Int = OffsetDateTime.now().offset.totalSeconds / 60) =
        retrieve { apiService.getToday(it, offsetMinutes) }

    suspend fun getSleepRecords() = retrieve(apiService::getSleepRecords)

    suspend fun getExerciseRecords() = retrieve(apiService::getExerciseRecords)

    suspend fun getMeals() = retrieve(apiService::getMeals)

    private suspend fun <T> retrieve(request: suspend (String) -> Response<T>): T {
        val response = authorizedCall(storage, request) ?: throw SessionExpiredException()
        if (!response.isSuccessful) throw HttpException(response)
        return response.body() ?: throw IOException("Missing response body")
    }
}
