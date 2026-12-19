package com.upspa.mobile.autofill

import android.view.View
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
    private val quora = listOf(
        ChromeFormField("email", "email", "email", listOf("username")),
        ChromeFormField("password", "password", "password", listOf("current-password")),
    )
    private val instagram = listOf(
        ChromeFormField("", "username", "text", listOf("on")),
        ChromeFormField("", "password", "password", listOf("on")),
    )

    @Test fun `selects each candidate's exact enrolled origin and sign in fields`() {
        val cases = listOf(
            Triple("stackoverflow.com", "login-form", stackOverflow),
            Triple("biletinial.com", "frmLogin", biletinial),
            Triple("www.quora.com", "", quora),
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

    @Test fun `accepts Quora only with exact host and an explicitly unnamed form`() {
        assertNotNull(matchChromeStudyForm("www.quora.com", "", quora))
        for (host in listOf("quora.com", "www.quora.com:443", "www.quora.com.example")) {
            assertNull(matchChromeStudyForm(host, "", quora))
        }
        assertNull(matchChromeStudyForm("www.quora.com", null, quora))
        assertNull(matchChromeStudyForm("www.quora.com", "login", quora))
    }

    @Test fun `rejects hidden, extra, or reclassified Quora fields and short password capacity`() {
        val (email, password) = quora
        val mismatches = listOf(
            listOf(email),
            quora + email,
            listOf(password, email),
            listOf(email.copy(hints = listOf("email")), password),
            listOf(email, password.copy(hints = listOf("new-password"))),
            listOf(email, password.copy(eligible = false, explicitlyHidden = true)),
            listOf(email, password.copy(maxLength = 19)),
        )
        for (fields in mismatches) assertNull(matchChromeStudyForm("www.quora.com", "", fields))
        assertNotNull(matchChromeStudyForm("www.quora.com", "", listOf(email, password.copy(maxLength = 20))))
    }

    @Test fun `Instagram grouped sign in binds the exact host and ordered field ids`() {
        val host = "www.instagram.com"
        val form = ChromeStudyNode(
            host = host,
            scheme = "https",
            tag = "form",
            attributes = listOf("name" to ""),
            children = instagram.mapIndexed { index, field ->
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
                    autofillType = View.AUTOFILL_TYPE_TEXT,
                    focused = index == 1,
                )
            },
        )
        val actual = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals(host, actual.hostname)
        assertEquals(listOf(0, 1), actual.ids)
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://www.instagram.com", StudyFillPurpose.SIGN_IN),
                listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
            ),
            actual.recipe,
        )
        assertNull(matchFocusedChromeStudyForm(form.copy(tag = "iframe")))
        val mixedOrigin = form.children.map { it.copy(host = "www.facebook.com") }
        assertNull(matchFocusedChromeStudyForm(form.copy(children = mixedOrigin)))
    }

    @Test fun `Instagram rejects other forms and field layouts including a hidden password`() {
        val host = "www.instagram.com"
        val (username, password) = instagram
        for (wrongHost in listOf("instagram.com", "www.instagram.com:443", "www.facebook.com")) {
            assertNull(matchChromeStudyForm(wrongHost, "", instagram))
        }
        for (wrongName in listOf(null, "login_form", "signup")) {
            assertNull(matchChromeStudyForm(host, wrongName, instagram))
        }
        val mismatches = listOf(
            listOf(username),
            listOf(password, username),
            instagram + username,
            listOf(username.copy(id = null), password),
            listOf(username.copy(name = "email"), password),
            listOf(username, password.copy(hints = listOf("new-password"))),
            listOf(username, password.copy(eligible = false, explicitlyHidden = true)),
            listOf(username, password.copy(maxLength = 19)),
        )
        for (fields in mismatches) assertNull(matchChromeStudyForm(host, "", fields))
    }
}
