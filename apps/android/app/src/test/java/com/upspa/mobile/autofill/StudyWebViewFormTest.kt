package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyWebViewFormTest {
    private val amazon = StudyWebViewForm.AMAZON_SHOPPING
    private val amazonSignup = StudyWebViewForm.AMAZON_SHOPPING_SIGNUP
    private val amazonSignupTwoFields = StudyWebViewForm.AMAZON_SHOPPING_SIGNUP_TWO_FIELDS
    private val box = StudyWebViewForm.BOX
    private val boxIdentifier = StudyWebViewForm.BOX_IDENTIFIER
    private val boxSignup = StudyWebViewForm.BOX_SIGNUP
    private val quora = StudyWebViewForm.QUORA
    private val quoraSignup = StudyWebViewForm.QUORA_SIGNUP

    @Test
    fun `Amazon Shopping registration binds the publisher form and fills only the new password`() {
        assertEquals(listOf("name", "new", "show"), matchStudyWebViewFields(amazonSignup, amazonTree(amazonSignupForm)))
        assertEquals(AMAZON_ORIGIN, amazonSignup.destination.origin)
        assertEquals(StudyFillPurpose.SIGN_UP, amazonSignup.destination.purpose)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_NEW, Role.UNKNOWN), amazonSignup.roles)
        assertEquals(1, amazonSignup.focusedFieldIndex)
        assertTrue(amazonSignup.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(amazonSignup.destination.acceptsAccountIdentifier("15550100000"))
        assertNull(matchStudyWebViewFields(amazonSignup, amazonTree()))
        assertNull(matchStudyWebViewFields(amazon, amazonTree(amazonSignupForm)))
    }

    @Test
    fun `Amazon Shopping registration rejects a foreign form and an occupied or unfocused password`() {
        val (name, password, show) = amazonSignupForm.children
        val rejected = listOf(
            amazonSignupForm.copy(hostname = "na.account.amazon.com"),
            amazonSignupForm.copy(scheme = "http"),
            amazonSignupForm.copy(attributes = listOf("name" to "signIn")),
            amazonSignupForm.copy(children = listOf(name.copy(focused = true), password.copy(focused = false), show)),
            amazonSignupForm.copy(children = listOf(name, password.copy(hasExistingValue = true), show)),
            amazonSignupForm.copy(children = listOf(name, password.copy(hints = listOf("current-password")), show)),
            amazonSignupForm.copy(children = listOf(name, password, show.copy(autofillType = View.AUTOFILL_TYPE_TEXT))),
            amazonSignupForm.copy(children = listOf(name, password)),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(amazonSignup, amazonTree(it))) }
    }

    @Test
    fun `Amazon Shopping accepts both measured forms with matching HTTPS and visibility on every control`() {
        val signIn = amazonForm.copy(children = amazonFields.map { it.withWebViewFieldOrigin("www.amazon.com") })
        val signup = amazonSignupForm.copy(
            children = amazonSignupForm.children.map { it.withWebViewFieldOrigin("www.amazon.com") },
        )
        assertEquals(listOf("country", "email", "helper"), matchStudyWebViewFields(amazon, amazonTree(signIn)))
        assertEquals(listOf("name", "new", "show"), matchStudyWebViewFields(amazonSignup, amazonTree(signup)))
        assertNull(matchStudyWebViewFields(amazon, amazonTree(signup)))
        val checkbox = signup.children.last()
        for (unverified in listOf(checkbox.copy(hostname = "other.amazon.com"), checkbox.copy(scheme = null))) {
            assertNull(matchStudyWebViewFields(amazonSignup, amazonTree(signup.copy(children = signup.children.dropLast(1) + unverified))))
        }
    }

    @Test
    fun `Amazon Shopping signup accepts the measured name and new password snapshot`() {
        val fields = amazonSignupForm.children.take(2).map { it.withWebViewFieldOrigin("www.amazon.com") }
        val signup = amazonSignupForm.copy(children = fields)
        assertEquals(listOf("name", "new"), matchStudyWebViewFields(amazonSignupTwoFields, amazonTree(signup)))
        assertEquals(amazonSignup.destination, amazonSignupTwoFields.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_NEW), amazonSignupTwoFields.roles)
        assertEquals(1, amazonSignupTwoFields.focusedFieldIndex)
        assertNull(matchStudyWebViewFields(amazonSignup, amazonTree(signup)))
        assertNull(matchStudyWebViewFields(amazon, amazonTree(signup)))
    }

    @Test
    fun `Amazon Shopping two-field signup requires complete origin evidence and a blank focused password`() {
        val firstTwo = amazonSignupForm.children.take(2)
        val (name, password) = firstTwo.map { it.withWebViewFieldOrigin("www.amazon.com") }
        val signup = amazonSignupForm.copy(children = listOf(name, password))
        val rejected = listOf(
            signup.copy(children = firstTwo),
            signup.copy(children = listOf(name, password.copy(hostname = "na.account.amazon.com"))),
            signup.copy(children = listOf(name.copy(scheme = null), password)),
            signup.copy(children = listOf(name, password.copy(hasExistingValue = true))),
            signup.copy(children = listOf(name.copy(focused = true), password.copy(focused = false))),
            signup.copy(attributes = listOf("name" to "signIn")),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(amazonSignupTwoFields, amazonTree(it))) }
        val tree = amazonTree(signup)
        val extraNative = StudyWebViewNode<String>(id = "extra-native")
        assertNull(matchStudyWebViewFields(amazonSignupTwoFields, tree.copy(children = tree.children + extraNative)))
    }

    @Test
    fun `Amazon Shopping binds its three controls and fills only the email`() {
        assertEquals(listOf("country", "email", "helper"), matchStudyWebViewFields(amazon, amazonTree()))
        assertEquals("https://www.amazon.com", amazon.destination.origin)
        assertEquals(StudyFillPurpose.IDENTIFIER_ONLY, amazon.destination.purpose)
        assertEquals(listOf(Role.UNKNOWN, Role.EMAIL, Role.UNKNOWN), amazon.roles)
        assertEquals(1, amazon.focusedFieldIndex)
        assertTrue(amazon.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(amazon.destination.acceptsAccountIdentifier("15550100000"))
        assertTrue(amazon.matchesInstallation(
            "com.amazon.mShop.android.shopping", "com.amazon.identity.auth.device.AuthPortalUIActivity",
            1243262206L, "2f19adeb284eb36f7f07786152b9a1d14b21653203ad0b04ebbf9c73ab6d7625",
        ))
        assertFalse(amazon.matchesInstallation(AMAZON_SHOPPING_PACKAGE, amazon.activity, 1243262207L, AMAZON_SHOPPING_SIGNER))
        assertFalse(amazon.matchesInstallation(AMAZON_SHOPPING_PACKAGE, amazon.activity, 1243262206L, BOX_SIGNER))
        assertFalse(amazon.matchesInstallation(
            AMAZON_SHOPPING_PACKAGE, "com.amazon.identity.auth.device.OtherActivity", 1243262206L, AMAZON_SHOPPING_SIGNER,
        ))
    }

    @Test
    fun `Amazon Shopping requires the single exact WebView and a focused email beside a hidden password`() {
        val (country, email, password) = amazonFields
        val invalidForms = listOf(
            amazonForm.copy(hostname = "na.account.amazon.com"),
            amazonForm.copy(hostname = "www.amazon.com:443"),
            amazonForm.copy(scheme = "http"),
            amazonForm.copy(tag = "iframe"),
            amazonForm.copy(attributes = listOf("name" to "register")),
            amazonForm.copy(children = listOf(country, email.copy(hostname = AMAZON_ORIGIN), password)),
            amazonForm.copy(children = listOf(country, email.copy(hasExistingValue = true), password)),
            amazonForm.copy(children = listOf(country, email.copy(focused = false), password.copy(focused = true))),
            amazonForm.copy(children = listOf(country, email, password.copy(visibility = View.VISIBLE))),
            amazonForm.copy(children = listOf(country, password, email)),
            amazonForm.copy(children = listOf(email, password)),
        )
        invalidForms.forEach { assertNull(matchStudyWebViewFields(amazon, amazonTree(it))) }
        assertNull(matchStudyWebViewFields(amazon, amazonTree(StudyWebViewNode(children = listOf(amazonForm)))))
        val tree = amazonTree()
        val foreignEditor = StudyWebViewNode<String>(id = "foreign", autofillType = View.AUTOFILL_TYPE_TEXT)
        assertNull(matchStudyWebViewFields(amazon, tree.copy(children = tree.children.dropLast(1) + foreignEditor)))
    }

    @Test
    fun `the Box form binds all inputs and returns only a confirmed password role`() {
        assertEquals(listOf("account", "current", "helper"), matchStudyWebViewFields(box, boxTree()))
        assertEquals(StudyFillPurpose.CONFIRM_PASSWORD, box.purpose)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT, Role.UNKNOWN), box.roles)
        assertTrue(StudyDestination(BOX_ORIGIN, box.purpose).acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(StudyDestination(BOX_ORIGIN, box.purpose).acceptsAccountIdentifier("study"))
    }

    @Test
    fun `Box WebView reports matching container and control origins on both sign-in steps`() {
        val identifierForm = boxIdentifierForm.copy(
            children = boxIdentifierFields.map { it.withWebViewFieldOrigin("account.box.com") },
        )
        val passwordForm = boxForm.copy(children = boxFields.map { it.withWebViewFieldOrigin("account.box.com") })
        assertEquals(listOf("email", "auxiliary", "helper"), matchStudyWebViewFields(boxIdentifier, boxIdentifierTree(identifierForm)))
        assertEquals(listOf("account", "current", "helper"), matchStudyWebViewFields(box, boxIdentifierTree(passwordForm)))
        assertNull(matchStudyWebViewFields(box, boxIdentifierTree(identifierForm)))
        assertNull(matchStudyWebViewFields(boxIdentifier, boxIdentifierTree(passwordForm)))
    }

    @Test
    fun `Box WebView rejects missing or conflicting origin and visibility evidence`() {
        val (account, password, helper) = boxFields.map { it.withWebViewFieldOrigin("account.box.com") }
        val passwordForm = boxForm.copy(children = listOf(account, password, helper))
        val rejected = listOf(
            passwordForm.copy(hostname = ""),
            passwordForm.copy(children = listOf(account, password.copy(hostname = "other.box.com"), helper)),
            passwordForm.copy(children = listOf(account, password, helper.copy(scheme = null))),
            passwordForm.copy(children = listOf(account, password.copy(
                attributes = password.attributes.filterNot { it.first == "visibility" } + ("visibility" to "invisible"),
            ), helper)),
            passwordForm.copy(children = listOf(account, password, helper.copy(focusable = true))),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(box, boxIdentifierTree(it))) }
        val tree = boxIdentifierTree(passwordForm)
        assertNull(matchStudyWebViewFields(box, tree.copy(hostname = "account.box.com", scheme = "https")))
    }

    @Test
    fun `Box signup with per-field origins binds the two hidden challenge controls without filling them`() {
        val fields = boxSignupForm.children.map { it.withWebViewFieldOrigin("account.box.com") }
        val form = boxSignupForm.copy(children = fields)
        assertEquals(listOf("name", "email", "new", "google", "hcaptcha"), matchStudyWebViewFields(boxSignup, boxSignupTree(form)))
        val foreignHelper = fields.last().copy(hostname = "other.box.com")
        assertNull(matchStudyWebViewFields(boxSignup, boxSignupTree(form.copy(children = fields.dropLast(1) + foreignHelper))))
    }

    @Test
    fun `Box first-step binds the email and hidden helpers separately from its current password form`() {
        assertEquals(listOf("email", "auxiliary", "helper"), matchStudyWebViewFields(boxIdentifier, boxIdentifierTree()))
        assertEquals(StudyFillPurpose.IDENTIFIER_ONLY, boxIdentifier.destination.purpose)
        assertEquals("https://account.box.com", boxIdentifier.destination.origin)
        assertEquals(listOf(Role.EMAIL, Role.UNKNOWN, Role.UNKNOWN), boxIdentifier.roles)
        assertEquals(0, boxIdentifier.focusedFieldIndex)
        assertTrue(boxIdentifier.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(boxIdentifier.destination.acceptsAccountIdentifier("study"))
        assertNull(matchStudyWebViewFields(box, boxIdentifierTree()))
        assertNull(matchStudyWebViewFields(boxIdentifier, boxTree()))
    }

    @Test
    fun `Box first-step rejects existing values unexpected controls or password focus`() {
        val (email, auxiliary, helper) = boxIdentifierFields
        val invalid = listOf(
            boxIdentifierForm.copy(hostname = "www.box.com"),
            boxIdentifierForm.copy(scheme = "http"),
            boxIdentifierForm.copy(tag = "iframe"),
            boxIdentifierForm.copy(children = listOf(email.copy(hasExistingValue = true), auxiliary, helper)),
            boxIdentifierForm.copy(children = listOf(email.copy(hints = listOf("off")), auxiliary, helper)),
            boxIdentifierForm.copy(children = listOf(email.copy(hints = listOf("current-password")), auxiliary, helper)),
            boxIdentifierForm.copy(children = listOf(email.copy(focused = false), auxiliary, helper.copy(focused = true))),
            boxIdentifierForm.copy(children = listOf(email, auxiliary.copy(focusable = true), helper)),
            boxIdentifierForm.copy(children = listOf(email, auxiliary, helper.copy(visibility = View.VISIBLE))),
            boxIdentifierForm.copy(children = listOf(email, helper, auxiliary)),
        )
        invalid.forEach { assertNull(matchStudyWebViewFields(boxIdentifier, boxIdentifierTree(it))) }
        val tree = boxIdentifierTree()
        val hiddenEditor = StudyWebViewNode<String>(
            id = "outside", visibility = View.INVISIBLE, autofillType = View.AUTOFILL_TYPE_TEXT,
        )
        assertNull(matchStudyWebViewFields(boxIdentifier, tree.copy(children = tree.children.dropLast(1) + hiddenEditor)))
    }

    @Test
    fun `Box registration binds the signed signup form and only fills email and new password`() {
        val fields = listOf("name", "email", "new", "google", "hcaptcha")
        assertEquals(fields, matchStudyWebViewFields(boxSignup, boxSignupTree(boxSignupForm)))
        assertEquals(BOX_ORIGIN, boxSignup.destination.origin)
        assertEquals(StudyFillPurpose.SIGN_UP, boxSignup.purpose)
        assertEquals(listOf(Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN), boxSignup.roles)
        assertEquals(2, boxSignup.focusedFieldIndex)
        assertTrue(boxSignup.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(boxSignup.destination.acceptsAccountIdentifier("study"))
        assertTrue(boxSignup.matchesInstallation(BOX_PACKAGE, boxSignup.activity, BOX_VERSION, BOX_SIGNER))
        assertFalse(boxSignup.matchesInstallation(BOX_PACKAGE, boxSignup.activity, BOX_VERSION, QUORA_SIGNER))
        assertNull(matchStudyWebViewFields(boxSignup, boxIdentifierTree()))
        assertNull(matchStudyWebViewFields(box, boxSignupTree(boxSignupForm)))
    }

    @Test
    fun `Box registration rejects a conflicting origin role occupied fields or challenge IDs`() {
        val (name, email, password, google, hcaptcha) = boxSignupForm.children
        val rejected = listOf(
            boxSignupForm.copy(hostname = "www.box.com"),
            boxSignupForm.copy(scheme = "http"),
            boxSignupForm.copy(attributes = listOf("name" to "login")),
            boxSignupForm.copy(children = listOf(name, email.copy(hasExistingValue = true), password, google, hcaptcha)),
            boxSignupForm.copy(children = listOf(name, email, password.copy(hasExistingValue = true), google, hcaptcha)),
            boxSignupForm.copy(children = listOf(name, email, password.copy(focused = false), google, hcaptcha)),
            boxSignupForm.copy(children = listOf(name, email, password.copy(hints = listOf("current-password")), google, hcaptcha)),
            boxSignupForm.copy(children = listOf(name, email, password, google.copy(visibility = View.VISIBLE), hcaptcha)),
            boxSignupForm.copy(children = listOf(name, email, password, hcaptcha, google)),
            boxSignupForm.copy(children = listOf(name, email, password, google, hcaptcha.copy(attributes =
                hcaptcha.attributes.map { (key, value) -> key to if (key == "id") "h-captcha-response-xyzxyzxyzxyz" else value },
            ))),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(boxSignup, boxSignupTree(it))) }
        val tree = boxSignupTree(boxSignupForm)
        val outside = StudyWebViewNode(id = "outside", visibility = View.INVISIBLE, autofillType = View.AUTOFILL_TYPE_TEXT)
        assertNull(matchStudyWebViewFields(boxSignup, tree.copy(children = tree.children.dropLast(1) + outside)))
    }

    @Test
    fun `the Quora form binds the paired email and current password and discards hidden native inputs`() {
        assertEquals(listOf("email", "current"), matchStudyWebViewFields(quora, quoraTree()))
        assertEquals(StudyFillPurpose.SIGN_IN, quora.purpose)
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_CURRENT), quora.roles)
        assertTrue(quora.matchesInstallation("com.quora.android", "com.quora.android.components.activities.FullScreenActivity",
            30295L, "a0e40ba626dd2e403e2463cc82f3caaf02bb59943b3b1f06eafabaaa8d43984c"))
        assertFalse(quora.matchesInstallation("com.quora.android", quora.activity, 30296L, QUORA_SIGNER))
        assertFalse(quora.matchesInstallation("com.quora.android", quora.activity, 30295L, BOX_SIGNER))
        assertFalse(quora.matchesInstallation("com.quora.android", "com.quora.android.LauncherActivity", 30295L, QUORA_SIGNER))
        assertFalse(quora.matchesInstallation("com.box.android", quora.activity, 30295L, QUORA_SIGNER))
    }

    @Test
    fun `Quora package identity does not substitute for the active WebView HTTPS origin`() {
        val unresolved = listOf(
            quoraForm.copy(hostname = null, scheme = null),
            quoraForm.copy(hostname = "", scheme = null),
            quoraForm.copy(scheme = null),
            quoraForm.copy(hostname = "www.quora.com/signup"),
        )
        unresolved.forEach { assertNull(matchStudyWebViewFields(quora, quoraTree(form = it))) }
    }

    @Test
    fun `Quora sign-in accepts both matching field origins and rejects partial or contradictory evidence`() {
        val (email, password) = quoraFields.map { it.withWebViewFieldOrigin("www.quora.com") }
        val form = quoraForm.copy(children = listOf(email, password))
        assertEquals(listOf("email", "current"), matchStudyWebViewFields(quora, quoraTree(form)))
        val rejected = listOf(
            form.copy(hostname = ""),
            form.copy(scheme = "http"),
            form.copy(children = listOf(email, quoraFields.last())),
            form.copy(children = listOf(email.copy(hostname = "quora.com"), password)),
            form.copy(children = listOf(email, password.copy(scheme = "http"))),
            form.copy(children = listOf(email, password.copy(
                attributes = password.attributes.filterNot { it.first == "visibility" } + ("visibility" to "invisible"),
            ))),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(quora, quoraTree(it))) }
        val tree = quoraTree(form)
        assertNull(matchStudyWebViewFields(quora, tree.copy(hostname = "www.quora.com", scheme = "https")))
    }

    @Test
    fun `Quora signup binds the hidden confirmation control and fills only the blank new password`() {
        assertEquals(listOf("code", "new"), matchStudyWebViewFields(quoraSignup, quoraTree(quoraSignupForm)))
        assertEquals(StudyDestination(QUORA_ORIGIN, StudyFillPurpose.SIGN_UP), quoraSignup.destination)
        assertTrue(quoraSignup.destination.requiresEmailIdentifier)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_NEW), quoraSignup.roles)
        assertEquals(1, quoraSignup.focusedFieldIndex)
        assertTrue(quoraSignup.matchesInstallation(QUORA_PACKAGE, quoraSignup.activity, QUORA_VERSION, QUORA_SIGNER))
        assertFalse(quoraSignup.matchesInstallation(QUORA_PACKAGE, quoraSignup.activity, QUORA_VERSION, BOX_SIGNER))
        assertFalse(quoraSignup.matchesInstallation(QUORA_PACKAGE, quoraSignup.activity, QUORA_VERSION + 1, QUORA_SIGNER))
        assertNull(matchStudyWebViewFields(quora, quoraTree(quoraSignupForm)))
        assertNull(matchStudyWebViewFields(quoraSignup, quoraTree()))
    }

    @Test
    fun `Quora signup rejects missing or conflicting field and container origins`() {
        val (code, password) = quoraSignupForm.children
        val rejected = listOf(
            quoraSignupForm.copy(hostname = "other.quora.com"),
            quoraSignupForm.copy(scheme = "http"),
            quoraSignupForm.copy(children = listOf(code, password.copy(hostname = null, scheme = null))),
            quoraSignupForm.copy(children = listOf(code.copy(scheme = null), password)),
            quoraSignupForm.copy(children = listOf(code, password.copy(scheme = "http"))),
            quoraSignupForm.copy(children = listOf(code, password.copy(hostname = "www.quora.com:8443"))),
            quoraSignupForm.copy(children = listOf(code, password.copy(hostname = "other.quora.com"))),
            quoraSignupForm.copy(children = listOf(code.copy(hostname = null, scheme = null),
                password.copy(hostname = null, scheme = null))),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(quoraSignup, quoraTree(it))) }
        val tree = quoraTree(quoraSignupForm)
        assertNull(matchStudyWebViewFields(quoraSignup, tree.copy(hostname = "www.quora.com", scheme = "https")))
        assertNull(matchStudyWebViewFields(quoraSignup, quoraTree(
            quoraSignupForm,
            background = backgroundWebView.copy(hostname = "www.quora.com", scheme = "https"),
        )))
    }

    @Test
    fun `Quora signup rejects verification and prefilled password controls`() {
        val (code, password) = quoraSignupForm.children
        val rejected = listOf(
            listOf(code.copy(visibility = View.VISIBLE, focused = true), password.copy(focused = false)),
            listOf(code),
            listOf(code, password.copy(hasExistingValue = true)),
            listOf(code, password.copy(hints = listOf("current-password"))),
            listOf(code, password.copy(id = code.id)),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(quoraSignup, quoraTree(quoraSignupForm.copy(children = it)))) }
    }

    @Test
    fun `missing conflicting or additional origin and layout evidence is rejected`() {
        val invalidBoxForms = listOf(
            boxForm.copy(hostname = "account.box.com:443"),
            boxForm.copy(hostname = "other.box.com"),
            boxForm.copy(scheme = "http"),
            boxForm.copy(scheme = null),
            boxForm.copy(resource = "other"),
            boxForm.copy(tag = "iframe"),
            boxForm.copy(children = listOf(boxFields.first().copy(hostname = "account.box.com")) + boxFields.drop(1)),
        )
        invalidBoxForms.forEach { assertNull(matchStudyWebViewFields(box, boxTree(it))) }
        val extraWrapper = StudyWebViewNode(resource = "unqualified_container", children = listOf(boxForm))
        assertNull(matchStudyWebViewFields(box, boxTree(extraWrapper)))
        val twoOrigins = boxTree().copy(children = boxTree().children + quoraForm)
        assertNull(matchStudyWebViewFields(box, twoOrigins))
        assertNull(matchStudyWebViewFields(quora, quoraTree().copy(children = quoraTree().children + boxForm)))
    }

    @Test
    fun `Quora allows its exact empty background WebView and rejects unexpected content or layout`() {
        for (changed in listOf(
            backgroundWebView.copy(children = listOf(StudyWebViewNode(id = "extra"))),
            backgroundWebView.copy(focused = true),
            backgroundWebView.copy(resource = "unverified_webview"),
            backgroundWebView.copy(tag = "form"),
        )) {
            assertNull(matchStudyWebViewFields(quora, quoraTree(background = changed)))
        }
    }

    @Test
    fun `changed fields or a different focused control cannot authorize password delivery`() {
        val (account, password, helper) = boxFields
        val rejected = listOf(
            listOf(account.copy(hasExistingValue = true), password, helper),
            listOf(account.copy(visibility = View.VISIBLE), password, helper),
            listOf(account, password.copy(focused = false), helper),
            listOf(account, password.copy(visibility = View.INVISIBLE), helper),
            listOf(account, password.copy(hints = listOf("new-password")), helper),
            listOf(account, password.copy(attributes = password.attributes + ("id" to "different")), helper),
            listOf(account, password.copy(id = account.id), helper),
            listOf(password, account, helper),
            listOf(account, password),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(box, boxTree(boxForm.copy(children = it)))) }
        val duplicate = boxTree().copy(children = boxTree().children + StudyWebViewNode(id = "current"))
        assertNull(matchStudyWebViewFields(box, duplicate))
        val (email, quoraPassword) = quoraFields
        assertNull(matchStudyWebViewFields(quora, quoraTree(quoraForm.copy(children = listOf(
            email.copy(focused = true), quoraPassword.copy(focused = false),
        )))))
        val otherEditor = StudyWebViewNode(id = "search", autofillType = View.AUTOFILL_TYPE_TEXT)
        assertNull(matchStudyWebViewFields(quora, quoraTree().copy(children = quoraTree().children + otherEditor)))
    }

    private val amazonFields = listOf(
        input(
            "country", "claim-input-dropdown-select-element", "claim-input-dropdown-select-element", "select-one",
            "off", visibility = View.INVISIBLE, autofillType = View.AUTOFILL_TYPE_LIST, maxLength = null,
        ),
        input("email", "ap_email_login", "email", "text", "webauthn", focused = true),
        input(
            "helper", "auth-credential-autofill-hint", "password", "password", null,
            visibility = View.INVISIBLE, maxLength = "1024",
        ),
    )
    private val amazonForm = StudyWebViewNode(
        resource = "apwebview", className = "android.webkit.WebView", tag = "form",
        hostname = "www.amazon.com", scheme = "https", attributes = listOf("name" to "signIn"), children = amazonFields,
    )

    private val amazonSignupForm = amazonForm.copy(
        attributes = listOf("name" to "register"),
        children = listOf(
            input("name", "ap_customer_name", "customerName", "text", "name", maxLength = "50"),
            input("new", "ap_password", "password", "password", "new-password", focused = true, maxLength = "1024"),
            input(
                "show", "auth-register-show-password-checkbox", "auth-register-show-password-checkbox", "checkbox",
                null, autofillType = View.AUTOFILL_TYPE_TOGGLE, maxLength = null,
            ),
        ),
    )

    private fun amazonTree(form: StudyWebViewNode<String> = amazonForm) = StudyWebViewNode(
        children = listOf(
            StudyWebViewNode(resource = "apparentlayout", className = "android.widget.RelativeLayout", children = listOf(form)),
            StudyWebViewNode(id = "native-1"),
            StudyWebViewNode(id = "native-2"),
        ),
    )

    private val boxFields = listOf(
        input("account", "", "login", "text", "username", visibility = View.INVISIBLE),
        input("current", "password-login", "password", "password", "current-password", focused = true),
        input("helper", "", "_pw_sql", "text", "off", visibility = View.INVISIBLE),
    )
    private val boxForm = StudyWebViewNode(
        resource = "oauthview", className = "android.webkit.WebView", tag = "form",
        hostname = "account.box.com", scheme = "https", children = boxFields,
    )

    private fun boxTree(form: StudyWebViewNode<String> = boxForm) = wrap(listOf("action_bar_root", "oauth_container"), form)

    private val boxIdentifierFields = listOf(
        input("email", "login-email", "login", "email", "email", focused = true),
        input("auxiliary", "", "_pw_sql", "text", null, visibility = View.INVISIBLE),
        input("helper", "", "dummy-password", "password", null, visibility = View.INVISIBLE),
    )
    private val boxIdentifierForm = boxForm.copy(children = boxIdentifierFields)

    private fun boxIdentifierTree(form: StudyWebViewNode<String> = boxIdentifierForm) = StudyWebViewNode(
        children = listOf(
            wrap(listOf("action_bar_root", "oauth_container"), form, className = "android.widget.FrameLayout"),
            StudyWebViewNode(id = "native"),
        ),
    )

    private val boxSignupForm = boxForm.copy(
        attributes = listOf("name" to ""),
        children = listOf(
            input("name", "input-1a2b", "fullName", "text", null),
            input("email", "input-3c4d", "email", "text", null),
            input("new", "input-5e6f", "password", "password", "new-password", focused = true),
            input("google", "g-recaptcha-response-0123456789ab", "g-recaptcha-response", "textarea", null, visibility = View.INVISIBLE),
            input("hcaptcha", "h-captcha-response-0123456789ab", "h-captcha-response", "textarea", null, visibility = View.INVISIBLE),
        ),
    )

    private fun boxSignupTree(form: StudyWebViewNode<String>) = boxIdentifierTree(form)

    private val quoraFields = listOf(
        input("email", "email", "email", "email", "username"),
        input("current", "password", "password", "password", "current-password", focused = true),
    )
    private val quoraForm = StudyWebViewNode(
        resource = "webview", className = "android.webkit.WebView", tag = "form", hostname = "www.quora.com", scheme = "https",
        children = quoraFields,
    )
    private val quoraSignupForm = quoraForm.copy(
        hostname = "",
        scheme = null,
        children = listOf(
            input("code", "confirmation-code", "confirmationCode", "text", null, visibility = View.INVISIBLE),
            input("new", "password", "password", "password", "new-password", focused = true),
        ).map { it.withWebViewFieldOrigin("www.quora.com") },
    )

    private fun StudyWebViewNode<String>.withWebViewFieldOrigin(host: String) = copy(
        hostname = host,
        scheme = "https",
        attributes = attributes + ("visibility" to if (visibility == View.VISIBLE) "visible" else "invisible"),
    )

    private val backgroundWebView = StudyWebViewNode<String>(resource = "webview", className = "android.webkit.WebView")

    private fun quoraTree(
        form: StudyWebViewNode<String> = quoraForm,
        background: StudyWebViewNode<String> = backgroundWebView,
    ): StudyWebViewNode<String> {
        val login = wrap(listOf("pages_hook", "actionview_wrapper", "actionview_content", "qwvf", "swiperefresh"), form)
        val home = wrap(listOf("root_hook", "content", "qwvf", "swiperefresh"), background)
        val dormantSearch = StudyWebViewNode(id = "search", visibility = View.GONE, autofillType = View.AUTOFILL_TYPE_TEXT)
        val content = StudyWebViewNode(resource = "main_content", children = listOf(login, home, dormantSearch))
        return wrap(listOf("action_bar_root", "quora_content"), content)
    }

    private fun wrap(resources: List<String>, leaf: StudyWebViewNode<String>, className: String? = null) =
        resources.foldRight(leaf) { resource, child ->
            StudyWebViewNode(resource = resource, className = className, children = listOf(child))
        }

    private fun input(
        fieldId: String,
        htmlId: String,
        name: String,
        type: String,
        hint: String?,
        visibility: Int = View.VISIBLE,
        focused: Boolean = false,
        autofillType: Int = View.AUTOFILL_TYPE_TEXT,
        maxLength: String? = "-1",
    ) = StudyWebViewNode(
        id = fieldId, tag = "input", autofillType = autofillType,
        attributes = buildList {
            addAll(listOf("name" to name, "type" to type, "id" to htmlId))
            maxLength?.let { add("maxlength" to it) }
        },
        hints = listOfNotNull(hint), visibility = visibility, focused = focused,
    )
}
