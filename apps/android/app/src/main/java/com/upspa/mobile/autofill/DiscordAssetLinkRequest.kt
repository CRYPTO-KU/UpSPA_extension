package com.upspa.mobile.autofill

import android.content.Context
import android.net.http.HttpEngine
import android.net.http.HttpException
import android.net.http.UrlRequest
import android.net.http.UrlResponseInfo
import androidx.annotation.RequiresApi
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.ByteBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.upspa.assetlinks.fetcher.FetchResult

/** Discord's publisher endpoint can reset the legacy HTTPS client. */
@RequiresApi(34)
internal object DiscordAssetLinkRequest {
    private var engine: HttpEngine? = null

    @Synchronized
    private fun engine(context: Context): HttpEngine = engine ?: HttpEngine.Builder(context)
        .setEnableHttpCache(HttpEngine.Builder.HTTP_CACHE_DISABLED, 0)
        .build().also { engine = it }

    fun fetch(context: Context, url: URL): FetchResult {
        val callback = DiscordAssetLinksResponse(url.toExternalForm())
        val request = try {
            engine(context).newUrlRequestBuilder(url.toExternalForm(), Executor { it.run() }, callback)
                .setDirectExecutorAllowed(true)
                .setCacheDisabled(true)
                .addHeader("Accept", "application/json")
                .addHeader("Cache-Control", "no-cache, no-store")
                .build()
        } catch (error: RuntimeException) {
            return FetchResult.NetworkFailure(error)
        } catch (error: LinkageError) {
            return FetchResult.NetworkFailure(IOException("Android HTTP engine unavailable", error))
        }
        return try {
            request.start()
            callback.await()
        } catch (error: RuntimeException) {
            FetchResult.NetworkFailure(error)
        } finally {
            request.cancel()
        }
    }
}

@RequiresApi(34)
internal class DiscordAssetLinksResponse(private val expectedUrl: String) : UrlRequest.Callback {
    private val complete = CountDownLatch(1)
    private val result = AtomicReference<FetchResult>()
    private val statement = ByteArrayOutputStream()
    private val chunk = ByteArray(4096)
    private var contentType: String? = null

    fun await(): FetchResult = if (complete.await(ASSET_LINK_TIMEOUT_MILLIS.toLong(), TimeUnit.MILLISECONDS)) {
        checkNotNull(result.get())
    } else {
        FetchResult.NetworkFailure(SocketTimeoutException("Discord association request timed out"))
    }

    private fun finish(value: FetchResult) {
        if (result.compareAndSet(null, value)) complete.countDown()
    }

    private fun reject(request: UrlRequest, value: FetchResult) {
        finish(value)
        request.cancel()
    }

    override fun onRedirectReceived(request: UrlRequest, info: UrlResponseInfo, newLocationUrl: String) {
        reject(request, FetchResult.Redirect(info.httpStatusCode, null))
    }

    override fun onResponseStarted(request: UrlRequest, info: UrlResponseInfo) {
        val failure = acceptHeaders(info)
        if (failure != null) {
            reject(request, failure)
        } else {
            request.read(ByteBuffer.allocateDirect(chunk.size))
        }
    }

    fun acceptHeaders(info: UrlResponseInfo): FetchResult? {
        if (info.url != expectedUrl || info.urlChain != listOf(expectedUrl) || info.wasCached()) {
            return FetchResult.NetworkFailure(IOException("Expected a fresh direct Discord association"))
        }
        if (info.httpStatusCode != HttpURLConnection.HTTP_OK) {
            return FetchResult.HttpError(info.httpStatusCode, "Unexpected statement response")
        }
        val headers = info.headers.asList
        val types = headers.filter { it.key.equals("Content-Type", ignoreCase = true) }
        val type = types.singleOrNull()?.value
        if (type == null || !isAssetLinksJson(type)) {
            return FetchResult.InvalidContentType(type)
        }
        val lengths = headers.filter { it.key.equals("Content-Length", ignoreCase = true) }
        val length = lengths.singleOrNull()?.value?.trim()?.toLongOrNull()
        if (lengths.isNotEmpty() && (length == null || length !in 0L..ASSET_LINK_MAX_BYTES.toLong())) {
            return FetchResult.NetworkFailure(IOException("Invalid Discord association length"))
        }
        contentType = type
        return null
    }

    override fun onReadCompleted(request: UrlRequest, info: UrlResponseInfo, buffer: ByteBuffer) {
        buffer.flip()
        val count = buffer.remaining()
        if (count > chunk.size || count > ASSET_LINK_MAX_BYTES - statement.size()) {
            reject(request, FetchResult.NetworkFailure(IOException("Discord association exceeds size limit")))
            return
        }
        buffer.get(chunk, 0, count)
        statement.write(chunk, 0, count)
        buffer.clear()
        request.read(buffer)
    }

    override fun onSucceeded(request: UrlRequest, info: UrlResponseInfo) {
        val type = contentType
        val fetched = if (type == null) {
            FetchResult.InvalidContentType(null)
        } else try {
            FetchResult.Success(statement.toByteArray().decodeToString(throwOnInvalidSequence = true), type)
        } catch (error: IOException) {
            FetchResult.NetworkFailure(error)
        }
        finish(fetched)
    }

    override fun onFailed(request: UrlRequest, info: UrlResponseInfo?, error: HttpException) {
        finish(FetchResult.NetworkFailure(error))
    }

    override fun onCanceled(request: UrlRequest, info: UrlResponseInfo?) {
        finish(FetchResult.NetworkFailure(IOException("Discord association request canceled")))
    }
}
