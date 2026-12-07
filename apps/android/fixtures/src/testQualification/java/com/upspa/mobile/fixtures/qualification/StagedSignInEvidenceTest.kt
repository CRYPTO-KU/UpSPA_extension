package com.upspa.mobile.fixtures.qualification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StagedSignInEvidenceTest {
    private val proton = StagedSignInSite.PROTON
    private val origin = proton.observeOrigin("https", "account.proton.me")

    @Test
    fun `identifier and password steps report only fixed metadata`() {
        val evidence = StagedSignInEvidence(proton)
        val document = evidence.scope(StagedSignInScope(), origin, "html") { error("Not a form") }
        val form = checkNotNull(evidence.scope(document, OriginEvidence.ABSENT, "form") { true }.form)
        form.include(lookup("username", "text"), visible = true, focused = true, listOf(PlatformHint.USERNAME)) { false }
        assertEquals(
            "browser candidate=proton-sign-in origin=HTTPS_HOST_ONLY stage=IDENTIFIER_ONLY " +
                "identifierPresent=true identifierVisible=true identifierFocused=true usernameHint=true " +
                "identifierTextValueReported=false passwordVisible=false passwordFocused=false currentPasswordHint=false",
            evidence.report(),
        )

        val second = StagedSignInForm(proton)
        second.include(lookup("password", "password"), visible = true, focused = true, listOf(PlatformHint.CURRENT_PASSWORD)) {
            error("Password value must never be accessed")
        }
        assertTrue(second.report().startsWith("stage=PASSWORD_ONLY identifierPresent=false"))
        second.include(lookup("username", "text"), visible = false, focused = false, emptyList()) { true }
        assertEquals(
            "stage=PASSWORD_WITH_IDENTIFIER identifierPresent=true identifierVisible=false identifierFocused=false " +
                "usernameHint=false identifierTextValueReported=true passwordVisible=true passwordFocused=true currentPasswordHint=true",
            second.report(),
        )
    }

    @Test
    fun `foreign host and frame descendants cannot produce a report`() {
        for (outside in listOf(
            proton.observeOrigin("https", "account-api.proton.me"),
            proton.observeOrigin("https", "account.proton.me.example.invalid"),
            proton.observeOrigin("https", "account.proton.me:8443"),
            proton.observeOrigin("http", "account.proton.me"),
            proton.observeOrigin(null, "account.proton.me"),
        )) {
            val evidence = StagedSignInEvidence(proton)
            val foreignDocument = evidence.scope(StagedSignInScope(), outside, "html") { error("Not a form") }
            assertTrue(foreignDocument.blocked)
            assertNull(evidence.scope(foreignDocument, origin, "form") { error("Outside scope") }.form)
            assertNull(evidence.report())
        }
        val evidence = StagedSignInEvidence(proton)
        val frame = evidence.scope(StagedSignInScope(), OriginEvidence.ABSENT, "iframe") { error("Not a form") }
        assertTrue(frame.blocked)
        assertNull(evidence.scope(frame, origin, "form") { error("Inside a frame") }.form)
        assertNull(evidence.report())
    }

    @Test
    fun `ambiguous forms and fields do not count as a password stage`() {
        val evidence = StagedSignInEvidence(proton)
        val document = evidence.scope(StagedSignInScope(), origin, "html") { error("Not a form") }
        assertNull(evidence.scope(document, origin, "form") { false }.form)
        assertTrue(evidence.report().orEmpty().endsWith("result=NO_LOGIN_FORM"))

        val form = checkNotNull(evidence.scope(document, origin, "form") { true }.form)
        form.include(lookup("unrelated", "text"), true, true, emptyList()) { error("Unrelated field value") }
        assertTrue(evidence.report().orEmpty().endsWith("result=NO_VISIBLE_STAGE"))
        repeat(2) { form.include(lookup("username", "text"), true, false, emptyList()) { false } }
        assertTrue(evidence.report().orEmpty().endsWith("result=AMBIGUOUS_FIELDS"))
        evidence.scope(document, origin, "form") { true }
        assertTrue(evidence.report().orEmpty().endsWith("result=MULTIPLE_LOGIN_FORMS"))
    }

    @Test
    fun `Google scopes the public identifier and ignores its password helper`() {
        val site = StagedSignInSite.GOOGLE
        val evidence = StagedSignInEvidence(site)
        val google = site.observeOrigin("https", "accounts.google.com")
        val document = evidence.scope(StagedSignInScope(), google, "html") { error("Not a form") }
        val form = checkNotNull(evidence.scope(document, google, "form") {
            site.acceptsForm(lookup(null, null))
        }.form)
        form.include(lookup("identifierId", "text", "identifier"), true, true, listOf(PlatformHint.USERNAME)) { false }
        form.include(lookup(null, "password", "hiddenPassword"), false, false, emptyList()) {
            error("The password helper has no account evidence")
        }
        val unrelated = checkNotNull(evidence.scope(document, google, "form") { true }.form)
        unrelated.include(lookup("firstName", "text", "firstName"), true, false, emptyList()) {
            error("Signup fields are outside the probe scope")
        }
        unrelated.include(lookup(null, "password", "Passwd"), true, false, listOf(PlatformHint.NEW_PASSWORD)) {
            error("Signup password values are outside the probe scope")
        }
        assertTrue(evidence.report().orEmpty().startsWith(
            "browser candidate=google-sign-in origin=HTTPS_HOST_ONLY stage=IDENTIFIER_ONLY",
        ))

        val password = checkNotNull(evidence.scope(document, google, "form") { true }.form)
        password.include(lookup(null, "password", "Passwd"), true, true, listOf(PlatformHint.CURRENT_PASSWORD)) {
            error("Password values are outside the probe scope")
        }
        assertTrue(password.report().startsWith("stage=PASSWORD_ONLY"))
        assertTrue(evidence.report().orEmpty().endsWith("result=MULTIPLE_LOGIN_FORMS"))
    }

    @Test
    fun `Google sign-in evidence rejects frames and other configured Google hosts`() {
        val site = StagedSignInSite.GOOGLE
        val evidence = StagedSignInEvidence(site)
        val host = site.observeOrigin("https", "accounts.google.com")
        val foreign = site.observeOrigin("https", "myaccount.google.com")
        val outside = evidence.scope(StagedSignInScope(), foreign, "html") { error("Outside scope") }
        assertTrue(outside.blocked)
        val frame = evidence.scope(StagedSignInScope(), host, "iframe") { error("Inside a frame") }
        assertTrue(frame.blocked)
        assertNull(evidence.report())
    }

    @Test
    fun `Google reports the paired signup fields and never reads their values`() {
        val site = StagedSignInSite.GOOGLE
        val evidence = StagedSignInEvidence(site)
        val origin = site.observeOrigin("https", site.host)
        val form = checkNotNull(evidence.scope(StagedSignInScope(), origin, "form") {
            site.acceptsForm(lookup(null, null))
        }.form)
        val hints = listOf(checkNotNull(platformHint("off")))
        form.include(lookup(null, "password", "Passwd"), true, true, hints, eligible = true) {
            error("Signup passwords must never be read")
        }
        form.include(lookup(null, "password", "PasswdAgain", autocomplete = "off"), true, false, emptyList(), eligible = true) {
            error("Signup confirmation passwords must never be read")
        }

        assertEquals(
            "browser candidate=google-signup origin=HTTPS_HOST_ONLY stage=PASSWORD_PAIR identifierPresent=false" +
                " passwordFocused=true confirmationFocused=false passwordEligible=true confirmationEligible=true" +
                " passwordNewPasswordHint=false confirmationNewPasswordHint=false" +
                " passwordAutocompleteOff=true confirmationAutocompleteOff=true",
            evidence.report(),
        )
    }

    @Test
    fun `Google signup rejects hidden and conflicting confirmations`() {
        val site = StagedSignInSite.GOOGLE
        val off = listOf(PlatformHint.AUTOCOMPLETE_OFF)
        val form = StagedSignInForm(site)
        form.include(lookup(null, "password", "Passwd"), true, true, off) { error("Unexpected value read") }
        assertEquals("result=PASSWORD_PURPOSE_UNCONFIRMED", form.report())

        form.include(lookup(null, "password", "PasswdAgain"), false, false, off) { error("Unexpected value read") }
        assertNull(form.googleSignupReport())
        assertEquals("result=PASSWORD_PURPOSE_UNCONFIRMED", form.report())

        val conflicting = StagedSignInForm(site)
        conflicting.include(lookup(null, "password", "Passwd"), true, true, off) { error("Unexpected value read") }
        conflicting.include(
            lookup(null, "password", "PasswdAgain"), true, false, listOf(PlatformHint.CURRENT_PASSWORD),
        ) { error("Unexpected value read") }
        assertNull(conflicting.googleSignupReport())
        assertEquals("result=PASSWORD_PURPOSE_UNCONFIRMED", conflicting.report())
    }

    @Test
    fun `Google signup fields from different forms cannot constitute a pair`() {
        val site = StagedSignInSite.GOOGLE
        val evidence = StagedSignInEvidence(site)
        val origin = site.observeOrigin("https", site.host)
        val off = listOf(PlatformHint.AUTOCOMPLETE_OFF)
        val first = checkNotNull(evidence.scope(StagedSignInScope(), origin, "form") { true }.form)
        val second = checkNotNull(evidence.scope(StagedSignInScope(), origin, "form") { true }.form)
        first.include(lookup(null, "password", "Passwd"), true, true, off) { error("Unexpected value read") }
        second.include(lookup(null, "password", "PasswdAgain"), true, false, off) { error("Unexpected value read") }

        assertEquals(
            "browser candidate=google-sign-in origin=HTTPS_HOST_ONLY result=MULTIPLE_LOGIN_FORMS",
            evidence.report(),
        )
    }

    private fun lookup(
        id: String?,
        type: String?,
        fieldName: String? = null,
        autocomplete: String? = null,
    ): AttributeLookup = { name, matches ->
        val value = when (name) {
            "id" -> id
            "type" -> type
            "name" -> fieldName
            "autocomplete" -> autocomplete
            else -> error("Unexpected attribute request")
        }
        when {
            value == null -> AttributeEvidence.ABSENT
            matches(value) -> AttributeEvidence.MATCH
            else -> AttributeEvidence.OTHER
        }
    }
}
