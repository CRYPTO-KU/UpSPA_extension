package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeStudyAutofillTest {
    @Test
    fun `stock Chrome requires a current approved signer and third-party Autofill support`() {
        assertTrue(isStudyChrome(STUDY_CHROME_PACKAGE, STUDY_CHROME_SIGNER, 135))
        assertFalse(isStudyChrome("com.chrome.beta", STUDY_CHROME_SIGNER, 135))
        assertFalse(isStudyChrome(STUDY_CHROME_PACKAGE, null, 135))
        assertFalse(isStudyChrome(STUDY_CHROME_PACKAGE, "0".repeat(64), 135))
        assertFalse(isStudyChrome(STUDY_CHROME_PACKAGE, STUDY_CHROME_SIGNER, 134))
    }

    @Test
    fun `focused form carries exact catalog origin and ordered field ids`() {
        val matched = matchFocusedChromeStudyForm(root()) ?: error("Expected focused login form")
        assertEquals("www.overleaf.com", matched.hostname)
        assertEquals("loginForm", matched.formName)
        assertEquals(StudyDestination("https://www.overleaf.com", StudyFillPurpose.SIGN_IN), matched.recipe.destination)
        assertEquals(listOf("email", "password"), matched.ids)
    }

    @Test
    fun `form and each input require the exact HTTPS hostname`() {
        assertNull(matchFocusedChromeStudyForm(root(login.copy(scheme = null))))
        assertNull(matchFocusedChromeStudyForm(root(login.copy(scheme = "http"))))
        assertNull(matchFocusedChromeStudyForm(root(login.copy(host = "www.overleaf.com:443"))))
        assertNull(matchFocusedChromeStudyForm(root(login.copy(host = "overleaf.com"))))
        assertNull(matchFocusedChromeStudyForm(withPassword(password.copy(host = null))))
        assertNull(matchFocusedChromeStudyForm(withPassword(password.copy(host = "other.invalid"))))
        assertNull(matchFocusedChromeStudyForm(root().copy(host = "other.invalid", scheme = "https")))
    }

    @Test
    fun `ambiguous or hidden addressable fields are rejected`() {
        assertNull(matchFocusedChromeStudyForm(root().copy(visible = false)))
        assertNull(matchFocusedChromeStudyForm(withPassword(password.copy(visible = false))))
        assertNull(matchFocusedChromeStudyForm(withPassword(password.copy(id = email.id))))
        assertNull(matchFocusedChromeStudyForm(withPassword(password.copy(focused = true))))
        assertNull(matchFocusedChromeStudyForm(ChromeStudyNode(children = listOf(login, email))))
        assertNull(matchFocusedChromeStudyForm(ChromeStudyNode(tag = "iframe", children = listOf(login))))
    }

    @Test
    fun `Android opt-outs prevent filling fields or descendants`() {
        assertNull(matchFocusedChromeStudyForm(withPassword(password.copy(importance = View.IMPORTANT_FOR_AUTOFILL_NO))))
        val excluded = root().copy(importance = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS)
        assertNull(matchFocusedChromeStudyForm(excluded))
    }

    @Test
    fun `Chrome must report visible inputs that can hold the generated password`() {
        val hidden = password.copy(attributes = password.attributes + ("visibility" to "invisible"))
        assertNull(matchFocusedChromeStudyForm(withPassword(hidden)))
        val short = password.copy(attributes = password.attributes + ("maxlength" to "19"))
        assertNull(matchFocusedChromeStudyForm(withPassword(short)))
        val enough = password.copy(attributes = password.attributes + ("maxlength" to "20"))
        assertNotNull(matchFocusedChromeStudyForm(withPassword(enough)))
    }

    @Test
    fun `Chrome signed no-limit sentinel permits an otherwise exact form`() {
        val unbounded = listOf(email, password).map { field ->
            field.copy(attributes = field.attributes + ("maxlength" to "-1"))
        }
        assertNotNull(matchFocusedChromeStudyForm(root(login.copy(children = unbounded))))
        for (invalid in listOf("-2", "0", "unknown")) {
            val field = password.copy(attributes = password.attributes + ("maxlength" to invalid))
            assertNull(matchFocusedChromeStudyForm(withPassword(field)))
        }
    }

    @Test
    fun `conflicting HTML attributes and Autofill hints are rejected`() {
        assertNull(matchFocusedChromeStudyForm(root(login.copy(attributes = login.attributes + ("name" to "registerForm")))))
        val duplicate = password.copy(attributes = password.attributes + ("name" to "confirmation"))
        assertNull(matchFocusedChromeStudyForm(withPassword(duplicate)))
        val conflictingRole = password.copy(attributes = password.attributes + ("autocomplete" to "new-password"))
        assertNull(matchFocusedChromeStudyForm(withPassword(conflictingRole)))
    }

    @Test
    fun `identifier first screens cannot qualify for paired password fill`() {
        // Netflix reports both controls in the first-stage request even though its real password entry is later.
        val netflix = listOf(
            ChromeFormField("_R_2lakqlakqlaklallaqlamlemim_", "userLoginId", "text", listOf("email")),
            ChromeFormField("_R_2kqlalakqlaklallaqlamlemim_", "password", "password", listOf("password")),
        )
        val wordPress = listOf(
            ChromeFormField("usernameOrEmail", "usernameOrEmail", "text", listOf("username")),
            ChromeFormField("password", "password", "password", listOf("current-password"), eligible = false),
        )
        assertNull(matchChromeStudyForm("www.netflix.com", "", netflix))
        assertNull(matchChromeStudyForm("wordpress.com", "", wordPress))
    }

    @Test
    fun `Proton Chrome qualifies only its focused username for identifier delivery`() {
        val result = matchFocusedChromeStudyForm(root(protonLogin)) ?: error("Expected the Proton identifier step")
        assertEquals(StudyDestination(PROTON_ACCOUNT_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY), result.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.USERNAME), result.recipe.fieldRoles)
        assertEquals(listOf("username"), result.ids)
        assertEquals(uniffi.upspa_mobile_ffi.StudyFormV1.USERNAME_STEP, result.recipe.destination.purpose.engineForm)
    }

    @Test
    fun `Proton rejects different hosts, forms, framed requests and field shapes`() {
        val identifier = protonLogin.children.single()
        val wrongHost = "account-api.proton.me"
        val wrongHosts = protonLogin.copy(host = wrongHost, children = listOf(identifier.copy(host = wrongHost)))
        val unqualifiedPassword = input("password", "current-password").copy(host = protonLogin.host)
        val rejected = listOf(
            root(wrongHosts),
            root(protonLogin.copy(attributes = listOf("name" to "account-form"))),
            root(protonLogin.copy(scheme = "http")),
            root(protonLogin.copy(children = listOf(identifier.copy(host = wrongHost)))),
            root(protonLogin.copy(children = listOf(identifier.copy(visible = false)))),
            root(protonLogin.copy(children = listOf(identifier.copy(hints = listOf("email"))))),
            root(protonLogin.copy(children = listOf(identifier, unqualifiedPassword.copy(visible = false)))),
            root(protonLogin.copy(children = listOf(unqualifiedPassword.copy(focused = true)))),
            ChromeStudyNode(tag = "iframe", children = listOf(protonLogin)),
        )
        rejected.forEach { assertNull(matchFocusedChromeStudyForm(it)) }
    }

    private val email = input("email", "username").copy(focused = true)
    private val password = input("password", "current-password")
    private val login = ChromeStudyNode(
        host = "www.overleaf.com",
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to "loginForm"),
        children = listOf(email, password),
    )
    private val protonLogin = login.copy(
        host = "account.proton.me",
        children = listOf(
            input("username", "username").copy(
                host = "account.proton.me",
                focused = true,
                attributes = listOf("name" to "username", "id" to "username", "type" to "text"),
            ),
        ),
    )

    private fun root(form: ChromeStudyNode<String> = login) = ChromeStudyNode(children = listOf(form))

    private fun withPassword(field: ChromeStudyNode<String>) = root(login.copy(children = listOf(email, field)))

    private fun input(key: String, hint: String) = ChromeStudyNode(
        host = "www.overleaf.com",
        scheme = "https",
        tag = "input",
        attributes = listOf("name" to key, "id" to key, "type" to key),
        hints = listOf(hint),
        id = key,
        autofillType = View.AUTOFILL_TYPE_TEXT,
    )
}
