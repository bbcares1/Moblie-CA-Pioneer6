
package com.example.androidapp.repository

import com.example.androidapp.api.ExerciseApiService
import com.example.androidapp.api.ExerciseRequest
import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.model.ExerciseRecord
import java.io.IOException
import retrofit2.HttpException
import retrofit2.Response
// Author: f11620196-cell
class ExerciseRepository(
    private val storage: JwtSession,
    private val apiService: ExerciseApiService =
        RetrofitClient.retrofit.create(ExerciseApiService::class.java)
) {

    // GET: api/exercise
    suspend fun getExercises(): List<ExerciseRecord> =
        retrieve(apiService::getExercises)

    // GET: api/exercise/{id}
    suspend fun getExercise(id: Int): ExerciseRecord {
        val response = authorizedCall(storage) {
            apiService.getExercise(id, it)
        } ?: throw SessionExpiredException()

        if (!response.isSuccessful) throw HttpException(response)

        return response.body() ?: throw IOException("Missing exercise record")
    }

    // POST: api/exercise
    suspend fun createExercise(request: ExerciseRequest): ExerciseRecord {
        val response = authorizedCall(storage) {
            apiService.createExercise(it, request)
        } ?: throw SessionExpiredException()

        if (!response.isSuccessful) throw HttpException(response)

        return response.body() ?: throw IOException("Missing created exercise")
    }

    // PUT: api/exercise/{id}
    suspend fun updateExercise(
        id: Int,
        request: ExerciseRequest
    ): ExerciseRecord {
        val response = authorizedCall(storage) {
            apiService.updateExercise(id, it, request)
        } ?: throw SessionExpiredException()

        if (!response.isSuccessful) throw HttpException(response)

        return response.body() ?: throw IOException("Missing updated exercise")
    }

    // DELETE: api/exercise/{id}
    suspend fun deleteExercise(id: Int) {
        val response = authorizedCall(storage) {
            apiService.deleteExercise(id, it)
        } ?: throw SessionExpiredException()

        if (!response.isSuccessful) throw HttpException(response)
    }

    private suspend fun <T> retrieve(
        request: suspend (String) -> Response<List<T>>
    ): List<T> {
        val response = authorizedCall(storage, request)
            ?: throw SessionExpiredException()

        if (!response.isSuccessful) throw HttpException(response)

        return response.body() ?: throw IOException("Missing exercise list")
    }
}
