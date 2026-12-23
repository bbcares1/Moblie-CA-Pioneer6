package com.example.androidapp

import com.example.androidapp.api.UpdateApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.repository.UpdateRepository
import com.example.androidapp.repository.UpdateResult
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Author: Jia
class UpdateRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: UpdateRepository
    private var token = "test-only"
    private val date = "2026-12-23"

    @Before
    fun setup() {
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val storage = object : JwtSession {
            override fun readToken() = token
            override fun clearSession() { token = "" }
        }
        repository = UpdateRepository(retrofit.create(UpdateApiService::class.java), storage)
    }

    @After
    fun close() = server.shutdown()

    @Test
    fun updatesUseTheCorrectPathsAndBodies() = runBlocking {
        suspend fun verify(dto: UpdateRecordDto, path: String, json: String) {
            server.enqueue(MockResponse().setResponseCode(204))
            assertEquals(UpdateResult.SAVED, repository.save(12, dto))
            val request = requireNotNull(server.takeRequest(2, TimeUnit.SECONDS))
            assertEquals("PUT", request.method)
            assertEquals(path, request.path)
            assertEquals("Bearer test-only", request.getHeader("Authorization"))
            assertEquals(JsonParser.parseString(json), JsonParser.parseString(request.body.readUtf8()))
        }
        verify(UpdateRecordDto.Sleep(date, 7.5), "/api/records/sleep/12",
            """{"date":"2026-12-23","sleepHours":7.5}""")
        verify(UpdateRecordDto.Exercise(date, "Running", 30), "/api/records/exercise/12",
            """{"date":"2026-12-23","activity":"Running","exerciseMinutes":30}""")
        verify(UpdateRecordDto.Meal(date, "Rice", 650), "/api/meals/12",
            """{"date":"2026-12-23","name":"Rice","calories":650}""")
    }

    @Test
    fun missingTokenAndInvalidIdSendNothing() = runBlocking {
        val sleep = UpdateRecordDto.Sleep(date, 8.0)
        assertEquals(UpdateResult.INVALID, repository.save(0, sleep))
        token = ""
        assertEquals(UpdateResult.SIGN_IN, repository.save(12, sleep))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun handlesRejectedUpdates() = runBlocking {
        val cases = mapOf(400 to UpdateResult.INVALID, 401 to UpdateResult.SIGN_IN,
            403 to UpdateResult.FORBIDDEN, 404 to UpdateResult.NOT_FOUND,
            409 to UpdateResult.CONFLICT, 500 to UpdateResult.SERVER_ERROR,
            503 to UpdateResult.UNAVAILABLE)
        for ((status, expected) in cases) {
            token = "test-only"
            server.enqueue(MockResponse().setResponseCode(status))
            assertEquals(expected, repository.save(12, UpdateRecordDto.Sleep(date, 8.0)))
            assertEquals(if (status == 401) "" else "test-only", token)
        }
    }
}
