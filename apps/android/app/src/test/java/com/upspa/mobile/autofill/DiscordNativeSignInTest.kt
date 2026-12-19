package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscordNativeSignInTest {
    private val identifier = FieldClassifier.Field(
        null, "android.widget.EditText", listOf("username"), null, false, "", Role.USERNAME, 1,
    )
    private val password = FieldClassifier.Field(
        null, "android.widget.EditText", listOf("password", "passwordAuto"), null, true, "", Role.PASSWORD_CURRENT, 1,
    )
    private val observed = FieldClassifier.Result(listOf(identifier, password), ScreenIntent.LOGIN)

    @Test
    fun `paired sign-in fills the saved email and current password at the enrolled origin`() {
        val form = checkNotNull(discordNativeSignInForm(observed))
        assertEquals(StudyDestination("https://discord.com", StudyFillPurpose.SIGN_IN), form.destination)
        assertEquals(listOf(Role.USERNAME, Role.PASSWORD_CURRENT), form.classified.fillable.map { it.role })
        assertTrue(form.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(form.destination.acceptsAccountIdentifier("display-name"))
    }

    @Test
    fun `extra fields missing roles and web metadata are refused`() {
        val alternatives = listOf(
            observed.copy(fields = listOf(password, identifier)),
            observed.copy(fields = listOf(identifier, password, password)),
            observed.copy(fields = listOf(identifier)),
            observed.copy(fields = listOf(password)),
            observed.copy(fields = listOf(identifier.copy(htmlAutocomplete = "username"), password)),
            observed.copy(fields = listOf(identifier, password.copy(hints = listOf("password")))),
            observed.copy(fields = listOf(identifier, password.copy(hints = listOf("newPassword")))),
            observed.copy(intent = ScreenIntent.REGISTRATION),
        )
        alternatives.forEach { assertNull(discordNativeSignInForm(it)) }
    }

    @Test
    fun `signup recognizes the measured fields and assigns only a new password fill role`() {
        val signup = FieldClassifier(FieldClassifier.Policy.DEFAULT).classify(
            listOf(
                ViewNodeSnapshot(
                    hasAutofillId = true, debugKey = identifier.debugKey,
                    hints = listOf("username"), inputType = 0x80090,
                ),
                ViewNodeSnapshot(
                    hasAutofillId = true, debugKey = password.debugKey,
                    hints = listOf("newPassword", "passwordAuto"), inputType = 0x81,
                ),
            ),
        )
        assertFalse(signup.fields.first().passwordInput)
        val form = checkNotNull(discordNativeSignupForm(signup))
        assertEquals(StudyDestination(DISCORD_ORIGIN, StudyFillPurpose.SIGN_UP), form.destination)
        assertEquals(listOf(Role.PASSWORD_NEW), form.classified.fillable.map { it.role })
        assertEquals(Role.USERNAME, signup.fields.first().role)
        assertTrue(form.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(form.destination.acceptsAccountIdentifier("display-name"))

        assertNull(discordNativeSignInForm(signup))
        assertNull(discordNativeSignupForm(observed))
        assertNull(discordNativeSignupForm(signup.copy(fields = signup.fields.reversed())))
        assertNull(discordNativeSignupForm(signup.copy(fields = signup.fields + identifier)))
        assertNull(discordNativeSignupForm(signup.copy(fields = listOf(signup.fields.first(), password))))
        assertNull(discordNativeSignupForm(signup.copy(
            fields = listOf(signup.fields.first(), signup.fields.last().copy(htmlAutocomplete = "new-password")),
        )))
    }

    @Test
    fun `the single measured release and one launcher-to-activity mapping qualify`() {
        assertTrue(matchesDiscordInstallation(DISCORD_PACKAGE, DISCORD_VERSION, DISCORD_SIGNER))
        assertFalse(matchesDiscordInstallation(DISCORD_PACKAGE, DISCORD_VERSION + 1, DISCORD_SIGNER))
        assertFalse(matchesDiscordInstallation(DISCORD_PACKAGE, DISCORD_VERSION, "aa".repeat(32)))
        assertFalse(matchesDiscordInstallation(DISCORD_PACKAGE, DISCORD_VERSION, null))
        assertTrue(alias())
        assertFalse(alias(callerPackage = "com.example.lookalike"))
        assertFalse(alias(callerClass = "$DISCORD_PACKAGE.main.AnotherAlias"))
        assertFalse(alias(targetPackage = "com.example.lookalike"))
        assertFalse(alias(targetClass = DISCORD_LAUNCHER))
        assertFalse(alias(association = StudyNativeAssociation.ZOOM))
        assertFalse(alias(association = null))
    }

    private fun alias(
        callerPackage: String = DISCORD_PACKAGE,
        callerClass: String = DISCORD_LAUNCHER,
        targetPackage: String = DISCORD_PACKAGE,
        targetClass: String = DISCORD_ACTIVITY,
        association: StudyNativeAssociation? = StudyNativeAssociation.DISCORD,
    ) = matchesDiscordCaller(callerPackage, callerClass, targetPackage, targetClass, association)
}
