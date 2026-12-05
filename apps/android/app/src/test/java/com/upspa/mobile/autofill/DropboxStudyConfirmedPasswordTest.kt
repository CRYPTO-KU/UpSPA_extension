package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DropboxStudyConfirmedPasswordTest {
    @Test
    fun `Dropbox only binds the password on its observed separate sign-in form`() {
        val match = checkNotNull(matchFocusedChromeStudyForm(form()))

        assertEquals(StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD), match.recipe.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT), match.recipe.fieldRoles)
        assertEquals("hidden-email", match.stagedIdentifierId)
        assertEquals(listOf("hidden-email", "password"), match.ids)
    }

    @Test
    fun `Dropbox password confirmation rejects a changed origin or form`() {
        assertNull(matchFocusedChromeStudyForm(form("dropbox.com")))
        assertNull(matchFocusedChromeStudyForm(form("www.dropbox.com.example.invalid")))
        assertNull(matchFocusedChromeStudyForm(form().copy(attributes = listOf("name" to "registration"))))
        assertNull(matchFocusedChromeStudyForm(form().copy(children = listOf(password))))
        assertNull(matchFocusedChromeStudyForm(form().copy(children = listOf(email, password.copy(id = email.id)))))
    }

    @Test
    fun `Dropbox password confirmation requires the hidden helper and a visible focused current password`() {
        val shortPassword = password.copy(attributes = password.attributes + ("maxlength" to "19"))
        val rejectedInputs = listOf(
            listOf(email.copy(visible = true), password),
            listOf(email.copy(focused = true), password.copy(focused = false)),
            listOf(email, password.copy(visible = false)),
            listOf(email, password.copy(hints = listOf("new-password"))),
            listOf(email, shortPassword),
        )
        rejectedInputs.forEach { inputs -> assertNull(matchFocusedChromeStudyForm(form().copy(children = inputs))) }
    }

    private fun form(host: String = "www.dropbox.com") = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to ""),
        children = listOf(email.copy(host = host), password.copy(host = host)),
    )

    private val email = ChromeStudyNode(
        host = "www.dropbox.com",
        scheme = "https",
        tag = "input",
        attributes = listOf("id" to "credential-autofill-hint", "name" to "autofill-email", "type" to "text"),
        hints = listOf("username"),
        id = "hidden-email",
        autofillType = View.AUTOFILL_TYPE_TEXT,
        visible = false,
    )

    private val password = ChromeStudyNode(
        host = "www.dropbox.com",
        scheme = "https",
        tag = "input",
        attributes = listOf("id" to "login_password14", "name" to "login_password", "type" to "password"),
        hints = listOf("current-password"),
        id = "password",
        autofillType = View.AUTOFILL_TYPE_TEXT,
        focused = true,
    )
}
