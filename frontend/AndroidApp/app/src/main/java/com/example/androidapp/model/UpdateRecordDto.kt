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
}
