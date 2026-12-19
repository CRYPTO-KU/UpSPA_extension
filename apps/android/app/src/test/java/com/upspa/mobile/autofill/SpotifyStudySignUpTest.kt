package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyStudySignUpTest {
    private val host = "www.spotify.com"
    private val email = ChromeFormField(
        "username", "username", "email", listOf("username"), eligible = false, explicitlyHidden = true,
    )
    private val password = ChromeFormField("new-password", "new-password", "password", listOf("new-password"))
    private val fields = listOf(email, password)

    @Test
    fun `the signup form fills the new password for the Spotify signin origin`() {
        val match = checkNotNull(matchChromeStudyForm(host, "", fields))
        assertEquals(StudyDestination("https://accounts.spotify.com", StudyFillPurpose.SIGN_UP), match.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_NEW), match.fieldRoles)
        assertNull(match.stagedIdentifierIndex)
    }

    @Test
    fun `the signup requires an exact host and ordered password stage`() {
        for (otherHost in listOf("accounts.spotify.com", "spotify.com", "$host.example.invalid", "$host:443")) {
            assertNull(matchChromeStudyForm(otherHost, "", fields))
        }
        for (otherFields in listOf(
            fields.reversed(),
            listOf(email),
            listOf(password),
            listOf(email.copy(eligible = true, explicitlyHidden = false), password),
            listOf(email, password.copy(hints = listOf("current-password"))),
            listOf(email, password.copy(maxLength = 19)),
        )) {
            assertNull(matchSpotifyStudySignUp(host, "", otherFields))
        }
        assertNull(matchSpotifyStudySignUp(host, null, fields))
        assertNull(matchSpotifyStudySignUp(host, "signup", fields))
    }

    @Test
    fun `only the visible new password creates a focused signup request`() {
        val form = ChromeStudyNode(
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
                        "id" to checkNotNull(field.id),
                        "name" to checkNotNull(field.name),
                        "type" to checkNotNull(field.type),
                        "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                        "maxlength" to "-1",
                    ),
                    hints = field.hints,
                    id = index,
                    autofillType = field.platformType,
                    focused = index == 1,
                    visible = !field.explicitlyHidden,
                )
            },
        )
        val (hiddenIdentifier, newPassword) = form.children
        val match = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_NEW), match.recipe.fieldRoles)
        assertNull(matchFocusedChromeStudyForm(form.copy(children = listOf(
            hiddenIdentifier.copy(focused = true), newPassword.copy(focused = false),
        ))))
        assertNull(matchFocusedChromeStudyForm(form.copy(children = listOf(
            hiddenIdentifier.copy(host = "accounts.spotify.com"), newPassword,
        ))))
    }
}
