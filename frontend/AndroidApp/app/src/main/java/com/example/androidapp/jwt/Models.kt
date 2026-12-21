package com.example.androidapp.jwt

data class LoginRequest(  // Author: Ryan
    val username: String,
    val password: String
)

data class LoginResponse(  // Author: Ryan
    val token: String
)

data class Profile(  // Author: Ryan
    val profileId: Int,
    val username: String,
    val role: String,
    val expiresAt: String
)

data class AdminResult(val message: String)  // Author: Ryan
