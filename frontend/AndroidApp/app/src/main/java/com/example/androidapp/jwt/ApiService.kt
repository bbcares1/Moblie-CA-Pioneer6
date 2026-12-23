package com.example.androidapp.jwt

import com.example.androidapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface ApiService {  // Author: Ryan
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("api/auth/me")
    suspend fun getProfile(@Header("Authorization") authorization: String): Response<Profile>

    @GET("api/auth/admin")
    suspend fun checkAdmin(@Header("Authorization") authorization: String): Response<AdminResult>

    @POST("api/auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String): Response<Unit>
}

fun createApiService(baseUrl: String = BuildConfig.API_URL): ApiService {
    val client = OkHttpClient.Builder().followRedirects(false).build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)
}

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
