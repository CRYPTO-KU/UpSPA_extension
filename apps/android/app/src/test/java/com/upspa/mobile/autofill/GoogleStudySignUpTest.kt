package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

class GoogleStudySignUpTest {
    private val host = "accounts.google.com"
    private val password = ChromeFormField("", "Passwd", "password", listOf("off"))
    private val confirmation = password.copy(name = "PasswdAgain")
    private val challenge = ChromeFormField(
        "g-recaptcha-response-100000", "g-recaptcha-response", "textarea", emptyList(),
        eligible = false, explicitlyHidden = true,
    )
    private val fields = listOf(password, confirmation, challenge)

    @Test
    fun `the focused Chrome form allows only new passwords at the enrolled Google origin`() {
        val form = focusedForm(1)
        val match = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals(listOf(0, 1, 2), match.ids)
        assertEquals(
            StudyDestination("https://accounts.google.com", StudyFillPurpose.SIGN_UP),
            match.recipe.destination,
        )
        assertEquals(listOf(Role.PASSWORD_NEW, Role.PASSWORD_NEW, Role.UNKNOWN), match.recipe.fieldRoles)
        assertNull(match.recipe.stagedIdentifierIndex)
        assertNull(matchFocusedChromeStudyForm(focusedForm(2)))
    }

    private fun focusedForm(focus: Int): ChromeStudyNode<Int> = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to ""),
        children = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = host,
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                ),
                hints = field.hints,
                id = index,
                autofillType = field.platformType,
                focused = index == focus,
                visible = !field.explicitlyHidden,
            )
        },
    )


    @Test
    fun `the signup rule rejects other hosts and forms`() {
        for (otherHost in listOf("myaccount.google.com", "accounts.google.com.example.invalid", "$host:443")) {
            assertNull(matchGoogleStudySignUp(otherHost, "", fields))
        }
        for (formName in listOf(null, "login", "signup")) {
            assertNull(matchGoogleStudySignUp(host, formName, fields))
        }
    }

    @Test
    fun `the signup rule requires both eligible fields in their measured order`() {
        val otherFields = listOf(
            listOf(password),
            listOf(password, confirmation),
            fields.reversed(),
            fields + ChromeFormField("identifierId", "identifier", "email", listOf("username")),
            listOf(password, confirmation.copy(id = "unexpected"), challenge),
            listOf(password, confirmation.copy(hints = listOf("current-password")), challenge),
            listOf(password, confirmation.copy(eligible = false), challenge),
            listOf(password, confirmation.copy(explicitlyHidden = true), challenge),
            listOf(password, confirmation, challenge.copy(name = "verification")),
            listOf(password, confirmation, challenge.copy(type = "text")),
            listOf(password, confirmation, challenge.copy(id = "g-recaptcha-response-100001")),
            listOf(password, confirmation, challenge.copy(eligible = true, explicitlyHidden = false)),
        )
        for (other in otherFields) assertNull(matchGoogleStudySignUp(host, "", other))
    }

    @Test
    fun `both fields must hold the browser study password length`() {
        assertNull(matchGoogleStudySignUp(host, "", listOf(password.copy(maxLength = 19), confirmation, challenge)))
        assertNull(matchGoogleStudySignUp(host, "", listOf(password, confirmation.copy(maxLength = 19), challenge)))
        assertNotNull(matchGoogleStudySignUp(
            host, "", listOf(password.copy(maxLength = 20), confirmation.copy(maxLength = 20), challenge),
        ))
        assertEquals(
            NormalizedPasswordPolicy(12u, 20u, true, true, true, false, "!@#\$%^&*", true, emptyList()),
            googleStudySignupPolicy,
        )
    }
}
