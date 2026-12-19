package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StackOverflowStudySignUpTest {
    private val host = "stackoverflow.com"
    private val formName = "login-form"
    private val email = ChromeFormField("email", "email", "email", emptyList(), maxLength = 100)
    private val password = ChromeFormField("password", "password", "password", listOf("new-password"))
    private val fields = listOf(email, password)

    @Test fun `matches the observed registration controls and preserves the enrollment origin`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://stackoverflow.com", StudyFillPurpose.SIGN_UP),
                listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.PASSWORD_NEW),
            ),
            matchStackOverflowStudySignUp(host, formName, fields),
        )
    }

    @Test fun `uses the reviewed browser study generation policy`() {
        val policy = stackOverflowStudySignupPolicy
        assertEquals(16u, policy.minLen)
        assertEquals(20u, policy.maxLen)
        assertTrue(policy.requireUpper && policy.requireLower && policy.requireDigit)
        assertTrue(policy.forbidWhitespace)
        assertFalse(policy.requireSymbol)
        assertTrue(policy.forbiddenSubstrings.isEmpty())
    }

    @Test fun `rejects aliases and mismatched form names and does not confuse sign in with signup`() {
        assertNull(matchStackOverflowStudySignUp("stackexchange.com", formName, fields))
        assertNull(matchStackOverflowStudySignUp("www.stackoverflow.com", formName, fields))
        assertNull(matchStackOverflowStudySignUp("$host:443", formName, fields))
        assertNull(matchStackOverflowStudySignUp(host, null, fields))
        assertNull(matchStackOverflowStudySignUp(host, "signup-form", fields))

        val signIn = listOf(email, password.copy(hints = listOf("current-password")))
        assertNull(matchStackOverflowStudySignUp(host, formName, signIn))
        assertNull(matchAdditionalChromeStudySignIn(host, formName, fields))
        assertEquals(StudyFillPurpose.SIGN_IN, matchAdditionalChromeStudySignIn(host, formName, signIn)?.destination?.purpose)
    }

    @Test fun `requires complete ordered eligible fields with exact role hints`() {
        val mismatches = listOf(
            listOf(password),
            listOf(password, email),
            fields + email,
            listOf(email.copy(maxLength = 50), password),
            listOf(email.copy(eligible = false), password),
            listOf(email, password.copy(platformType = View.AUTOFILL_TYPE_LIST)),
            listOf(email, password.copy(eligible = false)),
            listOf(email, password.copy(explicitlyHidden = true)),
            listOf(email, password.copy(maxLength = 19)),
            listOf(email, password.copy(hints = emptyList())),
            listOf(email, password.copy(hints = listOf("new-password", "current-password"))),
        )
        for (mismatch in mismatches) assertNull(matchStackOverflowStudySignUp(host, formName, mismatch))
    }
}
