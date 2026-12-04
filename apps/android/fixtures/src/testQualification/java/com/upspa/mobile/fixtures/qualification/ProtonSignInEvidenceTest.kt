package com.upspa.mobile.fixtures.qualification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtonSignInEvidenceTest {
    private val origin = protonOriginEvidence("https", "account.proton.me")

    @Test
    fun `identifier and password steps report only fixed metadata`() {
        val evidence = ProtonSignInEvidence()
        val document = evidence.scope(ProtonDocumentScope(), origin, "html") { error("Not a form") }
        val form = checkNotNull(evidence.scope(document, OriginEvidence.ABSENT, "form") { true }.form)
        form.include(lookup("username", "text"), visible = true, focused = true, listOf(PlatformHint.USERNAME)) { false }
        assertEquals(
            "browser candidate=proton-sign-in origin=HTTPS_HOST_ONLY stage=IDENTIFIER_ONLY " +
                "identifierPresent=true identifierVisible=true identifierFocused=true usernameHint=true " +
                "identifierTextValueReported=false passwordVisible=false passwordFocused=false currentPasswordHint=false",
            evidence.report(),
        )

        val second = ProtonSignInForm()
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
            protonOriginEvidence("https", "account-api.proton.me"),
            protonOriginEvidence("https", "account.proton.me.example.invalid"),
            protonOriginEvidence("https", "account.proton.me:8443"),
            protonOriginEvidence("http", "account.proton.me"),
            protonOriginEvidence(null, "account.proton.me"),
        )) {
            val evidence = ProtonSignInEvidence()
            val foreignDocument = evidence.scope(ProtonDocumentScope(), outside, "html") { error("Not a form") }
            assertTrue(foreignDocument.blocked)
            assertNull(evidence.scope(foreignDocument, origin, "form") { error("Outside scope") }.form)
            assertNull(evidence.report())
        }
        val evidence = ProtonSignInEvidence()
        val frame = evidence.scope(ProtonDocumentScope(), OriginEvidence.ABSENT, "iframe") { error("Not a form") }
        assertTrue(frame.blocked)
        assertNull(evidence.scope(frame, origin, "form") { error("Inside a frame") }.form)
        assertNull(evidence.report())
    }

    @Test
    fun `ambiguous forms and fields do not count as a password stage`() {
        val evidence = ProtonSignInEvidence()
        val document = evidence.scope(ProtonDocumentScope(), origin, "html") { error("Not a form") }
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

    private fun lookup(id: String, type: String): AttributeLookup = { name, matches ->
        val value = when (name) {
            "id" -> id
            "type" -> type
            else -> error("Unexpected attribute request")
        }
        if (matches(value)) AttributeEvidence.MATCH else AttributeEvidence.OTHER
    }
}
