package com.example.androidapp.jwt

import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Response

class AuthorizedCallTest {  // Author: Ryan
    private class TestSession(var token: String) : JwtSession {  // Author: Ryan
        override fun readToken() = token
        override fun clearSession() { token = "" }
    }

    private fun refusal(status: Int) = Response.error<String>(
        status, ResponseBody.create(null, byteArrayOf())
    )

    @Test fun missingTokenSkipsTheRequest() = runBlocking {
        val result = authorizedCall<String>(TestSession("")) { error("Unexpected API call") }
        assertNull(result)
    }

    @Test fun addsBearerExactlyOnce() = runBlocking {
        val result = authorizedCall(TestSession("sample")) { header ->
            assertEquals("Bearer sample", header)
            Response.success("profile")
        }
        assertEquals("profile", result?.body())
    }

    @Test fun unauthorizedClearsTheSession() = runBlocking {
        val session = TestSession("expired")
        assertNull(authorizedCall(session) { refusal(401) })
        assertEquals("", session.token)
    }

    @Test fun forbiddenKeepsTheSession() = runBlocking {
        val session = TestSession("member")
        assertEquals(403, authorizedCall(session) { refusal(403) }?.code())
        assertEquals("member", session.token)
    }

    @Test fun lateUnauthorizedKeepsANewerSession() = runBlocking {
        val session = TestSession("old")
        val result = authorizedCall(session) {
            session.token = "new"
            refusal(401)
        }
        assertNull(result)
        assertEquals("new", session.token)
    }
}
