package com.example.androidapp.repository

import com.google.gson.JsonParser
import retrofit2.Response

// Author: Jia
internal class DailySleepLimit(val remainingHours: String) : IllegalArgumentException()

internal fun Response<*>.checkSleepLimit() {
    if (code() != 400) return
    val body = errorBody()?.string() ?: return
    // Other validation failures (including exercise) keep their existing handling.
    val remaining = runCatching {
        val error = JsonParser.parseString(body).asJsonObject
        if (error["code"]?.asString != "daily_sleep_limit") return
        error["remainingHours"].asBigDecimal.stripTrailingZeros().toPlainString()
    }.getOrNull() ?: return
    throw DailySleepLimit(remaining)
}
