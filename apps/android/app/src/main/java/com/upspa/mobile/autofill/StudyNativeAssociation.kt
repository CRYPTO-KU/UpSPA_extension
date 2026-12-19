package com.upspa.mobile.autofill

import android.content.Context
import android.os.Build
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

private const val LOGIN_CREDS_RELATION = "delegate_permission/common.get_login_creds"
internal const val ASSET_LINK_TIMEOUT_MILLIS = 2_000
internal const val ASSET_LINK_MAX_BYTES = 64 * 1024

/** Identity of an independently qualified native request and its publisher statement. */
internal enum class StudyNativeAssociation(
    val origin: String,
    val packageName: String,
    val signer: String,
    val label: String,
) {
    PROTON_MAIL(PROTON_ACCOUNT_ORIGIN, PROTON_MAIL_PACKAGE, PROTON_MAIL_SIGNER, "Proton Mail"),
    REDDIT(REDDIT_ORIGIN, REDDIT_PACKAGE, REDDIT_SIGNER, "Reddit"),
    LINKEDIN(LINKEDIN_ORIGIN, LINKEDIN_PACKAGE, LINKEDIN_SIGNER, "LinkedIn"),
    DISCORD(DISCORD_ORIGIN, DISCORD_PACKAGE, DISCORD_SIGNER, "Discord"),
    FACEBOOK(FACEBOOK_ORIGIN, FACEBOOK_PACKAGE, FACEBOOK_SIGNER, "Facebook"),
    FACEBOOK_LITE(FACEBOOK_ORIGIN, FACEBOOK_LITE_PACKAGE, FACEBOOK_LITE_SIGNER, "Facebook Lite"),
    EBAY(EBAY_ORIGIN, EBAY_PACKAGE, EBAY_SIGNER, "eBay"),
    N11(N11_ORIGIN, N11_PACKAGE, N11_SIGNER, "n11"),
    SPOTIFY(SPOTIFY_ORIGIN, SPOTIFY_PACKAGE, SPOTIFY_SIGNER, "Spotify"),
    ZOOM(ZOOM_ORIGIN, ZOOM_PACKAGE, ZOOM_SIGNER, "Zoom Workplace"),
    DROPBOX(DROPBOX_ORIGIN, DROPBOX_PACKAGE, DROPBOX_SIGNER, "Dropbox"),
    BOX(BOX_ORIGIN, BOX_PACKAGE, BOX_SIGNER, "Box"),
    QUORA(QUORA_ORIGIN, QUORA_PACKAGE, QUORA_SIGNER, "Quora"),
    AMAZON_SHOPPING(AMAZON_ORIGIN, AMAZON_SHOPPING_PACKAGE, AMAZON_SHOPPING_SIGNER, "Amazon Shopping"),
}

/** The caller qualifies the installed package and current signer before selecting an association. */
internal fun verifyStudyNativeAssociation(context: Context, association: StudyNativeAssociation): Boolean =
    verifyStudyNativeAssociation(association, StudyNativeAssetLinks(context.applicationContext, association))

internal fun verifyStudyNativeAssociation(
    association: StudyNativeAssociation,
    fetcherOverride: AssetLinkFetcher,
): Boolean {
    val app = AppSigningInfo(
        association.packageName,
        currentFingerprints = setOf(CertificateDigest.fromHex(association.signer)),
    )
    val result = UpSpaAssetLinkVerifier(fetcherOverride).verify(association.origin, app, LOGIN_CREDS_RELATION)
    return result is VerificationResult.Verified
}

/** Fetches the allowlisted public statement on a worker thread before the protected unlock. */
private class StudyNativeAssetLinks(
    private val context: Context,
    private val association: StudyNativeAssociation,
) : AssetLinkFetcher {
    override fun fetchAssetLinks(origin: Origin): FetchResult {
        if (origin.toOriginString() != association.origin) {
            return FetchResult.NetworkFailure(IOException("Unexpected association origin"))
        }
        val url = URL("${association.origin}/.well-known/assetlinks.json")
        if (association == StudyNativeAssociation.DISCORD && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return DiscordAssetLinkRequest.fetch(context, url)
        }
        return try {
            val connection = url.openConnection() as HttpsURLConnection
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
        if (contentType == null || !isAssetLinksJson(contentType)) {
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

internal fun isAssetLinksJson(contentType: String): Boolean =
    contentType.substringBefore(';').trim().equals("application/json", ignoreCase = true)
