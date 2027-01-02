package com.example.androidapp

import com.example.androidapp.api.SleepApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.SleepRepository
import com.example.androidapp.repository.DailySleepLimit
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Author: Jia
class SleepRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: SleepRepository
    private var token = "test-only"
    private val row = """{"id":7,"profileId":2,"date":"2026-12-24","sleepHours":7.5,"deleted":false}"""

    @Before
    fun setup() {
        server.start()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(SleepApiService::class.java)
        val session = object : JwtSession {
            override fun readToken() = token
            override fun clearSession() { token = "" }
        }
        repository = SleepRepository(session, api)
    }

    @Test
    fun reportsRemainingSleepHours() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400)
            .setBody("""{"code":"daily_sleep_limit","remainingHours":16.5}"""))
        val error = runCatching { repository.create(UpdateRecordDto.Sleep("2026-12-24", 18.0)) }.exceptionOrNull()
        assertEquals("16.5", (error as DailySleepLimit).remainingHours)
    }

    @After
    fun close() = server.shutdown()

    @Test
    fun sleepCrudUsesTheSameIdAndOnlySendsDateAndHours() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(201).setBody(row))
        server.enqueue(MockResponse().setBody("[$row]"))
        server.enqueue(MockResponse().setBody(row))
        server.enqueue(MockResponse().setBody(row.replace("7.5", "8.0")))
        server.enqueue(MockResponse().setResponseCode(204))

        val input = UpdateRecordDto.Sleep("2026-12-24", 7.5)
        val created = repository.create(input)
        assertEquals(7, created.id)
        assertEquals(created, repository.list().single())
        assertEquals(created, repository.get(7))
        assertEquals(8.0, repository.update(7, input.copy(sleepHours = 8.0)).sleepHours!!, 0.0)
        repository.delete(7)

        for (expected in listOf("POST /api/Sleep", "GET /api/Sleep", "GET /api/Sleep/7",
                "PUT /api/Sleep/7", "DELETE /api/Sleep/7")) {
            val request = requireNotNull(server.takeRequest(2, TimeUnit.SECONDS))
            assertEquals(expected, "${request.method} ${request.path}")
            assertEquals("Bearer test-only", request.getHeader("Authorization"))
            if (request.method == "POST" || request.method == "PUT") {
                val body = JsonParser.parseString(request.body.readUtf8()).asJsonObject
                assertEquals(setOf("date", "sleepHours"), body.keySet())
                assertEquals(input.date, body["date"].asString)
                assertEquals(if (request.method == "POST") 7.5 else 8.0, body["sleepHours"].asDouble, 0.0)
            }
        }
    }

    @Test
    fun notesRoundTripAndExplicitClear() = runBlocking {
        val input = UpdateRecordDto.Sleep("2026-12-24", 7.5, "Quiet night")
        val noted = JsonParser.parseString(row).asJsonObject.apply { addProperty("notes", input.notes) }
        server.enqueue(MockResponse().setResponseCode(201).setBody(noted.toString()))
        server.enqueue(MockResponse().setBody(row))
        assertEquals(input.notes, repository.create(input).notes)
        repository.update(7, input.copy(notes = ""))
        for (expected in listOf(input.notes, "")) {
            val request = requireNotNull(server.takeRequest(2, TimeUnit.SECONDS))
            assertEquals(expected, JsonParser.parseString(request.body.readUtf8()).asJsonObject["notes"].asString)
        }
    }

    @Test
    fun failedDeleteIsNotSuccessAndOnlyUnauthorizedClearsLogin() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404))
        val missing = runCatching { repository.delete(7) }.exceptionOrNull()
        assertEquals(404, (missing as HttpException).code())
        assertEquals("test-only", token)
        server.enqueue(MockResponse().setResponseCode(401))
        assertTrue(runCatching { repository.list() }.exceptionOrNull() is SessionExpiredException)
        assertEquals("", token)
    }
}
