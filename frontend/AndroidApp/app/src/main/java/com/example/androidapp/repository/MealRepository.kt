package com.example.androidapp.repository

import com.example.androidapp.api.MealApiService
import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.model.MealRequest
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Author: Junie
class MealRepository(
    private val storage: JwtSession,
    private val api: MealApiService = RetrofitClient.retrofit.create(MealApiService::class.java)
) {

    suspend fun save(id: Int?, meal: MealRequest): UpdateResult = sendUpdate(storage) { auth ->
        if (id == null) api.createMeal(auth, meal) else api.updateMeal(auth, id, meal)
    }

    suspend fun delete(id: Int): UpdateResult = sendUpdate(storage) { auth -> api.deleteMeal(auth, id) }


    suspend fun getPhoto(id: Int): ByteArray? = try {
        val response = authorizedCall(storage) { auth -> api.getPhoto(auth, id) }
            ?: throw SessionExpiredException()
        response.body()?.let { body ->
            withContext(Dispatchers.IO) { body.bytes() }
        }
    } catch (e: SessionExpiredException) {
        throw e
    } catch (_: IOException) {
        null
    }
}