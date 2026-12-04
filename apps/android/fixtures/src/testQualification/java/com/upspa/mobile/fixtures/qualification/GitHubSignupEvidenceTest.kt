package com.upspa.mobile.fixtures.qualification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubSignupEvidenceTest {
    private val origin = githubOriginEvidence("https", "github.com")
    private val email = listOf("id" to "email", "name" to "user[email]", "type" to "email", "autocomplete" to "off")
    private val password = listOf(
        "id" to "password", "name" to "user[password]", "type" to "password", "autocomplete" to "off",
    )
    private val login = listOf("id" to "login", "name" to "user[login]", "type" to "text", "autocomplete" to "off")

    @Test
    fun `the GitHub probe requires the current stock Chrome signer and supported version`() {
        val signer = "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83"
        assertTrue(isGitHubQualificationBrowser("com.android.chrome", signer, 158))
        assertFalse(isGitHubQualificationBrowser("com.chrome.beta", signer, 158))
        assertFalse(isGitHubQualificationBrowser("com.android.chrome", "ab".repeat(32), 158))
        assertFalse(isGitHubQualificationBrowser("com.android.chrome", null, 158))
        assertFalse(isGitHubQualificationBrowser("com.android.chrome", signer, null))
        assertFalse(isGitHubQualificationBrowser("com.android.chrome", signer, 134))
    }

    @Test
    fun `only exact HTTPS GitHub scopes are inspected`() {
        assertEquals(OriginEvidence.HTTPS_HOST_ONLY, origin)
        assertEquals(OriginEvidence.HTTPS_EXPLICIT_DEFAULT_PORT, githubOriginEvidence("https", "github.com:443"))
        for (observed in listOf(
            githubOriginEvidence("http", "github.com"),
            githubOriginEvidence(null, "github.com"),
            githubOriginEvidence("https", "github.com:8443"),
            githubOriginEvidence("https", "github.com:0443"),
            githubOriginEvidence("https", "github.com.example.invalid"),
            githubOriginEvidence("https", "www.github.com"),
            githubOriginEvidence("https", "g\u0131thub.com"),
            githubOriginEvidence("http\u017f", "github.com"),
        )) {
            val evidence = GitHubSignupEvidence()
            val outside = evidence.scope(GitHubDocumentScope(), observed, "html") { error("No scoped form") }
            assertTrue(outside.blocked)
            assertNull(evidence.scope(outside, origin, "form") { error("No scoped form") }.form)
            assertNull(evidence.report())
        }
    }

    @Test
    fun `a shared signup form reports only fixed categories even with extra attributes`() {
        val evidence = GitHubSignupEvidence()
        val document = evidence.scope(GitHubDocumentScope(), origin, "html") { error("Not a form") }
        val scope = evidence.scope(document, origin, "form") { true }
        val form = checkNotNull(scope.form)
        assertEquals(form, evidence.scope(scope, origin, "input") { error("Not a form") }.form)
        assertEquals(form, evidence.scope(scope, OriginEvidence.ABSENT, "input") { error("Not a form") }.form)
        form.include(lookup(email + ("value" to "example@upspa.invalid")), focused = true, eligible = true, hasHints = false)
        form.include(lookup(password), focused = false, eligible = true, hasHints = false)
        form.include(lookup(login), focused = false, eligible = false, hasHints = true)
        form.include(lookup(listOf("name" to "octocaptcha-token", "value" to "synthetic-token")), false, false, false)
        form.include(lookup(listOf("name" to "required_field_abc0")), false, false, false)
        form.include(lookup(listOf("name" to "unrecognized-field", "value" to "synthetic-extra")), false, false, false)
        assertEquals(
            "browser candidate=github-signup origin=HTTPS_HOST_ONLY complete=true unnamed=true " +
                "order=EMAIL,PASSWORD,LOGIN,CAPTCHA_TOKEN,REQUIRED_HIDDEN,OTHER moreInputs=false " +
                "eligible=EMAIL,PASSWORD focused=EMAIL autocompleteOff=EMAIL,PASSWORD,LOGIN hints=LOGIN",
            evidence.report(),
        )
    }

    @Test
    fun `the probe distinguishes login selectors duplicate inputs and split forms`() {
        val evidence = GitHubSignupEvidence()
        val firstScope = evidence.scope(GitHubDocumentScope(), origin, "form") { false }
        val firstForm = checkNotNull(firstScope.form)
        firstForm.include(lookup(email), false, true, false)
        firstForm.include(lookup(login), false, true, false)
        firstForm.include(lookup(listOf("id" to "password", "name" to "password", "type" to "password")), false, true, false)
        firstForm.include(lookup(password + ("name" to "user[password]")), false, true, false)
        assertTrue(evidence.report().orEmpty().contains("complete=false unnamed=false order=EMAIL,LOGIN,OTHER,OTHER"))

        val frameScope = evidence.scope(firstScope, origin, "iframe") { error("No form inside iframe") }
        assertTrue(frameScope.blocked)
        assertNull(evidence.scope(frameScope, origin, "form") { error("No form inside iframe") }.form)

        val secondForm = checkNotNull(evidence.scope(firstScope, origin, "form") { false }.form)
        secondForm.include(lookup(password), false, true, false)
        assertEquals("browser candidate=github-signup origin=HTTPS_HOST_ONLY result=MULTIPLE_CANDIDATE_FORMS", evidence.report())

        firstForm.include(lookup(email), false, true, false)
        firstForm.include(lookup(password), false, true, false)
        assertTrue(firstForm.report().startsWith("complete=false"))
    }

    private fun lookup(attributes: List<Pair<String, String>>): AttributeLookup = { name, matches ->
        check(name in setOf("id", "name", "type", "autocomplete"))
        val values = attributes.filter { it.first == name }.map { it.second }
        when {
            values.isEmpty() -> AttributeEvidence.ABSENT
            values.size > 1 -> AttributeEvidence.DUPLICATE
            matches(values.single()) -> AttributeEvidence.MATCH
            else -> AttributeEvidence.OTHER
        }
    }
}
