package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SteamStudySignupTest {
    private val host = "store.steampowered.com"
    private val shape = listOf(
        ChromeFormField("accountname", "accountname", "text", emptyList(), maxLength = 64),
        ChromeFormField(
            "choose_accountname", "choose_accountname", "select-one", emptyList(),
            platformType = View.AUTOFILL_TYPE_LIST, eligible = false, explicitlyHidden = true,
        ),
        ChromeFormField("password", "password", "password", listOf("off"), maxLength = 64),
        ChromeFormField("reenter_password", "reenter_password", "password", listOf("off"), maxLength = 64),
    )
    private val destination = StudyDestination("https://$host", StudyFillPurpose.SIGN_UP)

    @Test fun `Steam signup fills both passwords and leaves the account controls alone`() {
        val expected = VerifiedChromeStudyRecipe(
            destination,
            listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW, Role.PASSWORD_NEW),
        )
        assertEquals(expected, matchChromeStudyForm(host, "create_account", shape))
        for (passwordFocus in listOf(2, 3)) {
            val matched = checkNotNull(matchFocusedChromeStudyForm(form(passwordFocus)))
            assertEquals(expected, matched.recipe)
            assertEquals(listOf(0, 1, 2, 3), matched.ids)
        }
    }

    @Test fun `Steam signup requires exact HTTPS identity and a focused password`() {
        for (otherHost in listOf("steamcommunity.com", "store.steampowered.com:443", "example.test")) {
            assertNull(matchChromeStudyForm(otherHost, "create_account", shape))
        }
        assertNull(matchChromeStudyForm(host, "", shape))
        assertNull(matchChromeStudyForm(host, null, shape))
        assertNull(matchFocusedChromeStudyForm(form(0)))
        assertNull(matchFocusedChromeStudyForm(form(1)))
        val form = form(2)
        for (mismatch in listOf(form.children[3].copy(host = "example.test"), form.children[3].copy(scheme = "http"))) {
            assertNull(matchFocusedChromeStudyForm(form.copy(children = form.children.dropLast(1) + mismatch)))
        }
    }

    @Test fun `Steam signup rejects mismatched form controls`() {
        val (account, choices, password, confirmation) = shape
        val changedForms = listOf(
            listOf(account, password, confirmation),
            listOf(account, choices.copy(eligible = true, explicitlyHidden = false), password, confirmation),
            listOf(account, choices, password.copy(maxLength = 19), confirmation),
            listOf(account, choices, password, confirmation.copy(hints = listOf("current-password"))),
            listOf(account, choices, confirmation, password),
            shape + ChromeFormField("term", "term", "text", listOf("off")),
        )
        for (fields in changedForms) assertNull(matchChromeStudyForm(host, "create_account", fields))
    }

    @Test fun `Steam signup account name fits the observed field`() {
        assertTrue(destination.acceptsAccountIdentifier("UpSPA_Test1"))
        assertTrue(destination.acceptsAccountIdentifier("QA1"))
        assertTrue(destination.acceptsAccountIdentifier("x".repeat(64)))
        for (invalid in listOf(" ", "QA", "qa-steam", "qa.test", "qa@example.test", "Çase", "x".repeat(65))) {
            assertFalse(destination.acceptsAccountIdentifier(invalid))
        }
    }

    private fun form(focus: Int) = ChromeStudyNode(
        host = host,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to "create_account"),
        children = shape.mapIndexed { index, field ->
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
                autofillType = field.platformType,
                hints = field.hints,
                visible = !field.explicitlyHidden,
                focused = index == focus,
            )
        },
    )
}
