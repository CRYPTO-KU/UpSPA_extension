package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AirbnbStudySignUpTest {
    private val host = "www.airbnb.com.tr"
    private val formName = "signup-form"
    private val firstName = ChromeFormField("firstName", "firstName", "text", listOf("off"))
    private val lastName = ChromeFormField("lastName", "lastName", "text", listOf("off"))
    private val birthday = ChromeFormField("dob", "dob", "date", listOf("off"))
    private val password = ChromeFormField("password", "password", "password", listOf("new-password"))
    private val fields = listOf(firstName, lastName, birthday, password)

    @Test
    fun `the measured signup form fills only the new password`() {
        val match = checkNotNull(matchChromeStudyForm(host, formName, fields))
        assertEquals(StudyDestination("https://www.airbnb.com.tr", StudyFillPurpose.SIGN_UP), match.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW), match.fieldRoles)
        assertNull(match.stagedIdentifierIndex)
        assertEquals(true, match.destination.requiresEmailIdentifier)
    }

    @Test
    fun `the shared Chrome verifier permits focus only on the password`() {
        val match = checkNotNull(matchFocusedChromeStudyForm(form(focus = 3)))
        assertEquals(listOf(0, 1, 2, 3), match.ids)
        for (focus in listOf(0, 1, 2, -1)) assertNull(matchFocusedChromeStudyForm(form(focus)))
    }

    @Test
    fun `the recipe rejects other hosts form names and changed fields`() {
        for (otherHost in listOf("www.airbnb.com", "airbnb.com.tr", "www.airbnb.com.tr.example.invalid", "tr.airbnb.com")) {
            assertNull(matchChromeStudyForm(otherHost, formName, fields))
        }
        for (otherName in listOf(null, "", "login-email-otp", "signupForm")) {
            assertNull(matchChromeStudyForm(host, otherName, fields))
        }
        for (layout in listOf(
            listOf(firstName, lastName, password),
            listOf(lastName, firstName, birthday, password),
            listOf(firstName, lastName, birthday, password.copy(hints = listOf("current-password"))),
            listOf(firstName, lastName, birthday, password.copy(type = "text")),
            listOf(firstName, lastName, birthday.copy(type = "text"), password),
            listOf(firstName.copy(hints = listOf("given-name")), lastName, birthday, password),
            listOf(firstName, lastName, birthday, password.copy(eligible = false)),
            fields + password,
        )) {
            assertNull(matchChromeStudyForm(host, formName, layout))
        }
    }

    @Test
    fun `the manual Autofill request from the text toolbar may target only the new password`() {
        val signup = StudyDestination("https://www.airbnb.com.tr", StudyFillPurpose.SIGN_UP)
        assertEquals(Role.PASSWORD_NEW, chromeToolbarPasswordRole(signup))
        assertNull(chromeToolbarPasswordRole(signup.copy(purpose = StudyFillPurpose.SIGN_IN)))
        assertNull(chromeToolbarPasswordRole(StudyDestination("https://www.airbnb.com", StudyFillPurpose.SIGN_UP)))
    }

    @Test
    fun `the recipe requires room for the generated password`() {
        val others = fields.dropLast(1)
        assertNull(matchChromeStudyForm(host, formName, others + password.copy(maxLength = 19)))
        assertNotNull(matchChromeStudyForm(host, formName, others + password.copy(maxLength = 20)))
    }

    private val currentPassword = ChromeFormField("password", "password", "password", listOf("current-password"))

    @Test
    fun `the password sign-in step fills only the explicitly confirmed account password`() {
        val match = checkNotNull(matchChromeStudyForm(host, "login-password", listOf(currentPassword)))
        assertEquals(StudyDestination("https://www.airbnb.com.tr", StudyFillPurpose.CONFIRM_PASSWORD), match.destination)
        assertEquals(listOf(Role.PASSWORD_CURRENT), match.fieldRoles)
        assertEquals(true, match.passwordOnlyConfirmation)
        assertEquals(0, match.requiredFocusedFieldIndex)
        assertNull(match.stagedIdentifierIndex)
        assertEquals(true, match.destination.requiresEmailIdentifier)
    }

    @Test
    fun `the password sign-in step rejects other forms hosts and fields`() {
        for ((otherHost, otherName, layout) in listOf(
            Triple("www.airbnb.com", "login-password", listOf(currentPassword)),
            Triple(host, "", listOf(currentPassword)),
            Triple(host, formName, listOf(currentPassword)),
            Triple(host, "login-password", listOf(password)),
            Triple(host, "login-password", listOf(currentPassword.copy(id = "current"))),
            Triple(host, "login-password", listOf(currentPassword.copy(type = "text"))),
            Triple(host, "login-password", listOf(currentPassword.copy(maxLength = 19))),
            Triple(host, "login-password", listOf(currentPassword, currentPassword)),
            Triple(host, "login-password", listOf(firstName, currentPassword)),
        )) {
            assertNull(matchChromeStudyForm(otherHost, otherName, layout))
        }
        assertNull(chromeToolbarPasswordRole(StudyDestination("https://www.airbnb.com.tr", StudyFillPurpose.CONFIRM_PASSWORD)))
    }

    @Test
    fun `only the password sign-in field may hold focus`() {
        val node = ChromeStudyNode(
            host = host,
            scheme = "https",
            tag = "form",
            attributes = listOf("name" to "login-password"),
            children = listOf(
                ChromeStudyNode(
                    host = host, scheme = "https", tag = "input",
                    attributes = listOf("id" to "password", "name" to "password", "type" to "password", "visibility" to "visible"),
                    hints = listOf("current-password"), id = 0, autofillType = currentPassword.platformType, focused = true,
                ),
            ),
        )
        val match = checkNotNull(matchFocusedChromeStudyForm(node))
        assertEquals(listOf(0), match.boundFieldIds)
        assertNull(matchFocusedChromeStudyForm(node.copy(children = node.children.map { it.copy(focused = false) })))
    }

    private fun form(focus: Int): ChromeStudyNode<Int> = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to formName),
        children = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = host,
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                    "visibility" to "visible",
                ),
                hints = field.hints,
                id = index,
                autofillType = field.platformType,
                focused = index == focus,
                visible = true,
            )
        },
    )
}
