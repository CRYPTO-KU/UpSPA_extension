package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdobeStudySignInTest {
    private val account =
        ChromeFormField("", "username", "email", listOf("username"), eligible = false, explicitlyHidden = true)
    private val password = ChromeFormField("PasswordPage-PasswordField", "password", "password", listOf("current-password"))
    private val fields = listOf(account, password)

    @Test
    fun `Adobe email form opens the continuation and ignores its password helper`() {
        val email = ChromeFormField("EmailPage-EmailField", "username", "email", listOf("email", "webauthn"))
        val helper = ChromeFormField(
            "", "passwd", "password", listOf("current-password"), eligible = false, explicitlyHidden = true,
        )
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination(ADOBE_ORIGIN, StudyFillPurpose.USERNAME_STEP),
                listOf(Role.EMAIL, Role.UNKNOWN),
                stagedIdentifierIndex = 0,
            ),
            matchAdobeStudySignIn(ADOBE_HOST, "EmailForm", listOf(email, helper)),
        )
        assertNull(matchAdobeStudySignIn(ADOBE_HOST, "PasswordForm", listOf(email, helper)))
        assertNull(matchAdobeStudySignIn(ADOBE_HOST, "EmailForm", listOf(email, helper.copy(eligible = true))))
    }

    @Test
    fun `Adobe returning recipe binds the staged account field and targets only the current password`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination(ADOBE_ORIGIN, StudyFillPurpose.PASSWORD_STEP),
                listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT),
                stagedIdentifierIndex = 0,
                requiredFocusedFieldIndex = 1,
            ),
            matchAdobeStudySignIn(ADOBE_HOST, "PasswordForm", fields),
        )
    }

    @Test
    fun `Adobe returning snapshot binds both field IDs and requires password focus at the enrolled host`() {
        val identifier = ChromeStudyNode(
            host = ADOBE_HOST, scheme = "https", tag = "input", id = "retained-account",
            attributes = listOf("id" to "", "name" to "username", "type" to "email", "visibility" to "invisible"),
            hints = listOf("username"), autofillType = View.AUTOFILL_TYPE_TEXT, visible = false,
        )
        val password = ChromeStudyNode(
            host = ADOBE_HOST, scheme = "https", tag = "input", id = "current-password",
            attributes = listOf("id" to "PasswordPage-PasswordField", "name" to "password", "type" to "password"),
            hints = listOf("current-password"), autofillType = View.AUTOFILL_TYPE_TEXT, focused = true,
        )
        val form = ChromeStudyNode(
            host = ADOBE_HOST, scheme = "https", tag = "form",
            attributes = listOf("name" to "PasswordForm"), children = listOf(identifier, password),
        )
        val matched = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals(listOf("retained-account", "current-password"), matched.boundFieldIds)
        assertEquals("retained-account", matched.stagedIdentifierId)
        assertEquals("current-password", matched.requiredFocusedFieldId)
        assertNull(matchFocusedChromeStudyForm(form.copy(children = listOf(identifier, password.copy(focused = false)))))
        assertNull(matchFocusedChromeStudyForm(form.copy(children = listOf(identifier.copy(host = "account.adobe.com"), password))))
    }

    @Test
    fun `Adobe returning form rejects other hosts and form purposes`() {
        assertNull(matchAdobeStudySignIn("account.adobe.com", "PasswordForm", fields))
        assertNull(matchAdobeStudySignIn(ADOBE_HOST, "EmailForm", fields))
        assertNull(matchAdobeStudySignIn(ADOBE_HOST, "AdaptiveSignIn-PasswordForm", fields))
        assertNull(matchAdobeStudySignIn(ADOBE_HOST, "PasswordChangeCurrentPassword", fields))
        assertNull(matchAdobeStudySignIn(ADOBE_HOST, "PasswordForm", listOf(password)))
        assertNull(matchAdobeStudySignIn(ADOBE_HOST, "PasswordForm", fields.reversed()))
        val invalidFields = listOf(
            listOf(account.copy(eligible = true), password),
            listOf(account, password.copy(name = "old-password")),
            listOf(account, password.copy(hints = listOf("new-password"))),
        )
        for (invalid in invalidFields) {
            assertNull(matchAdobeStudySignIn(ADOBE_HOST, "PasswordForm", invalid))
        }
    }
}
