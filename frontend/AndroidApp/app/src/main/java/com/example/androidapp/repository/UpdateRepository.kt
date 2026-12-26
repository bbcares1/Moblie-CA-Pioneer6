package com.example.androidapp.repository

import com.example.androidapp.api.UpdateApiService
import com.example.androidapp.jwt.JwtSession
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.model.UpdateRecordDto
import java.io.IOException
import java.security.GeneralSecurityException
import retrofit2.Response

// Author: Jia
enum class UpdateResult {
    SAVED, INVALID, SIGN_IN, FORBIDDEN, NOT_FOUND, CONFLICT, NETWORK_ERROR, UNAVAILABLE, SERVER_ERROR
}

// Author: Jia
class UpdateRepository(
    private val api: UpdateApiService,
    private val storage: JwtSession
) {
    suspend fun save(id: Int, data: UpdateRecordDto): UpdateResult {
        if (id <= 0) return UpdateResult.INVALID
        return sendUpdate(storage) { auth ->
            when (data) {
                is UpdateRecordDto.Sleep -> api.updateSleep(auth, id, data)
                is UpdateRecordDto.Exercise -> api.updateExercise(auth, id, data)
                is UpdateRecordDto.Meal -> api.updateMeal(auth, id, data)
            }
        }
    }
}

// Authors: Jia and Junie
internal suspend fun <T> sendUpdate(
    storage: JwtSession,
    request: suspend (String) -> Response<T>
): UpdateResult = try {
    val response = authorizedCall(storage, request)
    response?.errorBody()?.close()
    when (response?.code()) {
        null -> UpdateResult.SIGN_IN
        201, 204 -> UpdateResult.SAVED
        400, 422 -> UpdateResult.INVALID
        403 -> UpdateResult.FORBIDDEN
        404 -> UpdateResult.NOT_FOUND
        409 -> UpdateResult.CONFLICT
        503 -> UpdateResult.UNAVAILABLE
        else -> UpdateResult.SERVER_ERROR
    }
} catch (_: IOException) {
    UpdateResult.NETWORK_ERROR
} catch (_: GeneralSecurityException) {
    UpdateResult.SIGN_IN
}