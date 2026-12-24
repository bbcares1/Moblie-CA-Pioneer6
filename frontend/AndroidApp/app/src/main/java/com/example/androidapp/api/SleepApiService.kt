package com.example.androidapp.api

import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.model.WellnessRecord
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Author: Jia
interface SleepApiService {
    @GET("api/Sleep")
    suspend fun list(@Header("Authorization") auth: String): Response<List<WellnessRecord>>

    @GET("api/Sleep/{id}")
    suspend fun get(@Header("Authorization") auth: String, @Path("id") id: Int): Response<WellnessRecord>

    @POST("api/Sleep")
    suspend fun create(
        @Header("Authorization") auth: String,
        @Body record: UpdateRecordDto.Sleep
    ): Response<WellnessRecord>

    @PUT("api/Sleep/{id}")
    suspend fun update(
        @Header("Authorization") auth: String,
        @Path("id") id: Int,
        @Body record: UpdateRecordDto.Sleep
    ): Response<WellnessRecord>

    @DELETE("api/Sleep/{id}")
    suspend fun delete(@Header("Authorization") auth: String, @Path("id") id: Int): Response<Unit>
}
