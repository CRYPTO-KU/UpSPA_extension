package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdobeStudySignUpTest {
    private val host = "auth.services.adobe.com"
    private val form = "Form-SignupIntroduction"
    private val email = ChromeFormField("Signup-EmailField", "username", "email", listOf("email", "webauthn"))
    private val hiddenPassword = ChromeFormField("", "passwd", "password", listOf("current-password"),
        eligible = false, explicitlyHidden = true)
    private val newPassword = ChromeFormField("Signup-PasswordField", "password", "password", listOf("new-password"))
    private val fields = listOf(email, hiddenPassword, newPassword)

    @Test
    fun `signup targets email and new password at the enrolled Adobe origin`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://auth.services.adobe.com", StudyFillPurpose.SIGN_UP),
                listOf(Role.EMAIL, Role.UNKNOWN, Role.PASSWORD_NEW),
            ),
            matchChromeStudyForm(host, form, fields),
        )
    }

    @Test
    fun `signup declines Adobe sign in, unapproved hosts and changes to the password inputs`() {
        for (otherHost in listOf("acrobat.adobe.com", "account.adobe.com", "$host:443", "$host.example.invalid")) {
            assertNull(matchChromeStudyForm(otherHost, form, fields))
        }
        assertNull(matchChromeStudyForm(host, "EmailForm", fields))
        assertNull(matchChromeStudyForm(host, form, listOf(email, newPassword)))
        assertNull(matchChromeStudyForm(host, form, fields.reversed()))
        assertNull(matchChromeStudyForm(host, form, listOf(email, hiddenPassword.copy(explicitlyHidden = false), newPassword)))
        assertNull(matchChromeStudyForm(host, form, listOf(email, hiddenPassword.copy(eligible = true), newPassword)))
        assertNull(matchChromeStudyForm(host, form, listOf(email, hiddenPassword, newPassword.copy(hints = listOf("current-password")))))
    }
}
