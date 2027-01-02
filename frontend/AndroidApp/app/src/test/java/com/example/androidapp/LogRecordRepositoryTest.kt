package com.example.androidapp

import com.example.androidapp.api.LogRecordApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.model.LogRecordRequest
import com.example.androidapp.repository.LogRecordRepository
import com.example.androidapp.repository.UpdateResult
import com.example.androidapp.repository.DailySleepLimit
import com.google.gson.JsonParser
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Author: Junie
class LogRecordRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: LogRecordRepository

    @Before
    fun setup() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LogRecordApiService::class.java)
        val storage = object : JwtSession {
            override fun readToken() = "test-only"
            override fun clearSession() = Unit
        }
        repository = LogRecordRepository(storage, api)
    }

    @Test
    fun reportsRemainingSleepHours() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400)
            .setBody("""{"code":"daily_sleep_limit","remainingHours":16.5}"""))
        val error = runCatching { repository.save(LogRecordRequest("2026-12-24", 18.0, 30, 400)) }.exceptionOrNull()
        assertEquals("16.5", (error as DailySleepLimit).remainingHours)
    }

    @After
    fun close() = server.shutdown()

    @Test
    fun sendsOnlyTheFilledFields() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(UpdateResult.SAVED, repository.save(LogRecordRequest("2026-12-28", 7.5, null, 600)))
        val request = requireNotNull(server.takeRequest(2, TimeUnit.SECONDS))
        assertEquals("POST", request.method)
        assertEquals("/api/log-record", request.path)
        assertEquals("Bearer test-only", request.getHeader("Authorization"))
        assertEquals(
            JsonParser.parseString("""{"date":"2026-12-28","sleepHours":7.5,"calories":600}"""),
            JsonParser.parseString(request.body.readUtf8())
        )
    }

    @Test
    fun reportsAMissingDatabase() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(UpdateResult.UNAVAILABLE, repository.save(LogRecordRequest("2026-12-28", null, 30, null)))
    }
}