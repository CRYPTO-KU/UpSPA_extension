package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeStudyConfirmedPasswordTest {
    private val asana = listOf(
        ChromeFormField("", "e", "text", listOf("username"), eligible = false, explicitlyHidden = true),
        ChromeFormField("lui_4", "p", "password", listOf("current-password")),
    )
    private val wordPress = listOf(
        ChromeFormField(
            "usernameOrEmail", "usernameOrEmail", "text", listOf("username"),
            eligible = false, explicitlyHidden = true,
        ),
        ChromeFormField("password", "password", "password", listOf("current-password")),
    )
    private val zoom = listOf(
        ChromeFormField("", "account", "text", listOf("off"), eligible = false, explicitlyHidden = true),
        ChromeFormField("password", "password", "password", listOf("off"), maxLength = 99),
    )
    private val forms = mapOf("app.asana.com" to asana, "wordpress.com" to wordPress, "zoom.us" to zoom)

    @Test
    fun `password forms require selection and bind the hidden identifier field`() {
        for ((host, fields) in forms) {
            val matched = checkNotNull(matchFocusedChromeStudyForm(form(host, fields)))
            assertEquals(StudyDestination("https://$host", StudyFillPurpose.CONFIRM_PASSWORD), matched.recipe.destination)
            assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT), matched.recipe.fieldRoles)
            assertEquals(0, matched.stagedIdentifierId)
            assertEquals(listOf(0, 1), matched.ids)
        }
        val asanaDestination = StudyDestination("https://app.asana.com", StudyFillPurpose.CONFIRM_PASSWORD)
        val wordPressDestination = StudyDestination("https://wordpress.com", StudyFillPurpose.CONFIRM_PASSWORD)
        val zoomDestination = StudyDestination("https://zoom.us", StudyFillPurpose.CONFIRM_PASSWORD)
        assertFalse(asanaDestination.acceptsAccountIdentifier("study-user"))
        assertTrue(asanaDestination.acceptsAccountIdentifier("study@example.test"))
        assertTrue(wordPressDestination.acceptsAccountIdentifier("study-user"))
        assertTrue(wordPressDestination.acceptsAccountIdentifier("study@example.test"))
        assertFalse(zoomDestination.acceptsAccountIdentifier("study-user"))
        assertTrue(zoomDestination.acceptsAccountIdentifier("study@example.test"))
    }

    @Test
    fun `changed visibility, password role, and identity fail closed`() {
        for ((host, fields) in forms) {
            val (identifier, password) = fields
            assertNull(matchChromeStudyForm("login.$host", "", fields))
            assertNull(matchChromeStudyForm(host, null, fields))
            assertNull(matchChromeStudyForm(host, "loginForm", fields))
            assertNull(matchChromeStudyForm(host, "", fields.reversed()))
            assertNull(matchChromeStudyForm(host, "", fields + password))
            assertNull(matchChromeStudyForm(host, "", listOf(identifier.copy(explicitlyHidden = false), password)))
            assertNull(matchChromeStudyForm(host, "", listOf(identifier, password.copy(hints = listOf("new-password")))))
        }
        assertNull(matchChromeStudyForm("app.asana.com", "", wordPress))
        assertNull(matchChromeStudyForm("wordpress.com", "", asana))
        assertNull(matchChromeStudyForm("zoom.us", "", listOf(zoom.first(), zoom.last().copy(maxLength = 98))))
        assertNull(matchChromeStudyForm("zoom.us", "", listOf(zoom.first(), zoom.last().copy(id = ""))))
    }

    @Test
    fun `only the focused HTTPS password can authorize confirmation`() {
        for ((host, fields) in forms) {
            val candidate = form(host, fields)
            val (identifier, password) = candidate.children
            assertNull(matchFocusedChromeStudyForm(candidate.copy(children = listOf(
                identifier.copy(focused = true), password.copy(focused = false),
            ))))
            assertNull(matchFocusedChromeStudyForm(candidate.copy(children = listOf(
                identifier, password.copy(host = "example.test"),
            ))))
            assertNull(matchFocusedChromeStudyForm(candidate.copy(children = listOf(
                identifier.copy(scheme = "http"), password,
            ))))
        }
    }

    private fun form(host: String, fields: List<ChromeFormField>) = ChromeStudyNode(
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
                    "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                ) + listOfNotNull(field.maxLength?.let { "maxlength" to it.toString() }),
                id = index,
                autofillType = View.AUTOFILL_TYPE_TEXT,
                hints = field.hints,
                focused = index == 1,
                visible = !field.explicitlyHidden,
            )
        },
    )
}
