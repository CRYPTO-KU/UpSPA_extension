package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkedInStudySignInTest {
    private val host = "www.linkedin.com"
    private val account = ChromeFormField("username", "session_key", "email", listOf("username", "webauthn"))
    private val password = ChromeFormField("password", "session_password", "password", listOf("current-password"))
    private val credentials = listOf(account, password)

    @Test fun `matches the exact first-party paired sign-in form`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://www.linkedin.com", StudyFillPurpose.SIGN_IN),
                listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
            ),
            matchLinkedInStudySignIn(host, "", credentials),
        )
    }

    @Test fun `requires the exact enrolled host and explicit empty form name`() {
        assertNull(matchLinkedInStudySignIn("linkedin.com", "", credentials))
        assertNull(matchLinkedInStudySignIn("$host:443", "", credentials))
        assertNull(matchLinkedInStudySignIn("$host.example", "", credentials))
        assertNull(matchLinkedInStudySignIn(host, null, credentials))
        assertNull(matchLinkedInStudySignIn(host, "login__form", credentials))
    }

    @Test fun `rejects staged inputs duplicate pairs and generated login selectors`() {
        assertNull(matchLinkedInStudySignIn(host, "", listOf(account)))
        assertNull(matchLinkedInStudySignIn(host, "", listOf(password)))
        assertNull(matchLinkedInStudySignIn(host, "", credentials + credentials))
        assertNull(matchLinkedInStudySignIn(host, "", credentials.reversed()))
        assertNull(matchLinkedInStudySignIn(host, "", listOf(account.copy(id = "_R_example_", name = "email"), password)))
        assertNull(matchLinkedInStudySignIn(host, "", listOf(account, password.copy(name = "password"))))
    }

    @Test fun `rejects hidden inactive and semantically different fields`() {
        val accountVariants = listOf(
            account.copy(type = "text"),
            account.copy(hints = listOf("email")),
            account.copy(hints = listOf("username")),
            account.copy(hints = listOf("username webauthn")),
            account.copy(hints = listOf("webauthn", "username")),
            account.copy(hints = listOf("webauthn")),
            account.copy(eligible = false),
        )
        for (variant in accountVariants) {
            assertNull(matchLinkedInStudySignIn(host, "", listOf(variant, password)))
        }

        val passwordVariants = listOf(
            password.copy(type = "text"),
            password.copy(hints = listOf("new-password")),
            password.copy(eligible = false),
            password.copy(explicitlyHidden = true),
            password.copy(platformType = View.AUTOFILL_TYPE_LIST),
            password.copy(maxLength = 100),
        )
        for (variant in passwordVariants) {
            assertNull(matchLinkedInStudySignIn(host, "", listOf(account, variant)))
        }
    }

    @Test fun `focused Chrome form distinguishes absence from empty and conflicting names`() {
        val form = ChromeStudyNode(
            host = host,
            scheme = "https",
            tag = "form",
            attributes = listOf("name" to ""),
            children = credentials.mapIndexed { index, field ->
                ChromeStudyNode(
                    host = host,
                    scheme = "https",
                    tag = "input",
                    id = index,
                    attributes = listOf(
                        "id" to checkNotNull(field.id),
                        "name" to checkNotNull(field.name),
                        "type" to checkNotNull(field.type),
                        "maxlength" to "-1",
                    ),
                    hints = field.hints,
                    autofillType = View.AUTOFILL_TYPE_TEXT,
                    focused = index == 1,
                )
            },
        )
        val matched = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals("", matched.formName)
        assertEquals(listOf(0, 1), matched.ids)
        assertNull(matchFocusedChromeStudyForm(form.copy(attributes = emptyList())))
        assertNull(matchFocusedChromeStudyForm(form.copy(attributes = listOf("name" to "", "name" to ""))))
    }
}
