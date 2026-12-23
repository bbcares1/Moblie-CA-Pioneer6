package com.example.androidapp.model

// Authors: f11620196-cell
data class WellnessRecord(
    val id: Int,
    val profileId: Int,
    val date: String,
    val sleepHours: Double?,
    val activity: String?,
    val exerciseMinutes: Int?,
    val notes: String?,
    val deleted: Boolean
)