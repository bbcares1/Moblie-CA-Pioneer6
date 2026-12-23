package com.example.androidapp.api

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.Proxy
import java.util.concurrent.TimeUnit
import android.util.Log

object RetrofitClient {

    private const val BASE_URL = "http://127.0.0.1:5047/"

    private val client = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .addInterceptor { chain ->
            val request = chain.request()

            Log.d("RetrieveAPI", "Request: ${request.url()}")

            try {
                val response = chain.proceed(request)

                Log.d("RetrieveAPI", "Response: ${response.code()}")
                response
            } catch (e: Exception) {
                Log.e(
                    "RetrieveAPI",
                    "Connection failed: ${e.message}",
                    e
                )
                throw e
            }
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val apiService: WellnessApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WellnessApiService::class.java)
    }
}
