package com.example.androidapp.model

import com.google.gson.annotations.SerializedName

// Author: Junie
// Null values are left out of the JSON, so the API skips those categories.
data class LogRecordRequest(
    @SerializedName("date") val date: String,
    @SerializedName("sleepHours") val sleepHours: Double?,
    @SerializedName("exerciseMinutes") val exerciseMinutes: Int?,
    @SerializedName("calories") val calories: Int?
)