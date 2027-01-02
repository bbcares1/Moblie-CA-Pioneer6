
package com.example.androidapp.repository

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import retrofit2.Response

// Author: Jia
internal class DailySleepLimit(
    val remainingHours: String
) : IllegalArgumentException()

// Author: Jia
internal fun JsonObject.checkSleepLimit() {
    if (this["code"]?.asString != "daily_sleep_limit") return

    val remaining = runCatching {
        this["remainingHours"].asBigDecimal
            .stripTrailingZeros()
            .toPlainString()
    }.getOrNull() ?: return

    throw DailySleepLimit(remaining)
}

// Author: Jia
internal fun Response<*>.checkSleepLimit() {
    if (code() != 400) return

    val body = errorBody()?.string() ?: return

    val error = runCatching {
        JsonParser.parseString(body).asJsonObject
    }.getOrNull() ?: return

    error.checkSleepLimit()
}
