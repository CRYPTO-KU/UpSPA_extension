package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkedInStudySignUpTest {
    private val host = "www.linkedin.com"
    private val email = ChromeFormField("email-address", "email-address", "email", emptyList())
    private val password = ChromeFormField("password", "password", "password", listOf("new-password"))
    private val firstName = ChromeFormField("first-name", "first-name", "text", listOf("on"), eligible = false, explicitlyHidden = true)
    private val lastName = ChromeFormField("last-name", "last-name", "text", listOf("on"), eligible = false, explicitlyHidden = true)
    private val fields = listOf(email, password, firstName, lastName)

    @Test
    fun `desktop form fills only the email and new password`() {
        val expected = VerifiedChromeStudyRecipe(
            StudyDestination("https://www.linkedin.com", StudyFillPurpose.SIGN_UP),
            listOf(
                FieldClassifier.Role.EMAIL,
                FieldClassifier.Role.PASSWORD_NEW,
                FieldClassifier.Role.UNKNOWN,
                FieldClassifier.Role.UNKNOWN,
            ),
        )
        assertEquals(expected, matchLinkedInStudySignUp(host, "", fields))
    }

    @Test
    fun `requires the exact host and explicit empty Chrome form name`() {
        assertNull(matchLinkedInStudySignUp("linkedin.com", "", fields))
        assertNull(matchLinkedInStudySignUp("$host:443", "", fields))
        assertNull(matchLinkedInStudySignUp("$host.example", "", fields))
        assertNull(matchLinkedInStudySignUp(host, null, fields))
        assertNull(matchLinkedInStudySignUp(host, "registration", fields))
    }

    @Test
    fun `rejects the mobile stage because its password is hidden`() {
        val mobilePassword = password.copy(eligible = false, explicitlyHidden = true)
        assertNull(matchLinkedInStudySignUp(host, "", listOf(email, mobilePassword, firstName, lastName)))
        assertNull(matchLinkedInStudySignUp(host, "", listOf(email)))
    }

    @Test
    fun `requires exact credentials and the ordered hidden name controls`() {
        val variants = listOf(
            listOf(email, password),
            listOf(email, password, lastName, firstName),
            fields + ChromeFormField("otp", "otp", "text", listOf("one-time-code")),
            listOf(email.copy(name = "email"), password, firstName, lastName),
            listOf(email.copy(eligible = false), password, firstName, lastName),
            listOf(email, password.copy(hints = listOf("current-password")), firstName, lastName),
            listOf(email, password.copy(maxLength = 20), firstName, lastName),
            listOf(email, password.copy(platformType = View.AUTOFILL_TYPE_LIST), firstName, lastName),
            listOf(email, password, firstName.copy(eligible = true, explicitlyHidden = false), lastName),
            listOf(email, password, firstName.copy(hints = emptyList()), lastName),
            listOf(email, password, firstName, lastName.copy(explicitlyHidden = false)),
        )
        for (variant in variants) assertNull(matchLinkedInStudySignUp(host, "", variant))
    }
}
