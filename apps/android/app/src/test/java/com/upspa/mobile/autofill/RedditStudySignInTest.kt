package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RedditStudySignInTest {
    private val host = "www.reddit.com"
    private val username = ChromeFormField("", "username", "text", listOf("username", "webauthn"))
    private val password = ChromeFormField("", "password", "password", listOf("current-password"))
    private val appCode = ChromeFormField(
        "", "appOtp", "tel", listOf("one-time-code"), maxLength = 6, eligible = false, explicitlyHidden = true,
    )
    private val backupCode = ChromeFormField(
        "", "backupOtp", "text", listOf("one-time-code"), eligible = false, explicitlyHidden = true,
    )
    private val captcha = ChromeFormField(
        "g-recaptcha-response-100000", "g-recaptcha-response", "textarea", emptyList(),
        eligible = false, explicitlyHidden = true,
    )
    private val fields = listOf(username, password, appCode, backupCode, captcha)

    @Test
    fun `matches the observed unnamed Reddit password form through the catalog`() {
        val recipe = VerifiedChromeStudyRecipe(
            StudyDestination("https://www.reddit.com", StudyFillPurpose.SIGN_IN),
            listOf(Role.USERNAME, Role.PASSWORD_CURRENT, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN),
        )
        assertEquals(recipe, matchChromeStudyForm(host, "", fields))
    }

    @Test
    fun `requires exact host and explicit empty form name`() {
        for (wrongHost in listOf("reddit.com", "old.reddit.com", "$host:443", "$host.example")) {
            assertNull(matchChromeStudyForm(wrongHost, "", fields))
        }
        for (wrongName in listOf(null, " ", "login", "register")) {
            assertNull(matchChromeStudyForm(host, wrongName, fields))
        }
    }

    @Test
    fun `rejects signup and changes to the ordered credential fields`() {
        val variants = listOf(
            listOf(username),
            listOf(password, username, appCode, backupCode, captcha),
            listOf(username.copy(id = null), password, appCode, backupCode, captcha),
            listOf(username.copy(hints = listOf("username webauthn")), password, appCode, backupCode, captcha),
            listOf(username.copy(hints = listOf("username")), password, appCode, backupCode, captcha),
            listOf(username, password.copy(hints = listOf("new-password")), appCode, backupCode, captcha),
            listOf(username, password.copy(eligible = false, explicitlyHidden = true), appCode, backupCode, captcha),
        )
        for (variant in variants) assertNull(matchChromeStudyForm(host, "", variant))
    }

    @Test
    fun `requires all three exact verification controls to remain hidden and ineligible`() {
        for (index in 2..4) {
            assertNull(matchChromeStudyForm(host, "", fields.filterIndexed { i, _ -> i != index }))
            assertNull(matchChromeStudyForm(host, "", fields.replacing(index, fields[index].copy(eligible = true))))
            assertNull(matchChromeStudyForm(host, "", fields.replacing(index, fields[index].copy(explicitlyHidden = false))))
        }
        assertNull(matchChromeStudyForm(host, "", fields.replacing(2, appCode.copy(maxLength = 8))))
        assertNull(matchChromeStudyForm(host, "", fields.replacing(3, backupCode.copy(hints = emptyList()))))
        assertNull(matchChromeStudyForm(host, "", fields.replacing(4, captcha.copy(id = "g-recaptcha-response-100001"))))
        assertNull(matchChromeStudyForm(host, "", fields.replacing(4, captcha.copy(platformType = View.AUTOFILL_TYPE_LIST))))
    }

    @Test
    fun `focus can select the username or password and never a verification control`() {
        for (index in 0..1) {
            val form = checkNotNull(matchFocusedChromeStudyForm(chromeForm(index)))
            val fillable = form.ids.zip(form.recipe.fieldRoles).filter { it.second != Role.UNKNOWN }
            assertEquals(listOf(0 to Role.USERNAME, 1 to Role.PASSWORD_CURRENT), fillable)
        }
        for (index in 2..4) assertNull(matchFocusedChromeStudyForm(chromeForm(index)))
    }

    private fun chromeForm(focusedIndex: Int) = ChromeStudyNode(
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
                visible = !field.explicitlyHidden,
                focused = index == focusedIndex,
            )
        },
    )

    private fun List<ChromeFormField>.replacing(index: Int, field: ChromeFormField): List<ChromeFormField> =
        toMutableList().also { it[index] = field }
}
