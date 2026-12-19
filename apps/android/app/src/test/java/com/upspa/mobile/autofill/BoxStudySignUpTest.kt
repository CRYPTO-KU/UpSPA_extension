package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoxStudySignUpTest {
    private val host = "account.box.com"
    private val fields = listOf(
        ChromeFormField("input-9b1f", "fullName", "text", emptyList()),
        ChromeFormField("input-ab28", "email", "text", emptyList()),
        ChromeFormField("input-d8c0", "password", "password", listOf("new-password")),
        ChromeFormField("g-recaptcha-response-a0b1c2d3e4f", "g-recaptcha-response", "textarea", emptyList(),
            eligible = false, explicitlyHidden = true),
        ChromeFormField("h-captcha-response-a0b1c2d3e4f", "h-captcha-response", "textarea", emptyList(),
            eligible = false, explicitlyHidden = true),
    )

    @Test fun `matches the box signup controls despite newly generated identifiers`() {
        val expected = VerifiedChromeStudyRecipe(
            StudyDestination(BOX_ORIGIN, StudyFillPurpose.SIGN_UP),
            listOf(Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN),
        )
        assertEquals(expected, matchChromeStudyForm(host, "", fields))
        val reloaded = fields.map { field ->
            field.copy(id = field.id?.replace("a0b1c2d3e4f", "a0b1c2d3e4f5"))
        }.toMutableList().apply { this[1] = this[1].copy(id = "input-c7fa") }
        assertEquals(expected, matchChromeStudyForm(host, "", reloaded))
    }

    @Test fun `rejects other hosts login state controls or visible challenge fields`() {
        assertNull(matchChromeStudyForm("box.com", "", fields))
        assertNull(matchChromeStudyForm("$host.example.invalid", "", fields))
        assertNull(matchChromeStudyForm(host, "login-form", fields))
        assertNull(matchChromeStudyForm(host, "", fields.dropLast(1)))
        assertNull(matchChromeStudyForm(host, "", fields.reversed()))
        for ((index, changed) in listOf(
            1 to fields[1].copy(eligible = false),
            1 to fields[1].copy(id = fields[0].id),
            2 to fields[2].copy(hints = listOf("current-password")),
            3 to fields[3].copy(eligible = true, explicitlyHidden = false),
            4 to fields[4].copy(id = "h-captcha-response-a0b1c2d3e4f5"),
        )) {
            val invalid = fields.toMutableList().apply { this[index] = changed }
            assertNull(matchChromeStudyForm(host, "", invalid))
        }
    }
}
