package com.example.androidapp.chat

import com.example.androidapp.dashboard.DailyTotals
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.repository.SessionExpiredException
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ChatRepositoryTest {
    private val server = MockWebServer()
    private val goals = DailyTotals(8.0, 40, 2000)
    private var token = "test"
    private lateinit var repository: ChatRepository

    @Before
    fun setup() {
        server.start()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build().create(ChatApi::class.java)
        repository = ChatRepository(object : JwtSession {
            override fun readToken() = token
            override fun clearSession() { token = "" }
        }, api)
    }

    @After
    fun close() = server.shutdown()

    @Test
    fun sendsGoalsAndOnlyFiveRecentTurnsWithoutIdentityOrPreview() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"reply":"Answer","requestId":"abc"}"""))
        val history = (1..6).map { ChatTurn("Q$it", "A$it") }
        assertEquals("Answer", repository.ask("Today?", goals, history).reply)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/chat", request.path)
        assertEquals("Bearer test", request.getHeader("Authorization"))
        val body = JsonParser.parseString(request.body.readUtf8()).asJsonObject
        assertEquals(setOf("message", "goals", "history", "offsetMinutes"), body.keySet())
        assertEquals(40, body.getAsJsonObject("goals")["exerciseMinutes"].asInt)
        assertEquals(5, body.getAsJsonArray("history").size())
        assertEquals("Q2", body.getAsJsonArray("history")[0].asJsonObject["question"].asString)
    }

    @Test
    fun serviceFailurePreservesLoginAndUnauthorizedClearsIt() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(502))
        val error = runCatching { repository.ask("Hello", goals, emptyList()) }.exceptionOrNull()
        assertEquals(502, (error as HttpException).code())
        assertEquals("test", token)
        server.enqueue(MockResponse().setResponseCode(401))
        val expired = runCatching { repository.ask("Hello", goals, emptyList()) }.exceptionOrNull()
        assertTrue(expired is SessionExpiredException)
        assertEquals("", token)
    }
}
