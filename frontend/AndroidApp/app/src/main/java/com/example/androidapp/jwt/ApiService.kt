package com.example.androidapp.jwt

import com.example.androidapp.api.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface ApiService {  // Author: Ryan
    @GET("api/auth/me")
    suspend fun getProfile(@Header("Authorization") authorization: String): Response<Profile>

    @GET("api/auth/admin")
    suspend fun checkAdmin(@Header("Authorization") authorization: String): Response<AdminResult>

    @POST("api/auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String): Response<Unit>
}

fun createApiService(): ApiService = RetrofitClient.retrofit.create(ApiService::class.java)

suspend fun <T> authorizedCall(
    storage: JwtSession,
    request: suspend (String) -> Response<T>
): Response<T>? {
    val token = withContext(Dispatchers.IO) { storage.readToken() }
    if (token.isBlank()) return null
    val response = request("Bearer $token")
    if (response.code() != 401) return response
    withContext(Dispatchers.IO) {
        if (storage.readToken() == token) storage.clearSession()
    }
    return null
}
