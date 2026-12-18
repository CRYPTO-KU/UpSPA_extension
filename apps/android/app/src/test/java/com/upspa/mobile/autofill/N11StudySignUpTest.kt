package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class N11StudySignUpTest {
    private val host = "www.n11.com"
    private val fields = listOf(
        ChromeFormField("firstName", "firstName", "text", emptyList(), maxLength = 50),
        ChromeFormField("lastName", "lastName", "text", emptyList(), maxLength = 50),
        ChromeFormField("email", "email", "text", emptyList(), eligible = false),
        ChromeFormField("gsmNumber", "gsmNumber", "tel", emptyList()),
        ChromeFormField("password", "password", "password", emptyList()),
    )

    @Test
    fun `only the new password is fillable whether email is eligible or readonly`() {
        val expected = VerifiedChromeStudyRecipe(
            StudyDestination("https://www.n11.com", StudyFillPurpose.SIGN_UP),
            List(4) { FieldClassifier.Role.UNKNOWN } + FieldClassifier.Role.PASSWORD_NEW,
        )
        assertEquals(expected, matchN11StudySignUp(host, "", fields))
        assertEquals(expected, matchN11StudySignUp(host, "", fields.replacing(2, fields[2].copy(eligible = true))))
    }

    @Test
    fun `requires exact HTTPS hostname and explicit empty Chrome form name`() {
        for (otherHost in listOf("n11.com", "www.n11.com:443", "other.invalid")) {
            assertNull(matchN11StudySignUp(otherHost, "", fields))
        }
        for (otherName in listOf(null, " ", "login", "register")) {
            assertNull(matchN11StudySignUp(host, otherName, fields))
        }
    }

    @Test
    fun `requires the complete ordered selector types and observed profile bounds`() {
        val rejected = listOf(
            fields.filterNot { it.id == "email" },
            fields + ChromeFormField("otp", "otp", "text", listOf("one-time-code")),
            listOf(fields[1], fields[0]) + fields.drop(2),
            fields.replacing(0, fields[0].copy(maxLength = 49)),
            fields.replacing(1, fields[1].copy(maxLength = 51)),
            fields.replacing(2, fields[2].copy(type = "email")),
            fields.replacing(2, fields[2].copy(explicitlyHidden = true)),
            fields.replacing(3, fields[3].copy(name = "phone")),
            fields.replacing(4, fields[4].copy(hints = listOf("current-password"))),
        )
        for (variant in rejected) assertNull(matchN11StudySignUp(host, "", variant))
    }

    @Test
    fun `requires the password to be eligible and support the full maintained policy`() {
        val password = fields.last()
        fun match(field: ChromeFormField) = matchN11StudySignUp(host, "", fields.dropLast(1) + field)

        assertNull(match(password.copy(eligible = false)))
        assertNull(match(password.copy(explicitlyHidden = true)))
        assertNull(match(password.copy(platformType = View.AUTOFILL_TYPE_LIST)))
        assertNull(match(password.copy(maxLength = 14)))
        assertNotNull(match(password.copy(maxLength = 15)))
        assertNotNull(match(password.copy(maxLength = 16)))
        assertNotNull(match(password))

        val policy = n11StudySignupPolicy
        assertEquals(8u, policy.minLen)
        assertEquals(15u, policy.maxLen)
        assertTrue(policy.requireUpper && policy.requireLower && policy.requireDigit && policy.forbidWhitespace)
        assertFalse(policy.requireSymbol)
        assertEquals("!@#\$%^&*", policy.allowedSymbols)
        assertTrue(policy.forbiddenSubstrings.isEmpty())
    }

    @Test
    fun `Chrome qualification requires focus on the exact password control`() {
        val selected = chromeForm(4)
        val matched = checkNotNull(matchFocusedChromeStudyForm(selected))
        val fillable = matched.ids.zip(matched.recipe.fieldRoles).filter { it.second != FieldClassifier.Role.UNKNOWN }
        assertEquals(listOf(4 to FieldClassifier.Role.PASSWORD_NEW), fillable)
        assertNull(matchFocusedChromeStudyForm(selected.copy(attributes = emptyList())))
        assertNull(matchFocusedChromeStudyForm(selected.copy(scheme = "http")))
        for (index in 0..3) assertNull(matchFocusedChromeStudyForm(chromeForm(index)))
    }

    @Test
    fun `a manual request can refill only the n11 signup password`() {
        val signup = StudyDestination(N11_ORIGIN, StudyFillPurpose.SIGN_UP)
        assertEquals(FieldClassifier.Role.PASSWORD_NEW, chromeToolbarPasswordRole(signup))
        for (purpose in StudyFillPurpose.entries - StudyFillPurpose.SIGN_UP) {
            assertNull(chromeToolbarPasswordRole(signup.copy(purpose = purpose)))
        }
        assertNull(chromeToolbarPasswordRole(signup.copy(origin = "https://n11.com")))
    }

    private fun chromeForm(focusedIndex: Int) = ChromeStudyNode(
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
                    "maxlength" to (field.maxLength?.toString() ?: "-1"),
                ),
                hints = field.hints,
                id = index,
                autofillType = View.AUTOFILL_TYPE_TEXT,
                enabled = field.eligible,
                focused = index == focusedIndex,
            )
        },
    )

    private fun List<ChromeFormField>.replacing(index: Int, field: ChromeFormField): List<ChromeFormField> =
        toMutableList().also { it[index] = field }
}
