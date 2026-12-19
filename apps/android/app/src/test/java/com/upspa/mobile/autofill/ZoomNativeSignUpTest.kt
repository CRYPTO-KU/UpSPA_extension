package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Field
import com.upspa.mobile.autofill.FieldClassifier.Result
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ZoomNativeSignUpTest {
    private val firstName = Field(null, "txtFirstName", emptyList(), null, false, "")
    private val lastName = firstName.copy(debugKey = "txtLastName", role = Role.USERNAME, tier = 3)
    private val password = Field(null, "txtPassword", listOf("passwordAuto"), null, true, "", Role.PASSWORD_CURRENT, 2)
    private val classified = Result(listOf(firstName, lastName, password), ScreenIntent.LOGIN)

    @Test
    fun `verified create account screen reclassifies only the password for signup`() {
        val result = checkNotNull(zoomNativeSignupResult(classified))

        assertEquals(ScreenIntent.REGISTRATION, result.intent)
        assertEquals(listOf(password.copy(role = Role.PASSWORD_NEW)), result.fillable)
        assertEquals(Role.PASSWORD_CURRENT, password.role)
    }

    @Test
    fun `rejects sign in editors and mismatched native field evidence`() {
        val rejected = listOf(
            listOf(password),
            listOf(lastName, firstName, password),
            listOf(firstName.copy(hints = listOf("emailAddress")), lastName, password),
            listOf(firstName, lastName, password.copy(hints = listOf("password"))),
            listOf(firstName, lastName, password.copy(htmlAutocomplete = "current-password")),
            listOf(firstName, lastName, password.copy(passwordInput = false)),
            listOf(firstName, lastName, password.copy(role = Role.UNKNOWN, tier = 0)),
            listOf(firstName, lastName, password, firstName),
        )

        rejected.forEach { assertNull(zoomNativeSignupResult(classified.copy(fields = it))) }
    }
}
