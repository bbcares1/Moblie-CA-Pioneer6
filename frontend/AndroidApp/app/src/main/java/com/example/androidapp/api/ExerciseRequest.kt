package com.example.androidapp.api

data class ExerciseRequest(
    val date: String,
    val activity: String?,
    val exerciseMinutes: Int,
    val notes: String?
)