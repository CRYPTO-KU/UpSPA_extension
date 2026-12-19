package com.upspa.mobile.fixtures.qualification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class OverleafEvidenceTest {
    @Test
    fun reportsExactLoginAndSignupFieldPairs() {
        val login = FieldGroup()
        val signup = FieldGroup()
        val email = checkNotNull(field("email", "email", "email", "username"))
        login.include(email)
        login.include(checkNotNull(field("password", "password", "password", "current-password")))
        signup.include(email)
        signup.include(checkNotNull(field("password", "password", "password", "new-password")))

        assertEquals(FormObservation.LOGIN_SAME_FORM, login.observation())
        assertEquals(FormObservation.SIGNUP_SAME_FORM, signup.observation())
    }

    @Test
    fun groupsChromiumRepeatedFieldOriginsAndAutocompleteHints() {
        val evidence = ProbeEvidence()
        val origin = OriginEvidence.HTTPS_HOST_ONLY
        for ((hint, expected) in listOf(
            "current-password" to FormObservation.LOGIN_SAME_FORM,
            "new-password" to FormObservation.SIGNUP_SAME_FORM,
        )) {
            val form = checkNotNull(evidence.scope(null, origin, "form"))
            val email = checkNotNull(evidence.scope(form, origin, "input"))
            val password = checkNotNull(evidence.scope(form, origin, "input"))
            assertSame(form.form, email.form)
            assertSame(form.form, password.form)
            email.form?.include(checkNotNull(field("email", "email", "email", null, "username")))
            password.form?.include(checkNotNull(field("password", "password", "password", null, hint)))
            assertEquals(expected, form.form?.observation())
        }
    }

    @Test
    fun reportsHostOnlyIndependentlyOfAnExplicitPort() {
        assertEquals(
            OriginEvidence.HTTPS_HOST_ONLY,
            originEvidence("https", "www.overleaf.com"),
        )
        assertEquals(
            OriginEvidence.HTTPS_EXPLICIT_DEFAULT_PORT,
            originEvidence("https", "www.overleaf.com:443"),
        )
        assertEquals(
            OriginEvidence.SCHEME_UNAVAILABLE,
            originEvidence(null, "www.overleaf.com"),
        )
    }

    @Test
    fun refusesUnexpectedHostSchemeAndPortForFieldInspection() {
        assertEquals(OriginEvidence.OUTSIDE_SCOPE, originEvidence("https", "overleaf.com"))
        assertEquals(OriginEvidence.OUTSIDE_SCOPE, originEvidence("https", "www.overleaf.com.example.invalid"))
        assertEquals(OriginEvidence.NON_HTTPS, originEvidence("http", "www.overleaf.com"))
        assertEquals(OriginEvidence.HTTPS_OTHER_PORT, originEvidence("https", "www.overleaf.com:8443"))
        assertEquals(OriginEvidence.MALFORMED_PORT, originEvidence("https", "www.overleaf.com:0443"))

        assertFalse(originEvidence("https", "www.overleaf.com:8443").inspectFields)
        assertFalse(originEvidence("https", "www.overleaf.com:0443").inspectFields)
        assertTrue(originEvidence("https", "www.overleaf.com").inspectFields)
    }

    @Test
    fun excludesSupportFieldAndLeavesAnUnclearRoleUnclassified() {
        assertNull(field("contact-us-email", "email", "email", "email"))
        assertNull(field("password", "password", "text", "current-password"))
        val noRole = checkNotNull(field("password", "password", "password", "off"))
        assertEquals(HtmlField.PASSWORD_SELECTOR_WITHOUT_ROLE, noRole)

        val group = FieldGroup()
        group.include(checkNotNull(field("email", "email", "email", "username")))
        group.include(noRole)
        assertNull(group.observation())
    }

    @Test
    fun rejectsConflictingOrDuplicatedAutocompleteEvidence() {
        val unresolved = HtmlField.PASSWORD_SELECTOR_WITHOUT_ROLE
        assertEquals(unresolved, field("password", "password", "password", "current-password", "new-password"))
        assertEquals(unresolved, field("password", "password", "password", null, "new-password", "newPassword"))
        assertEquals(unresolved, field("password", "password", "password", "off", "current-password"))
        assertEquals(unresolved, field("password", "password", "password", "new-password", "emailAddress"))
    }

    @Test
    fun doesNotCombineAcrossFormsOrAcceptAmbiguousPairs() {
        val evidence = ProbeEvidence()
        val origin = OriginEvidence.HTTPS_HOST_ONLY
        val form = checkNotNull(evidence.scope(null, origin, "form"))
        val user = checkNotNull(form.form)
        val credential = checkNotNull(evidence.scope(form, origin, "form")?.form)
        user.include(HtmlField.EMAIL)
        credential.include(HtmlField.CURRENT_PASSWORD)
        assertTrue(evidence.report().endsWith("shape=NONE"))

        assertNull(evidence.scope(form, OriginEvidence.HTTPS_OTHER_PORT, "input"))
        assertNull(evidence.scope(form, OriginEvidence.ABSENT, "iframe"))
        assertNull(checkNotNull(evidence.scope(form, origin, "iframe")).form)
        assertNull(checkNotNull(evidence.scope(form, origin, "html")).form)
        assertNull(checkNotNull(evidence.scope(null, origin, "input")).form)

        user.include(HtmlField.CURRENT_PASSWORD)
        assertTrue(evidence.report().endsWith("shape=LOGIN_SAME_FORM"))
        user.include(HtmlField.NEW_PASSWORD)
        assertTrue(evidence.report().endsWith("shape=NONE"))
    }

    @Test
    fun reportContainsOnlyClosedVocabulary() {
        val rejectedHost = "site.example.invalid"
        val unknownHint = "example-user"
        val evidence = ProbeEvidence()
        evidence.origins += originEvidence("https", rejectedHost)
        evidence.fields += HtmlField.PASSWORD_SELECTOR_WITHOUT_ROLE
        platformHint(unknownHint)?.let(evidence.hints::add)
        platformHint("newPassword")?.let(evidence.hints::add)

        assertEquals(
            "origin=OUTSIDE_SCOPE fields=PASSWORD_SELECTOR_WITHOUT_ROLE hints=NEW_PASSWORD shape=NONE",
            evidence.report(),
        )
    }

    private fun field(id: String, name: String, type: String, autocomplete: String?, vararg hints: String): HtmlField? {
        val inputs = mapOf("id" to id, "name" to name, "type" to type, "autocomplete" to autocomplete)
        return htmlField({ key, expected ->
            when (inputs[key]) {
                null -> AttributeEvidence.ABSENT
                expected -> AttributeEvidence.MATCH
                else -> AttributeEvidence.OTHER
            }
        }, hints.mapNotNull(::platformHint))
    }
}
