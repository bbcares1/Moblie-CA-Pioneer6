package com.example.androidapp.api

import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.model.Meal
import retrofit2.http.GET
import retrofit2.http.Query

interface WellnessApiService {

    @GET("api/records/sleep")
    suspend fun getSleepRecords(
        @Query("profileId") profileId: Int
    ): List<WellnessRecord>

    @GET("api/records/exercise")
    suspend fun getExerciseRecords(
        @Query("profileId") profileId: Int
    ): List<WellnessRecord>

    @GET("api/meals")
    suspend fun getMeals(
        @Query("profileId") profileId: Int
    ): List<Meal>
}
