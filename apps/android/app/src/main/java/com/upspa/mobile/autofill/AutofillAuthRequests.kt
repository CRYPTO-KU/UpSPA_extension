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
)

internal fun List<FieldClassifier.Field>.authFields(): List<AuthField> =
    mapNotNull { field -> field.autofillId?.let { AuthField(it, field.role) } }

internal val autofillAuthRequests = AutofillAuthRequests<AuthRequestBinding>(SystemClock::elapsedRealtime)

/** Process-local authorization. A restarted process starts with no requests. */
internal class AutofillAuthRequests<Binding : Any>(private val nowMillis: () -> Long) {
    private data class Request<Binding>(val binding: Binding, val expiresAt: Long)

    private val pending = LinkedHashMap<String, Request<Binding>>()

    @Synchronized
    fun issue(binding: Binding): String {
        val now = nowMillis()
        pending.values.removeAll { it.expiresAt <= now }
        if (pending.size == MAX_PENDING) pending.remove(pending.keys.first())

        val token = UUID.randomUUID().toString()
        pending[token] = Request(binding, now + VALID_FOR_MILLIS)
        return token
    }

    @Synchronized
    fun remainingMillis(token: String, binding: Binding): Long? {
        val request = pending[token] ?: return null
        val remaining = request.expiresAt - nowMillis()
        if (remaining <= 0) {
            pending.remove(token)
            return null
        }
        return remaining.takeIf { request.binding == binding }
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

    private companion object {
        const val MAX_PENDING = 32
        const val VALID_FOR_MILLIS = 120_000L
    }
}
