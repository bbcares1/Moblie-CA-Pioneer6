
package com.example.androidapp.api

import com.example.androidapp.model.ExerciseRecord
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
// Author: f11620196-cell
interface ExerciseApiService {

    // GET: api/exercise
    @GET("api/exercise")
    suspend fun getExercises(
        @Header("Authorization") authorization: String
    ): Response<List<ExerciseRecord>>

    // GET: api/exercise/1
    @GET("api/exercise/{id}")
    suspend fun getExercise(
        @Path("id") id: Int,
        @Header("Authorization") authorization: String
    ): Response<ExerciseRecord>

    // POST: api/exercise
    @POST("api/exercise")
    suspend fun createExercise(
        @Header("Authorization") authorization: String,
        @Body request: ExerciseRequest
    ): Response<ExerciseRecord>

    // PUT: api/exercise/1
    @PUT("api/exercise/{id}")
    suspend fun updateExercise(
        @Path("id") id: Int,
        @Header("Authorization") authorization: String,
        @Body request: ExerciseRequest
    ): Response<ExerciseRecord>

    // DELETE: api/exercise/1
    @DELETE("api/exercise/{id}")
    suspend fun deleteExercise(
        @Path("id") id: Int,
        @Header("Authorization") authorization: String
    ): Response<Unit>
}
