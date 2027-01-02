package com.example.androidapp.model

// Authors: yxhzg and Ryan
data class LoginResponse (
    val success: Boolean,
    val message: String,
    val userId: Int,
    val accountNumber: String,
    val token: String?
)
