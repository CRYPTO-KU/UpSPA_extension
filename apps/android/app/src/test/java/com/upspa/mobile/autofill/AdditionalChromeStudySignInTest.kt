package com.upspa.mobile.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AdditionalChromeStudySignInTest {
    private val stackOverflow = listOf(
        ChromeFormField("email", "email", "email", emptyList(), maxLength = 100),
        ChromeFormField("password", "password", "password", listOf("current-password")),
    )
    private val biletinial = listOf(
        ChromeFormField("", "UserName", "email", emptyList()),
        ChromeFormField("inpPassword", "inpPassword", "password", emptyList()),
    )

    @Test fun `selects the exact enrolled origin and sign in fields for both candidates`() {
        val cases = listOf(
            Triple("stackoverflow.com", "login-form", stackOverflow),
            Triple("biletinial.com", "frmLogin", biletinial),
        )
        for ((host, formName, fields) in cases) {
            assertEquals(
                VerifiedChromeStudyRecipe(
                    StudyDestination("https://$host", StudyFillPurpose.SIGN_IN),
                    listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.PASSWORD_CURRENT),
                ),
                matchAdditionalChromeStudySignIn(host, formName, fields),
            )
        }
    }

    @Test fun `rejects aliases unrelated hosts and missing or different form names`() {
        assertNull(matchAdditionalChromeStudySignIn("stackexchange.com", "login-form", stackOverflow))
        assertNull(matchAdditionalChromeStudySignIn("www.biletinial.com", "frmLogin", biletinial))
        assertNull(matchAdditionalChromeStudySignIn("biletinial.com:443", "frmLogin", biletinial))
        assertNull(matchAdditionalChromeStudySignIn("biletinial.com", null, biletinial))
        assertNull(matchAdditionalChromeStudySignIn("biletinial.com", "frmRegister", biletinial))
        assertNull(matchAdditionalChromeStudySignIn("biletinial.com", "NewsLetterForm", biletinial))
        assertNull(matchAdditionalChromeStudySignIn("stackoverflow.com", "signup-form", stackOverflow))
    }

    @Test fun `rejects missing extra or reassigned inputs and conflicting hints`() {
        val (email, password) = biletinial
        val mismatches = listOf(
            listOf(email),
            listOf(password, email),
            biletinial + email,
            listOf(email.copy(id = null), password),
            listOf(email.copy(name = "Email"), password),
            listOf(email.copy(type = "text"), password),
            listOf(email, password.copy(hints = listOf("new-password"))),
        )
        for (fields in mismatches) {
            assertNull(matchAdditionalChromeStudySignIn("biletinial.com", "frmLogin", fields))
        }
        val changedStackOverflow = stackOverflow.toMutableList()
        changedStackOverflow[1] = changedStackOverflow[1].copy(hints = emptyList())
        assertNull(matchAdditionalChromeStudySignIn("stackoverflow.com", "login-form", changedStackOverflow))
    }

    @Test fun `rejects tightened password field limits`() {
        val (email, password) = biletinial
        assertNull(matchAdditionalChromeStudySignIn("biletinial.com", "frmLogin", listOf(email, password.copy(maxLength = 23))))
        assertNotNull(matchAdditionalChromeStudySignIn("biletinial.com", "frmLogin", listOf(email, password.copy(maxLength = 24))))
        assertNotNull(
            matchAdditionalChromeStudySignIn("biletinial.com", "frmLogin", listOf(email, password.copy(maxLength = 2147483647))),
        )
    }
}
