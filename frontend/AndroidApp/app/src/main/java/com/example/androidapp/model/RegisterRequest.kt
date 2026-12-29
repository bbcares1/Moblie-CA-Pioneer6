package com.example.androidapp.model

data class RegisterRequest(
    val accountNumber: String,
    val password: String,
    val firstName: String,
    val lastName: String
)
