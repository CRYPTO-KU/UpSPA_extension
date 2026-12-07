package com.upspa.mobile.autofill

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.upspa.assetlinks.fetcher.FakeAssetLinkFetcher
import org.upspa.assetlinks.fetcher.FetchResult
import org.upspa.assetlinks.model.Origin

class StudyNativeAssociationTest {
    private val accountOrigin = Origin("https", "account.proton.me", 443)
    private val redditOrigin = Origin("https", "www.reddit.com", 443)
    private val redditSigner = "970b91143813b4c9d5f3634f672c9fcaa5621b4efaaedafd6c235cbbb869736f"
    private val otherSigner = "ab".repeat(32)

    @Test
    fun `exact origin authorizes the current signer for credentials`() {
        val fetcher = FakeAssetLinkFetcher.withJson(accountOrigin, statement())

        assertTrue(verifyStudyNativeAssociation(StudyNativeAssociation.PROTON_MAIL, fetcher))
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

            assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.PROTON_MAIL, fetcher))
            assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `a declared Proton signer outside the approved release cannot authorize credentials`() {
        val fetcher = FakeAssetLinkFetcher.withJson(accountOrigin, statement(signer = otherSigner))

        assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.PROTON_MAIL, fetcher))
        assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
    }

    @Test
    fun `a statement with missing signer or another Proton package cannot authorize credentials`() {
        for (evidence in listOf(
            statement(signer = null),
            statement(targetPackage = "ch.protonmail.android.beta"),
        )) {
            val fetcher = FakeAssetLinkFetcher.withJson(accountOrigin, evidence)

            assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.PROTON_MAIL, fetcher))
            assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `URL handling permission cannot authorize credential sharing`() {
        val fetcher = FakeAssetLinkFetcher.withJson(
            accountOrigin,
            statement(relation = "delegate_permission/common.handle_all_urls"),
        )

        assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.PROTON_MAIL, fetcher))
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

            assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.PROTON_MAIL, fetcher))
            assertEquals(listOf(accountOrigin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `Reddit credential association fetches its exact publisher statement each time`() {
        val association = StudyNativeAssociation.REDDIT
        val fetcher = FakeAssetLinkFetcher.withJson(redditOrigin, redditStatement())

        assertEquals("https://www.reddit.com", association.origin)
        assertEquals("com.reddit.frontpage", association.packageName)
        assertEquals(redditSigner, association.signer)
        assertEquals("Reddit", association.label)
        assertTrue(verifyStudyNativeAssociation(association, fetcherOverride = fetcher))
        assertTrue(verifyStudyNativeAssociation(association, fetcherOverride = fetcher))
        assertEquals(listOf(redditOrigin, redditOrigin), fetcher.recordedRequests)
    }

    @Test
    fun `Reddit and Proton cannot authorize one another`() {
        val redditWithProtonStatement = FakeAssetLinkFetcher.withJson(redditOrigin, statement())
        val protonWithRedditStatement = FakeAssetLinkFetcher.withJson(accountOrigin, redditStatement())

        assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.REDDIT, redditWithProtonStatement))
        assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.PROTON_MAIL, protonWithRedditStatement))
        assertEquals(listOf(redditOrigin), redditWithProtonStatement.recordedRequests)
        assertEquals(listOf(accountOrigin), protonWithRedditStatement.recordedRequests)
    }

    @Test
    fun `Reddit requires the production package current signer and credential relation`() {
        for (evidence in listOf(
            redditStatement(targetPackage = "com.reddit.frontpage.alpha"),
            redditStatement(signer = otherSigner),
            redditStatement(signer = null),
            redditStatement(relation = "delegate_permission/common.handle_all_urls"),
        )) {
            val fetcher = FakeAssetLinkFetcher.withJson(redditOrigin, evidence)
            assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.REDDIT, fetcher))
            assertEquals(listOf(redditOrigin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `Reddit does not qualify from another endpoint or follow redirects`() {
        for (otherOrigin in listOf(
            Origin("http", "www.reddit.com", 80),
            Origin("https", "reddit.com", 443),
            Origin("https", "www.reddit.com", 8443),
            accountOrigin,
        )) {
            val validOtherStatement = FetchResult.Success(redditStatement(), "application/json")
            val redirect = FetchResult.Redirect(302, "${otherOrigin.toOriginString()}/.well-known/assetlinks.json")
            val fetchers = listOf(
                FakeAssetLinkFetcher(mapOf(otherOrigin to validOtherStatement)),
                FakeAssetLinkFetcher(mapOf(otherOrigin to validOtherStatement, redditOrigin to redirect)),
            )
            for (fetcher in fetchers) {
                assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.REDDIT, fetcher))
                assertEquals(listOf(redditOrigin), fetcher.recordedRequests)
            }
        }
    }

    @Test
    fun `LinkedIn verifies its production package within a multi app association`() {
        val origin = Origin("https", "www.linkedin.com", 443)
        val production = statement(LINKEDIN_SIGNER, "com.linkedin.android")
        val learning = statement(LINKEDIN_SIGNER, "com.linkedin.android.learning")
        val combined = "[" + listOf(production, learning).joinToString(",") { it.trim().removeSurrounding("[", "]") } + "]"
        val fetcher = FakeAssetLinkFetcher.withJson(origin, combined)

        assertTrue(verifyStudyNativeAssociation(StudyNativeAssociation.LINKEDIN, fetcher))
        assertEquals(listOf(origin), fetcher.recordedRequests)
    }

    @Test
    fun `LinkedIn sibling packages and link handling cannot authorize credentials`() {
        val origin = Origin("https", "www.linkedin.com", 443)
        for (evidence in listOf(
            statement(LINKEDIN_SIGNER, "com.linkedin.android.learning"),
            statement(LINKEDIN_SIGNER, "com.linkedin.android", "delegate_permission/common.handle_all_urls"),
            statement(otherSigner, "com.linkedin.android"),
        )) {
            val fetcher = FakeAssetLinkFetcher.withJson(origin, evidence)
            assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.LINKEDIN, fetcher))
            assertEquals(listOf(origin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `Facebook fetches the exact enrolled origin for its current app signer`() {
        val origin = Origin("https", "www.facebook.com", 443)
        val evidence = statement(FACEBOOK_SIGNER, "com.facebook.katana")
        val fetcher = FakeAssetLinkFetcher.withJson(origin, evidence)

        assertTrue(verifyStudyNativeAssociation(StudyNativeAssociation.FACEBOOK, fetcher))
        assertEquals(listOf(origin), fetcher.recordedRequests)
    }

    @Test
    fun `Facebook rejects an alternate host sibling app or link-only statement`() {
        val origin = Origin("https", "www.facebook.com", 443)
        val mobile = Origin("https", "m.facebook.com", 443)
        val fetchers = listOf(
            FakeAssetLinkFetcher.withJson(mobile, statement(FACEBOOK_SIGNER, "com.facebook.katana")),
            FakeAssetLinkFetcher.withJson(origin, statement(FACEBOOK_SIGNER, "com.facebook.lite")),
            FakeAssetLinkFetcher.withJson(origin, statement(
                FACEBOOK_SIGNER, "com.facebook.katana", "delegate_permission/common.handle_all_urls",
            )),
        )
        for (fetcher in fetchers) {
            assertFalse(verifyStudyNativeAssociation(StudyNativeAssociation.FACEBOOK, fetcher))
            assertEquals(listOf(origin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `Facebook Lite requires its own signer and credential association at the Facebook origin`() {
        val facebook = Origin("https", "www.facebook.com", 443)
        val instagram = Origin("https", "www.instagram.com", 443)
        val packageName = "com.facebook.lite"
        val association = StudyNativeAssociation.FACEBOOK_LITE
        val evidence = statement(FACEBOOK_LITE_SIGNER, packageName)
        val valid = FakeAssetLinkFetcher.withJson(facebook, evidence)
        assertTrue(verifyStudyNativeAssociation(association, valid))
        assertEquals(listOf(facebook), valid.recordedRequests)
        val conflicting = listOf(
            FakeAssetLinkFetcher.withJson(instagram, evidence),
            FakeAssetLinkFetcher.withJson(facebook, statement(FACEBOOK_SIGNER, packageName)),
            FakeAssetLinkFetcher.withJson(facebook, statement(FACEBOOK_LITE_SIGNER, "com.instagram.lite")),
            FakeAssetLinkFetcher.withJson(facebook, statement(
                FACEBOOK_LITE_SIGNER, packageName, "delegate_permission/common.handle_all_urls",
            )),
        )
        for (fetcher in conflicting) assertFalse(verifyStudyNativeAssociation(association, fetcher))
    }

    @Test
    fun `Spotify Zoom and Discord use the exact enrolled credential association`() {
        val publishers = listOf(
            Triple(StudyNativeAssociation.SPOTIFY, Origin("https", "accounts.spotify.com", 443),
                Origin("https", "www.spotify.com", 443)),
            Triple(StudyNativeAssociation.ZOOM, Origin("https", "zoom.us", 443), Origin("https", "zoom.com", 443)),
            Triple(StudyNativeAssociation.DISCORD, Origin("https", "discord.com", 443), Origin("https", "www.discord.com", 443)),
        )
        for ((association, enrolled, other) in publishers) {
            val valid = statement(association.signer, association.packageName)
            val linkOnly = statement(association.signer, association.packageName, "delegate_permission/common.handle_all_urls")
            val fetcher = FakeAssetLinkFetcher.withJson(enrolled, valid)
            assertTrue(verifyStudyNativeAssociation(association, fetcher))
            assertEquals(listOf(enrolled), fetcher.recordedRequests)
            assertFalse(verifyStudyNativeAssociation(association, FakeAssetLinkFetcher.withJson(other, valid)))
            assertFalse(verifyStudyNativeAssociation(association, FakeAssetLinkFetcher.withJson(enrolled, linkOnly)))
            val wrongSigner = statement(otherSigner, association.packageName)
            assertFalse(verifyStudyNativeAssociation(association, FakeAssetLinkFetcher.withJson(enrolled, wrongSigner)))
        }
    }

    private fun redditStatement(
        signer: String? = redditSigner,
        targetPackage: String = "com.reddit.frontpage",
        relation: String = "delegate_permission/common.get_login_creds",
    ): String = statement(signer, targetPackage, relation)

    @Test
    fun `eBay requires credential sharing at the exact sign-in origin`() {
        val origin = Origin("https", "signin.ebay.com", 443)
        val signer = "85b4015497154dfa89de308771a9fc61a64b19af1a3fb03256e8cc3a795567e5"
        val association = StudyNativeAssociation.EBAY
        val publisherStatement = statement(signer, "com.ebay.mobile")
        val exact = FakeAssetLinkFetcher.withJson(origin, publisherStatement)
        assertTrue(verifyStudyNativeAssociation(association, exact))
        assertEquals(listOf(origin), exact.recordedRequests)

        for (fetcher in listOf(
            FakeAssetLinkFetcher.withJson(Origin("https", "www.ebay.com", 443), publisherStatement),
            FakeAssetLinkFetcher.withJson(origin, statement(signer, "com.ebay.mobile.beta")),
            FakeAssetLinkFetcher.withJson(origin, statement(otherSigner, "com.ebay.mobile")),
            FakeAssetLinkFetcher.withJson(origin, statement(
                signer, "com.ebay.mobile", "delegate_permission/common.handle_all_urls",
            )),
        )) {
            assertFalse(verifyStudyNativeAssociation(association, fetcher))
            assertEquals(listOf(origin), fetcher.recordedRequests)
        }
    }

    @Test
    fun `Amazon Shopping requires the enrolled HTTPS host current signer and credential relation`() {
        val origin = Origin("https", "www.amazon.com", 443)
        val association = StudyNativeAssociation.AMAZON_SHOPPING
        val packageName = "com.amazon.mShop.android.shopping"
        val signer = "2f19adeb284eb36f7f07786152b9a1d14b21653203ad0b04ebbf9c73ab6d7625"
        val evidence = statement(signer, packageName)
        val valid = FakeAssetLinkFetcher.withJson(origin, evidence)
        assertTrue(verifyStudyNativeAssociation(association, valid))
        assertEquals(listOf(origin), valid.recordedRequests)

        val rejected = listOf(
            FakeAssetLinkFetcher.withJson(Origin("https", "na.account.amazon.com", 443), evidence),
            FakeAssetLinkFetcher.withJson(origin, statement(otherSigner, packageName)),
            FakeAssetLinkFetcher.withJson(origin, statement(signer, "com.amazon.mShop.android.shopping.beta")),
            FakeAssetLinkFetcher.withJson(origin, statement(signer, packageName, "delegate_permission/common.handle_all_urls")),
        )
        for (fetcher in rejected) {
            assertFalse(verifyStudyNativeAssociation(association, fetcher))
            assertEquals(listOf(origin), fetcher.recordedRequests)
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
