package com.example.androidapp

import com.example.androidapp.api.SleepApiService
import com.example.androidapp.api.ExerciseApiService
import com.example.androidapp.repository.SleepRepository
import com.example.androidapp.repository.ExerciseRepository
import com.example.androidapp.api.WellnessApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.WellnessRepository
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

class WellnessRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: WellnessRepository
    private lateinit var sleepRepository: SleepRepository
    private lateinit var exerciseRepository: ExerciseRepository
    private var token = "test-only"


    @Before
    fun setup() {
        server.start()

        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WellnessApiService::class.java)

        val storage = object : JwtSession {
            override fun readToken() = token
            override fun clearSession() {
                token = ""
            }
        }

        val sleepApi = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SleepApiService::class.java)

        val exerciseApi = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExerciseApiService::class.java)

        repository = WellnessRepository(storage, api)
        sleepRepository = SleepRepository(storage, sleepApi)
        exerciseRepository = ExerciseRepository(storage, exerciseApi)
    }

    @After
    fun close() = server.shutdown()

    @Test
    fun todayUsesOneAuthenticatedSummaryAndPreservesMissingValues() = runBlocking {
        server.enqueue(MockResponse().setBody(
            """{"date":"2026-12-25","sleepHours":0.0,"exerciseMinutes":null,"calories":600}"""
        ))
        val summary = repository.getToday(480)
        assertEquals(0.0, summary.sleepHours)
        assertEquals(null, summary.exerciseMinutes)
        assertEquals(600, summary.calories)
        val request = requireNotNull(server.takeRequest(2, TimeUnit.SECONDS))
        assertEquals("/api/dashboard/today?offsetMinutes=480", request.path)
        assertEquals("Bearer test-only", request.getHeader("Authorization"))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun historyUsesNewAuthenticatedRepositoriesAndReturnsCorrectIds() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """[{"id":3,"profileId":2,"date":"2026-12-23","sleepHours":7.5}]"""
            )
        )

        server.enqueue(
            MockResponse().setBody(
                """[{"id":4,"profileId":2,"date":"2026-12-23","activity":"Walk","exerciseMinutes":25}]"""
            )
        )

        server.enqueue(
            MockResponse().setBody(
                """[{"id":5,"profileId":2,"date":"2026-12-23","name":"Rice","calories":400}]"""
            )
        )

        assertEquals(3, sleepRepository.list().single().id)
        assertEquals(4, exerciseRepository.getExercises().single().id)
        assertEquals(5, repository.getMeals().single().id)

        val expectedPaths = listOf(
            "/api/Sleep",
            "/api/exercise",
            "/api/meals"
        )

        for (path in expectedPaths) {
            val request = requireNotNull(
                server.takeRequest(2, TimeUnit.SECONDS)
            )

            assertEquals("GET", request.method)
            assertEquals(path, request.path)
            assertEquals(
                "Bearer test-only",
                request.getHeader("Authorization")
            )
        }

        assertEquals(3, server.requestCount)
    }

    @Test
    fun unavailableStorageAndRejectedTokenRemainDistinct() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))
        val unavailable = runCatching { repository.getMeals() }.exceptionOrNull()
        assertEquals(503, (unavailable as HttpException).code())
        assertEquals("test-only", token)

        server.enqueue(MockResponse().setResponseCode(401))
        val expired = runCatching { repository.getMeals() }.exceptionOrNull()
        assertTrue(expired is SessionExpiredException)
        assertEquals("", token)
    }
}
