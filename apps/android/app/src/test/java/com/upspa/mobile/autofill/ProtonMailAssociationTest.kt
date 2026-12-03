package com.upspa.mobile.autofill

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.upspa.assetlinks.fetcher.FakeAssetLinkFetcher
import org.upspa.assetlinks.fetcher.FetchResult
import org.upspa.assetlinks.model.Origin

class ProtonMailAssociationTest {
    private val accountOrigin = Origin("https", "account.proton.me", 443)
    private val otherSigner = "ab".repeat(32)

    @Test
    fun `exact origin authorizes the current signer for credentials`() {
        val fetcher = FakeAssetLinkFetcher.withJson(accountOrigin, statement())

        assertTrue(verifyProtonMailAssociation(PROTON_MAIL_SIGNER, fetcher))
        assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
    }

    @Test
    fun `association evidence must come from the exact HTTPS host and port`() {
        val otherOrigins = listOf(
            Origin("http", "account.proton.me", 80),
            Origin("https", "proton.me", 443),
            Origin("https", "account.proton.me", 8443),
        )
        for (origin in otherOrigins) {
            val fetcher = FakeAssetLinkFetcher.withJson(origin, statement())

            assertFalse(verifyProtonMailAssociation(PROTON_MAIL_SIGNER, fetcher))
            assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `an unapproved installed signer is rejected before fetching`() {
        val fetcher = FakeAssetLinkFetcher.withJson(accountOrigin, statement(signer = otherSigner))

        assertFalse(verifyProtonMailAssociation(otherSigner, fetcher))
        assertTrue(fetcher.recordedRequests.isEmpty())
    }

    @Test
    fun `a package-only or wrong-signer statement cannot authorize credentials`() {
        for (evidence in listOf(
            statement(signer = null),
            statement(signer = otherSigner),
            statement(targetPackage = "ch.protonmail.android.beta"),
        )) {
            val fetcher = FakeAssetLinkFetcher.withJson(accountOrigin, evidence)

            assertFalse(verifyProtonMailAssociation(PROTON_MAIL_SIGNER, fetcher))
            assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `URL handling permission cannot authorize credential sharing`() {
        val fetcher = FakeAssetLinkFetcher.withJson(
            accountOrigin,
            statement(relation = "delegate_permission/common.handle_all_urls"),
        )

        assertFalse(verifyProtonMailAssociation(PROTON_MAIL_SIGNER, fetcher))
    }

    @Test
    fun `errors and redirects cannot authorize credentials`() {
        val responses = listOf(
            FetchResult.HttpError(503, "Fixture unavailable"),
            FetchResult.NetworkFailure(IOException("Fixture unavailable")),
            FetchResult.Redirect(302, "https://account.proton.me/assetlinks.json"),
        )
        for (response in responses) {
            val fetcher = FakeAssetLinkFetcher(mapOf(accountOrigin to response))

            assertFalse(verifyProtonMailAssociation(PROTON_MAIL_SIGNER, fetcher))
            assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
        }
    }

    private fun statement(
        signer: String? = PROTON_MAIL_SIGNER,
        targetPackage: String = "ch.protonmail.android",
        relation: String = "delegate_permission/common.get_login_creds",
    ): String {
        val fingerprint = signer?.uppercase()?.chunked(2)?.joinToString(":")
        val fingerprints = fingerprint?.let { "\"$it\"" }.orEmpty()
        return """
            [{
              "relation": ["$relation"],
              "target": {
                "namespace": "android_app",
                "package_name": "$targetPackage",
                "sha256_cert_fingerprints": [$fingerprints]
              }
            }]
        """.trimIndent()
    }
}
