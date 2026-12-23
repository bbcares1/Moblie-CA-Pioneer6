package com.example.androidapp.repository

import com.example.androidapp.api.RetrofitClient

class WellnessRepository {

    private val apiService = RetrofitClient.apiService

    suspend fun getSleepRecords(profileId: Int) =
        apiService.getSleepRecords(profileId)

    suspend fun getExerciseRecords(profileId: Int) =
        apiService.getExerciseRecords(profileId)

    suspend fun getMeals(profileId: Int) =
        apiService.getMeals(profileId)
}
