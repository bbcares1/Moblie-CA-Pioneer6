package com.example.androidapp

import com.example.androidapp.api.MealApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.model.MealRequest
import com.example.androidapp.repository.MealRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.UpdateResult
import com.google.gson.JsonParser
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Author: Junie
class MealRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: MealRepository
    private var token = "test-only"

    @Before
    fun setup() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MealApiService::class.java)
        val storage = object : JwtSession {
            override fun readToken() = token
            override fun clearSession() { token = "" }
        }
        repository = MealRepository(storage, api)
    }

    @After
    fun close() = server.shutdown()

    private fun takeRequest(method: String, path: String): RecordedRequest {
        val request = requireNotNull(server.takeRequest(2, TimeUnit.SECONDS))
        assertEquals(method, request.method)
        assertEquals(path, request.path)
        assertEquals("Bearer test-only", request.getHeader("Authorization"))
        return request
    }

    @Test
    fun createsWithoutAnIdAndUpdatesWithOne() = runBlocking {
        val meal = MealRequest("2026-12-24", "Rice", 400, "Lunch", "Less oil", "/9j/")
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":7,"name":"Rice","calories":400}"""))
        assertEquals(UpdateResult.SAVED, repository.save(null, meal))
        assertEquals(
            JsonParser.parseString(
                """{"date":"2026-12-24","name":"Rice","calories":400,"mealType":"Lunch","notes":"Less oil","photo":"/9j/"}"""
            ),
            JsonParser.parseString(takeRequest("POST", "/api/meals").body.readUtf8())
        )

        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(UpdateResult.SAVED, repository.save(7, MealRequest("2026-12-24", null, 450)))
        
        assertEquals(
            JsonParser.parseString("""{"date":"2026-12-24","calories":450}"""),
            JsonParser.parseString(takeRequest("PUT", "/api/meals/7").body.readUtf8())
        )
    }

    @Test
    fun deleteReportsAMissingMeal() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(UpdateResult.SAVED, repository.delete(7))
        assertEquals(UpdateResult.NOT_FOUND, repository.delete(7))
        takeRequest("DELETE", "/api/meals/7")
        Unit
    }

    @Test
    fun photoIsOptional() = runBlocking {
        server.enqueue(MockResponse().setBody("image"))
        server.enqueue(MockResponse().setResponseCode(404))
        assertArrayEquals("image".toByteArray(), repository.getPhoto(7))
        assertNull(repository.getPhoto(7))
        assertEquals("test-only", token)
        takeRequest("GET", "/api/meals/7/photo")
        Unit
    }

    @Test
    fun expiredPhotoSessionAsksForSignIn() {
        server.enqueue(MockResponse().setResponseCode(401))
        assertThrows(SessionExpiredException::class.java) {
            runBlocking { repository.getPhoto(7) }
        }
        assertEquals("", token)
    }

    @Test
    fun expiredSessionAsksForSignIn() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        assertEquals(UpdateResult.SIGN_IN, repository.delete(7))
        assertEquals("", token)
    }
}