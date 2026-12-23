package com.example.androidapp.api

import com.example.androidapp.model.UpdateRecordDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.PUT
import retrofit2.http.Path

// Author: Jia
interface UpdateApiService {
    @PUT("api/records/sleep/{id}")
    suspend fun updateSleep(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Body record: UpdateRecordDto.Sleep
    ): Response<Unit>

    @PUT("api/records/exercise/{id}")
    suspend fun updateExercise(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Body record: UpdateRecordDto.Exercise
    ): Response<Unit>

    @PUT("api/meals/{id}")
    suspend fun updateMeal(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Body record: UpdateRecordDto.Meal
    ): Response<Unit>
}
