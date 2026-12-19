package com.upspa.mobile.autofill

import android.text.InputType
import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DropboxNativeSignInTest {
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)
    private val email = TestNodes.field(
        "android.widget.EditText",
        hints = listOf("emailAddress"),
        inputType = InputType.TYPE_NULL,
    ).copy(idEntry = null)
    private val password = TestNodes.password(
        "android.widget.EditText",
        hints = listOf("password"),
    ).copy(idEntry = null)
    private val login = classifier.classifyScreen(email, password)
    private val emailMetadata = DropboxSignInField(
        inputType = 0, importance = View.IMPORTANT_FOR_AUTOFILL_AUTO, focusable = true, focused = false,
    )
    private val passwordMetadata = DropboxSignInField(
        inputType = 0x81, importance = View.IMPORTANT_FOR_AUTOFILL_AUTO, focusable = true, focused = true,
    )
    private val observedFields = listOf(emailMetadata, passwordMetadata)

    @Test
    fun `paired layout matches the exact Dropbox origin without asserting an account binding`() {
        val form = checkNotNull(dropboxNativeSignInForm(login, treeSize = 8, fields = observedFields))

        assertEquals(StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.SIGN_IN), form.destination)
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_CURRENT), form.classified.fields.map { it.role })
        assertEquals(listOf(1, 1), form.classified.fields.map { it.tier })
        assertNull(form.stagedAccountId)
        assertNull(form.nativeAssociation)
    }

    @Test
    fun `initial email or signup cannot match paired sign-in`() {
        val identifierOnly = classifier.classifyScreen(email)
        val signup = classifier.classifyScreen(email, password.copy(hints = listOf("newPassword")))

        assertNull(dropboxNativeSignInForm(identifierOnly, treeSize = 7, fields = observedFields.take(1)))
        assertNull(dropboxNativeSignInForm(signup, treeSize = 8, fields = observedFields))
        assertNull(dropboxNativeSignInForm(login.copy(intent = ScreenIntent.UNKNOWN), 8, observedFields))
        assertNull(dropboxNativeSignInForm(login.copy(fields = login.fields.reversed()), 8, observedFields))
    }

    @Test
    fun `requires the exact tree and focus and input metadata of the pair`() {
        assertNull(dropboxNativeSignInForm(login, 7, observedFields))
        assertNull(dropboxNativeSignInForm(login, 9, observedFields))
        for (other in listOf(
            listOf(emailMetadata.copy(focused = true), passwordMetadata),
            listOf(emailMetadata, passwordMetadata.copy(focused = false)),
            listOf(emailMetadata, passwordMetadata.copy(focusable = false)),
            listOf(emailMetadata.copy(inputType = InputType.TYPE_CLASS_TEXT), passwordMetadata),
            listOf(emailMetadata, passwordMetadata.copy(inputType = InputType.TYPE_CLASS_TEXT)),
            listOf(emailMetadata.copy(importance = View.IMPORTANT_FOR_AUTOFILL_YES), passwordMetadata),
        )) {
            assertNull(dropboxNativeSignInForm(login, 8, other))
        }
    }

    @Test
    fun `requires the precise native tier-one hint and role on both fields`() {
        val (emailField, passwordField) = login.fields
        for (other in listOf(
            listOf(emailField.copy(hints = listOf("username")), passwordField),
            listOf(emailField.copy(role = Role.USERNAME), passwordField),
            listOf(emailField.copy(tier = 2), passwordField),
            listOf(emailField.copy(htmlAutocomplete = "email"), passwordField),
            listOf(emailField, passwordField.copy(hints = listOf("password", "currentPassword"))),
            listOf(emailField, passwordField.copy(debugKey = "login_password")),
            listOf(emailField, passwordField.copy(passwordInput = false)),
        )) {
            assertNull(dropboxNativeSignInForm(login.copy(fields = other), 8, observedFields))
        }
    }
}
