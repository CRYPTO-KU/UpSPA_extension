package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DropboxStudySignUpTest {
    @Test
    fun `the qualified registration stage authorizes only email and new password`() {
        val form = signUpForm()
        val match = checkNotNull(matchFocusedChromeStudyForm(wrap(form)))
        assertEquals(StudyDestination("https://www.dropbox.com", StudyFillPurpose.SIGN_UP), match.recipe.destination)
        assertEquals(listOf("email", "fname", "lname", "password"), match.ids)
        assertEquals(listOf(Role.EMAIL, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW), match.recipe.fieldRoles)

        val differentIds = form.children.map { input ->
            val attributes = input.attributes.map { (key, value) ->
                key to if (key == "id") "${input.id}07389519260351491" else value
            }
            input.copy(attributes = attributes)
        }
        assertNotNull(matchFocusedChromeStudyForm(wrap(form.copy(children = differentIds))))
    }

    @Test
    fun `the password offer requires the exact host and full signup field shape`() {
        val form = signUpForm()
        val fields = form.children
        val otherHost = "www.dropbox.com.example.invalid"
        val password = fields.last()
        val rejected = listOf(
            form.copy(host = otherHost, children = fields.map { it.copy(host = otherHost) }),
            form.copy(attributes = listOf("name" to "login")),
            form.copy(children = fields.dropLast(1) + password.copy(hints = listOf("current-password"))),
            form.copy(children = fields.dropLast(1) + input("password", "password", "new-password", "other123")),
            form.copy(children = fields + input("extra", "text", "off", "extra123")),
            form.copy(children = fields.map { it.copy(focused = it.id == "fname") }),
            form.copy(children = fields.reversed()),
        )
        rejected.forEach { assertNull(matchFocusedChromeStudyForm(wrap(it))) }
    }

    @Test
    fun `the shared initial sign-in and registration stage remains unsupported`() {
        val initial = listOf(
            ChromeFormField("susi_email7119393072877017", "susi_email", "email", listOf("username", "webauthn")),
            ChromeFormField(
                "credential-autofill-hint", "autofill-password", "password", emptyList(),
                eligible = false, explicitlyHidden = true,
            ),
        )
        assertNull(matchChromeStudyForm("www.dropbox.com", "", initial))
    }

    private fun signUpForm() = ChromeStudyNode(
        host = "www.dropbox.com",
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to ""),
        children = listOf(
            input("email", "email", "username", "email9878410257435909"),
            input("fname", "text", "given-name", "fname7679807925783586"),
            input("lname", "text", "family-name", "lname15361273612399695"),
            input("password", "password", "new-password", "password2528999668629357"),
        ),
    )

    private fun wrap(form: ChromeStudyNode<String>) = ChromeStudyNode(children = listOf(form))

    private fun input(name: String, type: String, hint: String, htmlId: String) = ChromeStudyNode(
        host = "www.dropbox.com",
        scheme = "https",
        tag = "input",
        attributes = listOf(
            "id" to htmlId, "name" to name, "type" to type, "visibility" to "visible", "maxlength" to "-1",
        ),
        hints = listOf(hint),
        id = name,
        focused = type == "password",
        autofillType = View.AUTOFILL_TYPE_TEXT,
    )
}
