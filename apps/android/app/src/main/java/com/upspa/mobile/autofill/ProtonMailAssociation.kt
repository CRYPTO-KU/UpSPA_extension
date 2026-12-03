package com.upspa.mobile.autofill

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import org.upspa.assetlinks.fetcher.AssetLinkFetcher
import org.upspa.assetlinks.fetcher.FetchResult
import org.upspa.assetlinks.model.AppSigningInfo
import org.upspa.assetlinks.model.CertificateDigest
import org.upspa.assetlinks.model.Origin
import org.upspa.assetlinks.result.VerificationResult
import org.upspa.assetlinks.verifier.UpSpaAssetLinkVerifier

internal const val PROTON_MAIL_PACKAGE = "ch.protonmail.android"
internal const val PROTON_ACCOUNT_ORIGIN = "https://account.proton.me"
internal const val PROTON_MAIL_VERSION = 19338L
internal const val PROTON_MAIL_SIGNER = "dcc9439ec1a6c6a8d0203f3423ee42bcc8b970628e53cb73a0393f398dd5b853"

private const val LOGIN_CREDS_RELATION = "delegate_permission/common.get_login_creds"
private const val ASSET_LINK_TIMEOUT_MILLIS = 2_000
private const val ASSET_LINK_MAX_BYTES = 64 * 1024

/** Only the installed current signer may use the publisher's credential-sharing association. */
internal fun verifyProtonMailAssociation(
    currentSigner: String,
    fetcher: AssetLinkFetcher = ProtonMailAssetLinks,
): Boolean {
    if (currentSigner != PROTON_MAIL_SIGNER) return false
    val app = AppSigningInfo(
        PROTON_MAIL_PACKAGE,
        currentFingerprints = setOf(CertificateDigest.fromHex(currentSigner)),
    )
    val result = UpSpaAssetLinkVerifier(fetcher).verify(PROTON_ACCOUNT_ORIGIN, app, LOGIN_CREDS_RELATION)
    return result is VerificationResult.Verified
}

/** Fetches the allowlisted public statement on a worker thread before the protected unlock. */
private object ProtonMailAssetLinks : AssetLinkFetcher {
    override fun fetchAssetLinks(origin: Origin): FetchResult {
        if (origin.toOriginString() != PROTON_ACCOUNT_ORIGIN) {
            return FetchResult.NetworkFailure(IOException("Unexpected association origin"))
        }
        return try {
            val connection = URL("$PROTON_ACCOUNT_ORIGIN/.well-known/assetlinks.json")
                .openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = ASSET_LINK_TIMEOUT_MILLIS
                connection.readTimeout = ASSET_LINK_TIMEOUT_MILLIS
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("Cache-Control", "no-cache, no-store")
                when (val status = connection.responseCode) {
                    in 300..399 -> FetchResult.Redirect(status, null)
                    HttpsURLConnection.HTTP_OK -> readStatement(connection)
                    else -> FetchResult.HttpError(status, "Unexpected statement response")
                }
            } finally {
                connection.disconnect()
            }
        } catch (error: IOException) {
            FetchResult.NetworkFailure(error)
        }
    }

    private fun readStatement(connection: HttpsURLConnection): FetchResult {
        val contentType = connection.contentType
        if (contentType?.substringBefore(';')?.trim()?.equals("application/json", ignoreCase = true) != true) {
            return FetchResult.InvalidContentType(contentType)
        }
        if (connection.contentLengthLong > ASSET_LINK_MAX_BYTES) throw IOException("Statement exceeds size limit")
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(ASSET_LINK_TIMEOUT_MILLIS.toLong())
        val statement = ByteArrayOutputStream()
        connection.inputStream.use { stream ->
            val buffer = ByteArray(4096)
            while (true) {
                if (System.nanoTime() - deadline >= 0L) throw IOException("Statement read deadline exceeded")
                val count = stream.read(buffer)
                if (count < 0) break
                if (count > ASSET_LINK_MAX_BYTES - statement.size()) throw IOException("Statement exceeds size limit")
                statement.write(buffer, 0, count)
            }
        }
        return FetchResult.Success(statement.toByteArray().decodeToString(throwOnInvalidSequence = true), contentType)
    }
}
