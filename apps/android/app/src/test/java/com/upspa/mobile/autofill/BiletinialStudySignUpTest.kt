package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BiletinialStudySignUpTest {
    private val host = "biletinial.com"
    private val name = "frmRegister"
    private val fields = listOf(
        ChromeFormField("", "Email", "email", listOf("off")),
        ChromeFormField("", "FirstName", "text", emptyList()),
        ChromeFormField("", "LastName", "text", emptyList()),
        ChromeFormField("phone", "GsmNumber", "tel", listOf("off")),
        ChromeFormField("BirthDate", "BirthDate", "text", emptyList()),
        ChromeFormField("CityId", "CityId", "select-one", emptyList(), platformType = View.AUTOFILL_TYPE_LIST),
        ChromeFormField("Gender", "Gender", "select-one", emptyList(), platformType = View.AUTOFILL_TYPE_LIST),
        ChromeFormField("new_password_input", "Password", "password", emptyList()),
        ChromeFormField("new_password_confirm", "PasswordApprove", "password", emptyList()),
    )

    @Test fun `assigns fill roles only to the email and two new password fields`() {
        val matched = checkNotNull(matchBiletinialStudySignUp(host, name, fields))
        assertEquals(StudyDestination("https://biletinial.com", StudyFillPurpose.SIGN_UP), matched.destination)
        assertEquals(
            listOf(
                0 to FieldClassifier.Role.EMAIL,
                7 to FieldClassifier.Role.PASSWORD_NEW,
                8 to FieldClassifier.Role.PASSWORD_NEW,
            ),
            matched.fieldRoles.withIndex().filter { it.value != FieldClassifier.Role.UNKNOWN }.map { it.index to it.value },
        )
    }

    @Test fun `requires the canonical host and exact registration form name`() {
        assertNull(matchBiletinialStudySignUp("www.biletinial.com", name, fields))
        assertNull(matchBiletinialStudySignUp("biletinial.com:443", name, fields))
        assertNull(matchBiletinialStudySignUp(host, "frmLogin", fields))
        assertNull(matchBiletinialStudySignUp(host, null, fields))
    }

    @Test fun `requires the full ordered shape even when the datepicker is ineligible`() {
        assertNotNull(matchBiletinialStudySignUp(host, name, fields.replacing(4, fields[4].copy(eligible = false))))
        val variants = listOf(
            fields.filterNot { it.id == "BirthDate" },
            fields + ChromeFormField("challenge", "code", "text", listOf("one-time-code")),
            fields.replacing(4, fields[4].copy(name = "BirthYear")),
            fields.replacing(5, fields[5].copy(platformType = View.AUTOFILL_TYPE_TEXT)),
            fields.replacing(6, fields[6].copy(id = "OtherSelect")),
            fields.replacing(1, fields[1].copy(eligible = false)),
            fields.replacing(0, fields[0].copy(eligible = false)),
            fields.replacing(7, fields[7].copy(hints = listOf("current-password"))),
            fields.take(7) + fields.takeLast(2).reversed(),
        )
        for (variant in variants) assertNull(matchBiletinialStudySignUp(host, name, variant))
    }

    @Test fun `requires both password controls to hold the reviewed generator maximum`() {
        assertEquals(16u, biletinialStudySignupPolicy.minLen)
        assertEquals(20u, biletinialStudySignupPolicy.maxLen)
        assertTrue(biletinialStudySignupPolicy.requireUpper && biletinialStudySignupPolicy.requireLower)
        assertFalse(biletinialStudySignupPolicy.requireDigit || biletinialStudySignupPolicy.requireSymbol)
        assertNull(matchBiletinialStudySignUp(host, name, fields.replacing(7, fields[7].copy(maxLength = 19))))
        assertNull(matchBiletinialStudySignUp(host, name, fields.replacing(8, fields[8].copy(maxLength = 19))))
        assertNotNull(matchBiletinialStudySignUp(host, name, fields.replacing(8, fields[8].copy(maxLength = 20))))
    }

    @Test fun `focus on an ancillary signup control does not authorize Autofill`() {
        val form = ChromeStudyNode(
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
                        "name" to field.name.orEmpty(),
                        "id" to field.id.orEmpty(),
                        "type" to field.type.orEmpty(),
                    ),
                    hints = field.hints,
                    id = index,
                    autofillType = field.platformType,
                    focused = index == 0,
                )
            },
        )
        val matched = checkNotNull(matchFocusedChromeStudyForm(form))
        val credentialIds = matched.ids.zip(matched.recipe.fieldRoles)
            .filter { (_, role) -> role != FieldClassifier.Role.UNKNOWN }
            .map { (id, _) -> id }
        assertEquals(listOf(0, 7, 8), credentialIds)

        for (index in 1..6) {
            val profileFocus = form.children.map { it.copy(focused = it.id == index) }
            assertNull(matchFocusedChromeStudyForm(form.copy(children = profileFocus)))
        }
    }

    private fun List<ChromeFormField>.replacing(index: Int, field: ChromeFormField): List<ChromeFormField> =
        toMutableList().also { it[index] = field }
}
