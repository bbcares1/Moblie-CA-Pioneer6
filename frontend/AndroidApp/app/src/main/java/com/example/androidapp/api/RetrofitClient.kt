package com.example.androidapp.api

import com.example.androidapp.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Authors: f11620196-cell, yxhzg and Ryan
object RetrofitClient {
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    // Local model startup can take longer than regular record queries.
    val chatRetrofit: Retrofit by lazy {
        val chatClient = client.newBuilder().readTimeout(95, TimeUnit.SECONDS).build()
        retrofit.newBuilder().client(chatClient).build()
    }
}
