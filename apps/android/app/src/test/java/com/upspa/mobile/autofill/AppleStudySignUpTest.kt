package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppleStudySignUpTest {
    @Test
    fun `exact publisher form authorizes the password and confirmation fields`() {
        val recipe = checkNotNull(matchAppleStudySignUp(APPLE_SIGNUP_FORM_HOST, "", fieldHosts, fields))
        assertEquals(StudyDestination(APPLE_ACCOUNT_ORIGIN, StudyFillPurpose.SIGN_UP), recipe.destination)
        assertEquals(listOf(
            Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN,
            Role.UNKNOWN, Role.PASSWORD_NEW, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN,
        ), recipe.fieldRoles)
    }

    @Test
    fun `mixed signup binding preserves the ordered field hosts and focused password id`() {
        for (passwordIndex in listOf(7, 8)) {
            val matched = checkNotNull(matchFocusedChromeStudyForm(root(passwordIndex)))
            val binding = checkNotNull(matched.mixedSignup)
            assertEquals(APPLE_SIGNUP_FORM_HOST, matched.hostname)
            assertEquals(fields.indices.map { "apple-$it" }, matched.ids)
            assertEquals(fieldHosts, binding.fieldHosts)
            assertEquals(APPLE_SIGNUP_FIELD_HOST, binding.recipientHost)
            assertEquals("apple-$passwordIndex", binding.focusedFieldId)
        }
        for (otherIndex in fields.indices - setOf(7, 8)) {
            assertNull(matchFocusedChromeStudyForm(root(otherIndex)))
        }
    }

    @Test
    fun `the signup requires the exact form host and the separately explicit field host for every field`() {
        assertNull(matchAppleStudySignUp(APPLE_SIGNUP_FIELD_HOST, "", fieldHosts, fields))
        assertNull(matchAppleStudySignUp("account.apple.com.example.invalid", "", fieldHosts, fields))
        assertNull(matchAppleStudySignUp(APPLE_SIGNUP_FORM_HOST, null, fieldHosts, fields))
        assertNull(matchAppleStudySignUp(APPLE_SIGNUP_FORM_HOST, "create", fieldHosts, fields))
        assertNull(matchAppleStudySignUp(APPLE_SIGNUP_FORM_HOST, "login", fieldHosts, fields))
        assertNull(matchAppleStudySignUp(APPLE_SIGNUP_FORM_HOST, "", fieldHosts.dropLast(1), fields))
        for (different in listOf(null, "", APPLE_SIGNUP_FORM_HOST, "idmsa.apple.com", "appleid.apple.com:443")) {
            for (index in fields.indices) {
                val alternate = fieldHosts.mapIndexed { i, host -> if (i == index) different else host }
                assertNull(matchAppleStudySignUp(APPLE_SIGNUP_FORM_HOST, "", alternate, fields))
            }
        }
    }

    @Test
    fun `reordered or changed controls cannot qualify a mixed-origin signup response`() {
        val unsupported = listOf(
            fields.reversed(),
            fields.updated(3, fields[3].copy(name = "birthday")),
            fields.updated(4, fields[4].copy(id = fields[3].id, name = fields[3].name)),
            fields.updated(6, fields[6].copy(id = "appleId")),
            fields.updated(6, fields[6].copy(eligible = false)),
            fields.updated(7, fields[7].copy(hints = listOf("current-password"))),
            fields.updated(8, fields[8].copy(maxLength = 19)),
            fields.updated(9, fields[9].copy(platformType = View.AUTOFILL_TYPE_TEXT)),
            fields.updated(11, fields[11].copy(name = "unrecognized")),
        )
        unsupported.forEach {
            assertNull(matchAppleStudySignUp(APPLE_SIGNUP_FORM_HOST, "", fieldHosts, it))
        }
    }

    private val fields = listOf(
        control(0, "firstName", "text"),
        control(1, "lastName", "text"),
        control(2, "countrySelect", "select-one"),
        control(3, null, "select-one"),
        control(4, null, "select-one"),
        control(5, null, "select-one"),
        control(6, "appleId", "email"),
        control(7, "password", "password", listOf("new-password")),
        control(8, "confirmPassword", "password"),
        control(9, "phoneCode", "select-one"),
        control(10, "phoneNumber", "tel", listOf("tel")),
        control(11, "captcha", "text"),
    )
    private val fieldHosts = List(fields.size) { APPLE_SIGNUP_FIELD_HOST }

    private fun root(focusedIndex: Int) = ChromeStudyNode(children = listOf(ChromeStudyNode(
        host = APPLE_SIGNUP_FORM_HOST,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to ""),
        children = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = APPLE_SIGNUP_FIELD_HOST,
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to checkNotNull(field.id),
                    "name" to checkNotNull(field.name),
                    "type" to checkNotNull(field.type),
                    "visibility" to "visible",
                ),
                hints = field.hints,
                id = "apple-$index",
                autofillType = field.platformType,
                focused = index == focusedIndex,
            )
        },
    )))

    private fun control(index: Int, name: String?, type: String, hints: List<String> = emptyList()): ChromeFormField {
        val dropdown = type == "select-one"
        val id = "form-${if (dropdown) "dropdown" else "textbox"}-1796000000000-$index"
        val platformType = if (dropdown) View.AUTOFILL_TYPE_LIST else View.AUTOFILL_TYPE_TEXT
        return ChromeFormField(id, name ?: id, type, hints, platformType = platformType)
    }

    private fun <T> List<T>.updated(index: Int, value: T): List<T> =
        mapIndexed { i, old -> if (i == index) value else old }
}
