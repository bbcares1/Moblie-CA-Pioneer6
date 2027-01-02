package com.example.androidapp.model

import com.google.gson.annotations.SerializedName

// Author: Junie
data class MealRequest(
    @SerializedName("date") val date: String,
    @SerializedName("name") val name: String?,
    @SerializedName("calories") val calories: Int,
    @SerializedName("mealType") val mealType: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("photo") val photo: String? = null,
    @SerializedName("removePhoto") val removePhoto: Boolean? = null
)