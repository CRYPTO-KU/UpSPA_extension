package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SteamStudySignInTest {
    private val host = "store.steampowered.com"
    private val accountName = ChromeFormField("«R6mp3dbaa»", "«R6mp3dbaa»", "text", emptyList())
    private val password = ChromeFormField("«R6mp3dbaaH1»", "«R6mp3dbaaH1»", "password", emptyList())
    private val credentials = listOf(accountName, password)
    private val currentAccount = ChromeFormField("_R_qr4dlbaa_", "_R_qr4dlbaa_", "text", emptyList())
    private val currentPassword = ChromeFormField("_R_qr4dlbaaH1_", "_R_qr4dlbaaH1_", "password", emptyList())

    @Test fun `Chrome 145 Steam pair preserves the exact host form and roles`() {
        val fields = listOf(currentAccount, currentPassword)
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://store.steampowered.com", StudyFillPurpose.SIGN_IN),
                listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
            ),
            matchSteamStudySignIn(host, "", fields),
        )
        assertNull(matchSteamStudySignIn("steamcommunity.com", "", fields))
        assertNull(matchSteamStudySignIn(host, "create_account", fields))
    }

    @Test fun `Steam rejects mixed pairs and changes to the observed Chrome 145 fields`() {
        for (fields in listOf(
            listOf(accountName, currentPassword),
            listOf(currentAccount, password),
            listOf(currentPassword, currentAccount),
            listOf(currentAccount.copy(name = ""), currentPassword),
            listOf(currentAccount, currentPassword.copy(hints = listOf("new-password"))),
            listOf(currentAccount, currentPassword, password),
        )) assertNull(matchSteamStudySignIn(host, "", fields))
    }

    @Test fun `matches the exact publisher identifiers and Chromium field name fallback`() {
        assertEquals(
            VerifiedChromeStudyRecipe(
                StudyDestination("https://store.steampowered.com", StudyFillPurpose.SIGN_IN),
                listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
            ),
            matchSteamStudySignIn(host, "", credentials),
        )
    }

    @Test fun `rejects other Steam hosts the join form and a missing form name`() {
        assertNull(matchSteamStudySignIn("steampowered.com", "", credentials))
        assertNull(matchSteamStudySignIn("steamcommunity.com", "", credentials))
        assertNull(matchSteamStudySignIn("help.steampowered.com", "", credentials))
        assertNull(matchSteamStudySignIn("$host:443", "", credentials))
        assertNull(matchSteamStudySignIn(host, null, credentials))
        assertNull(matchSteamStudySignIn(host, "create_account", credentials))
    }

    @Test fun `rejects generated ID drift and fields with no name fallback`() {
        val forms = listOf(
            listOf(accountName.copy(id = "«R7mp3dbaa»", name = "«R7mp3dbaa»"), password),
            listOf(accountName, password.copy(id = "«R7mp3dbaaH1»", name = "«R7mp3dbaaH1»")),
            listOf(accountName.copy(id = null, name = ""), password.copy(id = null, name = "")),
            listOf(accountName.copy(name = ""), password),
            listOf(accountName, password.copy(name = null)),
            listOf(password, accountName),
        )
        for (form in forms) assertNull(matchSteamStudySignIn(host, "", form))
    }

    @Test fun `rejects the header search verification fields and unexpected input metadata`() {
        val search = ChromeFormField("", "term", "text", listOf("off"))
        assertNull(matchSteamStudySignIn(host, "", listOf(search)))
        assertNull(matchSteamStudySignIn(host, "", listOf(search, password)))
        assertNull(matchSteamStudySignIn(host, "", credentials + ChromeFormField("code", "code", "text", emptyList())))

        val mismatches = listOf(
            password.copy(type = "text"),
            password.copy(hints = listOf("new-password")),
            password.copy(platformType = View.AUTOFILL_TYPE_LIST),
            password.copy(eligible = false),
            password.copy(explicitlyHidden = true),
            password.copy(maxLength = 20),
        )
        for (mismatch in mismatches) {
            assertNull(matchSteamStudySignIn(host, "", listOf(accountName, mismatch)))
        }
    }
}
