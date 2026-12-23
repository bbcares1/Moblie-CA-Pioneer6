package com.example.androidapp.model

data class LoginResponse (
    val success: Boolean,
    val message: String,
    val userId: Int,
    val accountNumber: String
)