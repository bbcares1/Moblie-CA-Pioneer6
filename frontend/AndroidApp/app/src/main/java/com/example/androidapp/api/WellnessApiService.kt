package com.example.androidapp.api

import com.example.androidapp.model.DailySummary
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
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

    @GET("api/records/sleep")
    suspend fun getSleepRecords(
        @Header("Authorization") authorization: String
    ): Response<List<WellnessRecord>>

    @GET("api/records/exercise")
    suspend fun getExerciseRecords(
        @Header("Authorization") authorization: String
    ): Response<List<WellnessRecord>>

    @GET("api/meals")
    suspend fun getMeals(
        @Header("Authorization") authorization: String
    ): Response<List<Meal>>
}
