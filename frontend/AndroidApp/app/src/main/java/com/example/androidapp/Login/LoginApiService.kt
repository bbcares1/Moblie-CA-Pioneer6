package com.example.androidapp.Login

import com.example.androidapp.model.LoginRequest
import com.example.androidapp.model.LoginResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

// Author: yxhzg
interface LoginApiService {
    @POST("api/account/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>
}
