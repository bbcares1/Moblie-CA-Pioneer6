package com.example.androidapp.jwt

data class Profile(  // Author: Ryan
    val profileId: Int,
    val username: String,
    val role: String,
    val expiresAt: String,
    val firstName: String? = null,
    val lastName: String? = null
) {
    val displayName: String
        get() = listOfNotNull(firstName, lastName).map { it.trim() }.filter { it.isNotEmpty() }
            .joinToString(" ").ifBlank { username }

    // Replace a saved account-number fallback, but keep edits made in the profile sheet.
    fun dashboardName(previous: String): String =
        if (previous.isBlank() || previous.equals(username, ignoreCase = true)) displayName else previous
}

data class AdminResult(val message: String)  // Author: Ryan
