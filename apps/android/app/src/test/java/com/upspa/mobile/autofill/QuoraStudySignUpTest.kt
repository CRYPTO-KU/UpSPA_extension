package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoraStudySignUpTest {
    private val signup = StudyDestination(QUORA_ORIGIN, StudyFillPurpose.SIGN_UP)
    private val code = ChromeFormField(
        "confirmation-code", "confirmationCode", "text", emptyList(), eligible = false, explicitlyHidden = true,
    )
    private val password = ChromeFormField("password", "password", "password", listOf("new-password"))

    @Test
    fun `only the signup password receives a value after verification`() {
        val recipe = checkNotNull(matchChromeStudyForm("www.quora.com", "", listOf(code, password)))
        assertEquals(signup, recipe.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_NEW), recipe.fieldRoles)
        assertTrue(signup.acceptsAccountIdentifier("test@example.test"))
        assertFalse(signup.acceptsAccountIdentifier("test-user"))
    }

    @Test
    fun `other hosts and active verification or sign-in forms are rejected`() {
        assertNull(matchChromeStudyForm("quora.com", "", listOf(code, password)))
        assertNull(matchChromeStudyForm("www.quora.com", null, listOf(code, password)))
        assertNull(matchChromeStudyForm("www.quora.com", "", listOf(code)))
        assertNull(matchChromeStudyForm("www.quora.com", "", listOf(code.copy(eligible = true), password)))
        assertNull(matchChromeStudyForm("www.quora.com", "", listOf(code.copy(explicitlyHidden = false), password)))
        assertNull(matchChromeStudyForm("www.quora.com", "", listOf(code, password.copy(hints = listOf("current-password")))))
    }

    @Test
    fun `the verified toolbar allows Quora signup and Spotify sign-in for their exact purposes`() {
        assertEquals(Role.PASSWORD_NEW, chromeToolbarPasswordRole(signup))
        assertEquals(Role.PASSWORD_CURRENT, chromeToolbarPasswordRole(StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.SIGN_IN)))
        assertNull(chromeToolbarPasswordRole(signup.copy(purpose = StudyFillPurpose.SIGN_IN)))
        assertNull(chromeToolbarPasswordRole(StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.SIGN_UP)))
        assertNull(chromeToolbarPasswordRole(StudyDestination(OVERLEAF_ORIGIN, StudyFillPurpose.SIGN_IN)))
    }

    @Test
    fun `focus on the hidden code cannot select the signup form`() {
        val form = ChromeStudyNode(
            host = "www.quora.com",
            scheme = "https",
            tag = "form",
            attributes = listOf("name" to ""),
            children = listOf(code, password).mapIndexed { index, field ->
                ChromeStudyNode(
                    host = "www.quora.com",
                    scheme = "https",
                    tag = "input",
                    attributes = listOf(
                        "id" to field.id.orEmpty(),
                        "name" to field.name.orEmpty(),
                        "type" to field.type.orEmpty(),
                        "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                    ),
                    hints = field.hints,
                    id = index,
                    autofillType = View.AUTOFILL_TYPE_TEXT,
                    focused = index == 1,
                    visible = !field.explicitlyHidden,
                )
            },
        )
        assertEquals(signup, matchFocusedChromeStudyForm(form)?.recipe?.destination)
        assertNull(matchFocusedChromeStudyForm(form.copy(children =
            form.children.mapIndexed { index, node -> node.copy(focused = index == 0) },
        )))
    }
}
