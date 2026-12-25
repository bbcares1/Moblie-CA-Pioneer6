package com.example.androidapp.Login

import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.model.LoginRequest
import com.example.androidapp.model.RegisterRequest
import com.example.androidapp.model.LoginResponse
import retrofit2.Response

// Author: yxhzg
class LoginRepository {

    private val apiService = RetrofitClient.retrofit.create(LoginApiService::class.java)

    suspend fun register(request: RegisterRequest) = apiService.register(request)

    suspend fun login(
        request: LoginRequest
    ): Response<LoginResponse> {

        return apiService.login(request)
    }

}
