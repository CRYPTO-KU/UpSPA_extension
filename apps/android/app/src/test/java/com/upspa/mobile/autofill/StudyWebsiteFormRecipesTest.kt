package com.upspa.mobile.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudyWebsiteFormRecipesTest {
    private val host = "www.overleaf.com"
    private val email = ChromeFormField("email", "email", "email", listOf("username"))
    private val current = ChromeFormField("password", "password", "password", listOf("current-password"))
    private val replacement = current.copy(hints = listOf("new-password"))

    @Test fun `matches the public Overleaf password forms with their separate purposes`() {
        val login = matchChromeStudyForm(host, "loginForm", listOf(email, current))
        val signup = matchChromeStudyForm(host, "registerForm", listOf(email, replacement))

        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://www.overleaf.com", StudyFillPurpose.SIGN_IN),
                listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.PASSWORD_CURRENT),
            ),
            login,
        )
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://www.overleaf.com", StudyFillPurpose.SIGN_UP),
                listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.PASSWORD_NEW),
            ),
            signup,
        )
    }

    @Test fun `rejects origin aliases and nonhost input`() {
        for (other in listOf("overleaf.com", "evil.overleaf.com", "$host:443", "$host:8443", "$host.")) {
            assertNull(matchChromeStudyForm(other, "loginForm", listOf(email, current)))
        }
    }

    @Test fun `requires the named form and corresponding password role`() {
        assertNull(matchChromeStudyForm(host, null, listOf(email, current)))
        assertNull(matchChromeStudyForm(host, "contactForm", listOf(email, current)))
        assertNull(matchChromeStudyForm(host, "loginForm", listOf(email, replacement)))
        assertNull(matchChromeStudyForm(host, "registerForm", listOf(email, current)))
    }

    @Test fun `fails closed on incomplete reordered extra or duplicate fields`() {
        val contact = ChromeFormField("contact-us-email-1", "email", "email", listOf("email"))
        val otherShapes = listOf(
            listOf(current),
            listOf(current, email),
            listOf(email, current, contact),
            listOf(email, email, current),
            listOf(email, current, current),
            listOf(contact, current),
        )
        for (fields in otherShapes) {
            assertNull(matchChromeStudyForm(host, "loginForm", fields))
        }
    }

    @Test fun `requires each exact identifier input type and autocomplete token`() {
        val lookalikes = listOf(
            current.copy(id = null),
            current.copy(name = null),
            current.copy(type = "text"),
            current.copy(hints = emptyList()),
            current.copy(hints = listOf("password")),
            current.copy(hints = listOf("current-password", "current-password")),
            current.copy(hints = listOf("current-password", "new-password")),
        )
        for (field in lookalikes) {
            assertNull(matchChromeStudyForm(host, "loginForm", listOf(email, field)))
        }
    }
}
