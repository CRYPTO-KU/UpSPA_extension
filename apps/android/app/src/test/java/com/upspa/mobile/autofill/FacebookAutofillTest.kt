package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FacebookAutofillTest {
    private val packageName = "com.facebook.katana"
    private val loginActivity = "com.facebook.bloks.facebook.loggedout.FbExperimentalLoggedOutBloksActivity"
    private val loginPermission = "com.facebook.permission.prod.FB_APP_COMMUNICATION"
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)
    private val identifier = TestNodes.field("virtual-identifier", hints = listOf("emailAddress")).copy(idEntry = null)
    private val password = TestNodes.password("virtual-password", hints = listOf("password", "passwordAuto")).copy(idEntry = null)

    @Test
    fun `requires the exact Facebook installation`() {
        val release = 707827228L
        val signer = "911d604446084ca7f4760b775bfc160fa8702441240a7258645d7a72c4312d27"

        assertTrue(matchesFacebookInstallation(packageName, release, signer))
        assertFalse(matchesFacebookInstallation("com.facebook.lite", release, signer))
        assertFalse(matchesFacebookInstallation(packageName, release - 1, signer))
        assertFalse(matchesFacebookInstallation(packageName, release + 1, signer))
        assertFalse(matchesFacebookInstallation(packageName, release, null))
        assertFalse(matchesFacebookInstallation(packageName, release, "0".repeat(64)))
    }

    @Test
    fun `requires the enabled private login activity and its exact permission`() {
        assertTrue(qualifiesActivity())
        assertFalse(qualifiesActivity(targetPackage = "com.facebook.lite"))
        assertFalse(qualifiesActivity(className = "com.facebook.katana.LoginActivity"))
        assertFalse(qualifiesActivity(activityEnabled = false))
        assertFalse(qualifiesActivity(applicationEnabled = false))
        assertFalse(qualifiesActivity(exported = true))
        assertFalse(qualifiesActivity(targetActivity = loginActivity))
        assertFalse(qualifiesActivity(permission = null))
        assertFalse(qualifiesActivity(permission = "com.facebook.permission.dev.FB_APP_COMMUNICATION"))
    }

    @Test
    fun `qualifies the paired Facebook sign-in form`() {
        val login = classifier.classifyScreen(identifier, password)
        val form = checkNotNull(facebookSignInForm(login))

        assertEquals(StudyDestination("https://www.facebook.com", StudyFillPurpose.SIGN_IN), form.destination)
        assertEquals(ScreenIntent.LOGIN, form.classified.intent)
        assertEquals(listOf(identifier.debugKey, password.debugKey), form.classified.fillableKeys())
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_CURRENT), form.classified.fields.map { it.role })
        assertEquals(listOf(1, 1), form.classified.fields.map { it.tier })
    }

    @Test
    fun `rejects incomplete signup reordered and extra fields`() {
        val login = classifier.classifyScreen(identifier, password)
        assertNull(facebookSignInForm(login.copy(intent = ScreenIntent.REGISTRATION)))
        assertNull(qualify(identifier))
        assertNull(qualify(password))
        assertNull(qualify(password, identifier))
        assertNull(qualify(identifier, password, TestNodes.field("extra")))
        assertNull(qualify(identifier, password.copy(hints = listOf("newPassword"))))
    }

    @Test
    fun `requires exact native hints input types and classifier roles`() {
        val login = classifier.classifyScreen(identifier, password)
        val (classifiedIdentifier, classifiedPassword) = login.fields
        val changedIdentifiers = listOf(
            classifiedIdentifier.copy(hints = listOf("username")),
            classifiedIdentifier.copy(hints = listOf("emailAddress", "username")),
            classifiedIdentifier.copy(role = Role.USERNAME),
            classifiedIdentifier.copy(passwordInput = true),
            classifiedIdentifier.copy(tier = 2),
            classifiedIdentifier.copy(htmlAutocomplete = "email"),
        )
        val changedPasswords = listOf(
            classifiedPassword.copy(hints = listOf("password")),
            classifiedPassword.copy(hints = listOf("passwordAuto", "password")),
            classifiedPassword.copy(role = Role.PASSWORD_NEW),
            classifiedPassword.copy(passwordInput = false),
            classifiedPassword.copy(tier = 2),
            classifiedPassword.copy(htmlAutocomplete = "current-password"),
        )
        for (field in changedIdentifiers) {
            assertNull(facebookSignInForm(login.copy(fields = listOf(field, classifiedPassword))))
        }
        for (field in changedPasswords) {
            assertNull(facebookSignInForm(login.copy(fields = listOf(classifiedIdentifier, field))))
        }
    }

    private fun qualifiesActivity(
        targetPackage: String = packageName,
        className: String = loginActivity,
        activityEnabled: Boolean = true,
        applicationEnabled: Boolean = true,
        exported: Boolean = false,
        targetActivity: String? = null,
        permission: String? = loginPermission,
    ): Boolean = matchesFacebookLoginActivity(
        targetPackage, className, activityEnabled, applicationEnabled, exported, targetActivity, permission,
    )

    private fun qualify(vararg fields: ViewNodeSnapshot): VerifiedStudyForm? =
        facebookSignInForm(classifier.classifyScreen(*fields))
}
