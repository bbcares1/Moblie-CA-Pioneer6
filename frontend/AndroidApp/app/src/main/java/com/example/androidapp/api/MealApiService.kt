package com.example.androidapp.api

import com.example.androidapp.model.Meal
import com.example.androidapp.model.MealRequest
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Author: Junie
interface MealApiService {
    @POST("api/meals")
    suspend fun createMeal(
        @Header("Authorization") authorization: String,
        @Body meal: MealRequest
    ): Response<Meal>

    @PUT("api/meals/{id}")
    suspend fun updateMeal(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Body meal: MealRequest
    ): Response<Unit>

    @DELETE("api/meals/{id}")
    suspend fun deleteMeal(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int
    ): Response<Unit>

    @GET("api/meals/{id}/photo")
    suspend fun getPhoto(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int
    ): Response<ResponseBody>
}