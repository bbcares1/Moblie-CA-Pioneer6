package com.example.androidapp.Login


import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory


class RetrofitClient {

    private val baseUrl = "http://10.0.2.2:5069/"

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authApi: LoginApiService = retrofit.create(LoginApiService::class.java)


}