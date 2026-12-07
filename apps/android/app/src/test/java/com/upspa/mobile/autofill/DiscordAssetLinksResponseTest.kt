package com.upspa.mobile.autofill

import android.net.http.HeaderBlock
import android.net.http.UrlResponseInfo
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.upspa.assetlinks.fetcher.FetchResult

class DiscordAssetLinksResponseTest {
    private val endpoint = "https://discord.com/.well-known/assetlinks.json"
    private val json = java.util.AbstractMap.SimpleImmutableEntry("content-type", "application/json; charset=utf-8")

    @Test fun `accepts a direct fresh JSON response at the exact Discord endpoint`() {
        assertNull(DiscordAssetLinksResponse(endpoint).acceptHeaders(response()))
    }

    @Test fun `rejects alternate URLs redirect chains and cached responses`() {
        val otherOrigin = "https://www.discord.com/.well-known/assetlinks.json"
        val invalid = listOf(
            response(url = otherOrigin),
            response(url = "https://discord.com:8443/.well-known/assetlinks.json"),
            response(url = "https://discord.com/assetlinks.json"),
            response(chain = listOf(otherOrigin, endpoint)),
            response(cached = true),
        )
        for (evidence in invalid) {
            assertTrue(DiscordAssetLinksResponse(endpoint).acceptHeaders(evidence) is FetchResult.NetworkFailure)
        }
    }

    @Test fun `rejects unsuccessful status ambiguous media type and oversized declarations`() {
        val rejected = DiscordAssetLinksResponse(endpoint)
        assertTrue(rejected.acceptHeaders(response(status = 302)) is FetchResult.HttpError)
        assertTrue(rejected.acceptHeaders(response(headers = listOf(json, json))) is FetchResult.InvalidContentType)
        assertTrue(rejected.acceptHeaders(response(headers = emptyList())) is FetchResult.InvalidContentType)
        for (length in listOf("invalid", "-1", (ASSET_LINK_MAX_BYTES + 1).toString())) {
            val headers = listOf(json, java.util.AbstractMap.SimpleImmutableEntry("Content-Length", length))
            assertTrue(rejected.acceptHeaders(response(headers = headers)) is FetchResult.NetworkFailure)
        }
    }

    private fun response(
        url: String = endpoint,
        chain: List<String> = listOf(url),
        cached: Boolean = false,
        status: Int = 200,
        headers: List<Map.Entry<String, String>> = listOf(json),
    ): UrlResponseInfo = object : UrlResponseInfo() {
        override fun getUrl() = url
        override fun getUrlChain() = chain
        override fun wasCached() = cached
        override fun getHttpStatusCode() = status
        override fun getHttpStatusText() = ""
        override fun getReceivedByteCount() = 0L
        override fun getNegotiatedProtocol() = ""
        override fun getHeaders(): HeaderBlock = object : HeaderBlock() {
            override fun getAsList() = headers
            override fun getAsMap() = headers.groupBy({ it.key }, { it.value })
        }
    }
}
