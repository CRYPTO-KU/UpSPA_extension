package com.upspa.mobile.autofill

import android.content.ComponentName
import android.os.SystemClock
import java.util.UUID
import uniffi.upspa_mobile_ffi.StudyAccountRefV1

/** A copy of the selected account identity that Android's client state never receives. */
internal data class StudyAutofillAccount(
    val origin: String,
    val accountId: String,
    val recordId: String,
    val version: ULong,
) {
    constructor(ref: StudyAccountRefV1) : this(ref.enrolledOrigin, ref.accountId, ref.recordId, ref.version)

    fun reference() = StudyAccountRefV1(origin, accountId, recordId, version)
}

internal const val EXTRA_STUDY_CONTINUATION = "com.upspa.mobile.extra.STUDY_CONTINUATION"
internal val studyAutofillContinuations = StudyAutofillContinuations<StudyContinuationTarget>(SystemClock::elapsedRealtime)

internal data class StudyContinuationTarget(val activity: ComponentName, val chromeIdentity: ChromeStudyIdentity?)

internal data class StudyPasswordContinuation(val account: StudyAutofillAccount, val deadline: Long)

/** A handle links two framework requests. The second still needs verified current account evidence. */
internal class StudyAutofillContinuations<Target : Any>(private val nowMillis: () -> Long) {
    private data class Continuation<Target>(
        val target: Target,
        val firstRequestId: Int,
        val account: StudyAutofillAccount,
        val expiresAt: Long,
    )

    private val pending = LinkedHashMap<String, Continuation<Target>>()

    @Synchronized
    fun issue(target: Target, requestId: Int, account: StudyAutofillAccount, expiresAt: Long): String? {
        val now = nowMillis()
        if (expiresAt <= now) return null
        pending.values.removeAll { it.expiresAt <= now }
        if (pending.size == MAX_PENDING) pending.remove(pending.keys.first())

        val handle = UUID.randomUUID().toString()
        pending[handle] = Continuation(target, requestId, account, expiresAt)
        return handle
    }

    fun take(
        handle: String,
        target: Target?,
        requestId: Int,
        origin: String,
        verifiedAccountId: String,
    ): StudyPasswordContinuation? =
        takeWithFirstRequest(handle, requestId, origin, verifiedAccountId) { target }

    /** Claim the handle before inspecting an earlier framework context. */
    fun takeWithFirstRequest(
        handle: String,
        requestId: Int,
        origin: String,
        verifiedAccountId: String,
        revalidateTarget: (firstRequestId: Int) -> Target?,
    ): StudyPasswordContinuation? {
        val previous = synchronized(this) { pending.remove(handle) } ?: return null
        if (previous.expiresAt <= nowMillis() || previous.firstRequestId == requestId ||
            previous.account.origin != origin || previous.account.accountId != verifiedAccountId
        ) return null
        if (revalidateTarget(previous.firstRequestId) != previous.target || previous.expiresAt <= nowMillis()) return null
        return StudyPasswordContinuation(previous.account, previous.expiresAt)
    }

    private companion object {
        const val MAX_PENDING = 32
    }
}
