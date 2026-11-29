package com.upspa.mobile.autofill

import android.app.PendingIntent
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.util.Log
import android.widget.RemoteViews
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
            val structure = request.fillContexts.lastOrNull()?.structure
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

            val result = FieldClassifier.classify(structure)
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

            val requestToken = autofillAuthRequests.issue(AuthRequestBinding(target, fields))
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
                setTextViewText(android.R.id.text1, getString(R.string.locked_entry))
            }
            @Suppress("DEPRECATION")
            val response = FillResponse.Builder()
                .setAuthentication(ids.toTypedArray(), intentSender, presentation)
                .build()

            if (canceled.get()) {
                autofillAuthRequests.cancel(requestToken)
                refuse(callback, "canceled", targetPackage)
                return
            }
            callback.onSuccess(response)
            Log.i(TAG, "locked response target=$targetPackage roles=${result.safeSummary()}")
        } catch (error: Throwable) {
            issuedToken.get()?.let(autofillAuthRequests::cancel)
            Log.e(TAG, "fill failed type=${error.javaClass.simpleName}")
            callback.onFailure("UpSPA could not prepare a locked entry")
        }
    }

    /**
     * Answer the platform with no response, and say why.
     *
     * A refusal is a security-relevant outcome, so it is logged as explicitly as an offer. The
     * reason is a fixed token; nothing derived from the requesting screen's content is recorded.
     */
    private fun refuse(callback: FillCallback, reason: String, targetPackage: String?) {
        callback.onSuccess(null)
        Log.i(TAG, "no response target=${targetPackage.orEmpty()} reason=$reason")
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // The walking skeleton does not read submitted field values.
        callback.onSuccess()
    }

    companion object {
        private const val TAG = "UpspaAutofill"
        private val requestCounter = AtomicInteger(0)
    }
}
