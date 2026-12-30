package com.example.androidapp.model

import com.google.gson.annotations.SerializedName

// Author: Jia
sealed interface UpdateRecordDto {
    // Author: Jia
    data class Sleep(
        @SerializedName("date") val date: String,
        @SerializedName("sleepHours") val sleepHours: Double,
        @SerializedName("notes") val notes: String? = null
    ) : UpdateRecordDto

    // Author: Jia
    data class Exercise(
        @SerializedName("date") val date: String,
        @SerializedName("activity") val activity: String,
        @SerializedName("exerciseMinutes") val exerciseMinutes: Int
    ) : UpdateRecordDto

    // Author: Jia
    data class Meal(
        @SerializedName("date") val date: String,
        @SerializedName("name") val name: String,
        @SerializedName("calories") val calories: Int
    ) : UpdateRecordDto
}
