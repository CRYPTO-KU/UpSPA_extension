package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AsanaStudySignUpTest {
    private val signup = StudyDestination("https://app.asana.com", StudyFillPurpose.SIGN_UP)
    private val email = ChromeFormField(
        "email_input", "email_input", "email", emptyList(), eligible = false, explicitlyHidden = true,
    )
    private val name = ChromeFormField("name_input", "name", "text", emptyList())
    private val password = ChromeFormField("password_input", "p", "password", emptyList(), maxLength = 72)

    @Test
    fun `verified Asana registration fills only the new password for an email account`() {
        val recipe = checkNotNull(matchChromeStudyForm("app.asana.com", "dialog_form", listOf(email, name, password)))
        assertEquals(signup, recipe.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW), recipe.fieldRoles)
        assertTrue(signup.acceptsAccountIdentifier("test@example.test"))
        assertFalse(signup.acceptsAccountIdentifier("test-user"))
        assertEquals(Role.PASSWORD_NEW, chromeToolbarPasswordRole(signup))
        assertNull(chromeToolbarPasswordRole(signup.copy(purpose = StudyFillPurpose.SIGN_IN)))
    }

    @Test
    fun `rejects unknown hosts and changed Asana registration forms`() {
        val fields = listOf(email, name, password)
        assertNull(matchChromeStudyForm("asana.com", "dialog_form", fields))
        assertNull(matchChromeStudyForm("app.asana.com.example", "dialog_form", fields))
        assertNull(matchChromeStudyForm("app.asana.com", "loginEmailForm", fields))
        val mismatches = listOf(
            listOf(name, email, password),
            fields + password,
            listOf(email.copy(eligible = true, explicitlyHidden = false), name, password),
            listOf(email, name, password.copy(maxLength = 19)),
            listOf(email, name, password.copy(hints = listOf("current-password"))),
        )
        for (mismatch in mismatches) {
            assertNull(matchChromeStudyForm("app.asana.com", "dialog_form", mismatch))
        }
    }

    @Test
    fun `only the password can select the Asana registration form`() {
        val host = "app.asana.com"
        val form = ChromeStudyNode(
            host = host,
            scheme = "https",
            tag = "form",
            attributes = listOf("name" to "dialog_form"),
            children = listOf(email, name, password).mapIndexed { index, field ->
                ChromeStudyNode(
                    host = host,
                    scheme = "https",
                    tag = "input",
                    attributes = listOf(
                        "id" to checkNotNull(field.id),
                        "name" to checkNotNull(field.name),
                        "type" to checkNotNull(field.type),
                        "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                        "maxlength" to (field.maxLength?.toString() ?: "-1"),
                    ),
                    id = index,
                    autofillType = View.AUTOFILL_TYPE_TEXT,
                    focused = index == 2,
                    visible = !field.explicitlyHidden,
                )
            },
        )
        assertEquals(signup, matchFocusedChromeStudyForm(form)?.recipe?.destination)
        val nameFocused = listOf(form.children[0], form.children[1].copy(focused = true), form.children[2].copy(focused = false))
        assertNull(matchFocusedChromeStudyForm(form.copy(children = nameFocused)))
        val foreignPassword = form.children.take(2) + form.children[2].copy(host = "asana.com")
        assertNull(matchFocusedChromeStudyForm(form.copy(children = foreignPassword)))
    }
}
