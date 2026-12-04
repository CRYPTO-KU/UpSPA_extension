package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EbayStudySignUpTest {
    private val host = "signup.ebay.com"
    private val formName = "create-personal-account-with-email"
    private val firstName = ChromeFormField("firstname", "firstname", "text", listOf("given-name"), maxLength = 63)
    private val lastName = ChromeFormField("lastname", "lastname", "text", listOf("family-name"), maxLength = 63)
    private val email = ChromeFormField("Email", "Email", "text", listOf("email"), maxLength = 64)
    private val suggestion = ChromeFormField(
        "suggestion", "suggestion", "text", emptyList(), eligible = false, explicitlyHidden = true,
    )
    private val password = ChromeFormField("password", "password", "password", listOf("new-password"), maxLength = 64)
    private val fields = listOf(firstName, lastName, email, suggestion, password)

    @Test
    fun `signup host binds Chrome identity while sign-in origin selects the enrolled account`() {
        for (focus in listOf(2, 4)) {
            val match = checkNotNull(matchFocusedChromeStudyForm(chromeForm(focus)))
            assertEquals("signup.ebay.com", match.hostname)
            assertEquals(formName, match.formName)
            assertEquals(StudyDestination("https://signin.ebay.com", StudyFillPurpose.SIGN_UP), match.recipe.destination)
            val fillable = match.ids.zip(match.recipe.fieldRoles).filter { it.second != Role.UNKNOWN }
            assertEquals(listOf(2 to Role.EMAIL, 4 to Role.PASSWORD_NEW), fillable)
        }
        assertEquals(64, EBAY_SIGNUP_EMAIL_MAX_LENGTH)
    }

    @Test
    fun `an unapproved host or unsupported form cannot reuse the account origin`() {
        for (other in listOf("signin.ebay.com", "www.ebay.com", "reg.ebay.com", "$host:443", "$host.example")) {
            assertNull(matchChromeStudyForm(other, formName, fields))
        }
        for (otherName in listOf(null, "", "signin-form", "create-business-account")) {
            assertNull(matchChromeStudyForm(host, otherName, fields))
        }
        assertNull(matchFocusedChromeStudyForm(chromeForm(4).copy(scheme = "http")))
        val form = chromeForm(4)
        assertNull(matchFocusedChromeStudyForm(form.copy(children = form.children.map { it.copy(host = "signin.ebay.com") })))
    }

    @Test
    fun `requires exact ordered fields hints and length limits`() {
        assertNull(matchChromeStudyForm(host, formName, fields.reversed()))
        assertNull(matchChromeStudyForm(host, formName, fields.drop(1)))
        assertNull(matchChromeStudyForm(host, formName, fields + email))
        for ((index, field) in fields.withIndex()) {
            assertNull(matchChromeStudyForm(host, formName, fields.replacing(index, field.copy(maxLength = 50))))
            assertNull(matchChromeStudyForm(host, formName, fields.replacing(index, field.copy(hints = listOf("username")))))
        }
        assertNull(matchChromeStudyForm(host, formName, fields.replacing(2, email.copy(name = "email"))))
        assertNull(matchChromeStudyForm(host, formName, fields.replacing(4, password.copy(platformType = View.AUTOFILL_TYPE_LIST))))
    }

    @Test
    fun `suggestion must stay hidden and no ancillary control may trigger signup`() {
        val visibleSuggestion = suggestion.copy(eligible = true, explicitlyHidden = false)
        assertNull(matchChromeStudyForm(host, formName, fields.replacing(3, visibleSuggestion)))
        assertNull(matchChromeStudyForm(host, formName, fields.replacing(3, suggestion.copy(explicitlyHidden = false))))
        for (focus in listOf(0, 1, 3)) assertNull(matchFocusedChromeStudyForm(chromeForm(focus)))
    }

    private fun chromeForm(focusedIndex: Int) = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to formName),
        children = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = host,
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                    "maxlength" to (field.maxLength?.toString() ?: "-1"),
                    "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                ),
                hints = field.hints,
                id = index,
                autofillType = View.AUTOFILL_TYPE_TEXT,
                visible = !field.explicitlyHidden,
                focused = index == focusedIndex,
            )
        },
    )

    private fun List<ChromeFormField>.replacing(index: Int, field: ChromeFormField): List<ChromeFormField> =
        toMutableList().also { it[index] = field }
}
