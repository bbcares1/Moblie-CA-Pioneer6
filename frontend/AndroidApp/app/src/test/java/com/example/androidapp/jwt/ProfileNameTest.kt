package com.example.androidapp.jwt

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileNameTest {
    private val legacy = Profile(1, "OWEN2027", "USER", "")

    @Test fun showsFullNameWithoutChangingLogin() {
        val profile = legacy.copy(firstName = "Owen", lastName = "Tan")
        assertEquals("Owen Tan", profile.displayName)
        assertEquals("OWEN2027", profile.username)
    }

    @Test fun replacesSavedAccountNumberAfterProfileRefresh() {
        val account = legacy.copy(username = "OWEN2028", firstName = " Owen ", lastName = "Tan")
        assertEquals("Owen Tan", account.dashboardName("OWEN2028"))
        assertEquals("Owen Tan", account.dashboardName(""))
        assertEquals("Owen T.", account.dashboardName("Owen T."))
    }

    @Test fun supportsMissingNames() {
        assertEquals("OWEN2027", legacy.displayName)
        assertEquals("Owen", legacy.copy(firstName = "Owen", lastName = " ").displayName)
    }
}
