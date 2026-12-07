package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmazonStudyFormsTest {
    private val host = "www.amazon.com"
    private val signup = listOf(
        ChromeFormField("ap_customer_name", "customerName", "text", listOf("name"), maxLength = 50),
        ChromeFormField("ap_email", "email", "email", listOf("email"), maxLength = 64),
        ChromeFormField("ap_password", "password", "password", listOf("new-password"), maxLength = 1024),
    )
    private val retailSignIn = listOf(
        ChromeFormField(
            "claim-input-dropdown-select-element", "claim-input-dropdown-select-element", "select-one", listOf("off"),
            platformType = View.AUTOFILL_TYPE_LIST, eligible = false, explicitlyHidden = true,
        ),
        ChromeFormField("ap_email_login", "email", "text", listOf("webauthn")),
        ChromeFormField(
            "auth-credential-autofill-hint", "password", "password", emptyList(),
            maxLength = 1024, eligible = false, explicitlyHidden = true,
        ),
    )
    private val kdpSignIn = listOf(
        retailSignIn[0].copy(id = "auth-country-picker", name = "countryCode"),
        retailSignIn[1].copy(type = "email", maxLength = 128),
        retailSignIn[2].copy(id = "ap-credential-autofill-hint", hints = listOf("current-password")),
    )
    private val musicDesktopSignIn = listOf(
        kdpSignIn[1].copy(id = "ap_email"),
        kdpSignIn[2].copy(hints = emptyList()),
    )
    private val pairedSignIn = listOf(
        ChromeFormField("ap_email_login", "email", "email", emptyList(), maxLength = 128),
        ChromeFormField("ap_password", "password", "password", emptyList(), maxLength = 1024),
    )

    @Test
    fun `Amazon signup fills only the enrolled email and new password`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination(AMAZON_ORIGIN, StudyFillPurpose.SIGN_UP),
                listOf(Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW),
            ),
            matchChromeStudyForm(host, "register", signup),
        )
    }

    @Test
    fun `Amazon retail signup fills only the password when Chrome omits the email`() {
        val retail = listOf(signup.first(), signup.last())
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination(AMAZON_ORIGIN, StudyFillPurpose.SIGN_UP),
                listOf(Role.UNKNOWN, Role.PASSWORD_NEW),
            ),
            matchChromeStudyForm(host, "register", retail),
        )
        assertNull(matchChromeStudyForm("kdp.amazon.com", "register", retail))
        assertNull(matchChromeStudyForm(host, "register", listOf(retail.last(), retail.first())))
        assertNull(matchChromeStudyForm(host, "register", listOf(
            retail.first(), retail.last().copy(hints = listOf("current-password")),
        )))
    }

    @Test
    fun `Amazon signup rejects other hosts and changes to the observed registration fields`() {
        val (name, email, password) = signup
        assertNull(matchChromeStudyForm("kdp.amazon.com", "register", signup))
        assertNull(matchChromeStudyForm("amazon.com", "register", signup))
        assertNull(matchChromeStudyForm(host, "signIn", signup))

        for (rejected in listOf(
            listOf(email, password),
            listOf(name, email.copy(maxLength = 63), password),
            listOf(name, email, password.copy(hints = listOf("current-password"))),
            listOf(name, email, password.copy(eligible = false, explicitlyHidden = true)),
            signup + password.copy(id = "ap_password_check", name = "passwordCheck"),
        )) {
            assertNull(matchChromeStudyForm(host, "register", rejected))
        }
    }

    @Test
    fun `Amazon initial sign-in matches only the email in each publisher form`() {
        val expected = VerifiedChromeStudyRecipe(
            StudyDestination(AMAZON_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
            listOf(Role.UNKNOWN, Role.EMAIL, Role.UNKNOWN),
        )
        assertEquals(expected, matchChromeStudyForm(host, "signIn", retailSignIn))
        assertEquals(expected, matchChromeStudyForm(host, "signIn", kdpSignIn))
    }

    @Test
    fun `Amazon initial sign-in rejects visible auxiliary fields and mixed form variants`() {
        val (country, email, password) = retailSignIn
        assertNull(matchChromeStudyForm("kdp.amazon.com", "signIn", kdpSignIn))
        assertNull(matchChromeStudyForm(host, "register", retailSignIn))
        for (rejected in listOf(
            listOf(country.copy(eligible = true, explicitlyHidden = false), email, password),
            listOf(country, email, password.copy(eligible = true, explicitlyHidden = false)),
            listOf(country, email, kdpSignIn[2]),
            listOf(email, password),
        )) {
            assertNull(matchChromeStudyForm(host, "signIn", rejected))
        }
    }

    @Test
    fun `Amazon paired sign-in requires both editable credential controls on the enrolled host`() {
        val (email, password) = pairedSignIn
        val match = checkNotNull(matchChromeStudyForm(host, "signIn", pairedSignIn))
        assertEquals(StudyFillPurpose.SIGN_IN, match.destination.purpose)
        assertEquals(AMAZON_ORIGIN, match.destination.origin)
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_CURRENT), match.fieldRoles)
        assertFalse(match.destination.acceptsAccountIdentifier("15550100000"))
        assertTrue(match.destination.acceptsAccountIdentifier("study@example.invalid"))
        val maxAddress = "study@" + "a".repeat(59) + "." + "b".repeat(54) + ".invalid"
        assertEquals(128, maxAddress.length)
        assertTrue(match.destination.acceptsAccountIdentifier(maxAddress))
        assertFalse(match.destination.acceptsAccountIdentifier("a$maxAddress"))
        assertFalse(match.destination.acceptsAccountIdentifier("study|alt@example.invalid"))

        assertNull(matchChromeStudyForm("na.account.amazon.com", "signIn", pairedSignIn))
        assertNull(matchChromeStudyForm(host, "register", pairedSignIn))
        assertNull(matchChromeStudyForm(host, "signIn", listOf(password)))
        assertNull(matchChromeStudyForm(host, "signIn", pairedSignIn.reversed()))
        assertNull(matchChromeStudyForm(host, "signIn", listOf(email, retailSignIn.last())))
        assertNull(matchChromeStudyForm(host, "signIn", listOf(email, password.copy(hints = listOf("new-password")))))
        assertNull(matchChromeStudyForm(host, "signIn", listOf(email.copy(eligible = false), password)))
        assertNull(matchChromeStudyForm(host, "signIn", listOf(email, password.copy(eligible = false))))
    }

    @Test
    fun `Amazon paired sign-in cannot offer a password when the email has focus`() {
        assertNull(matchFocusedChromeStudyForm(pairedForm(focusedIndex = 0)))

        val form = pairedForm(focusedIndex = 1)
        val match = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals("ap_password", match.requiredFocusedFieldId)
        assertEquals(listOf("ap_email_login", "ap_password"), match.boundFieldIds)
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_CURRENT), match.recipe.fieldRoles)

        val (email, password) = form.children
        assertNull(matchFocusedChromeStudyForm(form.copy(children = listOf(email, password.copy(host = "kdp.amazon.com")))))
        assertNull(matchFocusedChromeStudyForm(form.copy(children = listOf(email, password.copy(id = email.id)))))
        assertNull(matchFocusedChromeStudyForm(form.copy(children = listOf(email, password.copy(visible = false)))))
    }

    @Test
    fun `Amazon Music Desktop sign-in offers only the saved email without a continuation`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination(AMAZON_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
                listOf(Role.EMAIL, Role.UNKNOWN),
            ),
            matchChromeStudyForm(host, "signIn", musicDesktopSignIn),
        )
    }

    @Test
    fun `Amazon Music Desktop sign-in requires the exact host and hidden helper`() {
        for (otherHost in listOf("amazon.com", "www.amazon.com.tr", "music.amazon.com")) {
            assertNull(matchChromeStudyForm(otherHost, "signIn", musicDesktopSignIn))
        }
        assertNull(matchChromeStudyForm(host, "register", musicDesktopSignIn))
        val (email, helper) = musicDesktopSignIn
        for (otherFields in listOf(
            listOf(email),
            listOf(helper, email),
            listOf(email.copy(maxLength = 127), helper),
            listOf(email, helper.copy(eligible = true, explicitlyHidden = false)),
            listOf(email, helper.copy(hints = listOf("current-password"))),
            musicDesktopSignIn + retailSignIn.first(),
        )) {
            assertNull(matchChromeStudyForm(host, "signIn", otherFields))
        }
    }

    private fun pairedForm(focusedIndex: Int): ChromeStudyNode<String> = ChromeStudyNode(
        tag = "form",
        host = host,
        scheme = "https",
        attributes = listOf("name" to "signIn"),
        children = pairedSignIn.mapIndexed { index, field ->
            val id = checkNotNull(field.id)
            ChromeStudyNode(
                id = id,
                tag = "input",
                host = host,
                scheme = "https",
                attributes = listOf(
                    "id" to id,
                    "name" to checkNotNull(field.name),
                    "type" to checkNotNull(field.type),
                    "maxlength" to checkNotNull(field.maxLength).toString(),
                ),
                autofillType = View.AUTOFILL_TYPE_TEXT,
                hints = field.hints,
                focused = index == focusedIndex,
            )
        },
    )
}
