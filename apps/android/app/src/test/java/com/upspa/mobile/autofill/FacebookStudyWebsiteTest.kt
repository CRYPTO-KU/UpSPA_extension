package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FacebookStudyWebsiteTest {
    private val host = "www.facebook.com"
    private val firstLayout = listOf(
        ChromeFormField("_r_7_", "_r_7_", "text", listOf("given-name")),
        ChromeFormField("_r_a_", "_r_a_", "text", listOf("family-name")),
        ChromeFormField("_r_16_", "_r_16_", "text", listOf("off")),
        ChromeFormField("_r_19_", "_r_19_", "password", listOf("new-password")),
    )
    private val directLayout = listOf(
        ChromeFormField("_R_1cl2r4jikacppb6amH1_", "_R_1cl2r4jikacppb6amH1_", "text", listOf("given-name")),
        ChromeFormField("_R_1kl2r4jikacppb6amH1_", "_R_1kl2r4jikacppb6amH1_", "text", listOf("family-name")),
        ChromeFormField("_R_6ad8r4jikacppb6amH1_", "_R_6ad8r4jikacppb6amH1_", "text", listOf("off")),
        ChromeFormField("_R_clar4jikacppb6amH1_", "_R_clar4jikacppb6amH1_", "password", listOf("new-password")),
    )
    private val emailHintLayout = listOf(
        ChromeFormField("_R_2pd2r4jikacppb6amH1_", "_R_2pd2r4jikacppb6amH1_", "text", listOf("given-name")),
        ChromeFormField("_R_39d2r4jikacppb6amH1_", "_R_39d2r4jikacppb6amH1_", "text", listOf("family-name")),
        ChromeFormField("_R_6ad8r4jikacppb6amH1_", "_R_6ad8r4jikacppb6amH1_", "text", listOf("email")),
        ChromeFormField("_R_clar4jikacppb6amH1_", "_R_clar4jikacppb6amH1_", "password", listOf("new-password")),
    )
    private val signInFields = listOf(
        ChromeFormField("_R_1h6kqtmappb6amH1_", "email", "text", listOf("username", "webauthn")),
        ChromeFormField("_R_1hmkqtmappb6amH1_", "pass", "password", emptyList()),
    )

    @Test
    fun `only email and new password can be targeted on either complete signup form`() {
        for (layout in listOf(firstLayout, directLayout, emailHintLayout)) {
            for (focused in listOf(2, 3)) {
                val match = checkNotNull(matchFocusedChromeStudyForm(form("", layout, focused)))
                assertEquals(host, match.hostname)
                assertEquals(StudyDestination("https://www.facebook.com", StudyFillPurpose.SIGN_UP), match.recipe.destination)
                val fillTargets = match.ids.zip(match.recipe.fieldRoles).filter { it.second != Role.UNKNOWN }
                assertEquals(listOf(2 to Role.EMAIL, 3 to Role.PASSWORD_NEW), fillTargets)
            }
            for (focused in listOf(0, 1)) {
                assertNull(matchFocusedChromeStudyForm(form("", layout, focused)))
            }
        }
    }

    @Test
    fun `signup rejects aliases incorrect form names and altered field evidence`() {
        for (otherHost in listOf("m.facebook.com", "facebook.com", "www.facebook.com:443", "www.instagram.com")) {
            assertNull(matchChromeStudyForm(otherHost, "", firstLayout))
        }
        for (otherName in listOf(null, "login_form", "register")) {
            assertNull(matchChromeStudyForm(host, otherName, firstLayout))
        }
        val (first, last, contact, password) = firstLayout
        val wrongLayouts = listOf(
            listOf(last, first, contact, password),
            listOf(first, last, contact, directLayout.last()),
            listOf(first, last, contact, password.copy(hints = listOf("current-password"))),
            listOf(first, last, contact.copy(eligible = false, explicitlyHidden = true), password),
            firstLayout + first,
            firstLayout.drop(1),
        )
        for (layout in wrongLayouts) assertNull(matchChromeStudyForm(host, "", layout))
    }

    @Test
    fun `the email hint layout matches only as measured`() {
        val (first, last, contact, password) = emailHintLayout
        val wrongLayouts = listOf(
            listOf(first, last, contact.copy(hints = listOf("off")), password),
            listOf(directLayout[0], directLayout[1], contact, password),
            listOf(first, last, directLayout[2], password),
            listOf(first, last, contact.copy(hints = listOf("email", "username")), password),
            listOf(first, last, contact.copy(type = "email"), password),
            listOf(last, first, contact, password),
            emailHintLayout.dropLast(1),
        )
        for (layout in wrongLayouts) assertNull(matchChromeStudyForm(host, "", layout))
        for (otherHost in listOf("m.facebook.com", "facebook.com")) {
            assertNull(matchChromeStudyForm(otherHost, "", emailHintLayout))
        }
        assertNull(matchChromeStudyForm(host, "", emailHintLayout.dropLast(1) + password.copy(maxLength = 19)))
    }

    @Test
    fun `signup requires capacity for the maximum generated password length`() {
        val fields = firstLayout.dropLast(1)
        val password = firstLayout.last()
        assertNull(matchChromeStudyForm(host, "", fields + password.copy(maxLength = 19)))
        assertNotNull(matchChromeStudyForm(host, "", fields + password.copy(maxLength = 20)))
    }

    @Test
    fun `desktop sign-in targets the bound identifier and current password`() {
        for (focus in signInFields.indices) {
            val match = checkNotNull(matchFocusedChromeStudyForm(form("login_form", signInFields, focus)))
            assertEquals(StudyDestination("https://www.facebook.com", StudyFillPurpose.SIGN_IN), match.recipe.destination)
            assertEquals(listOf(Role.USERNAME, Role.PASSWORD_CURRENT), match.recipe.fieldRoles)
        }
    }

    @Test
    fun `desktop sign-in also matches the measured current-password layout`() {
        val (identifier, password) = signInFields
        val current = listOf(identifier, password.copy(hints = listOf("current-password")))
        for (focus in current.indices) {
            val match = checkNotNull(matchFocusedChromeStudyForm(form("login_form", current, focus)))
            assertEquals(StudyDestination("https://www.facebook.com", StudyFillPurpose.SIGN_IN), match.recipe.destination)
            assertEquals(listOf(Role.USERNAME, Role.PASSWORD_CURRENT), match.recipe.fieldRoles)
        }
        assertNull(matchChromeStudyForm("m.facebook.com", "login_form", current))
        assertNull(matchChromeStudyForm(host, "", current))
        assertNull(matchChromeStudyForm(host, "login_form", current.reversed()))
        assertNull(matchChromeStudyForm(host, "login_form", listOf(identifier.copy(hints = listOf("username")), current[1])))
        assertNull(matchChromeStudyForm(host, "login_form", listOf(identifier, current[1].copy(maxLength = 19))))
        assertNull(matchChromeStudyForm(host, "login_form", listOf(identifier, current[1].copy(id = "_R_1hmkqtmappb6amH2_"))))
        assertNull(
            matchChromeStudyForm(
                host, "login_form", listOf(identifier, password.copy(hints = listOf("current-password", "webauthn"))),
            ),
        )
    }

    @Test
    fun `desktop sign-in rejects mobile redirect reordered or incomplete evidence and short password limits`() {
        val (identifier, password) = signInFields
        assertNull(matchChromeStudyForm("m.facebook.com", "login_form", signInFields))
        assertNull(matchChromeStudyForm(host, "", signInFields))
        assertNull(matchChromeStudyForm(host, "login_form", signInFields.reversed()))
        assertNull(matchChromeStudyForm(host, "login_form", listOf(identifier.copy(hints = listOf("username")), password)))
        assertNull(matchChromeStudyForm(host, "login_form", listOf(identifier, password.copy(maxLength = 19))))
        assertNull(matchChromeStudyForm(host, "login_form", listOf(identifier, password.copy(hints = listOf("new-password")))))
    }

    private fun form(name: String, fields: List<ChromeFormField>, focused: Int) = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to name),
        children = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = host,
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                    "maxlength" to "-1",
                ),
                hints = field.hints,
                id = index,
                autofillType = field.platformType,
                focused = index == focused,
            )
        },
    )
}
