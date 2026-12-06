package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
