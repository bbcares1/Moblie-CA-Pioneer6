package com.example.androidapp.meals

import android.content.Context
import androidx.annotation.StringRes
import com.example.androidapp.R
import com.example.androidapp.model.Meal
import com.example.androidapp.repository.UpdateResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

// Author: Junie
internal fun String.toReadableDate(): String =
    runCatching { LocalDate.parse(take(10)).format(dayFormat) }.getOrDefault(this)

@get:StringRes
internal val Meal.typeLabel: Int?
    get() = when (mealType) {
        "Breakfast" -> R.string.breakfast
        "Lunch" -> R.string.lunch
        "Dinner" -> R.string.dinner
        "Snack" -> R.string.snack
        else -> null
    }

// A meal without a food name is shown by its type, or simply as "Meal".
internal fun Meal.displayName(context: Context): String =
    name?.takeIf { it.isNotBlank() } ?: context.getString(typeLabel ?: R.string.meal_type)

@StringRes
internal fun UpdateResult.message(): Int = when (this) {
    UpdateResult.SAVED -> R.string.meal_saved
    UpdateResult.INVALID -> R.string.record_check
    UpdateResult.SIGN_IN -> R.string.jwt_expired
    UpdateResult.FORBIDDEN -> R.string.record_forbidden
    UpdateResult.NOT_FOUND -> R.string.record_not_found
    UpdateResult.CONFLICT -> R.string.record_conflict
    UpdateResult.NETWORK_ERROR -> R.string.record_connection_error
    UpdateResult.UNAVAILABLE -> R.string.records_unavailable
    UpdateResult.SERVER_ERROR -> R.string.record_server_error
}