package com.upspa.mobile.autofill

import android.view.View
import androidx.autofill.HintConstants
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Form-shape checks for the exact native route, with synthetic node IDs and no entered values. */
class ProtonMailAutofillTest {
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)
    private val identifier = TestNodes.field("identifier", hints = listOf("username", "emailAddress"))
    private val password = TestNodes.password("password", hints = listOf("password"))
    private val newPassword = TestNodes.password("new_password", hints = listOf("newPassword"))
    private val confirmation = TestNodes.password("confirmation", hints = listOf("password"))

    @Test
    fun `login qualifies only its declared identifier and current password`() {
        for ((hints, role) in listOf(
            listOf("emailAddress") to Role.EMAIL,
            listOf("username", "emailAddress") to Role.USERNAME,
            listOf("emailAddress", "username") to Role.EMAIL,
        )) {
            val form = checkNotNull(qualify(StudyFillPurpose.SIGN_IN, identifier.copy(hints = hints), password))

            assertEquals(StudyDestination("https://account.proton.me", StudyFillPurpose.SIGN_IN), form.destination)
            assertEquals(ScreenIntent.LOGIN, form.classified.intent)
            assertEquals(mapOf("identifier" to role, "password" to Role.PASSWORD_CURRENT), form.classified.rolesByKey())
        }
    }

    @Test
    fun `signup treats the confirmation as a new password only on its signup route`() {
        val classified = classifier.classifyScreen(newPassword, confirmation)
        assertEquals(Role.PASSWORD_CURRENT, classified.fields[1].role)
        assertNull(protonMailForm(StudyFillPurpose.SIGN_IN, classified))

        val form = checkNotNull(protonMailForm(StudyFillPurpose.SIGN_UP, classified))

        assertEquals(StudyDestination("https://account.proton.me", StudyFillPurpose.SIGN_UP), form.destination)
        assertEquals(ScreenIntent.REGISTRATION, form.classified.intent)
        assertEquals(
            mapOf("new_password" to Role.PASSWORD_NEW, "confirmation" to Role.PASSWORD_NEW),
            form.classified.rolesByKey(),
        )
        assertEquals(Role.PASSWORD_CURRENT, classified.fields[1].role)
    }

    @Test
    fun `signup accepts the two generic password hints observed on the verified release`() {
        val classified = classifier.classifyScreen(password, confirmation)

        assertNull(protonMailForm(StudyFillPurpose.SIGN_IN, classified))
        val form = checkNotNull(protonMailForm(StudyFillPurpose.SIGN_UP, classified))
        assertEquals(ScreenIntent.REGISTRATION, form.classified.intent)
        assertEquals(listOf(Role.PASSWORD_NEW, Role.PASSWORD_NEW), form.classified.fields.map { it.role })
    }

    @Test
    fun `guessed fields and partial or extra hints fail closed`() {
        val inferredIdentifier = identifier.copy(hints = emptyList(), hint = "Username")
        val inferredPassword = password.copy(hints = emptyList())
        val guessed = classifier.classifyScreen(inferredIdentifier, inferredPassword)
        assertEquals(ScreenIntent.LOGIN, guessed.intent)
        assertEquals(mapOf("identifier" to Role.USERNAME, "password" to Role.PASSWORD_CURRENT), guessed.rolesByKey())
        assertNull(protonMailForm(StudyFillPurpose.SIGN_IN, guessed))
        assertNull(qualify(StudyFillPurpose.SIGN_IN, identifier, inferredPassword))
        assertNull(qualify(StudyFillPurpose.SIGN_UP, newPassword, confirmation.copy(hints = emptyList())))

        for (hints in listOf(listOf("username"), listOf("username", "emailAddress", "emailAddress"))) {
            assertNull(qualify(StudyFillPurpose.SIGN_IN, identifier.copy(hints = hints), password))
        }
    }

    @Test
    fun `wrong operations and OTP fields cannot qualify`() {
        val code = TestNodes.field("code", hints = listOf(HintConstants.AUTOFILL_HINT_SMS_OTP))
        assertNull(qualify(StudyFillPurpose.SIGN_UP, identifier, password))
        assertNull(qualify(StudyFillPurpose.SIGN_IN, identifier, code))
        assertNull(qualify(StudyFillPurpose.SIGN_UP, newPassword, code))
        assertNull(qualify(StudyFillPurpose.SIGN_UP, password, newPassword))
    }

    @Test
    fun `hidden disabled or unaddressable fields cannot qualify`() {
        val unavailable = listOf(
            password.copy(visibility = View.INVISIBLE),
            password.copy(enabled = false),
            password.copy(hasAutofillId = false),
            password.copy(importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO),
            TestNodes.container(children = listOf(password)).copy(visibility = View.GONE),
        )
        for (field in unavailable) {
            assertNull(qualify(StudyFillPurpose.SIGN_IN, identifier, field))
        }
    }

    @Test
    fun `swapped extra and HTML fields cannot qualify`() {
        assertNull(qualify(StudyFillPurpose.SIGN_IN, password, identifier))
        assertNull(qualify(StudyFillPurpose.SIGN_UP, confirmation, newPassword))
        assertNull(qualify(StudyFillPurpose.SIGN_IN, identifier, password, TestNodes.field("extra")))
        assertNull(qualify(StudyFillPurpose.SIGN_UP, identifier, newPassword, confirmation))
        assertNull(
            qualify(
                StudyFillPurpose.SIGN_IN,
                identifier.copy(htmlAttributes = mapOf("autocomplete" to "username")),
                password,
            ),
        )
    }

    private fun qualify(purpose: StudyFillPurpose, vararg fields: ViewNodeSnapshot): VerifiedStudyForm? =
        protonMailForm(purpose, classifier.classifyScreen(*fields))
}
