package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkedInNativeAutofillTest {
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)
    private val email = TestNodes.field("growth_login_join_fragment_email_address")
    private val password = TestNodes.password("growth_login_join_fragment_password", hints = listOf("passwordAuto"))

    @Test
    fun `pins the exact LinkedIn installation`() {
        val packageName = "com.linkedin.android"
        val version = 218800L
        val signer = "3b6a403ca91d56ab854517720203176640816d3f923f92cca16138f5cc3d0727"

        assertTrue(matchesLinkedInInstallation(packageName, version, signer))
        assertFalse(matchesLinkedInInstallation("com.linkedin.android.beta", version, signer))
        assertFalse(matchesLinkedInInstallation(packageName, version - 1, signer))
        assertFalse(matchesLinkedInInstallation(packageName, version + 1, signer))
        assertFalse(matchesLinkedInInstallation(packageName, version, null))
        assertFalse(matchesLinkedInInstallation(packageName, version, "0".repeat(64)))
    }

    @Test
    fun `qualifies the native email and password for the exact LinkedIn sign-in origin`() {
        val login = classifier.classifyScreen(email, password)
        val form = checkNotNull(linkedInSignInForm(login, hasLoginLayout = true))

        assertEquals(StudyDestination("https://www.linkedin.com", StudyFillPurpose.SIGN_IN), form.destination)
        assertEquals(ScreenIntent.LOGIN, form.classified.intent)
        assertEquals(listOf(email.debugKey, password.debugKey), form.classified.fillableKeys())
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_CURRENT), form.classified.fields.map { it.role })
        assertEquals(listOf(2, 2), form.classified.fields.map { it.tier })
    }

    @Test
    fun `requires the login layout and exact ordered field identities`() {
        val login = classifier.classifyScreen(email, password)
        assertNull(linkedInSignInForm(login, hasLoginLayout = false))
        for (intent in listOf(ScreenIntent.REGISTRATION, ScreenIntent.PASSWORD_CHANGE, ScreenIntent.UNKNOWN)) {
            assertNull(linkedInSignInForm(login.copy(intent = intent), hasLoginLayout = true))
        }
        assertNull(qualify(email))
        assertNull(qualify(password))
        assertNull(qualify(password, email))
        assertNull(qualify(email, password, TestNodes.field("extra")))
        assertNull(qualify(email.copy(debugKey = "other_email_address"), password))
        assertNull(qualify(email, password.copy(debugKey = "other_password")))
    }

    @Test
    fun `requires exact native hints and input variants`() {
        val login = classifier.classifyScreen(email, password)
        val (classifiedEmail, classifiedPassword) = login.fields
        for (fields in listOf(
            listOf(classifiedEmail.copy(hints = listOf("emailAddress")), classifiedPassword),
            listOf(classifiedEmail, classifiedPassword.copy(hints = emptyList())),
            listOf(classifiedEmail, classifiedPassword.copy(hints = listOf("password"))),
            listOf(classifiedEmail, classifiedPassword.copy(hints = listOf("PasswordAuto"))),
            listOf(classifiedEmail, classifiedPassword.copy(hints = listOf("passwordAuto", "passwordAuto"))),
            listOf(classifiedEmail.copy(passwordInput = true), classifiedPassword),
            listOf(classifiedEmail, classifiedPassword.copy(passwordInput = false)),
        )) {
            assertNull(linkedInSignInForm(login.copy(fields = fields), hasLoginLayout = true))
        }
    }

    @Test
    fun `requires native classifier roles and tier two on both fields`() {
        val login = classifier.classifyScreen(email, password)
        val (classifiedEmail, classifiedPassword) = login.fields
        for (fields in listOf(
            listOf(classifiedEmail.copy(role = Role.USERNAME), classifiedPassword),
            listOf(classifiedEmail, classifiedPassword.copy(role = Role.PASSWORD_NEW)),
            listOf(classifiedEmail.copy(tier = 1), classifiedPassword),
            listOf(classifiedEmail, classifiedPassword.copy(tier = 3)),
            listOf(classifiedEmail.copy(htmlAutocomplete = "email"), classifiedPassword),
            listOf(classifiedEmail, classifiedPassword.copy(htmlAutocomplete = "current-password")),
        )) {
            assertNull(linkedInSignInForm(login.copy(fields = fields), hasLoginLayout = true))
        }
    }

    private fun qualify(vararg fields: ViewNodeSnapshot): VerifiedStudyForm? =
        linkedInSignInForm(classifier.classifyScreen(*fields), hasLoginLayout = true)
}
