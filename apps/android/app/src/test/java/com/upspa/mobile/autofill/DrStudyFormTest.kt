package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrStudyFormTest {
    private val host = "www.dr.com.tr"
    private val signIn = listOf(
        ChromeFormField("email", "email", "email", listOf("off")),
        ChromeFormField("password", "password", "password", emptyList(), maxLength = 40),
    )
    private val signUp = listOf(
        ChromeFormField("firstName", "firstName", "text", emptyList()),
        ChromeFormField("lastName", "lastName", "text", emptyList()),
        ChromeFormField("email", "email", "email", emptyList()),
        ChromeFormField("passwordNew", "password", "password", emptyList(), maxLength = 16),
    )
    private val hidden = ChromeFormField("", "", "text", emptyList(), eligible = false, explicitlyHidden = true)
    private val captcha = ChromeFormField(
        "g-recaptcha-response-1", "g-recaptcha-response", "textarea", emptyList(),
        eligible = false, explicitlyHidden = true,
    )

    @Test
    fun `exact sign in and sign up accept the optional trailing empty text control`() {
        val signInRoles = listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.PASSWORD_CURRENT)
        val signUpRoles = listOf(
            FieldClassifier.Role.UNKNOWN,
            FieldClassifier.Role.UNKNOWN,
            FieldClassifier.Role.EMAIL,
            FieldClassifier.Role.PASSWORD_NEW,
        )

        assertEquals(verified(StudyFillPurpose.SIGN_IN, signInRoles), matchDrStudyForm(host, "login", signIn))
        assertEquals(verified(StudyFillPurpose.SIGN_UP, signUpRoles), matchDrStudyForm(host, "", signUp))
        assertEquals(
            verified(StudyFillPurpose.SIGN_IN, signInRoles + FieldClassifier.Role.UNKNOWN),
            matchDrStudyForm(host, "login", signIn + hidden),
        )
        assertEquals(
            verified(StudyFillPurpose.SIGN_UP, signUpRoles + FieldClassifier.Role.UNKNOWN),
            matchDrStudyForm(host, "", signUp + hidden),
        )
    }

    @Test
    fun `exact canonical host and supplied form name separate sign in from sign up`() {
        for (wrongHost in listOf("dr.com.tr", "www.dr.com.tr:443", "other.invalid")) {
            assertNull(matchDrStudyForm(wrongHost, "login", signIn))
            assertNull(matchDrStudyForm(wrongHost, "", signUp))
        }
        assertNull(matchDrStudyForm(host, null, signUp))
        assertNull(matchDrStudyForm(host, " ", signUp))
        assertNull(matchDrStudyForm(host, "login", signUp))
        assertNull(matchDrStudyForm(host, "", signIn))
        assertNull(matchDrStudyForm(host, "Login", signIn))
    }

    @Test
    fun `credential field classes and ancillary fields must match the observed ordered tuples`() {
        assertNull(matchDrStudyForm(host, "login", listOf(signUp[2], signIn[1])))
        assertNull(matchDrStudyForm(host, "", signUp.dropLast(1) + signIn[1]))
        assertNull(matchDrStudyForm(host, "", listOf(signUp[1], signUp[0]) + signUp.drop(2)))
        assertNull(matchDrStudyForm(host, "", signUp.drop(1)))
        assertNull(matchDrStudyForm(host, "", listOf(signUp[0].copy(eligible = false)) + signUp.drop(1)))
        assertNull(matchDrStudyForm(host, "login", signIn.reversed()))
        assertNull(matchDrStudyForm(host, "login", signIn + ChromeFormField("code", "code", "text", listOf("one-time-code"))))
    }

    @Test
    fun `an unexpected extra or visible lookalike is rejected`() {
        val rejected = listOf(
            listOf(hidden.copy(eligible = true)),
            listOf(hidden.copy(explicitlyHidden = false)),
            listOf(hidden, hidden),
            listOf(hidden.copy(name = null)),
            listOf(hidden.copy(id = "other")),
            listOf(hidden.copy(hints = listOf("off"))),
            listOf(hidden.copy(platformType = View.AUTOFILL_TYPE_LIST)),
            listOf(hidden.copy(type = "password")),
        )
        for (extras in rejected) {
            assertNull(matchDrStudyForm(host, "login", signIn + extras))
            assertNull(matchDrStudyForm(host, "", signUp + extras))
        }
        assertNull(matchDrStudyForm(host, "", listOf(hidden) + signUp))
    }

    @Test
    fun `the observed optional invisible captcha receives no role`() {
        val accepted = checkNotNull(matchDrStudyForm(host, "", signUp + listOf(hidden, captcha)))
        assertEquals(listOf(FieldClassifier.Role.UNKNOWN, FieldClassifier.Role.UNKNOWN), accepted.fieldRoles.takeLast(2))
        assertNotNull(matchDrStudyForm(host, "login", signIn + captcha))

        for (extra in listOf(
            listOf(captcha.copy(explicitlyHidden = false)),
            listOf(captcha.copy(id = "any-other-id")),
            listOf(captcha.copy(name = "password")),
            listOf(captcha, captcha),
            listOf(captcha, hidden),
        )) {
            assertNull(matchDrStudyForm(host, "", signUp + extra))
        }
    }

    @Test
    fun `forms require the observed capacities and signup uses the normalized D and R policy`() {
        for (maxLength in listOf(null, 39L, 41L)) {
            assertNull(matchDrStudyForm(host, "login", signIn.dropLast(1) + signIn.last().copy(maxLength = maxLength)))
        }
        for (maxLength in listOf(null, 15L, 17L)) {
            assertNull(matchDrStudyForm(host, "", signUp.dropLast(1) + signUp.last().copy(maxLength = maxLength)))
        }
        val policy = drStudySignupPolicy
        assertEquals(8u, policy.minLen)
        assertEquals(16u, policy.maxLen)
        assertTrue(policy.requireLower && policy.requireDigit && policy.forbidWhitespace)
        assertFalse(policy.requireUpper || policy.requireSymbol)
        assertEquals("!@#\$%^&*", policy.allowedSymbols)
        assertTrue(policy.forbiddenSubstrings.isEmpty())
    }

    @Test
    fun `the Chrome matcher requires explicit unnamed signup and focus on a credential field`() {
        val focusedSignup = chromeSignup(focusedIndex = 2)
        val matched = checkNotNull(matchFocusedChromeStudyForm(focusedSignup))
        val credentialIds = matched.ids.zip(matched.recipe.fieldRoles).filter { it.second != FieldClassifier.Role.UNKNOWN }
        assertEquals(listOf(2, 3), credentialIds.map { it.first })
        assertNull(matchFocusedChromeStudyForm(focusedSignup.copy(attributes = emptyList())))
        val hidden = focusedSignup.children[4]
        val inconsistent = listOf(
            hidden.copy(enabled = false, visible = true),
            hidden.copy(attributes = hidden.attributes + ("visibility" to "visible")),
        )
        for (tail in inconsistent) {
            val changed = focusedSignup.children.toMutableList().also { it[4] = tail }
            assertNull(matchFocusedChromeStudyForm(focusedSignup.copy(children = changed)))
        }
        for (index in listOf(0, 1, 4, 5)) assertNull(matchFocusedChromeStudyForm(chromeSignup(focusedIndex = index)))
    }

    private fun verified(purpose: StudyFillPurpose, roles: List<FieldClassifier.Role>) =
        VerifiedChromeStudyRecipe(StudyDestination("https://www.dr.com.tr", purpose), roles)

    private fun chromeSignup(focusedIndex: Int) = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to ""),
        children = (signUp + listOf(hidden, captcha)).mapIndexed { index, field ->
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
                visible = !field.explicitlyHidden,
                enabled = field.eligible || field.explicitlyHidden,
                focused = index == focusedIndex,
            )
        },
    )
}
