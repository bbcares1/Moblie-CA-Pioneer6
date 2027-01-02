package com.example.androidapp.chat

import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.dashboard.DailyTotals
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.repository.SessionExpiredException
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.IOException
import java.time.OffsetDateTime

// Author: bbcares1
internal data class ChatTurn(val question: String, val reply: String)
// Author: bbcares1
internal data class ChatRequest(
    val message: String,
    val goals: DailyTotals,
    val history: List<ChatTurn>,
    val offsetMinutes: Int = OffsetDateTime.now().offset.totalSeconds / 60
)
// Author: bbcares1
internal data class ChatResponse(val reply: String?, val requestId: String?)

// Author: bbcares1
internal interface ChatApi {
    @POST("api/chat")
    suspend fun ask(
        @Header("Authorization") authorization: String,
        @Body request: ChatRequest
    ): Response<ChatResponse>
}

// Author: bbcares1
internal class ChatRepository(
    private val session: JwtSession,
    private val api: ChatApi = RetrofitClient.chatRetrofit.create(ChatApi::class.java)
) {
    suspend fun ask(message: String, goals: DailyTotals, history: List<ChatTurn>): ChatResponse {
        val request = ChatRequest(message, goals, history.takeLast(5))
        val response = authorizedCall(session) { api.ask(it, request) } ?: throw SessionExpiredException()
        if (!response.isSuccessful) throw HttpException(response)
        return response.body()?.takeUnless { it.reply.isNullOrBlank() }
            ?: throw IOException("Missing chat reply")
    }
}
