package com.example.androidapp.model

data class ExerciseRecord(
    val id: Int,
    val profileId: Int,
    val date: String,
    val activity: String,
    val exerciseMinutes: Int,
    val notes: String?,
    val deleted: Boolean
)