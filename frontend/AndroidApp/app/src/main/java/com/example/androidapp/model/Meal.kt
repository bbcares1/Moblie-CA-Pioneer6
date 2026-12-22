package com.example.androidapp.model

data class Meal(
    val id: Int,
    val profileId: Int,
    val date: String,
    val name: String,
    val calories: Int
)