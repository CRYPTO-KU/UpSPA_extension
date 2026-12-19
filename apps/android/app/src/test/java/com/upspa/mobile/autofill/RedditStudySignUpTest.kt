package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RedditStudySignUpTest {
    private val host = "www.reddit.com"
    private val destination = StudyDestination("https://www.reddit.com", StudyFillPurpose.SIGN_UP)
    private val fields = listOf(
        ChromeFormField("", "email", "email", listOf("email"), eligible = false, explicitlyHidden = true),
        ChromeFormField(
            "", "code", "text", listOf("one-time-code"), maxLength = 6, eligible = false, explicitlyHidden = true,
        ),
        captcha("g-recaptcha-response-1"),
        ChromeFormField("", "username", "text", listOf("username"), maxLength = 20),
        ChromeFormField("", "password", "password", listOf("new-password")),
        captcha("g-recaptcha-response"),
        captcha("g-recaptcha-response-100000"),
    )

    @Test
    fun `matches only the post-verification signup shape at the verified host`() {
        assertEquals(destination, matchChromeStudyForm(host, "", fields)?.destination)
        assertNull(matchChromeStudyForm("old.reddit.com", "", fields))
        assertNull(matchChromeStudyForm(host, "signup", fields))
        assertNull(matchChromeStudyForm(host, null, fields))
        assertNull(matchChromeStudyForm(host, "", fields.take(3)))
        assertNull(matchChromeStudyForm(host, "", fields.reversed()))
    }

    @Test
    fun `never fills hidden email code or CAPTCHA fields`() {
        val form = checkNotNull(matchFocusedChromeStudyForm(tree(focusedIndex = 4)))
        assertEquals(
            listOf(3 to Role.USERNAME, 4 to Role.PASSWORD_NEW),
            form.ids.zip(form.recipe.fieldRoles).filter { it.second != Role.UNKNOWN },
        )
        for (index in listOf(0, 1, 2, 5, 6)) {
            assertNull(matchFocusedChromeStudyForm(tree(focusedIndex = index)))
            assertNull(matchChromeStudyForm(host, "", changedField(index, fields[index].copy(eligible = true))))
        }
    }

    @Test
    fun `rejects changes to the confirmed username and password fields`() {
        assertNull(matchChromeStudyForm(host, "", changedField(3, fields[3].copy(maxLength = 21))))
        assertNull(matchChromeStudyForm(host, "", changedField(4, fields[4].copy(hints = listOf("current-password")))))
        assertNull(matchChromeStudyForm(host, "", changedField(4, fields[4].copy(eligible = false))))
        assertNull(matchChromeStudyForm(host, "", changedField(2, captcha("g-recaptcha-response-2"))))
    }

    @Test
    fun `signup accepts Reddit usernames and keeps email usable for sign-in`() {
        assertTrue(destination.acceptsAccountIdentifier("User_42-test"))
        assertTrue(destination.acceptsAccountIdentifier("a".repeat(20)))
        for (invalid in listOf("", "ab", "a".repeat(21), "user@example.com", "user name", "user\n")) {
            assertFalse(destination.acceptsAccountIdentifier(invalid))
        }
        assertTrue(destination.copy(purpose = StudyFillPurpose.SIGN_IN).acceptsAccountIdentifier("user@example.com"))
    }

    private fun captcha(id: String) = ChromeFormField(
        id, "g-recaptcha-response", "textarea", emptyList(), eligible = false, explicitlyHidden = true,
    )

    private fun changedField(index: Int, field: ChromeFormField) =
        fields.toMutableList().apply { this[index] = field }

    private fun tree(focusedIndex: Int): ChromeStudyNode<Int> = ChromeStudyNode(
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
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                    "maxlength" to (field.maxLength?.toString() ?: "-1"),
                    "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                ),
                hints = field.hints,
                id = index,
                autofillType = View.AUTOFILL_TYPE_TEXT,
                focused = index == focusedIndex,
                visible = !field.explicitlyHidden,
            )
        },
    )
}
