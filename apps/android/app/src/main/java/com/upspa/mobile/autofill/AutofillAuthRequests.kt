package com.upspa.mobile.autofill

import android.content.ComponentName
import android.os.SystemClock
import android.view.autofill.AutofillId
import java.util.UUID

internal data class AuthField(val id: AutofillId, val role: FieldClassifier.Role)

internal data class AuthRequestBinding(
    val target: ComponentName,
    val fields: List<AuthField>,
    val studyDestination: StudyDestination? = null,
    val chromeIdentity: ChromeStudyIdentity? = null,
    val step: StudySignInRequest? = null,
    val nativeAssociation: StudyNativeAssociation? = null,
    val matchedFormFieldIds: List<AutofillId>? = null,
)

internal sealed interface StudySignInRequest {
    data class Identifier(val requestId: Int) : StudySignInRequest
    data class Password(val handle: String, val account: StudyAutofillAccount) : StudySignInRequest
}

internal fun List<FieldClassifier.Field>.authFields(): List<AuthField> =
    mapNotNull { field -> field.autofillId?.let { AuthField(it, field.role) } }

internal val autofillAuthRequests = AutofillAuthRequests<AuthRequestBinding>(SystemClock::elapsedRealtime)

/** Process-local authorization. A restarted process starts with no requests. */
internal class AutofillAuthRequests<Binding : Any>(private val nowMillis: () -> Long) {
    private data class Request<Binding>(val binding: Binding, val expiresAt: Long)

    private val pending = LinkedHashMap<String, Request<Binding>>()

    @Synchronized
    fun issue(binding: Binding, expiresAt: Long = Long.MAX_VALUE): String {
        val now = nowMillis()
        pending.values.removeAll { it.expiresAt <= now }
        if (pending.size == MAX_PENDING) pending.remove(pending.keys.first())

        val token = UUID.randomUUID().toString()
        pending[token] = Request(binding, minOf(now + VALID_FOR_MILLIS, expiresAt))
        return token
    }

    @Synchronized
    fun bindingFor(token: String): Binding? = liveRequest(token)?.binding

    @Synchronized
    fun deadlineMillis(token: String, binding: Binding): Long? =
        liveRequest(token)?.takeIf { it.binding == binding }?.expiresAt

    @Synchronized
    fun remainingMillis(token: String, binding: Binding): Long? {
        val deadline = deadlineMillis(token, binding) ?: return null
        return (deadline - nowMillis()).takeIf { it > 0 }
    }

    fun isPending(token: String, binding: Binding): Boolean = remainingMillis(token, binding) != null

    @Synchronized
    fun consume(token: String, binding: Binding): Binding? {
        val request = pending.remove(token) ?: return null
        return request.binding.takeIf { it == binding && nowMillis() < request.expiresAt }
    }

    @Synchronized
    fun cancel(token: String) {
        pending.remove(token)
    }

    private fun liveRequest(token: String): Request<Binding>? {
        val request = pending[token] ?: return null
        if (request.expiresAt > nowMillis()) return request
        pending.remove(token)
        return null
    }

    private companion object {
        const val MAX_PENDING = 32
        const val VALID_FOR_MILLIS = 120_000L
    }
}
