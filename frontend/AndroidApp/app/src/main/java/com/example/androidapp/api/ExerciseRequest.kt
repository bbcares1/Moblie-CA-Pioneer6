package com.example.androidapp.api

// Author: f11620196-cell
data class ExerciseRequest(
    val date: String,
    val activity: String?,
    val exerciseMinutes: Int,
    val notes: String?
)
