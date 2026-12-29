package com.example.androidapp.api

import com.example.androidapp.model.LogRecordRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

// Author: Junie
interface LogRecordApiService {
    @POST("api/log-record")
    suspend fun logRecord(
        @Header("Authorization") authorization: String,
        @Body record: LogRecordRequest
    ): Response<Unit>
}