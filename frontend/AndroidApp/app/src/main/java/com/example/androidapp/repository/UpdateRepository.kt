package com.example.androidapp.repository

import com.example.androidapp.api.UpdateApiService
import com.example.androidapp.model.UpdateRecordDto
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit

// Author: Jia
enum class UpdateResult {
    SAVED, INVALID, SIGN_IN, FORBIDDEN, NOT_FOUND, CONFLICT, NETWORK_ERROR, SERVER_ERROR
}

// Author: Jia
class UpdateRepository(
    private val api: UpdateApiService,
    private val readToken: () -> String?
) {
    suspend fun save(id: Int, data: UpdateRecordDto): UpdateResult {
        if (id <= 0) return UpdateResult.INVALID
        return try {
            val token = withContext(Dispatchers.IO) { readToken()?.trim() }
            if (token.isNullOrEmpty()) return UpdateResult.SIGN_IN
            val auth = "Bearer $token"
            val response = when (data) {
                is UpdateRecordDto.Sleep -> api.updateSleep(auth, id, data)
                is UpdateRecordDto.Exercise -> api.updateExercise(auth, id, data)
                is UpdateRecordDto.Meal -> api.updateMeal(auth, id, data)
            }
            response.errorBody()?.close()
            when (response.code()) {
                204 -> UpdateResult.SAVED
                400, 422 -> UpdateResult.INVALID
                401 -> UpdateResult.SIGN_IN
                403 -> UpdateResult.FORBIDDEN
                404 -> UpdateResult.NOT_FOUND
                409 -> UpdateResult.CONFLICT
                else -> UpdateResult.SERVER_ERROR
            }
        } catch (e: IOException) {
            UpdateResult.NETWORK_ERROR
        } catch (e: GeneralSecurityException) {
            UpdateResult.SIGN_IN
        }
    }

    companion object {
        @Volatile
        var current: UpdateRepository? = null
            private set

        fun configure(retrofit: Retrofit, readToken: () -> String?) {
            current = UpdateRepository(retrofit.create(UpdateApiService::class.java), readToken)
        }
    }
}
