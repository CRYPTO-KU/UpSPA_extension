package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RedditAutofillTest {
    private val packageName = "com.reddit.frontpage"
    private val activity = "com.reddit.auth.login.screen.AuthActivityKt"
    private val signer = "970b91143813b4c9d5f3634f672c9fcaa5621b4efaaedafd6c235cbbb869736f"
    private val version = 2648030L
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)
    private val password = TestNodes.password("virtual-password", hints = listOf("password")).copy(idEntry = null)
    private val identifier = TestNodes.field("virtual-identifier", hints = listOf("username", "emailAddress")).copy(idEntry = null)

    @Test
    fun `pins the exact Reddit releases and signer`() {
        assertTrue(matchesRedditInstallation(packageName, version, signer))
        assertTrue(matchesRedditInstallation(packageName, 2648040L, signer))
        assertFalse(matchesRedditInstallation("com.reddit.frontpage.beta", version, signer))
        assertFalse(matchesRedditInstallation(packageName, version - 1, signer))
        assertFalse(matchesRedditInstallation(packageName, version + 1, signer))
        assertFalse(matchesRedditInstallation(packageName, 2648039L, signer))
        assertFalse(matchesRedditInstallation(packageName, 2648041L, signer))
        assertFalse(matchesRedditInstallation(packageName, version, null))
        assertFalse(matchesRedditInstallation(packageName, version, "a".repeat(64)))
        assertFalse(matchesRedditInstallation(packageName, 2648040L, "a".repeat(64)))
    }

    @Test
    fun `requires the exported and enabled direct login activity`() {
        assertTrue(matchesRedditLoginActivity(packageName, activity, true, true, true, null))
        assertFalse(matchesRedditLoginActivity("com.reddit.frontpage.beta", activity, true, true, true, null))
        assertFalse(matchesRedditLoginActivity(packageName, "launcher.default", true, true, true, null))
        assertFalse(matchesRedditLoginActivity(packageName, activity, true, true, true, activity))
        assertFalse(matchesRedditLoginActivity(packageName, activity, false, true, true, null))
        assertFalse(matchesRedditLoginActivity(packageName, activity, true, false, true, null))
        assertFalse(matchesRedditLoginActivity(packageName, activity, true, true, false, null))
    }

    @Test
    fun `matches current password followed by identifier on the native login`() {
        val classified = classifier.classifyScreen(password, identifier)
        val form = checkNotNull(redditSignInForm(classified))

        assertEquals(StudyDestination("https://www.reddit.com", StudyFillPurpose.SIGN_IN), form.destination)
        assertEquals(ScreenIntent.LOGIN, form.classified.intent)
        assertEquals(listOf(Role.PASSWORD_CURRENT, Role.USERNAME), form.classified.fields.map { it.role })
        assertEquals(listOf("virtual-password", "virtual-identifier"), form.classified.fillableKeys())
    }

    @Test
    fun `rejects signup partial swapped and extra fields`() {
        assertNull(qualify(identifier.copy(hints = listOf("emailAddress"))))
        assertNull(qualify(password))
        assertNull(qualify(identifier, password))
        assertNull(qualify(password, identifier, TestNodes.field("extra")))
        assertNull(qualify(password.copy(hints = listOf("newPassword")), identifier))
        assertNull(redditSignInForm(classifier.classifyScreen(password, identifier).copy(intent = ScreenIntent.REGISTRATION)))
    }

    @Test
    fun `requires strict native hints and matching input variations`() {
        for (hints in listOf(emptyList(), listOf("username"), listOf("emailAddress", "username"), listOf("username", "emailAddress", "emailAddress"))) {
            assertNull(qualify(password, identifier.copy(hints = hints)))
        }
        assertNull(qualify(password.copy(hints = listOf("password", "password")), identifier))
        assertNull(qualify(password.copy(inputType = TestNodes.TEXT_INPUT), identifier))
        assertNull(qualify(password, identifier.copy(inputType = TestNodes.PASSWORD_INPUT)))
        assertNull(qualify(password, identifier.copy(htmlAttributes = mapOf("autocomplete" to "username"))))
    }

    @Test
    fun `requires tier one roles and addressable fields from the classifier`() {
        val classified = classifier.classifyScreen(password, identifier)
        val (classifiedPassword, classifiedIdentifier) = classified.fields
        assertNull(redditSignInForm(classified.copy(fields = listOf(classifiedPassword.copy(tier = 2), classifiedIdentifier))))
        assertNull(redditSignInForm(classified.copy(fields = listOf(classifiedPassword, classifiedIdentifier.copy(role = Role.EMAIL)))))
        assertNull(qualify(password.copy(visibility = View.INVISIBLE), identifier))
        assertNull(qualify(password, identifier.copy(enabled = false)))
        assertNull(qualify(password, identifier.copy(hasAutofillId = false)))
    }

    private fun qualify(vararg fields: ViewNodeSnapshot): VerifiedStudyForm? =
        redditSignInForm(classifier.classifyScreen(*fields))
}
