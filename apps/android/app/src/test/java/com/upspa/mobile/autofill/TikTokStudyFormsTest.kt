package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TikTokStudyFormsTest {
    private val host = "www.tiktok.com"
    private val signupPassword = ChromeFormField("", "", "password", listOf("new-password"))
    private val identifier = ChromeFormField("", "username", "text", listOf("webauthn"))
    private val signInFields = listOf(identifier, signupPassword)

    @Test
    fun `the signup password step fills only the new password`() {
        val match = checkNotNull(matchChromeStudyForm(host, "", listOf(signupPassword)))
        assertEquals(StudyDestination("https://www.tiktok.com", StudyFillPurpose.SIGN_UP), match.destination)
        assertEquals(listOf(Role.PASSWORD_NEW), match.fieldRoles)
        assertEquals(true, match.destination.requiresEmailIdentifier)
    }

    @Test
    fun `the sign-in form fills the saved identifier and password`() {
        val match = checkNotNull(matchChromeStudyForm(host, "", signInFields))
        assertEquals(StudyDestination("https://www.tiktok.com", StudyFillPurpose.SIGN_IN), match.destination)
        assertEquals(listOf(Role.USERNAME, Role.PASSWORD_CURRENT), match.fieldRoles)
    }

    @Test
    fun `both TikTok recipes reject other hosts names and changed fields`() {
        for (otherHost in listOf("tiktok.com", "m.tiktok.com", "www.tiktok.com.example.invalid")) {
            assertNull(matchChromeStudyForm(otherHost, "", listOf(signupPassword)))
            assertNull(matchChromeStudyForm(otherHost, "", signInFields))
        }
        assertNull(matchChromeStudyForm(host, "login", listOf(signupPassword)))
        assertNull(matchChromeStudyForm(host, "login", signInFields))
        for (layout in listOf(
            listOf(signupPassword.copy(id = "password")),
            listOf(signupPassword.copy(name = "password")),
            listOf(signupPassword.copy(hints = listOf("current-password"))),
            listOf(signupPassword.copy(type = "text")),
            listOf(signupPassword, signupPassword),
            listOf(identifier.copy(hints = listOf("username")), signupPassword),
            listOf(identifier.copy(name = "email"), signupPassword),
            listOf(signupPassword, identifier),
            listOf(identifier, signupPassword.copy(hints = emptyList())),
            listOf(identifier),
        )) {
            assertNull(matchChromeStudyForm(host, "", layout))
        }
    }

    @Test
    fun `both recipes require room for the generated password`() {
        assertNull(matchChromeStudyForm(host, "", listOf(signupPassword.copy(maxLength = 19))))
        assertNotNull(matchChromeStudyForm(host, "", listOf(signupPassword.copy(maxLength = 20))))
        assertNull(matchChromeStudyForm(host, "", listOf(identifier, signupPassword.copy(maxLength = 19))))
    }

    @Test
    fun `the signup policy asks for every character class TikTok requires`() {
        val policy = tiktokStudySignupPolicy
        assertEquals(16u, policy.minLen)
        assertEquals(20u, policy.maxLen)
        assertEquals(true, policy.requireUpper && policy.requireLower && policy.requireDigit && policy.requireSymbol)
    }
}
