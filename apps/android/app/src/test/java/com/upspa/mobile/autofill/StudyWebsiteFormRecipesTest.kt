package com.upspa.mobile.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudyWebsiteFormRecipesTest {
    private val host = "www.overleaf.com"
    private val email = ChromeFormField("email", "email", "email", listOf("username"))
    private val current = ChromeFormField("password", "password", "password", listOf("current-password"))
    private val replacement = current.copy(hints = listOf("new-password"))
    private val discordLogin = listOf(
        ChromeFormField("uid_13", "email", "text", listOf("username", "webauthn"), maxLength = 999),
        ChromeFormField("uid_15", "password", "password", listOf("current-password")),
    )
    private val discordSignup = listOf(
        ChromeFormField("uid_12", "email", "email", listOf("username")),
        ChromeFormField("uid_13", "global_name", "text", listOf("off"), maxLength = 32),
        ChromeFormField("uid_14", "username", "text", listOf("off")),
        ChromeFormField("uid_15", "password", "password", listOf("new-password")),
    )

    @Test fun `matches Discord login and limits signup to email and password`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://discord.com", StudyFillPurpose.SIGN_IN),
                listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
            ),
            matchChromeStudyForm("discord.com", "", discordLogin),
        )
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://discord.com", StudyFillPurpose.SIGN_UP),
                listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.UNKNOWN, FieldClassifier.Role.UNKNOWN,
                    FieldClassifier.Role.PASSWORD_NEW),
            ),
            matchChromeStudyForm("discord.com", "", discordSignup),
        )
    }

    @Test fun `matches a fresh Discord login with different generated field IDs`() {
        val fresh = listOf(discordLogin[0].copy(id = "uid_10"), discordLogin[1].copy(id = "uid_12"))
        assertEquals(
            matchChromeStudyForm("discord.com", "", discordLogin),
            matchChromeStudyForm("discord.com", "", fresh),
        )
    }

    @Test fun `rejects Discord lookalikes and changed form shapes`() {
        for (fields in listOf(discordLogin, discordSignup)) {
            assertNull(matchChromeStudyForm("www.discord.com", "", fields))
            assertNull(matchChromeStudyForm("discord.com:8443", "", fields))
            assertNull(matchChromeStudyForm("discord.com", null, fields))
            assertNull(matchChromeStudyForm("discord.com", "", fields.reversed()))
            assertNull(matchChromeStudyForm("discord.com", "", fields + email))
            val otherPasswords = listOf(
                fields.last().copy(id = "lookalike_password"),
                fields.last().copy(id = fields.first().id),
                fields.last().copy(maxLength = 19),
                fields.last().copy(eligible = false),
                fields.last().copy(hints = emptyList()),
            )
            for (password in otherPasswords) {
                assertNull(matchChromeStudyForm("discord.com", "", fields.dropLast(1) + password))
            }
        }
    }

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
