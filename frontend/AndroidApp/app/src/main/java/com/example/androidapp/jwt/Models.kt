package com.example.androidapp.jwt

data class Profile(  // Author: Ryan
    val profileId: Int,
    val username: String,
    val role: String,
    val expiresAt: String
)

data class AdminResult(val message: String)  // Author: Ryan
