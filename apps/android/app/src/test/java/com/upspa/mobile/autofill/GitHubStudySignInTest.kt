package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubStudySignInTest {
    private val host = "github.com"
    private val login = ChromeFormField("login_field", "login", "text", listOf("username"))
    private val password = ChromeFormField("password", "password", "password", listOf("current-password"))
    private val hidden = ChromeFormField(
        "", "required_field_1a2b", "text", emptyList(), eligible = false, explicitlyHidden = true,
    )

    @Test fun `matches only the two credential roles regardless of whether Chrome includes the hidden input`() {
        val destination = StudyDestination("https://github.com", StudyFillPurpose.SIGN_IN)
        val roles = listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT)
        assertEquals(VerifiedChromeStudyRecipe(destination, roles), matchGitHubStudySignIn(host, "", listOf(login, password)))
        val inputs = listOf(login, password, hidden)
        assertEquals(
            VerifiedChromeStudyRecipe(destination, roles + FieldClassifier.Role.UNKNOWN),
            matchGitHubStudySignIn(host, "", inputs),
        )
        assertEquals(
            VerifiedChromeStudyRecipe(destination, roles + FieldClassifier.Role.UNKNOWN),
            matchGitHubStudySignIn(host, "", listOf(login, password, hidden.copy(name = "required_field_031d"))),
        )
    }

    @Test fun `matches only the exact host and explicitly empty form name`() {
        val inputs = listOf(login, password)
        assertNull(matchGitHubStudySignIn("www.github.com", "", inputs))
        assertNull(matchGitHubStudySignIn("github.com:443", "", inputs))
        assertNull(matchGitHubStudySignIn(host, null, inputs))
        assertNull(matchGitHubStudySignIn(host, "session", inputs))
        assertNull(matchGitHubStudySignIn(host, " ", inputs))
    }

    @Test fun `rejects changed credential metadata and unexpected field positions`() {
        val mismatches = listOf(
            listOf(password, login),
            listOf(login.copy(hints = emptyList()), password),
            listOf(login, password.copy(hints = listOf("new-password"))),
            listOf(login.copy(eligible = false), password),
            listOf(login, password.copy(explicitlyHidden = true)),
            listOf(login.copy(id = "username"), password),
            listOf(login, password.copy(maxLength = 10)),
            listOf(login, hidden, password),
            listOf(login, password, hidden, hidden),
        )
        for (fields in mismatches) assertNull(matchGitHubStudySignIn(host, "", fields))
    }

    @Test fun `requires explicit invisibility and the closed ancillary field pattern`() {
        val mismatches = listOf(
            hidden.copy(eligible = true),
            hidden.copy(explicitlyHidden = false),
            hidden.copy(id = null),
            hidden.copy(id = "other"),
            hidden.copy(name = null),
            hidden.copy(name = "REQUIRED_FIELD_1a2b"),
            hidden.copy(name = "required_field_1A2B"),
            hidden.copy(name = "required_field_1a2b0"),
            hidden.copy(name = "required_field_1a2g"),
            hidden.copy(type = "password"),
            hidden.copy(platformType = View.AUTOFILL_TYPE_LIST),
            hidden.copy(hints = listOf("one-time-code")),
            hidden.copy(maxLength = 4),
        )
        for (field in mismatches) assertNull(matchGitHubStudySignIn(host, "", listOf(login, password, field)))
    }
}
