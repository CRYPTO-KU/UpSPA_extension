package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InstagramStudySignUpTest {
    private val host = "www.instagram.com"
    private val fields = listOf(
        ChromeFormField("_r_8_", "_r_8_", "text", listOf("off")),
        ChromeFormField("_r_b_", "_r_b_", "password", listOf("off")),
        ChromeFormField("_r_11_", "_r_11_", "text", listOf("off")),
        ChromeFormField("_r_17_", "_r_17_", "search", listOf("off")),
        ChromeFormField("", "", "select-one", emptyList(), platformType = View.AUTOFILL_TYPE_LIST),
    )
    private val reloadedFields = listOf(
        ChromeFormField("_r_9_", "_r_9_", "text", listOf("off")),
        ChromeFormField("_r_c_", "_r_c_", "password", listOf("off")),
        ChromeFormField("_r_12_", "_r_12_", "text", listOf("off")),
        ChromeFormField("_r_18_", "_r_18_", "search", listOf("off")),
        fields.last(),
    )

    @Test
    fun `desktop signup binds one unnamed form and only targets email and new password`() {
        val chrome145 = fields.take(2) + reloadedFields.drop(2)
        for (profile in listOf(fields, reloadedFields, chrome145)) {
            for (focused in listOf(0, 1)) {
                val match = checkNotNull(matchFocusedChromeStudyForm(form(focused, profile)))
                assertEquals(host, match.hostname)
                assertEquals(StudyDestination("https://www.instagram.com", StudyFillPurpose.SIGN_UP), match.recipe.destination)
                val targets = match.ids.zip(match.recipe.fieldRoles).filter { it.second != Role.UNKNOWN }
                assertEquals(listOf(0 to Role.EMAIL, 1 to Role.PASSWORD_NEW), targets)
            }
            for (focused in 2..4) assertNull(matchFocusedChromeStudyForm(form(focused, profile)))
        }
        assertNull(matchChromeStudyForm(host, "", reloadedFields.take(2) + fields.drop(2)))
    }

    @Test
    fun `rejects aliases other forms and missing or reassigned signup controls`() {
        for (otherHost in listOf("instagram.com", "www.instagram.com:443", "www.facebook.com")) {
            assertNull(matchChromeStudyForm(otherHost, "", fields))
        }
        for (otherName in listOf(null, "signup", "login")) {
            assertNull(matchChromeStudyForm(host, otherName, fields))
        }
        val (email, password, fullName, username, language) = fields
        val mismatches = listOf(
            fields.dropLast(1),
            fields + username,
            listOf(fullName, password, email, username, language),
            listOf(email.copy(name = null), password, fullName, username, language),
            listOf(email, password.copy(hints = listOf("current-password")), fullName, username, language),
            listOf(email, password.copy(eligible = false, explicitlyHidden = true), fullName, username, language),
            listOf(email, reloadedFields[1], fullName, username, language),
            listOf(email, password, fullName, username.copy(id = "_r_123_", name = "_r_123_"), language),
            listOf(email, password, fullName, username, language.copy(platformType = View.AUTOFILL_TYPE_TEXT)),
        )
        for (mismatch in mismatches) assertNull(matchChromeStudyForm(host, "", mismatch))
    }

    @Test
    fun `signup requires capacity for the generated password`() {
        val limited = fields.mapIndexed { index, field -> if (index == 1) field.copy(maxLength = 19) else field }
        val sufficient = fields.mapIndexed { index, field -> if (index == 1) field.copy(maxLength = 20) else field }
        assertNull(matchChromeStudyForm(host, "", limited))
        assertNotNull(matchChromeStudyForm(host, "", sufficient))
    }

    private fun form(focused: Int, profile: List<ChromeFormField>) = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to ""),
        children = profile.mapIndexed { index, field ->
            ChromeStudyNode(
                host = host,
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                    "maxlength" to "-1",
                ),
                hints = field.hints,
                id = index,
                autofillType = field.platformType,
                focused = index == focused,
            )
        },
    )
}
