package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProtonStudySignUpTest {
    private val accountHost = "account.proton.me"
    private val challengeHost = "account-api.proton.me"
    private val formName = "account-form"
    private val hosts = listOf(accountHost, challengeHost, accountHost)
    private val visibleUsername = ChromeFormField("username", "username", "text", listOf("off"))
    private val hiddenUsername = visibleUsername.copy(eligible = false, explicitlyHidden = true)
    private val password = ChromeFormField("password", "password", "password", listOf("new-password"))
    private val fields = listOf(hiddenUsername, visibleUsername, password)

    @Test
    fun `an exact Proton signup form offers only the new password at its top level origin`() {
        val match = checkNotNull(matchProtonStudySignUp(accountHost, formName, hosts, fields))
        assertEquals(StudyDestination("https://account.proton.me", StudyFillPurpose.SIGN_UP), match.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW), match.fieldRoles)
        assertNull(match.stagedIdentifierIndex)
        assertNull(match.revealedFieldIndex)
    }

    @Test
    fun `the exception requires the exact form and explicit host on each ordered field`() {
        for (host in listOf(challengeHost, "mail.proton.me", "$accountHost.example.invalid", "$accountHost:443")) {
            assertNull(matchProtonStudySignUp(host, formName, hosts, fields))
        }
        for (name in listOf(null, "", "loginForm", "accountForm")) {
            assertNull(matchProtonStudySignUp(accountHost, name, hosts, fields))
        }
        for (fieldHosts in listOf(
            listOf(challengeHost, accountHost, accountHost),
            listOf(accountHost, accountHost, challengeHost),
            listOf(accountHost, accountHost, accountHost),
            listOf(accountHost, "account-api.proton.me.example.invalid", accountHost),
            listOf(accountHost, null, accountHost),
        )) {
            assertNull(matchProtonStudySignUp(accountHost, formName, fieldHosts, fields))
        }
    }

    @Test
    fun `the exception rejects extra missing reordered or changed inputs`() {
        for (otherFields in listOf(
            fields + password,
            fields.drop(1),
            listOf(visibleUsername, hiddenUsername, password),
            listOf(hiddenUsername.copy(explicitlyHidden = false), visibleUsername, password),
            listOf(hiddenUsername, visibleUsername.copy(id = "email"), password),
            listOf(hiddenUsername, visibleUsername.copy(eligible = false), password),
            listOf(hiddenUsername, visibleUsername, password.copy(hints = listOf("current-password"))),
            listOf(hiddenUsername, visibleUsername, password.copy(maxLength = 19)),
            listOf(hiddenUsername, visibleUsername, password.copy(eligible = false)),
        )) {
            assertNull(matchProtonStudySignUp(accountHost, formName, hosts, otherFields))
        }
        assertNull(matchProtonStudySignUp(accountHost, formName, hosts + accountHost, fields + password))
    }

    @Test
    fun `the shared Chrome verifier permits focus only on the same host password`() {
        val form = focusedForm(focus = 2)
        val match = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals(listOf(0, 1, 2), match.ids)
        assertEquals(listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW), match.recipe.fieldRoles)
        assertEquals(StudyFillPurpose.SIGN_UP, match.recipe.destination.purpose)
        assertEquals(ChromeMixedSignup(hosts, accountHost, 2), match.mixedSignup)

        assertNull(matchFocusedChromeStudyForm(focusedForm(focus = 0)))
        assertNull(matchFocusedChromeStudyForm(focusedForm(focus = 1)))
        assertNull(matchFocusedChromeStudyForm(focusedForm(focus = -1)))
        val (hiddenUsername, framedUsername, password) = form.children
        val insecureFrame = listOf(hiddenUsername, framedUsername.copy(scheme = "http"), password)
        val misplacedFrame = listOf(hiddenUsername.copy(host = challengeHost), framedUsername.copy(host = accountHost), password)
        assertNull(matchFocusedChromeStudyForm(form.copy(children = insecureFrame)))
        assertNull(matchFocusedChromeStudyForm(form.copy(children = misplacedFrame)))
    }

    private fun focusedForm(focus: Int): ChromeStudyNode<Int> = ChromeStudyNode(
        host = accountHost,
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to formName),
        children = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = hosts[index],
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to field.id.orEmpty(),
                    "name" to field.name.orEmpty(),
                    "type" to field.type.orEmpty(),
                    "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                    "maxlength" to "-1",
                ),
                hints = field.hints,
                id = index,
                autofillType = field.platformType,
                focused = index == focus,
                visible = !field.explicitlyHidden,
            )
        },
    )
}
