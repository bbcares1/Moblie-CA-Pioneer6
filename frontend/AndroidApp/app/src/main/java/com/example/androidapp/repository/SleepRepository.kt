package com.example.androidapp.repository

import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.api.SleepApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.model.WellnessRecord
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// Author: Jia
class SleepRepository(
    private val storage: JwtSession,
    private val api: SleepApiService = RetrofitClient.retrofit.create(SleepApiService::class.java)
) {
    suspend fun list(): List<WellnessRecord> = read(api::list)

    suspend fun get(id: Int): WellnessRecord = read { api.get(it, id) }

    suspend fun create(record: UpdateRecordDto.Sleep): WellnessRecord =
        read { api.create(it, record) }

    suspend fun update(id: Int, record: UpdateRecordDto.Sleep): WellnessRecord =
        read { api.update(it, id, record) }

    suspend fun delete(id: Int) {
        execute { api.delete(it, id) }
    }

    private suspend fun <T> read(request: suspend (String) -> Response<T>): T =
        execute(request).body() ?: throw IOException("Missing sleep data")

    private suspend fun <T> execute(request: suspend (String) -> Response<T>): Response<T> {
        val response = authorizedCall(storage, request) ?: throw SessionExpiredException()
        response.checkSleepLimit()
        if (!response.isSuccessful) throw HttpException(response)
        return response
    }
}
