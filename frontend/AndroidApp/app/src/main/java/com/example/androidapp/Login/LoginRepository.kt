package com.example.androidapp.Login

import com.example.androidapp.Login.RetrofitClient
import com.example.androidapp.model.LoginRequest
import com.example.androidapp.model.LoginResponse
import retrofit2.Response

class LoginRepository {

    private val apiService = RetrofitClient().authApi

    suspend fun login(
        request: LoginRequest
    ): Response<LoginResponse> {

        return apiService.login(request)
    }

}