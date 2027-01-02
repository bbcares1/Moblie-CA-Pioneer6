package com.example.androidapp.api

import com.example.androidapp.model.DailySummary
import com.example.androidapp.model.Meal
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

// Author: f11620196-cell
interface WellnessApiService {

    @GET("api/dashboard/today")
    suspend fun getToday(
        @Header("Authorization") authorization: String,
        @Query("offsetMinutes") offsetMinutes: Int
    ): Response<DailySummary>

    @GET("api/meals")
    suspend fun getMeals(
        @Header("Authorization") authorization: String
    ): Response<List<Meal>>
}
