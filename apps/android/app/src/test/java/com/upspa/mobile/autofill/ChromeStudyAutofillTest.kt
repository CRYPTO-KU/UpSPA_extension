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
    fun `authenticated Chrome Main requires exactly its declared tabbed activity target`() {
        val caller = "com.android.chrome/com.google.android.apps.chrome.Main"
        val tabbedActivity = "org.chromium.chrome.browser.ChromeTabbedActivity"
        val target = "com.android.chrome/$tabbedActivity"
        val identity = ChromeStudyIdentity("idmsa.apple.com", "", 123L)
        assertTrue(matchesChromeStudyCallerAlias(caller, target, identity) { tabbedActivity })
        assertFalse(matchesChromeStudyCallerAlias(caller, target, identity) { null })
        assertFalse(matchesChromeStudyCallerAlias(caller, target, identity) {
            "org.chromium.chrome.browser.customtabs.CustomTabActivity"
        })
    }

    @Test
    fun `caller alias cannot bind unverified Chrome or substitute another component`() {
        val caller = "com.android.chrome/com.google.android.apps.chrome.Main"
        val tabbedActivity = "org.chromium.chrome.browser.ChromeTabbedActivity"
        val target = "com.android.chrome/$tabbedActivity"
        val identity = ChromeStudyIdentity("idmsa.apple.com", "", 123L)
        val mustNotResolve: () -> String? = { error("Unexpected package-manager alias resolution") }
        assertFalse(matchesChromeStudyCallerAlias(caller, target, null, mustNotResolve))
        assertFalse(matchesChromeStudyCallerAlias(target, caller, identity, mustNotResolve))
        assertFalse(matchesChromeStudyCallerAlias(
            "com.android.chrome/org.chromium.chrome.browser.customtabs.CustomTabActivity",
            target, identity, mustNotResolve,
        ))
        assertFalse(matchesChromeStudyCallerAlias(
            caller, "com.android.chrome/org.chromium.chrome.browser.ChromeTabbedActivity2", identity, mustNotResolve,
        ))
        assertFalse(matchesChromeStudyCallerAlias(
            "com.chrome.beta/com.google.android.apps.chrome.Main", target, identity, mustNotResolve,
        ))
        assertFalse(matchesChromeStudyCallerAlias(
            caller, "com.chrome.beta/$tabbedActivity", identity, mustNotResolve,
        ))
        assertFalse(matchesChromeStudyCallerAlias(
            "com.upspa.mobile.fixtures/com.upspa.mobile.fixtures.StudySignInActivity",
            "com.upspa.mobile.fixtures/com.upspa.mobile.fixtures.StudySignUpActivity", identity, mustNotResolve,
        ))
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
    fun `Apple sign in binds the exact request host to the enrolled Apple Account origin`() {
        val request = root(appleLogin).copy(host = "idmsa.apple.com", scheme = "https")
        val match = checkNotNull(matchFocusedChromeStudyForm(request))
        assertEquals("idmsa.apple.com", match.hostname)
        assertEquals("", match.formName)
        assertEquals(StudyDestination("https://account.apple.com", StudyFillPurpose.SIGN_IN), match.recipe.destination)
        assertEquals(listOf("account_name_text_field", "password_text_field"), match.ids)
        assertEquals(
            listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
            match.recipe.fieldRoles,
        )
    }

    @Test
    fun `Apple sign in rejects other Apple hosts and conflicting host evidence`() {
        for (host in listOf("account.apple.com", "appleid.apple.com", "idmsa.apple.com.example.invalid")) {
            val otherHost = appleLogin.copy(host = host, children = appleLogin.children.map { it.copy(host = host) })
            assertNull(host, matchFocusedChromeStudyForm(root(otherHost)))
        }
        val mixedHosts = appleLogin.copy(children = listOf(
            appleLogin.children.first(),
            appleLogin.children.last().copy(host = "account.apple.com"),
        ))
        assertNull(matchFocusedChromeStudyForm(root(mixedHosts)))
        assertNull(matchFocusedChromeStudyForm(root(appleLogin).copy(host = "account.apple.com", scheme = "https")))
        assertNull(matchFocusedChromeStudyForm(root(appleLogin).copy(tag = "iframe")))
    }

    @Test
    fun `Apple sign in requires both visible credentials in the observed form`() {
        val (identifier, currentPassword) = appleLogin.children
        val rejected = listOf(
            appleLogin.copy(attributes = emptyList()),
            appleLogin.copy(attributes = listOf("name" to "other")),
            appleLogin.copy(children = listOf(identifier)),
            appleLogin.copy(children = listOf(identifier, currentPassword.copy(visible = false))),
            appleLogin.copy(children = listOf(identifier, currentPassword.copy(hints = listOf("new-password")))),
        )
        rejected.forEach { assertNull(matchFocusedChromeStudyForm(root(it))) }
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
    fun `WordPress rejects the identifier form without its observed visibility state`() {
        val wordPress = listOf(
            ChromeFormField("usernameOrEmail", "usernameOrEmail", "text", listOf("username")),
            ChromeFormField("password", "password", "password", listOf("current-password"), eligible = false),
        )
        assertNull(matchChromeStudyForm("wordpress.com", "", wordPress))
    }

    @Test
    fun `Netflix allows only the focused identifier on the observed initial login form`() {
        val host = "www.netflix.com"
        val contact = input("userLoginId", "email").copy(
            host = host,
            focused = true,
            attributes = listOf(
                "id" to "_R_2lakqlakqlaklallaqlamlemim_", "name" to "userLoginId", "type" to "text",
                "visibility" to "visible", "maxlength" to "-1",
            ),
        )
        val initialPassword = input("password", "password").copy(
            host = host,
            attributes = listOf(
                "id" to "_R_2kqlalakqlaklallaqlamlemim_", "name" to "password", "type" to "password",
                "visibility" to "visible", "maxlength" to "-1",
            ),
        )
        val form = login.copy(host = host, attributes = listOf("name" to ""), children = listOf(contact, initialPassword))
        val match = checkNotNull(matchFocusedChromeStudyForm(root(form)))
        assertEquals(StudyDestination("https://www.netflix.com", StudyFillPurpose.IDENTIFIER_ONLY), match.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.UNKNOWN), match.recipe.fieldRoles)
        assertNull(match.stagedIdentifierId)
        assertNull(match.recipe.revealedFieldIndex)

        val otherHost = "netflix.com"
        val rejected = listOf(
            form.copy(host = otherHost, children = form.children.map { it.copy(host = otherHost) }),
            form.copy(children = listOf(contact, initialPassword.copy(host = otherHost))),
            form.copy(children = listOf(contact)),
            form.copy(children = listOf(contact.copy(focused = false), initialPassword.copy(focused = true))),
            form.copy(children = listOf(contact, initialPassword.copy(hints = listOf("current-password")))),
        )
        rejected.forEach { candidate -> assertNull(matchFocusedChromeStudyForm(root(candidate))) }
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

    @Test
    fun `Proton Chrome requires explicit confirmation when the password form replaces the username`() {
        val initialUsername = protonLogin.children.single()
        val replacementUsername = initialUsername.copy(
            id = "replacement-username",
            visible = false,
            focused = false,
            hints = emptyList(),
            attributes = initialUsername.attributes + listOf("visibility" to "invisible", "maxlength" to "-1"),
        )
        val focusedPassword = password.copy(
            host = protonLogin.host,
            focused = true,
            attributes = password.attributes + listOf("visibility" to "visible", "maxlength" to "-1"),
        )
        val passwordForm = protonLogin.copy(children = listOf(replacementUsername, focusedPassword))

        val match = checkNotNull(matchFocusedChromeStudyForm(root(passwordForm)))
        assertEquals(StudyDestination(PROTON_ACCOUNT_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD), match.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.UNKNOWN, FieldClassifier.Role.PASSWORD_CURRENT), match.recipe.fieldRoles)
        assertEquals("replacement-username", match.stagedIdentifierId)

        val shortPassword = focusedPassword.copy(
            attributes = focusedPassword.attributes.filterNot { it.first == "maxlength" } + ("maxlength" to "19"),
        )
        val otherHost = "mail.proton.me"
        val rejected = listOf(
            passwordForm.copy(host = otherHost, children = passwordForm.children.map { it.copy(host = otherHost) }),
            passwordForm.copy(attributes = listOf("name" to "signupForm")),
            passwordForm.copy(children = listOf(replacementUsername.copy(visible = true), focusedPassword)),
            passwordForm.copy(children = listOf(replacementUsername.copy(hints = listOf("username")), focusedPassword)),
            passwordForm.copy(children = listOf(replacementUsername.copy(host = otherHost), focusedPassword)),
            passwordForm.copy(children = listOf(replacementUsername.copy(focused = true), focusedPassword.copy(focused = false))),
            passwordForm.copy(children = listOf(replacementUsername, focusedPassword.copy(hints = listOf("new-password")))),
            passwordForm.copy(children = listOf(replacementUsername, shortPassword)),
        )
        rejected.forEach { assertNull(matchFocusedChromeStudyForm(root(it))) }
    }

    @Test
    fun `Box identifier fill is tied to the enrolled account host and exact login form`() {
        val boxHost = "account.box.com"
        val field = input("login-email", "username").copy(
            host = boxHost,
            focused = true,
            attributes = listOf("name" to "login", "id" to "login-email", "type" to "text"),
        )
        val form = login.copy(host = boxHost, attributes = listOf("name" to "login-form"), children = listOf(field))
        val matched = matchFocusedChromeStudyForm(root(form)) ?: error("Expected the enrolled Box identifier form")
        assertEquals(StudyDestination(BOX_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY), matched.recipe.destination)
        assertEquals(listOf("login-email"), matched.ids)
        assertEquals(listOf(FieldClassifier.Role.USERNAME), matched.recipe.fieldRoles)

        val otherHost = "app.box.com"
        val otherForm = form.copy(host = otherHost, children = listOf(field.copy(host = otherHost)))
        assertNull(matchFocusedChromeStudyForm(root(otherForm)))
        assertNull(matchFocusedChromeStudyForm(root(form.copy(children = listOf(field.copy(id = null))))))
    }

    @Test
    fun `Adobe EmailForm qualifies the email and excludes the hidden password`() {
        val adobeHost = "auth.services.adobe.com"
        val email = input("email", "email").copy(
            host = adobeHost,
            focused = true,
            attributes = listOf("name" to "username", "id" to "EmailPage-EmailField", "type" to "email"),
            hints = listOf("email", "webauthn"),
        )
        val hidden = password.copy(
            host = adobeHost,
            visible = false,
            attributes = listOf("name" to "passwd", "id" to "", "type" to "password", "visibility" to "invisible"),
        )
        val form = login.copy(
            host = adobeHost, attributes = listOf("name" to "EmailForm"), children = listOf(email, hidden),
        )
        val matched = matchFocusedChromeStudyForm(root(form)) ?: error("Expected the Adobe identifier form")
        assertEquals(StudyDestination(ADOBE_ORIGIN, StudyFillPurpose.USERNAME_STEP), matched.recipe.destination)
        assertEquals(listOf("email", "password"), matched.ids)
        assertEquals(listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.UNKNOWN), matched.recipe.fieldRoles)

        val visiblePassword = form.copy(children = listOf(email, hidden.copy(visible = true)))
        val passwordFocused = form.copy(children = listOf(email.copy(focused = false), hidden.copy(focused = true)))
        assertNull(matchFocusedChromeStudyForm(root(visiblePassword)))
        assertNull(matchFocusedChromeStudyForm(root(passwordFocused)))
        assertNull(matchFocusedChromeStudyForm(root(form.copy(children = listOf(email)))))
    }

    @Test
    fun `Asana login email form authorizes only the focused email field`() {
        val host = "app.asana.com"
        val field = input("lui_0", "username").copy(
            host = host,
            focused = true,
            attributes = listOf("name" to "e", "id" to "lui_0", "type" to "email"),
        )
        val form = login.copy(host = host, attributes = listOf("name" to "loginEmailForm"), children = listOf(field))
        val match = checkNotNull(matchFocusedChromeStudyForm(root(form)))
        assertEquals(StudyDestination("https://app.asana.com", StudyFillPurpose.IDENTIFIER_ONLY), match.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.EMAIL), match.recipe.fieldRoles)
        assertEquals(listOf("lui_0"), match.ids)
        assertNull(match.stagedIdentifierId)

        val signupHost = "asana.com"
        val wrongHost = form.copy(host = signupHost, children = listOf(field.copy(host = signupHost)))
        val otherForm = form.copy(attributes = listOf("name" to "loginPasswordForm"))
        val wrongField = field.copy(attributes = field.attributes.map { if (it.first == "id") "id" to "lui_1" else it })
        val withPassword = form.copy(children = listOf(field, password.copy(host = host)))
        listOf(wrongHost, otherForm, form.copy(children = listOf(wrongField)), withPassword).forEach {
            assertNull(matchFocusedChromeStudyForm(root(it)))
        }
    }

    @Test
    fun `Spotify uses the same enrolled origin in Chrome and the Android app`() {
        val host = "accounts.spotify.com"
        val username = input("username", "username").copy(
            host = host,
            focused = true,
            attributes = listOf("name" to "username", "id" to "username", "type" to "text"),
        )
        val form = login.copy(host = host, attributes = listOf("name" to ""), children = listOf(username))
        val match = checkNotNull(matchFocusedChromeStudyForm(root(form)))
        assertEquals(StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY), match.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.EMAIL), match.recipe.fieldRoles)
        assertEquals(listOf("username"), match.ids)
        assertNull(match.stagedIdentifierId)

        val signupHost = "www.spotify.com"
        val wrongHost = form.copy(host = signupHost, children = listOf(username.copy(host = signupHost)))
        val named = form.copy(attributes = listOf("name" to "signin"))
        val withHiddenPassword = form.copy(children = listOf(username, password.copy(host = host, visible = false)))
        listOf(wrongHost, named, withHiddenPassword).forEach { candidate ->
            assertNull(matchFocusedChromeStudyForm(root(candidate)))
        }

        val spotifyPassword = password.copy(
            host = host,
            focused = true,
            attributes = listOf("name" to "password", "id" to "password", "type" to "password"),
        )
        val paired = form.copy(children = listOf(username.copy(focused = false), spotifyPassword))
        val signIn = checkNotNull(matchFocusedChromeStudyForm(root(paired)))
        assertEquals(StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.SIGN_IN), signIn.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.PASSWORD_CURRENT), signIn.recipe.fieldRoles)
        assertNull(matchFocusedChromeStudyForm(root(paired.copy(children = listOf(
            username.copy(focused = false),
            spotifyPassword.copy(host = signupHost),
        )))))
        assertNull(matchFocusedChromeStudyForm(root(paired.copy(children = listOf(
            username.copy(focused = false),
            spotifyPassword.copy(hints = listOf("new-password")),
        )))))
    }

    @Test
    fun `Google Account only authorizes the visible identifier on its exact HTTPS form`() {
        val host = "accounts.google.com"
        val identifier = input("identifierId", "username").copy(
            host = host,
            focused = true,
            hints = listOf("username", "webauthn"),
            attributes = listOf(
                "id" to "identifierId", "name" to "identifier", "type" to "text",
                "visibility" to "visible", "maxlength" to "-1",
            ),
        )
        val passwordHelper = input("hiddenPassword", "").copy(
            host = host,
            visible = false,
            hints = emptyList(),
            attributes = listOf(
                "id" to "", "name" to "hiddenPassword", "type" to "password",
                "visibility" to "invisible", "maxlength" to "-1",
            ),
        )
        val textHelper = input("ca", "off").copy(
            host = host,
            visible = false,
            attributes = listOf(
                "id" to "ca", "name" to "ca", "type" to "text",
                "visibility" to "invisible", "maxlength" to "-1",
            ),
        )
        val form = login.copy(
            host = host,
            attributes = listOf("name" to ""),
            children = listOf(identifier, passwordHelper, textHelper),
        )
        val match = checkNotNull(matchFocusedChromeStudyForm(root(form)))
        assertEquals(StudyDestination("https://accounts.google.com", StudyFillPurpose.IDENTIFIER_ONLY), match.recipe.destination)
        assertEquals(
            listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.UNKNOWN, FieldClassifier.Role.UNKNOWN),
            match.recipe.fieldRoles,
        )
        assertEquals(listOf("identifierId", "hiddenPassword", "ca"), match.ids)
        assertNull(match.stagedIdentifierId)
        assertNull(match.recipe.revealedFieldIndex)

        val otherHost = "mail.google.com"
        val rejected = listOf(
            form.copy(host = otherHost, children = form.children.map { it.copy(host = otherHost) }),
            form.copy(children = listOf(identifier, passwordHelper)),
            form.copy(children = listOf(identifier, passwordHelper.copy(visible = true), textHelper)),
            form.copy(children = listOf(identifier, passwordHelper, textHelper.copy(hints = emptyList()))),
            form.copy(children = listOf(identifier.copy(focused = false), passwordHelper, textHelper.copy(focused = true))),
            form.copy(children = listOf(identifier, passwordHelper, textHelper.copy(host = otherHost))),
        )
        rejected.forEach { candidate -> assertNull(matchFocusedChromeStudyForm(root(candidate))) }
    }

    @Test
    fun `Zoom Chrome fills the identifier without authorizing the password step`() {
        val host = "zoom.us"
        val identifier = input("email", "off").copy(
            host = host,
            focused = true,
            attributes = listOf(
                "id" to "email", "name" to "account", "type" to "text",
                "autocomplete" to "off", "visibility" to "visible", "maxlength" to "128",
            ),
        )
        val hidden = input("password", "off").copy(
            host = host,
            visible = false,
            attributes = listOf(
                "id" to "", "name" to "password", "type" to "password",
                "autocomplete" to "off", "visibility" to "invisible", "maxlength" to "-1",
            ),
        )
        val form = login.copy(host = host, attributes = listOf("name" to ""), children = listOf(identifier, hidden))
        val match = checkNotNull(matchFocusedChromeStudyForm(root(form)))
        assertEquals(StudyDestination(ZOOM_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY), match.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.UNKNOWN), match.recipe.fieldRoles)
        assertEquals(listOf("email", "password"), match.ids)
        assertNull(match.stagedIdentifierId)

        val revealed = hidden.copy(visible = true, focused = true)
        val passwordStep = form.copy(children = listOf(identifier.copy(focused = false), revealed))
        assertNull(matchFocusedChromeStudyForm(root(passwordStep)))
        val birthYear = input("year", "bday-year").copy(host = host, focused = true)
        assertNull(matchFocusedChromeStudyForm(root(form.copy(children = listOf(birthYear)))))
        val otherHost = "account.zoom.us"
        assertNull(matchFocusedChromeStudyForm(root(form.copy(
            host = otherHost, children = listOf(identifier.copy(host = otherHost), hidden.copy(host = otherHost)),
        ))))
    }

    @Test
    fun `eBay stages its identifier and recognizes the same form when the password becomes visible`() {
        val fields = listOf(
            ChromeFormField("userid", "userid", "text", listOf("username", "webauthn"), maxLength = 64),
            ChromeFormField(
                "pass", "pass", "password", listOf("current-password"), maxLength = 64,
                eligible = false, explicitlyHidden = true,
            ),
        )
        val match = matchChromeStudyForm("signin.ebay.com", "signin-form", fields)
            ?: error("Expected the eBay identifier form")
        assertEquals(StudyDestination(EBAY_ORIGIN, StudyFillPurpose.USERNAME_STEP), match.destination)
        assertEquals(listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.UNKNOWN), match.fieldRoles)
        assertEquals(0, match.stagedIdentifierIndex)
        assertNull(matchChromeStudyForm("signup.ebay.com", "signin-form", fields))
        val visible = fields.last().copy(eligible = true, explicitlyHidden = false)
        val passwordStep = listOf(fields.first(), visible)
        val returning = checkNotNull(matchChromeStudyForm("signin.ebay.com", "signin-form", passwordStep))
        assertEquals(StudyDestination(EBAY_ORIGIN, StudyFillPurpose.PASSWORD_STEP), returning.destination)
        assertEquals(listOf(FieldClassifier.Role.UNKNOWN, FieldClassifier.Role.PASSWORD_CURRENT), returning.fieldRoles)
        assertEquals(0, returning.stagedIdentifierIndex)
        assertEquals(1, returning.requiredFocusedFieldIndex)
        assertNull(matchChromeStudyForm("signup.ebay.com", "signin-form", passwordStep))
        assertNull(matchChromeStudyForm("signin.ebay.com", "another-form", passwordStep))
        assertNull(matchChromeStudyForm("signin.ebay.com", "signin-form", listOf(visible)))
        assertNull(matchChromeStudyForm("signin.ebay.com", "signin-form", passwordStep.reversed()))
        val hiddenIdentifier = fields.first().copy(eligible = false, explicitlyHidden = true)
        val revealed = visible.copy(eligible = false, revealedAfterSnapshot = true)
        val retained = checkNotNull(matchChromeStudyForm("signin.ebay.com", "signin-form", listOf(hiddenIdentifier, revealed)))
        assertEquals(0, retained.stagedIdentifierIndex)
        assertEquals(1, retained.revealedFieldIndex)
        assertEquals(1, retained.requiredFocusedFieldIndex)
        assertEquals(StudyFillPurpose.PASSWORD_STEP, retained.destination.purpose)
        assertNull(matchChromeStudyForm("signin.ebay.com", "signin-form", listOf(hiddenIdentifier, fields.last())))
        assertTrue(returning.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertTrue(returning.destination.acceptsAccountIdentifier("study-account"))
        assertFalse(returning.destination.acceptsAccountIdentifier(" study-account"))
        assertFalse(returning.destination.acceptsAccountIdentifier("study|account"))
        assertFalse(returning.destination.acceptsAccountIdentifier("a".repeat(65)))
    }

    @Test
    fun `eBay accepts its identifier with or without the passkey hint and no other hint`() {
        fun form(hints: List<String>, passwordVisible: Boolean) = listOf(
            ChromeFormField("userid", "userid", "text", hints, maxLength = 64),
            ChromeFormField(
                "pass", "pass", "password", listOf("current-password"), maxLength = 64,
                eligible = passwordVisible, explicitlyHidden = !passwordVisible,
            ),
        )
        fun match(fields: List<ChromeFormField>, host: String = "signin.ebay.com", name: String = "signin-form") =
            matchChromeStudyForm(host, name, fields)

        // Chrome 149 reported only the username hint on 2026-12-18.
        for (hints in listOf(listOf("username"), listOf("username", "webauthn"))) {
            assertEquals(
                StudyDestination(EBAY_ORIGIN, StudyFillPurpose.USERNAME_STEP),
                match(form(hints, passwordVisible = false))?.destination,
            )
            assertEquals(
                StudyDestination(EBAY_ORIGIN, StudyFillPurpose.PASSWORD_STEP),
                match(form(hints, passwordVisible = true))?.destination,
            )
        }
        for (hints in listOf(emptyList(), listOf("off"), listOf("email"), listOf("webauthn"), listOf("webauthn", "username"))) {
            assertNull(match(form(hints, passwordVisible = false)))
            assertNull(match(form(hints, passwordVisible = true)))
        }
        val plain = form(listOf("username"), passwordVisible = false)
        assertNull(match(plain, host = "signup.ebay.com"))
        assertNull(match(plain, name = "another-form"))
        assertNull(match(listOf(plain.first().copy(maxLength = 65), plain.last())))
        assertNull(match(listOf(plain.first().copy(id = "other"), plain.last())))
    }

    @Test
    fun `eBay password continuation binds the original fields and selected account`() {
        val host = "signin.ebay.com"
        val identifier = input("userid", "username").copy(
            host = host, focused = true, hints = listOf("username", "webauthn"),
            attributes = listOf("name" to "userid", "id" to "userid", "type" to "text", "maxlength" to "64"),
        )
        val password = input("pass", "current-password").copy(
            host = host,
            attributes = listOf("name" to "pass", "id" to "pass", "type" to "password", "maxlength" to "64"),
        )
        val initial = ChromeStudyNode(
            host = host, scheme = "https", tag = "form", attributes = listOf("name" to "signin-form"),
            children = listOf(identifier, password.copy(visible = false)),
        )
        val returning = initial.copy(children = listOf(identifier.copy(focused = false), password.copy(focused = true)))
        val initialMatch = checkNotNull(matchFocusedChromeStudyForm(root(initial)))
        val returningMatch = checkNotNull(matchFocusedChromeStudyForm(root(returning)))
        val initialIds = checkNotNull(initialMatch.boundFieldIds)
        assertEquals(listOf("userid", "pass"), initialIds)
        assertEquals(initialIds, returningMatch.boundFieldIds)
        assertEquals("pass", returningMatch.requiredFocusedFieldId)
        assertNull(matchFocusedChromeStudyForm(root(initial.copy(children = listOf(identifier, password)))))

        val hiddenIdentifier = identifier.copy(focused = false, visible = false)
        val staleVisibility = password.copy(focused = true, attributes = password.attributes + ("visibility" to "invisible"))
        val revealed = returning.copy(children = listOf(hiddenIdentifier, staleVisibility))
        val revealedMatch = checkNotNull(matchFocusedChromeStudyForm(root(revealed)))
        assertEquals(initialIds, revealedMatch.boundFieldIds)
        assertEquals("pass", revealedMatch.requiredFocusedFieldId)
        val stillHidden = revealed.copy(children = listOf(hiddenIdentifier, staleVisibility.copy(visible = false)))
        assertNull(matchFocusedChromeStudyForm(root(stillHidden)))

        val account = StudyAutofillAccount(EBAY_ORIGIN, "study@example.invalid", "record-1", 1u)
        val continuations = StudyAutofillContinuations<List<String>> { 1_000L }
        for (index in returning.children.indices) {
            val changed = returning.copy(children = returning.children.mapIndexed { position, field ->
                if (position == index) field.copy(id = "replacement") else field
            })
            val changedMatch = checkNotNull(matchFocusedChromeStudyForm(root(changed)))
            val changedIds = checkNotNull(changedMatch.boundFieldIds)
            val handle = checkNotNull(continuations.issue(initialIds, 10, account, 1_200L))
            assertNull(continuations.take(handle, changedIds, 11, account.origin, account.accountId))
            assertNull(continuations.take(handle, initialIds, 12, account.origin, account.accountId))
        }
        val otherAccountHandle = checkNotNull(continuations.issue(initialIds, 10, account, 1_200L))
        assertNull(continuations.take(otherAccountHandle, initialIds, 11, account.origin, "other@example.invalid"))
        assertNull(continuations.take(otherAccountHandle, initialIds, 12, account.origin, account.accountId))

        val handle = checkNotNull(continuations.issue(initialIds, 10, account, 1_200L))
        assertEquals(StudyPasswordContinuation(account, 1_200L),
            continuations.take(handle, returningMatch.boundFieldIds, 11, account.origin, account.accountId))
    }

    @Test
    fun `Epic and WordPress identifier steps cannot authorize a password`() {
        val forms = listOf(
            Triple("www.epicgames.com", ChromeFormField("email", "email", "email", listOf("username"), 1000),
                FieldClassifier.Role.EMAIL),
            Triple("wordpress.com", ChromeFormField("usernameOrEmail", "usernameOrEmail", "text", listOf("username")),
                FieldClassifier.Role.USERNAME),
        )
        for ((host, identifier, role) in forms) {
            val password = ChromeFormField(
                "password", "password", "password", listOf("current-password"), identifier.maxLength,
                eligible = false, revealedAfterSnapshot = true,
            )
            val match = checkNotNull(matchChromeStudyForm(host, "", listOf(identifier, password)))
            assertEquals(StudyDestination("https://$host", StudyFillPurpose.IDENTIFIER_ONLY), match.destination)
            assertEquals(listOf(role, FieldClassifier.Role.UNKNOWN), match.fieldRoles)

            assertNull(matchChromeStudyForm("login.$host", "", listOf(identifier, password)))
            assertNull(matchChromeStudyForm(host, null, listOf(identifier, password)))
        }
    }

    @Test
    fun `Epic returning sign in binds only the focused password for explicit account confirmation`() {
        val epicHost = "www.epicgames.com"
        val identifier = epicInput("email", "email", "username", 1000)
        val currentPassword = epicInput("password", "password", "current-password", 1000).copy(focused = true)
        val form = ChromeStudyNode(
            host = epicHost, scheme = "https", tag = "form", attributes = listOf("name" to ""),
            children = listOf(identifier, currentPassword),
        )
        val matched = checkNotNull(matchFocusedChromeStudyForm(root(form)))
        assertEquals(StudyDestination(EPIC_GAMES_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD), matched.recipe.destination)
        assertEquals(listOf(FieldClassifier.Role.UNKNOWN, FieldClassifier.Role.PASSWORD_CURRENT), matched.recipe.fieldRoles)
        assertEquals(listOf("email", "password"), matched.ids)
        assertEquals("email", matched.stagedIdentifierId)
        assertTrue(matched.recipe.destination.acceptsAccountIdentifier("pilot@example.invalid"))
        assertFalse(matched.recipe.destination.acceptsAccountIdentifier("pilot"))

        val rejected = listOf(
            form.copy(host = "epicgames.com", children = form.children.map { it.copy(host = "epicgames.com") }),
            form.copy(attributes = listOf("name" to "differentForm")),
            form.copy(children = listOf(currentPassword, identifier)),
            form.copy(children = listOf(currentPassword)),
            form.copy(children = listOf(identifier.copy(visible = false), currentPassword)),
            form.copy(children = listOf(identifier.copy(focused = true), currentPassword.copy(focused = false))),
            form.copy(children = listOf(identifier, currentPassword.copy(hints = listOf("new-password")))),
            form.copy(children = listOf(identifier, currentPassword.copy(id = identifier.id))),
            form.copy(children = listOf(identifier, currentPassword.copy(host = "epicgames.com"))),
        )
        rejected.forEach { assertNull(matchFocusedChromeStudyForm(root(it))) }
    }

    @Test
    fun `WordPress rejects the password form with an editable identifier`() {
        val fields = listOf(
            ChromeFormField("usernameOrEmail", "usernameOrEmail", "text", listOf("username")),
            ChromeFormField("password", "password", "password", listOf("current-password")),
        )
        assertNull(matchChromeStudyForm("wordpress.com", "", fields))
    }

    @Test
    fun `Epic signup authorizes only the email and new password on its verified form`() {
        val match = checkNotNull(matchFocusedChromeStudyForm(root(epicSignup)))
        assertEquals(StudyDestination("https://www.epicgames.com", StudyFillPurpose.SIGN_UP), match.recipe.destination)
        assertEquals(listOf("email", "name", "lastName", "password", "displayName"), match.ids)
        assertEquals(
            listOf(
                FieldClassifier.Role.EMAIL,
                FieldClassifier.Role.UNKNOWN,
                FieldClassifier.Role.UNKNOWN,
                FieldClassifier.Role.PASSWORD_NEW,
                FieldClassifier.Role.UNKNOWN,
            ),
            match.recipe.fieldRoles,
        )
        val emailFocused = epicSignup.children.map { it.copy(focused = it.id == "email") }
        assertNotNull(matchFocusedChromeStudyForm(root(epicSignup.copy(children = emailFocused))))
    }

    @Test
    fun `Epic signup rejects a different host or shape and focus on profile fields`() {
        val fields = epicSignup.children
        val otherHost = "www.epicgames.com.example.invalid"
        val password = fields[3]
        val currentPasswordFields = fields.toMutableList().apply {
            this[3] = password.copy(hints = listOf("current-password"))
        }
        val displayNameFocused = fields.map { it.copy(focused = it.id == "displayName") }
        val rejected = listOf(
            epicSignup.copy(host = otherHost, children = fields.map { it.copy(host = otherHost) }),
            epicSignup.copy(attributes = emptyList()),
            epicSignup.copy(attributes = listOf("name" to "login")),
            epicSignup.copy(children = fields.reversed()),
            epicSignup.copy(children = fields.dropLast(1)),
            epicSignup.copy(children = fields + fields.first().copy(id = "extra", visible = false)),
            epicSignup.copy(children = currentPasswordFields),
            epicSignup.copy(children = displayNameFocused),
        )
        rejected.forEach { assertNull(matchFocusedChromeStudyForm(root(it))) }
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
    private val appleLogin = login.copy(
        host = "idmsa.apple.com",
        attributes = listOf("name" to ""),
        children = listOf(
            input("account_name_text_field", "username").copy(
                host = "idmsa.apple.com",
                attributes = listOf(
                    "name" to "account_name_text_field", "id" to "account_name_text_field", "type" to "text",
                ),
                hints = listOf("username", "webauthn"),
                focused = true,
            ),
            input("password_text_field", "current-password").copy(
                host = "idmsa.apple.com",
                attributes = listOf(
                    "name" to "password_text_field", "id" to "password_text_field", "type" to "password",
                ),
            ),
        ),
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
    private val epicSignup = login.copy(
        host = "www.epicgames.com",
        attributes = listOf("name" to ""),
        children = listOf(
            epicInput("email", "email", "email", 1000),
            epicInput("name", "text", "given-name", 1000),
            epicInput("lastName", "text", "family-name", 1000),
            epicInput("password", "password", "new-password", 1000).copy(focused = true),
            epicInput("displayName", "text", "nickname", 16),
        ),
    )

    private fun epicInput(key: String, type: String, hint: String, maxLength: Int) = input(key, hint).copy(
        host = "www.epicgames.com",
        attributes = listOf(
            "name" to key, "id" to key, "type" to type, "visibility" to "visible", "maxlength" to maxLength.toString(),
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
