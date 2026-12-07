package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DropboxNativeSignUpTest {
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)
    private val firstName = TestNodes.field("new_account_first_name_edit", hints = listOf("personGivenName"))
    private val lastName = TestNodes.field("new_account_last_name_edit", hints = listOf("personFamilyName"))
    private val email = TestNodes.field("signup_email_text_view", hints = listOf("newUsername"))
    private val password = TestNodes.password("signup_password_text_view", hints = listOf("newPassword", "other"))
    private val signup = classifier.classifyScreen(firstName, lastName, email, password)

    @Test
    fun `pins the qualified Play release and signer`() {
        val release = NativeStudyIdentifier.DROPBOX
        assertTrue(release.matchesInstallation(DROPBOX_PACKAGE, DROPBOX_VERSION, DROPBOX_SIGNER))
        assertFalse(release.matchesInstallation("com.dropbox.android.beta", DROPBOX_VERSION, DROPBOX_SIGNER))
        assertFalse(release.matchesInstallation(DROPBOX_PACKAGE, DROPBOX_VERSION + 1, DROPBOX_SIGNER))
        assertFalse(release.matchesInstallation(DROPBOX_PACKAGE, DROPBOX_VERSION, FACEBOOK_SIGNER))
    }

    @Test
    fun `the compiled registration layout fills email and the new password only`() {
        val form = checkNotNull(dropboxNativeSignupForm(signup, exactLayout = true))

        assertEquals(StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.SIGN_UP), form.destination)
        assertEquals(listOf(email.debugKey, password.debugKey), form.classified.fillableKeys())
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_NEW), form.classified.fields.map { it.role })
    }

    @Test
    fun `declines login wrong form and other field layouts`() {
        assertNull(dropboxNativeSignupForm(signup, exactLayout = false))
        val login = classifier.classifyScreen(
            TestNodes.field("login_email_text_view", hints = listOf("emailAddress")),
            TestNodes.password("login_password_text_view", hints = listOf("password")),
        )
        assertNull(dropboxNativeSignupForm(login, exactLayout = true))
        assertNull(dropboxNativeSignupForm(signup.copy(fields = signup.fields.reversed()), exactLayout = true))
        assertNull(dropboxNativeSignupForm(signup.copy(fields = signup.fields.drop(1)), exactLayout = true))
        val html = signup.fields.dropLast(1) + signup.fields.last().copy(htmlAutocomplete = "new-password")
        assertNull(dropboxNativeSignupForm(signup.copy(fields = html), exactLayout = true))
    }

    @Test
    fun `uses separate policies for native and Chrome pending signups at the same origin`() {
        val chrome = checkNotNull(dropboxSignupPolicy(null))
        val native = checkNotNull(dropboxSignupPolicy(StudyNativeAssociation.DROPBOX))

        assertFalse(chrome.requireSymbol)
        assertEquals(chrome.copy(requireSymbol = true), native)
        assertTrue(matchesDropboxPendingSignupPolicy(null, chrome))
        assertTrue(matchesDropboxPendingSignupPolicy(StudyNativeAssociation.DROPBOX, native))
        assertFalse(matchesDropboxPendingSignupPolicy(null, native))
        assertFalse(matchesDropboxPendingSignupPolicy(StudyNativeAssociation.DROPBOX, chrome))
        assertFalse(matchesDropboxPendingSignupPolicy(StudyNativeAssociation.REDDIT, native))
    }
}
