package com.upspa.mobile.autofill

import android.app.PendingIntent
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.service.autofill.Dataset
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.util.Log
import android.widget.RemoteViews
import com.upspa.mobile.BuildConfig
import com.upspa.mobile.R
import com.upspa.mobile.secureui.CredentialAuthActivity
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class UpspaAutofillService : AutofillService() {
    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback,
    ) {
        val canceled = AtomicBoolean(false)
        val issuedToken = AtomicReference<String?>()
        cancellationSignal.setOnCancelListener {
            canceled.set(true)
            issuedToken.get()?.let(autofillAuthRequests::cancel)
        }

        try {
            val fillContext = request.fillContexts.lastOrNull()
            val structure = fillContext?.structure
            if (structure == null) {
                refuse(callback, "no-structure", null)
                return
            }
            if (canceled.get()) {
                refuse(callback, "canceled", null)
                return
            }

            val target = structure.activityComponent
            if (target == null || target.packageName.isBlank()) {
                refuse(callback, "unknown-package", null)
                return
            }
            val targetPackage = target.packageName

            val verified = if (BuildConfig.STUDY_BUILD) {
                verifyStudyForm(this, structure) ?: run {
                    logDeclinedChromeStructure(structure)
                    refuse(callback, "unverified-study-target", targetPackage)
                    return
                }
            } else {
                null
            }
            val requiredFocus = verified?.requiredRequestFocus
            if (requiredFocus != null && requiredFocus != fillContext.focusedId) {
                refuse(callback, "unverified-study-focus", targetPackage)
                return
            }
            val result = verified?.classified ?: FieldClassifier.classify(structure)
            val decision = LockedResponsePolicy.DEFAULT.decide(result, targetPackage)
            if (decision !is LockedResponsePolicy.Decision.LockedEntry) {
                refuse(callback, "nothing-classified", targetPackage)
                return
            }
            if (canceled.get()) {
                refuse(callback, "canceled", targetPackage)
                return
            }

            val fields = decision.fields.authFields()
            val ids = fields.map { it.id }
            if (ids.isEmpty() || ids.toSet().size != ids.size) {
                refuse(callback, "invalid-addressable-ids", targetPackage)
                return
            }

            var authDeadline = Long.MAX_VALUE
            val step = when (verified?.destination?.purpose) {
                StudyFillPurpose.USERNAME_STEP -> StudySignInRequest.Identifier(request.id)
                StudyFillPurpose.PASSWORD_STEP -> {
                    val accountId = verified.stagedAccountId
                    val handle = request.clientState?.getString(EXTRA_STUDY_CONTINUATION)
                    val continuation = if (accountId != null && handle != null) {
                        if (verified.destination.origin == ADOBE_ORIGIN) {
                            studyAutofillContinuations.takeWithFirstRequest(
                                handle, request.id, verified.destination.origin, accountId,
                            ) { firstRequestId ->
                                adobeIdentifierTarget(request, firstRequestId, target)
                            }
                        } else {
                            studyAutofillContinuations.take(
                                handle, StudyContinuationTarget(target, verified.chromeIdentity),
                                request.id, verified.destination.origin, accountId,
                            )
                        }
                    } else null
                    if (handle == null || continuation == null) {
                        refuse(callback, "unbound-password-step", targetPackage)
                        return
                    }
                    authDeadline = continuation.deadline
                    StudySignInRequest.Password(handle, continuation.account)
                }
                else -> null
            }
            val requestToken = autofillAuthRequests.issue(
                AuthRequestBinding(
                    target = target,
                    fields = fields,
                    studyDestination = verified?.destination,
                    chromeIdentity = verified?.chromeIdentity,
                    step = step,
                    nativeAssociation = verified?.nativeAssociation,
                    matchedFormFieldIds = verified?.matchedFormFieldIds,
                ),
                authDeadline,
            )
            issuedToken.set(requestToken)
            val authIntent = CredentialAuthActivity.newIntent(this, requestToken)

            var flags = PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_ONE_SHOT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // AutofillManager attaches framework extras before launching the Activity.
                flags = flags or PendingIntent.FLAG_MUTABLE
            }
            val intentSender = PendingIntent.getActivity(
                this,
                requestCounter.incrementAndGet(),
                authIntent,
                flags,
            ).intentSender

            val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
                val label = if (BuildConfig.STUDY_BUILD) R.string.study_locked_entry else R.string.locked_entry
                setTextViewText(android.R.id.text1, getString(label))
            }
            @Suppress("DEPRECATION")
            val response = if (BuildConfig.STUDY_BUILD) {
                val locked = Dataset.Builder()
                ids.forEach { locked.setValue(it, null, presentation) }
                val builder = FillResponse.Builder().addDataset(locked.setAuthentication(intentSender).build())
                if (step is StudySignInRequest.Password) {
                    // A new response replaces Android's client state before password authentication opens.
                    builder.setClientState(Bundle().apply { putString(EXTRA_STUDY_CONTINUATION, step.handle) })
                }
                builder.build()
            } else {
                FillResponse.Builder().setAuthentication(ids.toTypedArray(), intentSender, presentation).build()
            }

            if (canceled.get()) {
                autofillAuthRequests.cancel(requestToken)
                refuse(callback, "canceled", targetPackage)
                return
            }
            callback.onSuccess(response)
            if (BuildConfig.STUDY_BUILD) {
                Log.i(TAG, "study locked response")
            } else {
                Log.i(TAG, "locked response target=$targetPackage roles=${result.safeSummary()}")
            }
        } catch (error: Throwable) {
            issuedToken.get()?.let(autofillAuthRequests::cancel)
            Log.e(TAG, "fill failed type=${error.javaClass.simpleName}")
            callback.onFailure("UpSPA could not prepare a locked entry")
        }
    }

    private fun adobeIdentifierTarget(
        request: FillRequest,
        firstRequestId: Int,
        target: ComponentName,
    ): StudyContinuationTarget? {
        // Adobe replaces EmailForm with PasswordForm. Recheck the exact first context named by
        // the opaque handle instead of treating the new form as the original recipient.
        val earlier = request.fillContexts.dropLast(1).singleOrNull { it.requestId == firstRequestId } ?: return null
        val structure = earlier.structure
        if (structure.activityComponent != target) return null
        val verified = verifyStudyForm(this, structure) ?: return null
        val identity = verified.chromeIdentity ?: return null
        if (verified.destination.origin != ADOBE_ORIGIN || verified.destination.purpose != StudyFillPurpose.USERNAME_STEP) {
            return null
        }
        val focused = verified.classified.fillable.singleOrNull()?.autofillId ?: return null
        if (focused != earlier.focusedId) return null
        return StudyContinuationTarget(target, identity)
    }

    /**
     * Answer the platform with no response, and say why.
     *
     * A refusal is a security-relevant outcome, so it is logged as explicitly as an offer. The
     * reason is a fixed token; nothing derived from the requesting screen's content is recorded.
     */
    private fun refuse(callback: FillCallback, reason: String, targetPackage: String?) {
        callback.onSuccess(null)
        if (BuildConfig.STUDY_BUILD) {
            Log.i(TAG, "study no response reason=$reason")
        } else {
            Log.i(TAG, "no response target=${targetPackage.orEmpty()} reason=$reason")
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // Study enrollment uses protected explicit confirmation. No submitted values are read.
        callback.onSuccess()
    }

    companion object {
        private const val TAG = "UpspaAutofill"
        private val requestCounter = AtomicInteger(0)
    }
}
