package com.example.androidapp.model

import java.io.Serializable

// Authors: f11620196-cell and Junie
data class Meal(
    val id: Int,
    val profileId: Int,
    val date: String,
    val name: String? = null,
    val calories: Int,
    val mealType: String? = null,
    val notes: String? = null,
    val hasPhoto: Boolean = false
) : Serializable