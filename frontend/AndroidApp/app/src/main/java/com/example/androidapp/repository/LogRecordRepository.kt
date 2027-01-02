package com.example.androidapp.repository

import com.example.androidapp.api.LogRecordApiService
import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.model.LogRecordRequest
import com.google.gson.JsonParser

// Authors: Junie, Jia and f11620196-cell
class LogRecordRepository(
    private val storage: JwtSession,
    private val api: LogRecordApiService =
        RetrofitClient.retrofit.create(LogRecordApiService::class.java)
) {
    suspend fun save(record: LogRecordRequest): UpdateResult =
        sendUpdate(storage) { auth ->
            api.logRecord(auth, record).also { response ->
                if (response.code() == 400) {
                    val body = response.errorBody()?.string()

                    val errorJson = runCatching {
                        JsonParser.parseString(body).asJsonObject
                    }.getOrNull()

                    errorJson?.checkSleepLimit()
                    errorJson?.checkExerciseLimit()
                }
            }
        }
}
