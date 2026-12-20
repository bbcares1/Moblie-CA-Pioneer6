package com.example.androidapp.jwt            // Author: Ryan. Adapted from workshop 6, Models.kt.

data class LoginRequest(                      // Temporary sign-in form for testing JWT.
    val username: String,                     // Demo account name.
    val password: String                      // Send once and never store.
)                                             // End of request.

data class LoginResponse(                     // Shared with the login feature.
    val token: String                         // Raw JWT, without the Bearer prefix.
)                                             // End of response.

data class Profile(                           // Protected test response in place of workshop products.
    val profileId: Int,                       // Authenticated account ID.
    val username: String,                     // Name verified by the server.
    val role: String,                         // For display only.
    val expiresAt: String                     // Server expiry in UTC.
)                                             // End of profile.

data class AdminResult(val message: String)   // Returned only to administrators.
