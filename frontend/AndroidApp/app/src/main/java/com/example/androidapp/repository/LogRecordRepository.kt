package com.example.androidapp.repository

import com.example.androidapp.api.LogRecordApiService
import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.model.LogRecordRequest

// Authors: Junie and Jia
class LogRecordRepository(
    private val storage: JwtSession,
    private val api: LogRecordApiService = RetrofitClient.retrofit.create(LogRecordApiService::class.java)
) {
    suspend fun save(record: LogRecordRequest): UpdateResult =
        sendUpdate(storage) { auth -> api.logRecord(auth, record).also { it.checkSleepLimit() } }
}