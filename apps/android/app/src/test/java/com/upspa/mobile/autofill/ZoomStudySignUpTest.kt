package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomStudySignUpTest {
    private val firstName = ChromeFormField("firstName", "firstName", "text", listOf("off"), maxLength = 64)
    private val lastName = ChromeFormField("lastName", "lastName", "text", listOf("off"), maxLength = 63)
    private val emailHelper = ChromeFormField(
        "", "username", "text", listOf("username"), eligible = false, revealedAfterSnapshot = true,
    )
    private val newPassword = ChromeFormField("", "password", "password", listOf("new-password"), maxLength = 99)
    private val fields = listOf(firstName, lastName, emailHelper, newPassword)

    @Test
    fun `full Zoom activation form fills only the new password`() {
        val match = checkNotNull(matchFocusedChromeStudyForm(form()))

        assertEquals(StudyDestination(ZOOM_ORIGIN, StudyFillPurpose.SIGN_UP), match.recipe.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW), match.recipe.fieldRoles)
        assertEquals(listOf(0, 1, 2, 3), match.ids)
        assertNull(match.stagedIdentifierId)
        assertEquals(2, match.signupIdentifierId)
        assertEquals(3, match.requiredFocusedFieldId)
    }

    @Test
    fun `the reported signup email is matched exactly when present`() {
        val destination = StudyDestination(ZOOM_ORIGIN, StudyFillPurpose.SIGN_UP)
        val account = "study+zoom@example.test"
        val chrome = ChromeStudyIdentity("zoom.us", "password-form", 158, signupAccountId = account)

        assertTrue(destination.acceptsAccountIdentifier(account))
        assertFalse(destination.acceptsAccountIdentifier("study|zoom@example.test"))
        assertFalse(destination.acceptsAccountIdentifier("${"a".repeat(320)}@example.test"))
        assertFalse(destination.acceptsAccountIdentifier(""))
        assertTrue(chrome.matchesSignupAccount(account))
        assertFalse(chrome.matchesSignupAccount("different@example.test"))
        assertFalse(chrome.matchesSignupAccount("Study+zoom@example.test"))
        assertTrue(chrome.copy(signupAccountId = null).matchesSignupAccount(account))
    }

    @Test
    fun `binds the signup landmarks alongside the focused password`() {
        val original = form()
        val matched = checkNotNull(matchFocusedChromeStudyForm(original))
        val replaced = checkNotNull(matchFocusedChromeStudyForm(original.copy(children =
            original.children.map { if (it.id == 0) it.copy(id = 4) else it },
        )))

        assertEquals(matched.requiredFocusedFieldId, replaced.requiredFocusedFieldId)
        assertEquals(listOf(0, 1, 2, 3), matched.boundFieldIds)
        assertEquals(listOf(4, 1, 2, 3), replaced.boundFieldIds)
    }

    @Test
    fun `bare password form and changed signup landmarks fail closed`() {
        assertNull(matchZoomStudySignUp("zoom.us", "", listOf(newPassword)))
        assertNull(matchZoomStudySignUp("zoom.us", "", fields))
        assertNull(matchZoomStudySignUp("www.zoom.us", "password-form", fields))
        assertNull(matchZoomStudySignUp("zoom.us", "password-form", fields - emailHelper))
        assertNull(matchZoomStudySignUp("zoom.us", "password-form", fields.reversed()))
        assertNull(matchZoomStudySignUp("zoom.us", "password-form", fields + newPassword))
        assertNull(matchZoomStudySignUp("zoom.us", "password-form", listOf(
            firstName.copy(id = "displayName"), lastName, emailHelper, newPassword,
        )))
        assertNull(matchZoomStudySignUp("zoom.us", "password-form", listOf(
            firstName, lastName, emailHelper.copy(eligible = true, revealedAfterSnapshot = false), newPassword,
        )))
        assertNull(matchZoomStudySignUp("zoom.us", "password-form", listOf(
            firstName, lastName, emailHelper, newPassword.copy(hints = listOf("current-password")),
        )))
    }

    @Test
    fun `requires focus on a visible password with consistent HTTPS evidence`() {
        val candidate = form()
        val (first, last, helper, password) = candidate.children
        assertNull(matchFocusedChromeStudyForm(form(focusedIndex = 0)))
        assertNull(matchFocusedChromeStudyForm(form(focusedIndex = 2)))
        assertNull(matchFocusedChromeStudyForm(candidate.copy(children = listOf(
            first, last, helper, password.copy(visible = false),
        ))))
        assertNull(matchFocusedChromeStudyForm(candidate.copy(children = listOf(
            first, last, helper, password.copy(host = "example.test"),
        ))))
        assertNull(matchFocusedChromeStudyForm(candidate.copy(children = listOf(
            first, last, helper, password.copy(scheme = "http"),
        ))))
    }

    private fun form(focusedIndex: Int = 3) = ChromeStudyNode(
        host = "zoom.us",
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to "password-form"),
        children = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = "zoom.us",
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                    "visibility" to if (index == 2) "invisible" else "visible",
                    "maxlength" to (field.maxLength ?: -1L).toString(),
                ),
                id = index,
                hints = field.hints,
                autofillType = View.AUTOFILL_TYPE_TEXT,
                focused = index == focusedIndex,
            )
        },
    )
}
