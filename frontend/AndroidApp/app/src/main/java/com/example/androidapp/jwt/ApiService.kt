package com.example.androidapp.jwt                                                                  // Author: Ryan. Adapted from workshop 6, ApiService.kt.

import kotlinx.coroutines.Dispatchers                                                               // Decrypt without blocking Android views.
import kotlinx.coroutines.withContext                                                               // Limit IO work to the session store.
import okhttp3.OkHttpClient                                                                         // Keep tokens on the selected server.
import retrofit2.Response                                                                           // Check 401 and 403 separately.
import retrofit2.Retrofit                                                                           // Create the HTTP interface.
import retrofit2.converter.gson.GsonConverterFactory                                                // Map JSON to the models.
import retrofit2.http.Body                                                                          // Send a JSON request body.
import retrofit2.http.GET                                                                           // Read a protected resource.
import retrofit2.http.Header                                                                        // Supply the bearer token on each protected call.
import retrofit2.http.POST                                                                          // Start or end a session.

interface ApiService {                                                                              // The server enforces every access check.
    @POST("api/auth/login")                                                                         // No token is needed for login.
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>                         // Receive the signed token.

    @GET("api/auth/me")                                                                             // The server identifies the account from the JWT.
    suspend fun getProfile(@Header("Authorization") authorization: String): Response<Profile>       // Protected.

    @GET("api/auth/admin")                                                                          // A signed-in user can still be refused access.
    suspend fun checkAdmin(@Header("Authorization") authorization: String): Response<AdminResult>   // ADMIN only.

    @POST("api/auth/logout")                                                                        // Revoke this session on the server.
    suspend fun logout(@Header("Authorization") authorization: String): Response<Unit>              // No response body.
}                                                                                                   // End of API.

fun createApiService(baseUrl: String): ApiService {                                                 // Same Retrofit factory as the lecturer's demo.
    val client = OkHttpClient.Builder().followRedirects(false).build()                              // Do not follow redirects.
    return Retrofit.Builder()                                                                       // Configure the client once per activity.
        .baseUrl(baseUrl)                                                                           // Supply the team API URL, ending in a slash.
        .client(client)                                                                             // Apply the redirect policy.
        .addConverterFactory(GsonConverterFactory.create())                                         // Handle JSON.
        .build()                                                                                    // Finish the configuration.
        .create(ApiService::class.java)                                                             // Return the four API methods.
}                                                                                                   // End of factory.

suspend fun <T> authorizedCall(                                                                     // Reuse this for any team Retrofit method that needs a Bearer header.
    storage: JwtSession,                                                                            // Shared with login.
    request: suspend (String) -> Response<T>                                                        // Pass the complete header to the caller.
): Response<T>? {                                                                                   // A null result means the screen should request sign-in.
    val token = withContext(Dispatchers.IO) { storage.readToken() }                                 // Open the saved session.
    if (token.isBlank()) return null                                                                // No credentials are available.
    val response = request("Bearer $token")                                                         // Use the lecturer's explicit Authorization header.
    if (response.code() != 401) return response                                                     // A 403 does not end the session.
    withContext(Dispatchers.IO) {                                                                   // Ignore a late rejection for a previous session.
        if (storage.readToken() == token) storage.clearSession()                                    // Remove the invalid JWT.
    }                                                                                               // End of session check.
    return null                                                                                     // Request sign-in again.
}                                                                                                   // End of protected call.
