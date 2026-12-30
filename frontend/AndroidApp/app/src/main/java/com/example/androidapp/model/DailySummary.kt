package com.example.androidapp.model

import java.io.Serializable

// A missing metric is different from a saved zero.
data class DailySummary(
    val sleepHours: Double?,
    val exerciseMinutes: Int?,
    val calories: Int?,
    val date: String? = null
) : Serializable