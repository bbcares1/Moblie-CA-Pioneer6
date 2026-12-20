package com.example.androidapp.jwt                                                              // Author: Ryan. Run these tests without the backend or an emulator.

import kotlinx.coroutines.runBlocking                                                           // Call a suspend function from JUnit.
import okhttp3.ResponseBody                                                                     // Empty response for simulated HTTP errors.
import org.junit.Assert.assertEquals                                                            // Verify the exact bearer header and outcome.
import org.junit.Assert.assertNull                                                              // Check that login is required.
import org.junit.Test                                                                           // Local Android JVM tests.
import retrofit2.Response                                                                       // Use the same Retrofit responses as the real app.

class AuthorizedCallTest {                                                                      // Exercise the code shared by every protected request.
    private class TestSession(var token: String) : JwtSession {                                 // A disposable in-memory session.
        override fun readToken() = token                                                        // No Android storage needed.
        override fun clearSession() { token = "" }                                              // Record session invalidation.
    }                                                                                           // End of test session.

    private fun refusal(status: Int) = Response.error<String>(                                  // Simulate a backend decision.
        status, ResponseBody.create(null, byteArrayOf())                                        // No real credentials or network.
    )                                                                                           // End of response factory.

    @Test fun missingTokenSkipsTheRequest() = runBlocking {                                     // No bearer token is available.
        val result = authorizedCall<String>(TestSession("")) { error("Unexpected API call") }   // Must skip.
        assertNull(result)                                                                      // The screen should request login.
    }                                                                                           // End of missing-token test.

    @Test fun addsBearerExactlyOnce() = runBlocking {                                           // One prefix around the stored value.
        val result = authorizedCall(TestSession("sample")) { header ->                          // Simulate a protected GET.
            assertEquals("Bearer sample", header)                                               // Check the exact header sent to Retrofit.
            Response.success("profile")                                                         // The server accepts this request.
        }                                                                                       // End of fake request.
        assertEquals("profile", result?.body())                                                 // Return protected data to the caller.
    }                                                                                           // End of accepted-token test.

    @Test fun unauthorizedClearsTheSession() = runBlocking {                                    // A 401 invalidates the token.
        val session = TestSession("expired")                                                    // Temporary credentials.
        assertNull(authorizedCall(session) { refusal(401) })                                    // Login required.
        assertEquals("", session.token)                                                         // Do not send the rejected token again.
    }                                                                                           // End of expiry test.

    @Test fun forbiddenKeepsTheSession() = runBlocking {                                        // A USER can remain signed in.
        val session = TestSession("member")                                                     // Ordinary user.
        assertEquals(403, authorizedCall(session) { refusal(403) }?.code())                     // Expose access denied.
        assertEquals("member", session.token)                                                   // Other protected requests can still proceed.
    }                                                                                           // End of role test.

    @Test fun lateUnauthorizedKeepsANewerSession() = runBlocking {                              // Simulate another sign-in.
        val session = TestSession("old")                                                        // Initial login.
        val result = authorizedCall(session) {                                                  // Request began with the first JWT.
            session.token = "new"                                                               // The user signs in again before the response arrives.
            refusal(401)                                                                        // The earlier session was rejected.
        }                                                                                       // End of in-flight request.
        assertNull(result)                                                                      // Do not show protected data for the old login.
        assertEquals("new", session.token)                                                      // Preserve the replacement token.
    }                                                                                           // End of stale-response test.
}                                                                                               // End of tests.
