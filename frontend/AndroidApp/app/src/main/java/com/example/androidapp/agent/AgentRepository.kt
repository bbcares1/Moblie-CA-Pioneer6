package com.example.androidapp.agent

import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.dashboard.DailyTotals
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.repository.SessionExpiredException
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.time.OffsetDateTime

// Author: Imran
internal data class ReviewRequest(
    val sleepHours: Double, val exerciseMinutes: Int,
    val offsetMinutes: Int = OffsetDateTime.now().offset.totalSeconds / 60
)
// Author: Imran
internal data class DayValue(val date: String, val value: Double)
// Author: Imran
internal data class GoalCheck(
    val goal: Double, val days: Int, val records: List<DayValue>,
    val average: Double?, val daysMet: Int
)
// Author: Imran
internal data class Review(
    val sleep: GoalCheck, val exercise: GoalCheck, val checks: List<String>,
    val proposalId: String?, val category: String?, val advice: String?
)
// Author: Imran
internal data class Decision(val approved: Boolean)
// Author: Imran
internal data class Recommendation(val category: String, val advice: String, val savedAtUtc: String)

// Author: Imran
internal interface AgentApi {
    @POST("api/agent/review")
    suspend fun review(@Header("Authorization") auth: String, @Body goals: ReviewRequest): Response<Review>

    @POST("api/agent/proposals/{id}")
    suspend fun decide(@Header("Authorization") auth: String, @Path("id") id: String,
                       @Body decision: Decision): Response<Unit>

    @GET("api/agent/recommendations")
    suspend fun saved(@Header("Authorization") auth: String): Response<List<Recommendation>>
}

// Author: Imran
internal class AgentRepository(private val session: JwtSession) {
    private val api = RetrofitClient.chatRetrofit.create(AgentApi::class.java)

    suspend fun review(goals: DailyTotals): Review {
        val request = ReviewRequest(goals.sleepHours, goals.exerciseMinutes)
        val response = authorizedCall(session) { api.review(it, request) } ?: throw SessionExpiredException()
        if (!response.isSuccessful) throw HttpException(response)
        return requireNotNull(response.body())
    }

    suspend fun decide(id: String, approved: Boolean) {
        val response = authorizedCall(session) { api.decide(it, id, Decision(approved)) } ?: throw SessionExpiredException()
        if (!response.isSuccessful) throw HttpException(response)
    }

    suspend fun saved(): List<Recommendation> {
        val response = authorizedCall(session, api::saved) ?: throw SessionExpiredException()
        if (!response.isSuccessful) throw HttpException(response)
        return requireNotNull(response.body())
    }
}
